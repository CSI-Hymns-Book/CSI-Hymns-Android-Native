package com.reyzie.hymns.search

import com.reyzie.hymns.carols.data.model.CarolSong
import com.reyzie.hymns.carols.domain.buildBilingualLyrics
import com.reyzie.hymns.data.Hymn
import com.reyzie.hymns.data.Keerthane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ported from the iOS festive-logic-check: "Spoken search", "hymn search", "carol voice search". */
class SongSearchIndexTest {
    private val sabbathKeerthane = Hymn(
        number = 214, title = "Aacharisu Vishraantidinavannu", signature = "",
        lyrics = "Aacharisu Vishraantidinavannu - Bahu Bhaktibhaavadim\n1. Kaarunya moortiyu Dhaariniyanellaa",
        kannadaLyrics = "",
    )
    private val holyHymn = Hymn(
        number = 12, title = "Holy holy holy", signature = "11.12.12.10",
        lyrics = "", kannadaLyrics = "ಪರಿಶುದ್ಧ ಪರಿಶುದ್ಧ ಪರಿಶುದ್ಧ ಕರ್ತನೇ",
    )
    private val abideHymn = Hymn(
        number = 120, title = "Abide with me", signature = "10.10.10.10",
        lyrics = "Abide with me fast falls the eventide", kannadaLyrics = "ನನ್ನೊಂದಿಗಿರು ಕರ್ತನೇ",
    )
    private val hymnIndex = SongSearchIndex.forHymns(listOf(sabbathKeerthane, holyHymn, abideHymn))
    private fun hymnsFound(query: String): List<Int>? = hymnIndex.search(query)?.map { it.number }

    private fun carol(id: String, title: String, number: String?, lyrics: String, scale: String = "C Major") = CarolSong(
        id = id, churchId = "church", title = title, songNumber = number, lyrics = lyrics, scale = scale,
        createdByUserId = "u", createdAt = "2026-11-24T00:00:00Z",
    )
    private val joyCarol = carol(
        "joy", "ಯೇಸು ಹುಟ್ಟಿದನು", "12",
        buildBilingualLyrics("ಯೇಸು ಕ್ರಿಸ್ತನು ಜನಿಸಿದನು\nಹಾಡಿರಿ ಸಂತೋಷದಿಂದ", "Jesus Christ was born\nSing with joy"),
        scale = "G Major",
    )
    private val starCarol = carol("star", "ಬೆತ್ಲೆಹೇಮಿನ ನಕ್ಷತ್ರ", "7", "ಬೆತ್ಲೆಹೇಮ್ ನಕ್ಷತ್ರ ಮಿನುಗಿತು")
    private val englishOnlyCarol = carol("silent", "Silent night", "3", "Jesus Christ is born")
    private val verseCarol = carol("hark", "Hark", "9", "1. Hark the herald\n2. Sing")
    private val carolIndex = SongSearchIndex.forCarols(listOf(joyCarol, starCarol, englishOnlyCarol, verseCarol))
    private fun carolsFound(query: String): List<String>? = carolIndex.search(query)?.map { it.id }

    // Spoken search

    @Test
    fun `Hindi script becomes Kannada script`() {
        assertEquals(SearchNormalizer.plain("ಪರಿಶುದ್ಧ"), SearchNormalizer.plain("परिशुद्ध"))
    }

    @Test
    fun `Hindi and Kannada digits become 0-9`() {
        assertEquals("12", SearchNormalizer.plain("१२"))
        assertEquals("12", SearchNormalizer.plain("೧೨"))
    }

    @Test
    fun `Hindi dandas become spaces`() {
        assertEquals(listOf("येसु", "क्रिस्तनु").map(SearchNormalizer::plain), SearchNormalizer.tokens("येसु। क्रिस्तनु॥"))
    }

    @Test
    fun `sound-alike keys fold spelling variants`() {
        assertEquals(SearchNormalizer.phoneticKey("ಯೇಸು"), SearchNormalizer.phoneticKey("Yesu"))
        assertEquals(SearchNormalizer.phoneticKey("Yesus"), SearchNormalizer.phoneticKey("Jesus"))
        assertEquals(SearchNormalizer.phoneticKey("ಯೇಸು"), SearchNormalizer.phoneticKey("येसु"))
        assertEquals("krst", SearchNormalizer.consonantKey(SearchNormalizer.phoneticKey("Christ")))
    }

    // Hymn search

    @Test
    fun `no words means no filtering`() {
        assertNull(hymnsFound(""))
        assertNull(hymnsFound("  "))
    }

    @Test
    fun `one missing a still finds Vishraantidina`() {
        assertEquals(listOf(214), hymnsFound("vishrantidina"))
    }

    @Test
    fun `a wrong vowel still finds the song`() {
        assertEquals(listOf(214), hymnsFound("vishrantidenavanu"))
    }

    @Test
    fun `words deep in the lyrics are searched`() {
        assertEquals(listOf(214), hymnsFound("dhaariniyanella"))
    }

    @Test
    fun `Hindi-script speech finds Kannada lyrics`() {
        assertEquals(listOf(12), hymnsFound("परिशुद्ध"))
    }

    @Test
    fun `English letters find Kannada lyrics`() {
        assertEquals(listOf(12, 120), hymnsFound("kartane"))
    }

    @Test
    fun `two words both have to match`() {
        assertEquals(listOf(12), hymnsFound("kartane parishuddha"))
    }

    @Test
    fun `hymn number filler is ignored`() {
        assertEquals(listOf(120), hymnsFound("hymn number 120"))
    }

    @Test
    fun `the exact number comes first`() {
        assertEquals(listOf(12, 120), hymnsFound("12"))
    }

    @Test
    fun `Hindi digits find the number`() {
        assertEquals(12, hymnsFound("१२")?.first())
    }

    @Test
    fun `one misheard word in a long phrase is forgiven`() {
        assertEquals(listOf(120), hymnsFound("abide with me fast zebra"))
    }

    @Test
    fun `an unrelated word finds nothing`() {
        assertEquals(emptyList<Int>(), hymnsFound("zebra"))
    }

    @Test
    fun `a query of only filler words keeps them`() {
        val songIndex = SongSearchIndex.forHymns(listOf(holyHymn, Hymn(5, "Song of praise", "", "la la")))
        assertEquals(listOf(5), songIndex.search("song")?.map { it.number })
    }

    @Test
    fun `keerthanes use the same search`() {
        val keerthanes = listOf(
            Keerthane(1, "Other", "", "nothing here"),
            Keerthane(214, "Aacharisu Vishraantidinavannu", "", "Kaarunya moortiyu"),
        )
        assertEquals(listOf(214), SongSearchIndex.forKeerthanes(keerthanes).search("keerthane vishrantidina")?.map { it.number })
    }

    @Test
    fun `a custom describe function is searched`() {
        val index = SongSearchIndex(listOf("a", "b")) { SongSearchFields(heading = "Title $it", number = it, body = "") }
        assertEquals(listOf("b"), index.search("b"))
    }

    // Carol voice search

    @Test
    fun `carol voice search with no words means no filtering`() {
        assertNull(carolsFound(""))
    }

    @Test
    fun `a spoken Kannada line finds the carol`() {
        assertEquals("joy", carolsFound("yesu janisidanu")?.first())
    }

    @Test
    fun `Hindi-script speech finds the Kannada carol`() {
        assertEquals("joy", carolsFound("येसु क्रिस्तनु")?.first())
        assertTrue(carolsFound("येसु").orEmpty().contains("joy"))
    }

    @Test
    fun `carol number filler is ignored`() {
        assertEquals(listOf("joy"), carolsFound("carol number 12"))
    }

    @Test
    fun `a number never matches verse numbers inside lyrics`() {
        assertEquals(listOf("joy"), carolsFound("1"))
    }

    @Test
    fun `one misheard carol word is forgiven`() {
        assertEquals(listOf("star"), carolsFound("bethlehem nakshatra minugitu zebra"))
    }

    @Test
    fun `an unrelated word finds no carol`() {
        assertEquals(emptyList<String>(), carolsFound("zebra"))
    }
}
