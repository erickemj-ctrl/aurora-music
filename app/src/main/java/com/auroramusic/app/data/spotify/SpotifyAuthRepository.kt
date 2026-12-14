package com.auroramusic.app.data.spotify

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.URLEncoder
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Configuración pública de la app de Spotify (sin secretos).
 *
 * El [CLIENT_ID] es el identificador **público** de la aplicación del
 * usuario en el dashboard de Spotify: con PKCE no hace falta (ni debe
 * incluirse) el `client_secret` en la APK. La [REDIRECT_URI] debe estar
 * registrada tal cual en el dashboard.
 *
 * P3.7-C21 (BYO): el usuario puede sustituir este Client ID por el de
 * su propia app de Spotify (cada app Personal admite solo 5 usuarios).
 * Sin override se usa este valor incluido (cuentas de su lista).
 */
object SpotifyConfig {
    /** Client ID por defecto incluido (público, sin secreto): solo cuentas de su lista. */
    const val CLIENT_ID: String = "e0e3f10e4c3941169479386868343b0c"

    /** Deep link de retorno tras el login en el navegador (registrar en Spotify). */
    const val REDIRECT_URI: String = "aurora-music://auth-callback"

    /**
     * Scopes mínimos: leer playlists/biblioteca y controlar la reproducción.
     * `app-remote-control` (P3.7-C11): autoriza App Remote en este mismo
     * login (flujo SSO documentado por Spotify para el SDK).
     */
    val SCOPES: List<String> = listOf(
        "playlist-read-private",
        "playlist-read-collaborative",
        "playlist-modify-private",
        "user-library-read",
        "user-read-playback-state",
        "user-modify-playback-state",
        "user-follow-read",
        "app-remote-control",
    )

    const val AUTHORIZE_URL = "https://accounts.spotify.com/authorize"
    const val TOKEN_URL = "https://accounts.spotify.com/api/token"
    const val API_BASE = "https://api.spotify.com/v1"
}

/** Client ID efectivo: el override del usuario si lo hay; si no, el incluido. */
internal fun resolveEffectiveClientId(override: String?): String =
    override?.trim()?.takeIf { it.isNotEmpty() } ?: SpotifyConfig.CLIENT_ID

/** Un Client ID de Spotify son 32 caracteres hexadecimales. */
internal fun isValidSpotifyClientId(value: String): Boolean {
    val trimmed = value.trim()
    return trimmed.length == 32 &&
        trimmed.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
}

/**
 * Autenticación con Spotify (Authorization Code + PKCE, sin secreto).
 *
 * - [createLoginUrl] genera verifier/challenge/state, los persiste solo
 *   para este intento y devuelve la URL de autorización (la abre el
 *   navegador del sistema desde la UI; Aurora nunca ve la contraseña).
 * - [handleRedirect] valida `state`, canjea el código y guarda los
 *   tokens **cifrados con Android Keystore** (AES-GCM) en el DataStore
 *   único. La renovación usa el `refresh_token` (con rotación).
 * - [accessTokenOrNull] renueva de forma transparente si el token está
 *   caducado o a punto de caducar; si la renovación falla, desconecta.
 */
@Singleton
class SpotifyAuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _session = MutableStateFlow<SpotifySession?>(null)

    /** Sesión actual conectada (nombre visible), o `null` si no hay sesión. */
    val session: StateFlow<SpotifySession?> = _session.asStateFlow()

    /** `true` si hay Client ID efectivo (override del usuario o el incluido). */
    val isConfigured: Boolean get() = effectiveClientId.value.isNotBlank()

    private val _clientIdOverride = MutableStateFlow("")

    /** Client ID propio del usuario ("" = usar el incluido en la app). */
    val clientIdOverride: StateFlow<String> = _clientIdOverride.asStateFlow()

    /** Client ID efectivo para login, tokens y App Remote. */
    val effectiveClientId: StateFlow<String> = _clientIdOverride
        .map { resolveEffectiveClientId(it) }
        .stateIn(scope, SharingStarted.Eagerly, SpotifyConfig.CLIENT_ID)

    /** Guarda (o limpia con vacío) el Client ID propio del usuario. */
    suspend fun setClientIdOverride(value: String) {
        val trimmed = value.trim()
        dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(KEY_CLIENT_ID_OVERRIDE)
            } else {
                prefs[KEY_CLIENT_ID_OVERRIDE] = trimmed
            }
        }
        _clientIdOverride.value = trimmed
    }

    private suspend fun resolveClientIdFromStore(): String =
        resolveEffectiveClientId(dataStore.data.first()[KEY_CLIENT_ID_OVERRIDE])

    init {
        // Override persistido: se publica en cuanto el DataStore emite.
        scope.launch {
            dataStore.data.collect { prefs ->
                _clientIdOverride.value = prefs[KEY_CLIENT_ID_OVERRIDE].orEmpty()
            }
        }
        // Restauración al arrancar: si hay tokens guardados, sesión
        // restaurada (la renovación se hará al pedir el token).
        scope.launch {
            val stored = readStoredTokens()
            if (stored != null) {
                _session.value = SpotifySession(stored.displayName)
            }
        }
    }

    /**
     * URL de autorización para iniciar el login en el navegador, o `null`
     * si falta el Client ID. Persiste verifier/state solo para este intento.
     */
    suspend fun createLoginUrl(): String? {
        val clientId = resolveClientIdFromStore()
        if (clientId.isBlank()) return null
        val verifier = SpotifyPkce.newVerifier()
        val state = SpotifyPkce.newState()
        dataStore.edit { prefs ->
            prefs[KEY_PKCE_VERIFIER] = verifier
            prefs[KEY_PKCE_STATE] = state
        }
        val query = listOf(
            "client_id" to clientId,
            "response_type" to "code",
            "redirect_uri" to SpotifyConfig.REDIRECT_URI,
            "scope" to SpotifyConfig.SCOPES.joinToString(" "),
            "code_challenge" to SpotifyPkce.challengeFor(verifier),
            "code_challenge_method" to "S256",
            "state" to state,
        ).joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        return "${SpotifyConfig.AUTHORIZE_URL}?$query"
    }

    /**
     * Procesa el retorno del navegador (`aurora-music://auth-callback?…`).
     * Devuelve `true` si la sesión quedó conectada.
     */
    suspend fun handleRedirect(uri: Uri): Boolean {
        if (uri.scheme != "aurora-music") return false
        val code = uri.getQueryParameter("code")
        val state = uri.getQueryParameter("state")
        val error = uri.getQueryParameter("error")
        if (error != null || code.isNullOrBlank()) {
            clearPendingLogin()
            return false
        }
        val preferences = dataStore.data.first()
        val expectedState = preferences[KEY_PKCE_STATE]
        val verifier = preferences[KEY_PKCE_VERIFIER]
        clearPendingLogin()
        if (verifier.isNullOrBlank() || state == null || state != expectedState) {
            return false
        }
        val form = mapOf(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to SpotifyConfig.REDIRECT_URI,
            "client_id" to resolveEffectiveClientId(preferences[KEY_CLIENT_ID_OVERRIDE]),
            "code_verifier" to verifier,
        )
        val result = SpotifyHttp.request(
            method = "POST",
            url = SpotifyConfig.TOKEN_URL,
            formBody = form.entries.joinToString("&") { (k, v) ->
                "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
            },
        )
        if (result.status !in 200..299) return false
        val json = runCatching { JSONObject(result.body) }.getOrNull() ?: return false
        val accessToken = json.optString("access_token")
        val refreshToken = json.optString("refresh_token")
        val expiresInSec = json.optLong("expires_in", 3600L)
        if (accessToken.isBlank() || refreshToken.isBlank()) return false
        val displayName = fetchDisplayName(accessToken)
        saveTokens(
            StoredTokens(
                accessToken = accessToken,
                refreshToken = refreshToken,
                expiresAtMillis = System.currentTimeMillis() + expiresInSec * 1000L,
                displayName = displayName,
            ),
        )
        _session.value = SpotifySession(displayName)
        return true
    }

    /**
     * Token de acceso vigente (renovando si caducó o está por caducar),
     * o `null` sin sesión válida.
     */
    suspend fun accessTokenOrNull(): String? {
        val stored = readStoredTokens() ?: return null
        if (stored.expiresAtMillis - System.currentTimeMillis() > REFRESH_MARGIN_MS) {
            return stored.accessToken
        }
        val form = mapOf(
            "grant_type" to "refresh_token",
            "refresh_token" to stored.refreshToken,
            "client_id" to resolveClientIdFromStore(),
        )
        val result = runCatching {
            SpotifyHttp.request(
                method = "POST",
                url = SpotifyConfig.TOKEN_URL,
                formBody = form.entries.joinToString("&") { (k, v) ->
                    "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
                },
            )
        }.getOrNull()
        if (result == null || result.status !in 200..299) {
            disconnect()
            return null
        }
        val json = runCatching { JSONObject(result.body) }.getOrNull()
        val newAccess = json?.optString("access_token").orEmpty()
        if (json == null || newAccess.isBlank()) {
            disconnect()
            return null
        }
        val rotatedRefresh = json.optString("refresh_token")
            .takeIf { it.isNotBlank() } ?: stored.refreshToken
        saveTokens(
            stored.copy(
                accessToken = newAccess,
                refreshToken = rotatedRefresh,
                expiresAtMillis = System.currentTimeMillis() +
                    json.optLong("expires_in", 3600L) * 1000L,
            ),
        )
        return newAccess
    }

    /** Cierra la sesión: borra tokens cifrados y el intento PKCE pendiente. */
    suspend fun disconnect() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_TOKENS_ENC)
            prefs.remove(KEY_PKCE_VERIFIER)
            prefs.remove(KEY_PKCE_STATE)
        }
        _session.value = null
    }

    // ── Internos ─────────────────────────────────────────────────────────────

    private data class StoredTokens(
        val accessToken: String,
        val refreshToken: String,
        val expiresAtMillis: Long,
        val displayName: String,
    )

    private suspend fun fetchDisplayName(accessToken: String): String {
        val result = runCatching {
            SpotifyHttp.request(
                method = "GET",
                url = "${SpotifyConfig.API_BASE}/me",
                bearerToken = accessToken,
            )
        }.getOrNull() ?: return ""
        if (result.status !in 200..299) return ""
        return runCatching {
            JSONObject(result.body).optString("display_name")
        }.getOrDefault("")
    }

    private suspend fun clearPendingLogin() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_PKCE_VERIFIER)
            prefs.remove(KEY_PKCE_STATE)
        }
    }

    private suspend fun saveTokens(tokens: StoredTokens) {
        val payload = listOf(
            tokens.accessToken,
            tokens.refreshToken,
            tokens.expiresAtMillis.toString(),
            tokens.displayName.replace("\n", " "),
        ).joinToString("\n")
        val encrypted = encrypt(payload)
        dataStore.edit { prefs -> prefs[KEY_TOKENS_ENC] = encrypted }
    }

    private suspend fun readStoredTokens(): StoredTokens? {
        val encrypted = dataStore.data.first()[KEY_TOKENS_ENC] ?: return null
        val plain = runCatching { decrypt(encrypted) }.getOrNull() ?: return null
        val parts = plain.split("\n")
        if (parts.size < 3) return null
        return StoredTokens(
            accessToken = parts[0],
            refreshToken = parts[1],
            expiresAtMillis = parts[2].toLongOrNull() ?: 0L,
            displayName = parts.getOrNull(3).orEmpty(),
        )
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)
            ?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore",
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val combined = cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = combined.copyOfRange(0, IV_LENGTH)
        val cipherText = combined.copyOfRange(IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }

    companion object {
        private const val KEY_ALIAS = "aurora_spotify_tokens_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12
        private const val TAG_BITS = 128

        /** Renueva si caduca en menos de este margen (60 s). */
        private const val REFRESH_MARGIN_MS = 60_000L

        internal val KEY_TOKENS_ENC = stringPreferencesKey("spotify_tokens_enc")

        /** P3.7-C21: Client ID propio del usuario (BYO); vacío = el incluido. */
        internal val KEY_CLIENT_ID_OVERRIDE = stringPreferencesKey("spotify_client_id_override")
        internal val KEY_PKCE_VERIFIER = stringPreferencesKey("spotify_pkce_verifier")
        internal val KEY_PKCE_STATE = stringPreferencesKey("spotify_pkce_state")
    }
}
