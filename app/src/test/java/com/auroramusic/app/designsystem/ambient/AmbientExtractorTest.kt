package com.auroramusic.app.designsystem.ambient

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.system.measureTimeMillis

/**
 * P2.3: extractor ambiental aislado. Las funciones puras de píxeles y la
 * caché/single-flight se prueban en JVM con primitivas sintéticas; la
 * decodificación Android real (`loadAmbientPalette`) queda para validación
 * en dispositivo en fases posteriores (no ejercitable sin framework).
 */
class AmbientExtractorTest {

    private fun solidPixels(size: Int, r: Int, g: Int, b: Int): IntArray =
        IntArray(size * size) { (0xFF shl 24) or (r shl 16) or (g shl 8) or b }

    private fun fakePalette(uri: String, r: Int = 200, g: Int = 100, b: Int = 50): AmbientPalette =
        AmbientPalette(
            sourceUri = uri,
            pixels = solidPixels(4, r, g, b),
            dominant = Color(red = 0.5f, green = 0.3f, blue = 0.2f),
            average = Color(red = 0.4f, green = 0.3f, blue = 0.2f),
            sourceLuminance = 0.4f,
            darkenFactor = 0.5f,
        )

    @Test
    fun `extraccion valida produce paleta completa`() {
        val size = 128
        val source = IntArray(size * size) { i ->
            val x = i % size
            (0xFF shl 24) or ((x * 2) shl 16) or (80 shl 8) or 120
        }
        val palette = buildAmbientPalette("content://media/1", source, size)
        assertEquals(size * size, palette.pixels.size)
        assertNotNull(palette.dominant)
        assertNotNull(palette.average)
        assertTrue(palette.sourceLuminance > 0f)
        assertTrue(palette.darkenFactor in 0.25f..0.85f)
        assertEquals("content://media/1", palette.sourceUri)
    }

    @Test
    fun `extraccion es determinista para la misma entrada`() {
        val source = solidPixels(128, 190, 60, 140)
        val a = buildAmbientPalette("content://media/2", source, 128)
        val b = buildAmbientPalette("content://media/2", source, 128)
        assertEquals(a, b)
        assertTrue(a.pixels.contentEquals(b.pixels))
    }

    @Test
    fun `blur suaviza un degradado y respeta bordes`() {
        val black = (0xFF shl 24)
        val white = black or (255 shl 16) or (255 shl 8) or 255
        val blurred = boxBlurPixels(intArrayOf(black, white, black), 3, 1, radius = 1)
        val center = (blurred[1] shr 16) and 0xFF
        assertTrue(center in 80..170)
        val darkened = boxBlurPixels(intArrayOf(black, white, black), 3, 1, radius = 0)
        assertTrue(darkened.contentEquals(intArrayOf(black, white, black)))
    }

    @Test
    fun `viñeta oscurece esquinas y respeta el centro`() {
        val base = (0xFF shl 24) or (200 shl 16) or (100 shl 8) or 50
        val pixels = IntArray(25) { base }
        val vignette = applyEdgeVignette(pixels, 5, 5, strength = 0.35f)
        assertEquals(130, (vignette[0] shr 16) and 0xFF)
        assertEquals(200, (vignette[2 * 5 + 2] shr 16) and 0xFF)
        assertTrue(applyEdgeVignette(pixels, 5, 5, 0f).contentEquals(pixels))
    }

    @Test
    fun `dominante acota saturacion y brillo`() {
        val red = dominantColor(solidPixels(128, 255, 0, 0), 128, 128)!!
        // Rojo puro -> S<=0,65 y V<=0,65 (mismos topes que widgets).
        assertEquals(0.65f, red.first, 0.01f)
        assertEquals(0.2275f, red.second, 0.01f)
        assertEquals(0.2275f, red.third, 0.01f)
    }

    @Test
    fun `imagen monocroma produce dominante neutro`() {
        val gray = dominantColor(solidPixels(128, 128, 128, 128), 128, 128)!!
        assertEquals(gray.first, gray.second, 0.01f)
        assertEquals(gray.second, gray.third, 0.01f)
    }

    @Test
    fun `sin informacion util no hay dominante ni paleta invalida`() {
        assertNull(dominantColor(IntArray(0), 0, 0))
        assertNull(averageColor(IntArray(0)))
        val black = buildAmbientPalette("content://media/black", solidPixels(128, 0, 0, 0), 128)
        assertEquals(0f, black.sourceLuminance, 1e-6f)
        // Oscurecimiento para luminancia 0: se conserva el maximo suave.
        assertEquals(0.85f, black.darkenFactor, 1e-6f)
        val white = buildAmbientPalette("content://media/white", solidPixels(128, 255, 255, 255), 128)
        assertEquals(0.25f, white.darkenFactor, 1e-6f)
    }

    @Test
    fun `cache reutiliza sin repetir la extraccion`() = runBlocking {
        val cache = AmbientPaletteCache()
        val loads = AtomicInteger(0)
        val loader = AmbientPaletteLoader(cache, load = { uri ->
            loads.incrementAndGet()
            fakePalette(uri)
        })
        try {
            val first = loader.get("content://media/9")
            val second = loader.get("content://media/9")
            assertNotNull(first)
            assertSame(first, second)
            assertEquals(1, loads.get())
        } finally {
            loader.close()
        }
    }

    @Test
    fun `cache expulsa por LRU al superar 12 entradas`() {
        val cache = AmbientPaletteCache()
        for (i in 0 until 12) cache.put("content://media/$i", fakePalette("content://media/$i"))
        // Acceder a la mas antigua la vuelve reciente.
        assertNotNull(cache.get("content://media/0"))
        cache.put("content://media/12", fakePalette("content://media/12"))
        assertEquals(12, cache.size)
        assertNull(cache.get("content://media/1"))
        assertNotNull(cache.get("content://media/0"))
        assertNotNull(cache.get("content://media/12"))
    }

    @Test
    fun `cache separa resultados por uri`() {
        val cache = AmbientPaletteCache()
        cache.put("content://media/red", fakePalette("content://media/red", r = 255, g = 0, b = 0))
        cache.put("content://media/blue", fakePalette("content://media/blue", r = 0, g = 0, b = 255))
        assertEquals(255, (cache.get("content://media/red")!!.pixels[0] shr 16) and 0xFF)
        assertEquals(255, cache.get("content://media/blue")!!.pixels[0] and 0xFF)
    }

    @Test
    fun `solicitudes concurrentes comparten una unica extraccion`() = runBlocking {
        val cache = AmbientPaletteCache()
        val loads = AtomicInteger(0)
        val loader = AmbientPaletteLoader(cache, load = { uri ->
            loads.incrementAndGet()
            delay(60)
            fakePalette(uri)
        })
        try {
            val results = (1..10).map {
                async(Dispatchers.Default) { loader.get("content://media/concurrent") }
            }.awaitAll()
            assertEquals(1, loads.get())
            assertTrue(results.all { it === results[0] })
        } finally {
            loader.close()
        }
    }

    @Test
    fun `liberacion de memoria vacia la cache y recorta`() {
        val cache = AmbientPaletteCache()
        for (i in 0 until 5) cache.put("content://media/$i", fakePalette("content://media/$i"))
        cache.trimToSize(2)
        assertEquals(2, cache.size)
        assertNotNull(cache.get("content://media/4"))
        cache.clear()
        assertEquals(0, cache.size)
        assertNull(cache.get("content://media/4"))
    }

    @Test
    fun `errores de carga devuelven null sin romper ni cachear`() = runBlocking {
        val cache = AmbientPaletteCache()
        val loads = AtomicInteger(0)
        val loader = AmbientPaletteLoader(cache, load = { uri ->
            loads.incrementAndGet()
            if (uri.contains("boom")) throw IllegalStateException("decode boom")
            null
        })
        try {
            // Inexistente (null) y corrupta (excepcion): nunca lanzan al llamador.
            assertNull(loader.get("content://media/missing"))
            assertNull(loader.get("content://media/boom"))
            // Los fallos no se cachean: se reintenta en la siguiente peticion.
            assertNull(loader.get("content://media/missing"))
            assertEquals(3, loads.get())
            assertEquals(0, cache.size)
            // URI en blanco: ni siquiera se intenta cargar.
            assertNull(loader.get(""))
            assertEquals(3, loads.get())
        } finally {
            loader.close()
        }
    }

    @Test
    fun `la carga corre fuera del hilo principal`() = runBlocking {
        val loaderThread = arrayOfNulls<String>(1)
        val loader = AmbientPaletteLoader(AmbientPaletteCache(), load = { uri ->
            loaderThread[0] = Thread.currentThread().name
            fakePalette(uri)
        })
        try {
            loader.get("content://media/thread")
            assertTrue(
                "hilo de carga inesperado: ${loaderThread[0]}",
                loaderThread[0] != null && loaderThread[0] != "main",
            )
        } finally {
            loader.close()
        }
    }

    /**
     * Medición JVM (no aserción de tiempos): 100 pasadas del procesado puro
     * (blur+oscurecimiento+viñeta+dominancia) sobre una imagen sintética
     * seeded de 128². Imprime mediana/p95/máx en el informe del test.
     * Excluye la decodificación Android (sin framework en JVM).
     */
    @Test
    fun `medicion de tiempos del procesado en JVM`() {
        val size = 128
        val rnd = Random(42)
        val source = IntArray(size * size) {
            (0xFF shl 24) or (rnd.nextInt(256) shl 16) or (rnd.nextInt(256) shl 8) or rnd.nextInt(256)
        }
        // Calentamiento (JIT) fuera de la medición.
        repeat(5) { buildAmbientPalette("content://bench", source, size) }
        val times = ArrayList<Long>(100)
        repeat(100) {
            val ms = measureTimeMillis { buildAmbientPalette("content://bench", source, size) }
            times.add(ms)
        }
        times.sort()
        val median = times[times.size / 2]
        val p95 = times[(times.size * 95 / 100).coerceAtMost(times.size - 1)]
        println(
            "P2.3-BENCH procesado puro 128x128 n=100 mediana=${median}ms p95=${p95}ms max=${times.last()}ms",
        )
        assertTrue(times.all { it >= 0 })
    }

    @Test
    fun `medicion de reutilizacion de cache en caliente`() = runBlocking {
        val cache = AmbientPaletteCache()
        val loads = AtomicInteger(0)
        val loader = AmbientPaletteLoader(cache, load = { uri ->
            loads.incrementAndGet()
            fakePalette(uri)
        })
        try {
            loader.get("content://media/hot")
            val hits = ArrayList<Long>(100)
            repeat(100) {
                hits.add(measureTimeMillis { runBlocking { loader.get("content://media/hot") } })
            }
            hits.sort()
            val median = hits[hits.size / 2]
            val p95 = hits[(hits.size * 95 / 100).coerceAtMost(hits.size - 1)]
            println(
                "P2.3-BENCH cache caliente n=100 mediana=${median}ms p95=${p95}ms max=${hits.last()}ms cargas=${loads.get()}",
            )
            assertEquals(1, loads.get())
        } finally {
            loader.close()
        }
    }
}
