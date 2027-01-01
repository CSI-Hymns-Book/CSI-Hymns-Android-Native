package com.reyzie.hymns.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CustomCategorySongsTest {

    private fun song(songId: Int, songType: String, createdAt: String = "1") = CustomCategorySong(
        categoryId = 7,
        songId = songId,
        songType = songType,
        createdAt = createdAt,
        updatedAt = createdAt
    )

    @Test
    fun aSongStoredTwiceIsListedOnce() {
        val songs = listOf(song(12, "hymn", "1"), song(40, "hymn"), song(12, "hymn", "2"))

        assertEquals(listOf(song(12, "hymn", "1"), song(40, "hymn")), songs.distinctSongs())
    }

    @Test
    fun aHymnAndAKeerthaneWithTheSameNumberAreBothKept() {
        val songs = listOf(song(12, "hymn"), song(12, "keerthane"))

        assertEquals(songs, songs.distinctSongs())
    }
}
