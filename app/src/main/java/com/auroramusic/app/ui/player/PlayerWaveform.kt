package com.auroramusic.app.ui.player

/**
 * Waveform decorativa determinista del Reproductor completo (P3.5, §3.3).
 *
 * Las alturas se derivan únicamente de la identidad de la pista (id de
 * MediaStore + título) mediante un PRNG entero propio (splitmix64): la misma
 * canción produce siempre la misma silueta, sin decodificar audio, sin
 * análisis PCM y sin estado compartido. Es una función pura de JVM (sin
 * Android ni Compose) para poder probarla de forma aislada.
 *
 * La sincronización con la reproducción **no** vive aquí: el Reproductor
 * pinta como «reproducidas» las barras anteriores a la fracción real
 * `positionMs / durationMs`, y el seek (toque/arrastre) reutiliza el gesto
 * ya existente de la barra de progreso.
 */

/** Semilla estable de la waveform de una pista (id + título). */
internal fun waveformSeed(trackId: Long, title: String): Long {
    var seed = trackId.toULong() * 31uL + title.hashCode().toULong()
    // Mezcla final (splitmix64) para decorrelacionar ids consecutivos.
    seed = (seed xor (seed shr 30)) * 0xBF58476D1CE4E5B9uL
    seed = (seed xor (seed shr 27)) * 0x94D049BB133111EBuL
    return (seed xor (seed shr 31)).toLong()
}

/**
 * Alturas normalizadas (0..1) de [barCount] barras para [seed], suavizadas
 * con sus vecinas para obtener una silueta continua de ecualizador.
 * `barCount <= 0` devuelve lista vacía.
 */
internal fun waveformHeights(seed: Long, barCount: Int): List<Float> {
    if (barCount <= 0) return emptyList()
    val raw = FloatArray(barCount)
    var state = seed.toULong()
    for (index in 0 until barCount) {
        // splitmix64: siguiente valor pseudoaleatorio determinista.
        state += 0x9E3779B97F4A7C15uL
        var z = state
        z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9uL
        z = (z xor (z shr 27)) * 0x94D049BB133111EBuL
        z = z xor (z shr 31)
        raw[index] = (z shr 11).toFloat() / (1uL shl 53).toFloat()
    }
    val minHeight = 0.18f
    val maxHeight = 1f
    return List(barCount) { index ->
        val prev = raw[(index - 1).coerceAtLeast(0)]
        val next = raw[(index + 1).coerceAtMost(barCount - 1)]
        val smoothed = 0.25f * prev + 0.5f * raw[index] + 0.25f * next
        minHeight + smoothed * (maxHeight - minHeight)
    }
}
