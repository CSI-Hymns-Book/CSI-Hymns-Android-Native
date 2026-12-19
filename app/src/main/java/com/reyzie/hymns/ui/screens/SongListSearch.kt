package com.reyzie.hymns.ui.screens

import com.reyzie.hymns.search.SongSearchIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * What a song list shows for [query]: the best matches first, whatever order was chosen, or
 * the [sorted] list when the query has no words to search for. Same as iOS `filteredHymns`.
 */
internal fun <T> searchOrSorted(index: SongSearchIndex<T>, query: String, sorted: List<T>): List<T> =
    index.search(query) ?: sorted

/**
 * Groups songs by meter, keeping the order they come in (so ranked results keep the best group
 * first). A signature like "8.7.8.7 / 7.7.7.7" puts the song under both meters; tune references
 * such as "(St. Anne)" or "M.T.12" are not meters.
 */
internal fun <T> groupBySignature(songs: List<T>, signatureOf: (T) -> String): Map<String, List<T>> {
    val grouped = LinkedHashMap<String, MutableList<T>>()
    for (song in songs) {
        val signature = signatureOf(song)
        val parts = signature.split(" / ").map { it.trim() }.filter { it.isNotEmpty() }
        val realMeters = parts.filterNot(::isTuneReference)
        val groupKeys = realMeters.ifEmpty { listOf(signature) }
        for (key in groupKeys) grouped.getOrPut(key) { mutableListOf() }.add(song)
    }
    return grouped.mapValuesTo(LinkedHashMap()) { (_, list) -> list.toList() }
}

private val TUNE_REFERENCE = Regex("^(Mang\\.T\\.B\\.|M\\.T\\.)\\d.*", RegexOption.IGNORE_CASE)

private fun isTuneReference(part: String): Boolean =
    (part.startsWith("(") && part.endsWith(")")) || part.matches(TUNE_REFERENCE)

/**
 * Keeps one [SongSearchIndex] for the current song list. Building one takes about half a second
 * for a thousand songs, so it is built once per list on [dispatcher] and reused for every search.
 * Use it from one thread (the main thread in a ViewModel).
 */
internal class SearchIndexCache<T>(
    private val scope: CoroutineScope,
    private val build: (List<T>) -> SongSearchIndex<T>,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private var songs: List<T>? = null
    private var pending: Deferred<SongSearchIndex<T>>? = null

    /** Starts building the index for [songs]; nothing happens if it is that same list again. */
    fun prepare(songs: List<T>) {
        if (songs === this.songs) return
        pending?.cancel()
        this.songs = songs
        pending = scope.async(dispatcher) { build(songs) }
    }

    /** The index for the latest list, waiting while it builds; null before any list was given. */
    suspend fun await(): SongSearchIndex<T>? {
        while (true) {
            val current = pending ?: return null
            try {
                return current.await()
            } catch (e: CancellationException) {
                currentCoroutineContext().ensureActive()
                // The list changed while we waited: wait for the new index instead.
                if (current === pending) throw e
            }
        }
    }
}
