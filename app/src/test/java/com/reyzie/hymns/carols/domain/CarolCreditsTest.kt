package com.reyzie.hymns.carols.domain

import com.reyzie.hymns.carols.data.model.CarolSong
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CarolCreditsTest {
    private fun song(lyricsBy: String? = null, musicBy: String? = null) = CarolSong(
        id = "s1", churchId = "c1", title = "Joy", lyrics = "x", createdByUserId = "u", createdAt = "t",
        lyricsBy = lyricsBy, musicBy = musicBy,
    )

    @Test
    fun `blank credit is stored as null`() {
        assertNull(normalizeCredit("   "))
        assertNull(normalizeCredit(null))
        assertEquals("Fanny Crosby", normalizeCredit("  Fanny Crosby "))
    }

    @Test
    fun `no credits are shown when none were given`() {
        assertEquals(emptyList<Pair<String, String>>(), creditLines(song()))
        assertEquals(emptyList<Pair<String, String>>(), creditLines(song("  ", "")))
    }

    @Test
    fun `only the filled credit is shown`() {
        assertEquals(listOf("Music Composition By" to "J. S. Bach"), creditLines(song(musicBy = "J. S. Bach")))
    }

    @Test
    fun `both credits show lyrics first with the exact labels`() {
        assertEquals(
            listOf("Lyrics Composition By" to "A", "Music Composition By" to "B"),
            creditLines(song("A", "B")),
        )
    }

    @Test
    fun `credits use the database column names`() {
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString<CarolSong>(
            """{"id":"s1","church_id":"c1","title":"T","lyrics":"x","created_by_user_id":"u","created_at":"t",
               "lyrics_by":"Writer","music_by":"Composer"}""",
        )
        assertEquals("Writer", decoded.lyricsBy)
        assertEquals("Composer", decoded.musicBy)
        val old = json.decodeFromString<CarolSong>(
            """{"id":"s1","church_id":"c1","title":"T","lyrics":"x","created_by_user_id":"u","created_at":"t"}""",
        )
        assertNull(old.lyricsBy)
        assertNull(old.musicBy)
    }
}
