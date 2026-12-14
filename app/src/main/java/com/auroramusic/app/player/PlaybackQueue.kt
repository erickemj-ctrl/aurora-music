package com.auroramusic.app.player

import com.auroramusic.app.domain.library.Track

/**
 * Cola de reproducción en memoria (FASE 4 → FASE 7D-2B.1): modelo **puro**,
 * sin Android.
 *
 * Conserva las entradas de la cola —con identidad individual ([QueueEntry])—
 * y el índice activo. La navegación (siguiente/anterior/aleatorio/repetición)
 * NO vive aquí: la aporta Media3 en el motor para que notificación, Bluetooth
 * y UI compartan una única semántica (decisión D-21). La cola propia gestiona
 * lo que sí es suyo:
 *
 * - construcción de la cola a partir de una lista de [Track], con **copia
 *   defensiva** de la colección recibida;
 * - identidad única por entrada ([QueueEntry.entryId]), generada aquí y en
 *   ningún otro sitio: los duplicados son entradas independientes
 *   (decisión D-01);
 * - acotación del índice inicial al rango válido;
 * - seguimiento del índice que reporta el motor (ignorando los inválidos);
 * - consulta de la entrada activa para la UI.
 */
class PlaybackQueue {

    /** Entradas en orden de reproducción (copia propia: nadie más la posee). */
    private val entries: MutableList<QueueEntry> = mutableListOf()

    /**
     * Generador de identidades de entrada (FASE 7D-2B.1): monótono y con un
     * único propietario (esta cola). **No se reinicia** al reemplazar o
     * vaciar la cola, de modo que un `entryId` jamás se reutiliza.
     */
    private var nextEntryId = 0L

    /** Pistas en orden de reproducción (propiedad DERIVADA; copia nueva). */
    val tracks: List<Track>
        get() = entries.map { it.track }

    /** Índice activo dentro de [entries]; `-1` cuando la cola está vacía. */
    var currentIndex: Int = -1
        private set

    /**
     * Carga la cola y acota el índice inicial al rango válido.
     *
     * Cada elemento recibe un [QueueEntry] nuevo con `entryId` propio (dos
     * apariciones del mismo [Track] son entradas distintas). La colección
     * recibida se **copia**: mutaciones posteriores de la lista de origen no
     * afectan a la cola.
     *
     * Una lista vacía vacía la cola (índice `-1`); un índice fuera de
     * rango se recorta al extremo correspondiente (nunca lanza excepción).
     *
     * @return el índice final acotado, o `-1` si la cola queda vacía.
     */
    fun setQueue(items: List<Track>, startIndex: Int): Int {
        if (items.isEmpty()) {
            clear()
            return -1
        }
        val nuevas = items.map { track -> QueueEntry(nextEntryId++, track) }
        entries.clear()
        entries.addAll(nuevas)
        currentIndex = startIndex.coerceIn(0, nuevas.lastIndex)
        return currentIndex
    }

    /**
     * Añade una aparición NUEVA al final de la cola (FASE 7D-2B.2.4).
     *
     * Genera un [QueueEntry] con `entryId` del contador monótono: los
     * duplicados son entradas independientes con identidad propia
     * (decisión D-01). No altera el orden ni las identidades de las entradas
     * existentes. Con cola vacía, la entrada única queda como activa
     * (`currentIndex = 0`) **sin** iniciar reproducción (decisión D-04: la
     * reproducción la controla el motor, nunca esta cola).
     *
     * @return la entrada creada (identidad nueva, jamás reutilizada).
     */
    fun append(track: Track): QueueEntry {
        val entrada = QueueEntry(nextEntryId++, track)
        entries.add(entrada)
        if (entries.size == 1) currentIndex = 0
        return entrada
    }

    /**
     * Inserta una aparición NUEVA inmediatamente DESPUÉS de la entrada activa
     * en el orden lógico (FASE 7D-2B.2.6; «Reproducir a continuación», D-02 y
     * D-07).
     *
     * Genera un [QueueEntry] con `entryId` del contador monótono (duplicados
     * permitidos: cada aparición es independiente, D-01). Las inserciones
     * consecutivas resultan LIFO: cada nueva entrada queda delante de las
     * insertadas previamente (D-07). La entrada activa conserva su identidad
     * (su índice no cambia). Con cola vacía se comporta como [append]
     * (decisión D-04: una entrada, sin iniciar reproducción).
     *
     * @return la entrada creada (identidad nueva, jamás reutilizada).
     */
    fun insertNext(track: Track): QueueEntry {
        val entrada = QueueEntry(nextEntryId++, track)
        val at = if (entries.isEmpty() || currentIndex < 0) {
            entries.size // sin entrada activa: como append (coherente con D-04)
        } else {
            currentIndex + 1
        }
        entries.add(at, entrada)
        if (entries.size == 1) currentIndex = 0
        return entrada
    }

    /**
     * Mueve UNA aparición a otra posición del orden lógico (FASE 7D-2B.2.7;
     * D-05).
     *
     * Búsqueda por [QueueEntry.entryId] (nunca por `Track.id`, URI ni índice
     * guardado: los índices no son identidad). Regla idéntica a la de
     * `ExoPlayer.moveMediaItem(from, to)`: la entrada se extrae de su posición
     * y se inserta para quedar **finalmente en [destinationIndex]** de la lista
     * resultante. La entrada activa se resuelve por identidad antes y después:
     * sigue siendo la misma canción aunque su índice numérico cambie. Los
     * duplicados se mueven como apariciones independientes (D-01). Un destino
     * fuera de rango **no** se acota silenciosamente: se rechaza.
     *
     * @return `false` si el `entryId` no existe o el destino es inválido (la
     *   cola **no** se modifica); `true` si el movimiento se aplicó (o era
     *   un no-op de `from == to`).
     */
    fun moveEntry(entryId: Long, destinationIndex: Int): Boolean {
        val from = entries.indexOfFirst { it.entryId == entryId }
        if (from < 0) return false
        if (destinationIndex !in entries.indices) return false
        if (from == destinationIndex) return true // no-op: orden sin cambios
        val activaId = current()?.entryId
        val entrada = entries.removeAt(from)
        entries.add(destinationIndex, entrada)
        currentIndex = activaId?.let { id -> entries.indexOfFirst { it.entryId == id } } ?: -1
        return true
    }

    /**
     * Elimina UNA aparición por identidad (FASE 7D-2B.2.5).
     *
     * La búsqueda es por [QueueEntry.entryId] (nunca por `Track.id`, URI ni
     * posición): los duplicados son entradas independientes y solo desaparece
     * la aparición elegida (decisión D-01). El índice activo se reajusta para
     * que la entrada activa **conserve su identidad**; si se elimina la
     * activa, el índice queda provisionalmente en la posición de sucesor del
     * orden base hasta que el motor confirme la sucesora EFECTIVA (D-03). Con
     * la última entrada la cola queda vacía (`currentIndex = -1`, decisión
     * D-09).
     *
     * @return `false` si el `entryId` no existe: la cola **no** se modifica
     *   (resultado controlado).
     */
    fun removeByEntryId(entryId: Long): Boolean {
        val index = entries.indexOfFirst { it.entryId == entryId }
        if (index < 0) return false
        entries.removeAt(index)
        currentIndex = when {
            entries.isEmpty() -> -1
            index < currentIndex -> currentIndex - 1
            else -> currentIndex.coerceAtMost(entries.lastIndex)
        }
        return true
    }

    /**
     * Actualiza el índice activo con el que reporta el motor.
     *
     * @return `false` si el índice está fuera de la cola: en ese caso la
     *   cola propia **no** cambia (un índice inválido no corrompe el estado).
     */
    fun updateCurrentIndex(index: Int): Boolean {
        if (index !in entries.indices) return false
        currentIndex = index
        return true
    }

    /** Entrada activa, o `null` si la cola está vacía. */
    fun current(): QueueEntry? = entries.getOrNull(currentIndex)

    /**
     * Instantánea de la cola para exponerla en el estado de la UI.
     *
     * Devuelve una **copia defensiva**: mutar la lista devuelta no afecta a
     * la cola interna (las [QueueEntry] compartidas son inmutables).
     */
    fun snapshot(): List<QueueEntry> = entries.toList()

    /** `true` si no hay entradas cargadas. */
    fun isEmpty(): Boolean = entries.isEmpty()

    /** Vacía la cola (índice `-1`). El contador de identidades NO se reinicia. */
    fun clear() {
        entries.clear()
        currentIndex = -1
    }
}
