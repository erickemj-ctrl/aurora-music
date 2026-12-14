package com.auroramusic.app.data.spotify

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resultado HTTP mínimo para la API de Spotify (sin dependencias nuevas). */
internal data class SpotifyHttpResult(
    val status: Int,
    val body: String,
)

/** Error de API con el código HTTP para clasificar en la UI (401/403/404/429…). */
internal class SpotifyApiException(
    val status: Int,
    message: String,
) : Exception(message)

/**
 * Cliente HTTP mínimo sobre [HttpURLConnection] (sin OkHttp ni Retrofit):
 * suficiente para los GET/PUT/POST de la Web API usados por Aurora.
 * Todo corre en `Dispatchers.IO` y respeta la cancelación de corrutinas
 * en la espera del dispatcher (la conexión en sí es síncrona y corta).
 */
internal object SpotifyHttp {

    suspend fun request(
        method: String,
        url: String,
        bearerToken: String? = null,
        formBody: String? = null,
        jsonBody: String? = null,
    ): SpotifyHttpResult = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 15_000
            if (bearerToken != null) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            if (formBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
            }
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            SpotifyHttpResult(status, body)
        } finally {
            connection.disconnect()
        }
    }
}
