package com.reyzie.hymns.search

import com.reyzie.hymns.carols.data.model.CarolSong
import com.reyzie.hymns.carols.domain.splitBilingualLyrics
import com.reyzie.hymns.data.Hymn
import com.reyzie.hymns.data.Keerthane
import kotlin.math.ceil

/** What one song offers to search: its heading (title, number, meter or scale), number and lyrics. */
data class SongSearchFields(val heading: String, val number: String, val body: String)

/**
 * Search over a list of songs (hymns, keerthanes, MT hymns or carols) that copes with speech and
 * loose spelling. Each song is prepared once; a query then finds words in the number, heading and
 * lyrics, by sound across English, Kannada and Hindi script, and ranks the best first.
 *
 * Immutable once built, so it can be built on a background thread and searched from any thread.
 * Same behaviour as iOS `SongSearchIndex`.
 */
class SongSearchIndex<T>(songs: List<T>, describe: (T) -> SongSearchFields) {
    private val songs: List<T> = songs.toList()
    private val entries: List<SongSearchEntry>

    init {
        val wordKeys = HashMap<String, String>()
        entries = this.songs.map { SongSearchEntry.build(describe(it), wordKeys) }
    }

    /** The number of songs in the index. */
    val size: Int get() = songs.size

    /**
     * The songs matching [query], best first (ties keep the list's order), or null when the query
     * has no words to search for.
     */
    fun search(query: String): List<T>? {
        val words = searchWords(query).map(::QueryWord)
        if (words.isEmpty()) return null
        val needed = wordsNeeded(words.size)
        val ranked = ArrayList<Ranked>()
        for (position in entries.indices) {
            val entry = entries[position]
            var matched = 0
            var score = 0
            for (word in words) {
                val level = entry.hit(word).level
                if (level > 0) matched++
                score += level
            }
            if (matched >= needed) ranked.add(Ranked(position, score))
        }
        // sortedWith is stable, so equal scores keep the list's order.
        return ranked.sortedWith(compareByDescending<Ranked> { it.score }).map { songs[it.position] }
    }

    private class Ranked(val position: Int, val score: Int)

    companion object {
        /** Up to this many words, every word has to match. */
        private const val STRICT_WORD_COUNT = 2

        /** In a longer phrase, this share of the words is enough, so one misheard word is forgiven. */
        private const val LOOSE_MATCH_SHARE = 0.6

        /** Words people say around a song that are not part of it ("hymn number 12"). */
        private val fillerWords: Set<String> = listOf(
            "hymn", "hymns", "number", "no", "num", "song", "songs", "keerthane", "keerthana", "kirtane",
            "keertane", "mt", "carol", "carols", "please", "open", "show", "find", "search", "नंबर", "गीत",
        ).map(SearchNormalizer::plain).toSet()

        /** The query's words without filler; a query made only of filler keeps its words. */
        private fun searchWords(query: String): List<String> {
            val words = SearchNormalizer.tokens(query)
            val meaningful = words.filterNot { it in fillerWords }
            return meaningful.ifEmpty { words }
        }

        private fun wordsNeeded(count: Int): Int =
            if (count <= STRICT_WORD_COUNT) count else ceil(count * LOOSE_MATCH_SHARE).toInt()

        fun forHymns(hymns: List<Hymn>): SongSearchIndex<Hymn> = SongSearchIndex(hymns) {
            numbered(it.title, it.number, it.signature, it.kannadaLyrics, it.lyrics)
        }

        fun forKeerthanes(keerthanes: List<Keerthane>): SongSearchIndex<Keerthane> = SongSearchIndex(keerthanes) {
            numbered(it.title, it.number, it.signature, it.kannadaLyrics, it.lyrics)
        }

        fun forCarols(carols: List<CarolSong>): SongSearchIndex<CarolSong> = SongSearchIndex(carols) { song ->
            val (kannada, english) = splitBilingualLyrics(song.lyrics)
            val number = song.songNumber.orEmpty()
            SongSearchFields(
                heading = listOf(song.title, number, song.scale).joinToString(" "),
                number = number,
                body = kannada + "\n" + english.orEmpty(),
            )
        }

        /** Fields are nullable here because Gson can leave a missing JSON field null at runtime. */
        private fun numbered(title: String?, number: Int, signature: String?, kannada: String?, english: String?): SongSearchFields {
            val numberText = number.toString()
            return SongSearchFields(
                heading = listOf(title.orEmpty(), numberText, signature.orEmpty()).joinToString(" "),
                number = numberText,
                body = kannada.orEmpty() + "\n" + english.orEmpty(),
            )
        }
    }
}
