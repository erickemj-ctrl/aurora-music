package com.auroramusic.app.designsystem.ambient

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

/**
 * Extractor ambiental aislado (P2.3, AURORA Light of the nights).
 *
 * Produce una representación cromática de una portada para su uso futuro
 * como fondo ambiental: bitmap reducido (256²) desenfocado, oscurecido
 * adaptativamente y con viñeta, más colores derivados acotados. No depende
 * de `PlayerManager` ni de los widgets: recibe URIs y devuelve resultados;
 * la integración visual es de fases posteriores (P2.4+) y no existe aún.
 *
 * Las funciones puras de píxeles replican el patrón ya probado en
 * `WidgetArtwork.kt` (caja separable, viñeta, dominancia acotada) sin
 * modificarlo: los widgets conservan su sistema independiente (P2.2-A §4).
 */

/** Lado del bitmap ambiental entregado (se estira difuminado a pantalla). */
internal const val AMBIENT_SIZE_PX = 256

/** Oscurecimiento de bordes (viñeta) del fondo ambiental. */
private const val AMBIENT_VIGNETTE = 0.35f

/** Luminancia objetivo tras oscurecer (aplicación completa, fondo decorativo). */
private const val AMBIENT_TARGET_LUMINANCE = 0.10f

/**
 * Resultado ambiental de una portada. [pixels] es el bitmap procesado de
 * 128×128 en ARGB (tras blur + oscurecimiento adaptativo + viñeta);
 * [dominant] es el acento acotado para tintes discretos y [average] la
 * media del resultado procesado. [sourceLuminance]/[darkenFactor] quedan
 * registrados para diagnóstico y medición.
 */
data class AmbientPalette(
    val sourceUri: String,
    val pixels: IntArray,
    val dominant: Color?,
    val average: Color?,
    val sourceLuminance: Float,
    val darkenFactor: Float,
) {
    override fun equals(other: Any?): Boolean =
        other is AmbientPalette &&
            sourceUri == other.sourceUri &&
            pixels.contentEquals(other.pixels) &&
            dominant == other.dominant &&
            average == other.average &&
            sourceLuminance == other.sourceLuminance &&
            darkenFactor == other.darkenFactor

    override fun hashCode(): Int {
        var result = sourceUri.hashCode()
        result = 31 * result + pixels.contentHashCode()
        result = 31 * result + (dominant?.hashCode() ?: 0)
        result = 31 * result + (average?.hashCode() ?: 0)
        result = 31 * result + sourceLuminance.hashCode()
        result = 31 * result + darkenFactor.hashCode()
        return result
    }
}

// ── Funciones puras de píxeles (testeables en JVM) ───────────────────────────

private fun argb(r: Int, g: Int, b: Int): Int =
    (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

private fun darkenPixel(pixel: Int, factor: Float): Int {
    val f = factor.coerceIn(0f, 1f)
    return argb(
        (((pixel shr 16) and 0xFF) * f).toInt(),
        (((pixel shr 8) and 0xFF) * f).toInt(),
        ((pixel and 0xFF) * f).toInt(),
    )
}

/**
 * Blur por caja separable (horizontal+vertical) sobre un buffer ARGB.
 * Función pura: radio 0 devuelve una copia; los bordes se resuelven por
 * repetición del píxel extremo.
 */
internal fun boxBlurPixels(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
    require(pixels.size == width * height)
    if (radius <= 0 || width <= 0 || height <= 0) return pixels.copyOf()
    val horizontal = IntArray(pixels.size)
    for (y in 0 until height) {
        for (x in 0 until width) {
            var r = 0L; var g = 0L; var b = 0L; var count = 0L
            for (dx in -radius..radius) {
                val p = pixels[y * width + (x + dx).coerceIn(0, width - 1)]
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
                val p = horizontal[(y + dy).coerceIn(0, height - 1) * width + x]
                r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF
                count++
            }
            out[y * width + x] =
                argb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
        }
    }
    return out
}

/**
 * Viñeta de bordes: oscurece el perímetro con una rampa suave (30 % del
 * lado menor) para fundir el fondo con los bordes sin aristas. Pura.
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
        darkenPixel(pixels[index], 1f - s * (1f - t) * (1f - t))
    }
}

/** Luminancia percibida media (0..1) de un buffer ARGB. */
internal fun averageLuminance(pixels: IntArray): Float {
    if (pixels.isEmpty()) return 0f
    var sum = 0.0
    for (p in pixels) {
        val r = ((p shr 16) and 0xFF) / 255.0
        val g = ((p shr 8) and 0xFF) / 255.0
        val b = (p and 0xFF) / 255.0
        sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
    return (sum / pixels.size).toFloat()
}

/**
 * Factor de oscurecimiento adaptativo: acerca la luminancia media al
 * objetivo sin apagar del todo el color (portada clara ⇒ oscurece más;
 * oscura ⇒ conserva). Pura y determinista.
 */
internal fun adaptiveDarkenFactor(sourceLuminance: Float): Float =
    if (sourceLuminance <= 0.001f) 0.85f
    else (AMBIENT_TARGET_LUMINANCE / sourceLuminance).coerceIn(0.25f, 0.85f)

/** Color medio de un buffer ARGB (0..1 por canal), o null si está vacío. */
internal fun averageColor(pixels: IntArray): Triple<Float, Float, Float>? {
    if (pixels.isEmpty()) return null
    var r = 0L; var g = 0L; var b = 0L
    for (p in pixels) {
        r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF
    }
    val n = pixels.size.toFloat()
    return Triple(r / n / 255f, g / n / 255f, b / n / 255f)
}

/**
 * Color dominante acotado: histograma RGB555 ponderado por población y
 * saturación del cubo; el ganador se promedia desde sus píxeles reales y
 * se acota (S≤0,65; V∈[0,35,0,65]) para no comprometer el contraste.
 * Determinista para una misma entrada. Null si el buffer está vacío.
 */
internal fun dominantColor(pixels: IntArray, width: Int, height: Int): Triple<Float, Float, Float>? {
    require(pixels.size == width * height)
    if (pixels.isEmpty()) return null
    val counts = HashMap<Int, Int>()
    val sumR = HashMap<Int, Long>(); val sumG = HashMap<Int, Long>(); val sumB = HashMap<Int, Long>()
    var y = 0
    while (y < height) {
        var x = 0
        while (x < width) {
            val p = pixels[y * width + x]
            val r = (p shr 16) and 0xFF; val g = (p shr 8) and 0xFF; val b = p and 0xFF
            val key = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
            counts[key] = (counts[key] ?: 0) + 1
            sumR[key] = (sumR[key] ?: 0L) + r; sumG[key] = (sumG[key] ?: 0L) + g; sumB[key] = (sumB[key] ?: 0L) + b
            x += 2
        }
        y += 2
    }
    var bestKey = -1; var bestScore = -1.0
    for ((key, count) in counts) {
        val n = count.toFloat()
        val avgR = (sumR[key] ?: 0L) / n / 255f
        val avgG = (sumG[key] ?: 0L) / n / 255f
        val avgB = (sumB[key] ?: 0L) / n / 255f
        val (_, saturation) = rgbToHsv(avgR, avgG, avgB)
        val score = count * (0.35 + saturation)
        if (score > bestScore) { bestScore = score; bestKey = key }
    }
    if (bestKey < 0) return null
    val n = counts[bestKey]!!.toFloat()
    return clampAccentChannels(
        (sumR[bestKey] ?: 0L) / n / 255f,
        (sumG[bestKey] ?: 0L) / n / 255f,
        (sumB[bestKey] ?: 0L) / n / 255f,
    )
}

private fun rgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val max = maxOf(r, g, b); val min = minOf(r, g, b); val delta = max - min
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

/** Acota saturación/brillo de un acento derivado de portada (puro). */
internal fun clampAccentChannels(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val (h, s, v) = rgbToHsv(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f))
    return hsvToRgb(h, s.coerceIn(0f, 0.65f), v.coerceIn(0.35f, 0.65f))
}

/**
 * Procesado completo de una imagen ya reducida a [size]×[size]:
 * blur → oscurecimiento adaptativo → viñeta. Devuelve el resultado junto a
 * la luminancia de origen y el factor aplicado (diagnóstico/medición).
 */
internal data class ProcessedPixels(
    val pixels: IntArray,
    val sourceLuminance: Float,
    val darkenFactor: Float,
) {
    override fun equals(other: Any?): Boolean =
        other is ProcessedPixels && pixels.contentEquals(other.pixels) &&
            sourceLuminance == other.sourceLuminance && darkenFactor == other.darkenFactor

    override fun hashCode(): Int {
        var result = pixels.contentHashCode()
        result = 31 * result + sourceLuminance.hashCode()
        result = 31 * result + darkenFactor.hashCode()
        return result
    }
}

internal fun processAmbientPixels(source: IntArray, size: Int): ProcessedPixels {
    require(source.size == size * size)
    val luminance = averageLuminance(source)
    val factor = adaptiveDarkenFactor(luminance)
    // Radio proporcional al lado (12,5 %): mismo aspecto a 128² y a 256².
    val blurRadius = maxOf(1, size / 8)
    val blurred = boxBlurPixels(source, size, size, blurRadius)
    val darkened = IntArray(blurred.size) { index -> darkenPixel(blurred[index], factor) }
    val vignetted = applyEdgeVignette(darkened, size, size, AMBIENT_VIGNETTE)
    return ProcessedPixels(vignetted, luminance, factor)
}

/** Construye la paleta final desde píxeles ya reducidos (puro). */
internal fun buildAmbientPalette(sourceUri: String, sourcePixels: IntArray, size: Int): AmbientPalette {
    val processed = processAmbientPixels(sourcePixels, size)
    val dominant = dominantColor(sourcePixels, size, size)?.let { (r, g, b) ->
        Color(red = r, green = g, blue = b)
    }
    val average = averageColor(processed.pixels)?.let { (r, g, b) ->
        Color(red = r, green = g, blue = b)
    }
    return AmbientPalette(
        sourceUri = sourceUri,
        pixels = processed.pixels,
        dominant = dominant,
        average = average,
        sourceLuminance = processed.sourceLuminance,
        darkenFactor = processed.darkenFactor,
    )
}

// ── Caché LRU acotada ─────────────────────────────────────────────────────────

/**
 * Caché LRU en memoria de paletas por URI (máx. 12 por defecto).
 * Thread-safe: todo acceso va sincronizado; la expulsión descarta
 * referencias (los `IntArray` se liberan por GC, sin `recycle()`).
 * Los fallos (`null`) nunca se cachean: la siguiente petición reintenta.
 */
class AmbientPaletteCache(private val maxEntries: Int = AMBIENT_CACHE_MAX) {
    init { require(maxEntries > 0) }

    private val lock = Any()
    private val lru = object : LinkedHashMap<String, AmbientPalette>(16, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, AmbientPalette>,
        ): Boolean = size > maxEntries
    }

    fun get(uri: String): AmbientPalette? = synchronized(lock) { lru[uri] }

    fun put(uri: String, palette: AmbientPalette) {
        synchronized(lock) { lru[uri] = palette }
    }

    /** Recorta a las [keep] entradas más recientes (presión de memoria). */
    fun trimToSize(keep: Int) {
        synchronized(lock) {
            val excess = lru.size - keep.coerceAtLeast(0)
            if (excess > 0) {
                val keys = lru.keys.take(excess)
                keys.forEach { lru.remove(it) }
            }
        }
    }

    fun clear() {
        synchronized(lock) { lru.clear() }
    }

    val size: Int get() = synchronized(lock) { lru.size }

    companion object {
        const val AMBIENT_CACHE_MAX = 12
    }
}

/**
 * Cargador con deduplicación en vuelo: peticiones concurrentes a la misma
 * URI comparten una única extracción; los resultados se cachean solo si
 * son válidos. El resultado lleva [AmbientPalette.sourceUri]: el consumidor
 * debe ignorarlo si ya no corresponde a la URI vigente (anti-stale).
 */
class AmbientPaletteLoader(
    private val cache: AmbientPaletteCache,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val load: suspend (String) -> AmbientPalette?,
) {
    private val lock = Any()
    private val inFlight = mutableMapOf<String, Deferred<AmbientPalette?>>()

    suspend fun get(artworkUri: String): AmbientPalette? {
        if (artworkUri.isBlank()) return null
        cache.get(artworkUri)?.let { return it }
        val deferred = synchronized(lock) {
            inFlight[artworkUri] ?: scope.async { load(artworkUri) }.also { inFlight[artworkUri] = it }
        }
        val result = runCatching { deferred.await() }.getOrNull()
        synchronized(lock) {
            if (result != null) cache.put(artworkUri, result)
            if (inFlight[artworkUri] === deferred) inFlight.remove(artworkUri)
        }
        return result
    }

    /** Libera recursos: cancela trabajos en vuelo y vacía la caché. */
    fun close() {
        synchronized(lock) {
            inFlight.values.forEach { it.cancel() }
            inFlight.clear()
        }
        cache.clear()
    }
}

// ── Frontera Android (decodificación; no ejercitable en JVM) ────────────────

/**
 * Extrae la paleta ambiental de una URI (`content://` local o `https://`
 * de carátulas de Spotify, P3.7-C12) en IO: decode muestreado (lado mayor
 * decodificado <512 px), recorte centrado y escala a 128², reciclando
 * intermedios. Devuelve null ante cualquier fallo (URI inválida, sin
 * permiso, fichero ausente) — nunca lanza.
 */
suspend fun loadAmbientPalette(context: Context, artworkUri: String?): AmbientPalette? {
    if (artworkUri.isNullOrBlank()) return null
    return withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val uri = Uri.parse(artworkUri)
            // content:// va por el resolver; http(s):// (carátulas de
            // Spotify) se abre como flujo de red. Sin esto, la paleta de
            // Spotify nunca se extraía y el fondo quedaba neutro.
            fun openStream(): java.io.InputStream? =
                if (uri.scheme == "http" || uri.scheme == "https") {
                    runCatching { java.net.URL(uri.toString()).openStream() }.getOrNull()
                } else {
                    resolver.openInputStream(uri)
                }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            var longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / 2 >= AMBIENT_SIZE_PX * 2) {
                sample *= 2
                longest /= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = openStream()?.use {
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
            val scaled = Bitmap.createScaledBitmap(cropped, AMBIENT_SIZE_PX, AMBIENT_SIZE_PX, true)
            if (scaled !== decoded) decoded.recycle()
            if (cropped !== decoded && cropped !== scaled) cropped.recycle()

            val pixels = IntArray(AMBIENT_SIZE_PX * AMBIENT_SIZE_PX)
            scaled.getPixels(pixels, 0, AMBIENT_SIZE_PX, 0, 0, AMBIENT_SIZE_PX, AMBIENT_SIZE_PX)
            scaled.recycle()
            buildAmbientPalette(artworkUri, pixels, AMBIENT_SIZE_PX)
        } catch (error: Exception) {
            null
        }
    }
}

/** Cargador ambiental estándar listo para fases futuras de integración. */
fun createAmbientPaletteLoader(context: Context): AmbientPaletteLoader =
    AmbientPaletteLoader(AmbientPaletteCache()) { uri -> loadAmbientPalette(context, uri) }
