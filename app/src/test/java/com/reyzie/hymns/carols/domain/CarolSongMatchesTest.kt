package com.reyzie.hymns.carols.domain

import com.reyzie.hymns.carols.data.model.CarolSong
import com.reyzie.hymns.search.SongSearchIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarolSongMatchesTest {
    private fun carol(id: String, church: String, title: String, lyrics: String) = CarolSong(
        id = id, churchId = church, title = title, songNumber = id, lyrics = lyrics, scale = "C",
        createdByUserId = "u", createdAt = "2026-11-24T00:00:00Z",
    )
    private val inLyrics = carol("1", "a", "ಬೆತ್ಲೆಹೇಮ್", buildBilingualLyrics("ಬೆತ್ಲೆಹೇಮ್ ನಕ್ಷತ್ರ\nಯೇಸು ಬಂದನು", "Star"))
    private val inTitle = carol("2", "b", "ಯೇಸು ಹುಟ್ಟಿದನು", buildBilingualLyrics("ಹಾಡಿರಿ ಸಂತೋಷದಿಂದ", null))
    private val unrelated = carol("3", "a", "Silent night", "Holy night")
    private val songs = listOf(inLyrics, inTitle, unrelated)
    private val index = SongSearchIndex.forCarols(songs)

    @Test
    fun `matches from every church come best first`() {
        val found = CarolSongMatches.acrossChurches(songs, index, "yesu")

        assertEquals(listOf("2", "1"), found.map { it.id })
    }

    @Test
    fun `nothing is shown when not searching`() {
        assertTrue(CarolSongMatches.acrossChurches(songs, index, "  ").isEmpty())
    }

    @Test
    fun `without an index the plain carol filter stands in`() {
        val found = CarolSongMatches.acrossChurches(songs, null, "yesu")

        assertEquals(setOf("1", "2"), found.map { it.id }.toSet())
    }

    @Test
    fun `at most forty matches are shown`() {
        val many = (1..50).map { carol("m$it", "a", "Joy $it", "joy") }

        val found = CarolSongMatches.acrossChurches(many, SongSearchIndex.forCarols(many), "joy")

        assertEquals(CarolSongMatches.MAX_SONG_MATCHES, found.size)
    }

    @Test
    fun `a church's matches only include its own songs`() {
        assertEquals(listOf("1"), CarolSongMatches.inChurch("a", index, "yesu")?.map { it.id })
        assertNull(CarolSongMatches.inChurch("a", null, "yesu"))
        assertNull(CarolSongMatches.inChurch("a", index, ""))
    }

    @Test
    fun `the subtitle is the first Kannada line`() {
        assertEquals("ಬೆತ್ಲೆಹೇಮ್ ನಕ್ಷತ್ರ", CarolSongMatches.firstKannadaLine(inLyrics))
    }
}
