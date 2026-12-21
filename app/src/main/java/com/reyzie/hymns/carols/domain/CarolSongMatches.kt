package com.reyzie.hymns.carols.domain

import com.reyzie.hymns.carols.data.model.CarolSong
import com.reyzie.hymns.search.SongSearchIndex

/**
 * Ranked carol search for the Community Carols screens, on top of one [SongSearchIndex] of every
 * church's songs. When the index is not built yet, [CarolSearch]'s unranked filter stands in.
 * Same behaviour as iOS `matchingSongs` and `ChurchDetailView.visibleSongs`.
 */
object CarolSongMatches {
    /** The most song matches shown at once on the church list; saying or typing more narrows them. */
    const val MAX_SONG_MATCHES = 40

    /** Carols from every church that match [query], best first; empty when not searching. */
    fun acrossChurches(songs: List<CarolSong>, index: SongSearchIndex<CarolSong>?, query: String): List<CarolSong> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val found = if (index != null) index.search(q).orEmpty() else CarolSearch.filterSongs(songs, q)
        return found.take(MAX_SONG_MATCHES)
    }

    /**
     * One church's songs that match [query], best first; null when there is nothing to rank
     * (an empty query, a query with no words, or no index yet), so the caller keeps its own order.
     */
    fun inChurch(churchId: String, index: SongSearchIndex<CarolSong>?, query: String): List<CarolSong>? {
        val q = query.trim()
        if (q.isEmpty() || index == null) return null
        return index.search(q)?.filter { it.churchId == churchId }
    }

    /** The first non-blank line of a carol's Kannada lyrics, for a search result's subtitle. */
    fun firstKannadaLine(song: CarolSong): String? =
        splitBilingualLyrics(song.lyrics).first.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }
}
