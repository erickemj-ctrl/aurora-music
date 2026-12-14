package com.auroramusic.app.ui.widget

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import java.io.InputStream
import java.net.URL
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Carga de portada para el widget (W1), reutilizando la URI existente del
 * catálogo (`albumArtUri`, `content://` de MediaStore).
 *
 * Reduce la imagen a un cuadrado pequeño (≤ [MAX_SIZE_PX]) antes de entregarla
 * al widget: los widgets viajan por Binder (límite de transacción ~1 MB) y no
 * deben cargar carátulas a resolución completa. Ante cualquier fallo (URI
 * inválida, sin permiso, fichero ausente) devuelve `null` y el widget usa su
 * fallback visual; nunca guarda copias en disco.
 */
/**
 * P3.7-C19: `content://` por el resolver; `https://` (carátulas de
 * Spotify) como flujo de red — sin esto el widget no mostraba la portada
 * de Spotify aunque el slice ya la trajera.
 */
private fun openArtworkStream(resolver: ContentResolver, uri: Uri): InputStream? =
    if (uri.scheme == "http" || uri.scheme == "https") {
        runCatching { URL(uri.toString()).openStream() }.getOrNull()
    } else {
        resolver.openInputStream(uri)
    }

internal suspend fun loadWidgetArtwork(
    context: Context,
    artworkUri: String?,
    maxSidePx: Int = MAX_SIZE_PX,
): Bitmap? {
    if (artworkUri.isNullOrBlank()) return null
    return withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val uri = Uri.parse(artworkUri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openArtworkStream(resolver, uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            var longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / 2 >= maxSidePx) {
                sample *= 2
                longest /= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = openArtworkStream(resolver, uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return@withContext null

            val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
            val cropped = Bitmap.createBitmap(
                decoded,
                (decoded.width - side) / 2,
                (decoded.height - side) / 2,
                side,
                side,
            )
            val scaled = Bitmap.createScaledBitmap(cropped, maxSidePx, maxSidePx, true)
            if (scaled !== decoded) decoded.recycle()
            if (cropped !== decoded && cropped !== scaled) cropped.recycle()
            scaled
        } catch (error: Exception) {
            null
        }
    }
}

/** Lado máximo del bitmap entregado al widget (Binder-safe). */
private const val MAX_SIZE_PX = 192

// ── Ambiente W2.4-B: fondo difuminado desde la portada actual ───────────────

/** Lado del bitmap ambiental (se estira difuminado: no necesita más). */
private const val AMBIENT_MAX_PX = 48

/** Radio del desenfoque por caja (pasadas horizontal + vertical). */
private const val AMBIENT_BLUR_RADIUS = 6

/** Oscurecimiento del fondo ambiental para proteger el contraste (0..1). */
private const val AMBIENT_DARKEN = 0.55f

/** Viñeta de bordes del fondo ambiental (W2.5-A): oscurece el perímetro del
 *  bitmap para fundirlo con los bordes redondeados sin aristas visibles. */
private const val AMBIENT_VIGNETTE = 0.35f

/** Entradas máximas de la caché ambiental en memoria (sin disco). */
private const val AMBIENT_CACHE_MAX = 6

/** Caché LRU de fondos ambientales por URI; recicla los bitmaps evictados. */
private val ambientCache = object : LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>): Boolean {
        val evict = size > AMBIENT_CACHE_MAX
        if (evict) eldest.value.recycle()
        return evict
    }
}

private val ambientCacheLock = Any()

/**
 * Fondo ambiental para el widget: versión muy reducida de la portada,
 * desenfocada (blur por caja separable) y oscurecida, lista para usar como
 * capa de fondo bajo una velo del color del tema. Con caché en memoria por
 * URI (máx. [AMBIENT_CACHE_MAX]); nunca a disco. Ante cualquier fallo o URI
 * vacía devuelve `null` y el widget usa su superficie plana del tema.
 */
internal suspend fun loadWidgetAmbientArtwork(context: Context, artworkUri: String?): Bitmap? {
    if (artworkUri.isNullOrBlank()) return null
    synchronized(ambientCacheLock) {
        ambientCache[artworkUri]?.let { return it }
    }
    val decoded = withContext(Dispatchers.IO) { decodeAmbient(context, artworkUri) } ?: return null
    synchronized(ambientCacheLock) {
        ambientCache[artworkUri]?.let { existing ->
            decoded.recycle()
            return existing
        }
        ambientCache[artworkUri] = decoded
        return decoded
    }
}

private fun decodeAmbient(context: Context, artworkUri: String): Bitmap? {
    return try {
        val resolver = context.contentResolver
        val uri = Uri.parse(artworkUri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openArtworkStream(resolver, uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        var longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / 2 >= AMBIENT_MAX_PX * 2) {
            sample *= 2
            longest /= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = openArtworkStream(resolver, uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
        val cropped = Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side,
            side,
        )
        val scaled = Bitmap.createScaledBitmap(cropped, AMBIENT_MAX_PX, AMBIENT_MAX_PX, true)
        if (scaled !== decoded) decoded.recycle()
        if (cropped !== decoded && cropped !== scaled) cropped.recycle()

        val pixels = IntArray(AMBIENT_MAX_PX * AMBIENT_MAX_PX)
        scaled.getPixels(pixels, 0, AMBIENT_MAX_PX, 0, 0, AMBIENT_MAX_PX, AMBIENT_MAX_PX)
        scaled.recycle()
        val processed = darkenAndBlurPixels(
            pixels,
            AMBIENT_MAX_PX,
            AMBIENT_MAX_PX,
            AMBIENT_BLUR_RADIUS,
            AMBIENT_DARKEN,
            vignetteStrength = AMBIENT_VIGNETTE,
        )
        Bitmap.createBitmap(processed, AMBIENT_MAX_PX, AMBIENT_MAX_PX, Bitmap.Config.ARGB_8888)
    } catch (error: Exception) {
        null
    }
}

/**
 * Blur por caja separable (horizontal+vertical) y oscurecimiento uniforme
 * sobre un buffer ARGB. Función pura (testeable en JVM): radio 0 = solo
 * oscurecer; los bordes se resuelven por repetición del píxel extremo.
 */
internal fun darkenAndBlurPixels(
    pixels: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    darkenFactor: Float,
    vignetteStrength: Float = 0f,
): IntArray {
    require(pixels.size == width * height)
    val factor = darkenFactor.coerceIn(0f, 1f)
    if (radius <= 0) {
        val darkened = IntArray(pixels.size) { index -> darkenPixel(pixels[index], factor) }
        return applyEdgeVignette(darkened, width, height, vignetteStrength)
    }
    val horizontal = IntArray(pixels.size)
    for (y in 0 until height) {
        for (x in 0 until width) {
            var r = 0L; var g = 0L; var b = 0L; var count = 0L
            for (dx in -radius..radius) {
                val sx = (x + dx).coerceIn(0, width - 1)
                val p = pixels[y * width + sx]
                r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF
                count++
            }
            horizontal[y * width + x] =
                argb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
        }
    }
    val out = IntArray(pixels.size)
    for (y in 0 until height) {
        for (x in 0 until width) {
            var r = 0L; var g = 0L; var b = 0L; var count = 0L
            for (dy in -radius..radius) {
                val sy = (y + dy).coerceIn(0, height - 1)
                val p = horizontal[sy * width + x]
                r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF
                count++
            }
            out[y * width + x] = darkenPixel(
                argb((r / count).toInt(), (g / count).toInt(), (b / count).toInt()),
                factor,
            )
        }
    }
    return applyEdgeVignette(out, width, height, vignetteStrength)
}

/**
 * Viñeta de bordes (W2.5-A): oscurece el perímetro del bitmap ambiental con
 * una rampa suave (30 % del lado menor) para que el fondo se funda con los
 * bordes redondeados de la tarjeta sin aristas. Función pura testeable;
 * fuerza 0 = sin cambios.
 */
internal fun applyEdgeVignette(
    pixels: IntArray,
    width: Int,
    height: Int,
    strength: Float,
): IntArray {
    require(pixels.size == width * height)
    val s = strength.coerceIn(0f, 1f)
    if (s == 0f || width <= 0 || height <= 0) return pixels
    val ramp = maxOf(1, minOf(width, height) * 3 / 10).toFloat()
    return IntArray(pixels.size) { index ->
        val x = index % width
        val y = index / width
        val distance = minOf(x, y, width - 1 - x, height - 1 - y).toFloat()
        val t = (distance / ramp).coerceIn(0f, 1f)
        val fade = 1f - s * (1f - t) * (1f - t)
        darkenPixel(pixels[index], fade)
    }
}

private fun argb(r: Int, g: Int, b: Int): Int =
    (0xFF shl 24) or ((r.coerceIn(0, 255)) shl 16) or ((g.coerceIn(0, 255)) shl 8) or b.coerceIn(0, 255)

private fun darkenPixel(pixel: Int, factor: Float): Int {
    val r = (((pixel shr 16) and 0xFF) * factor).toInt()
    val g = (((pixel shr 8) and 0xFF) * factor).toInt()
    val b = ((pixel and 0xFF) * factor).toInt()
    return argb(r, g, b)
}

/**
 * Acento derivado de la portada para detalles discretos (progreso):
 * promedia la imagen y acota saturación/brillo para no comprometer el
 * contraste ni sustituir la identidad del tema. Función pura testeable.
 */
internal fun clampAccentChannels(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val (h, s, v) = rgbToHsv(
        r.coerceIn(0f, 1f),
        g.coerceIn(0f, 1f),
        b.coerceIn(0f, 1f),
    )
    val clampedS = s.coerceIn(0f, 0.65f)
    val clampedV = v.coerceIn(0.35f, 0.65f)
    return hsvToRgb(h, clampedS, clampedV)
}

private fun rgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val saturation = if (max == 0f) 0f else delta / max
    var hue = 0f
    if (delta != 0f) {
        hue = when (max) {
            r -> ((g - b) / delta) % 6f
            g -> ((b - r) / delta) + 2f
            else -> ((r - g) / delta) + 4f
        }
        hue *= 60f
        if (hue < 0f) hue += 360f
    }
    return Triple(hue, saturation, max)
}

private fun hsvToRgb(h: Float, s: Float, v: Float): Triple<Float, Float, Float> {
    val c = v * s
    val x = c * (1f - kotlin.math.abs(((h / 60f) % 2f) - 1f))
    val m = v - c
    val (rp, gp, bp) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Triple(rp + m, gp + m, bp + m)
}

/** Color dominante acotado de un bitmap ya reducido (muestreo cada 4px). */
internal fun dominantAccentColor(bitmap: Bitmap): androidx.compose.ui.graphics.Color {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return androidx.compose.ui.graphics.Color.Unspecified
    var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
    var y = 0
    while (y < height) {
        var x = 0
        while (x < width) {
            val p = bitmap.getPixel(x, y)
            rSum += (p shr 16) and 0xFF; gSum += (p shr 8) and 0xFF; bSum += p and 0xFF
            count++
            x += 4
        }
        y += 4
    }
    if (count == 0L) return androidx.compose.ui.graphics.Color.Unspecified
    val (r, g, b) = clampAccentChannels(
        (rSum / count).toFloat() / 255f,
        (gSum / count).toFloat() / 255f,
        (bSum / count).toFloat() / 255f,
    )
    return androidx.compose.ui.graphics.Color(red = r, green = g, blue = b)
}
