package com.reyzie.hymns.ui.screens

import com.reyzie.hymns.data.Hymn
import com.reyzie.hymns.data.Keerthane
import com.reyzie.hymns.search.SongSearchIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class SongListSearchTest {
    private val abide = Hymn(120, "Abide with me", "10.10.10.10", "Abide with me fast falls the eventide", "ನನ್ನೊಂದಿಗಿರು ಕರ್ತನೇ")
    private val holy = Hymn(12, "Holy holy holy", "11.12.12.10", "", "ಪರಿಶುದ್ಧ ಪರಿಶುದ್ಧ ಪರಿಶುದ್ಧ ಕರ್ತನೇ")
    private val eventide = Hymn(5, "Evening hymn", "10.10.10.10 / (Eventide)", "At eventide the light", null)
    private val byNumber = listOf(eventide, holy, abide)

    @Test
    fun `a search shows the best match first whatever the sort order`() {
        // Arrange: only hymn 120 mentions "abide".
        val index = SongSearchIndex.forHymns(byNumber)

        // Act
        val results = searchOrSorted(index, "abide", byNumber)

        // Assert
        assertEquals(listOf(120), results.map { it.number })
    }

    @Test
    fun `a title match outranks a lyrics match`() {
        val index = SongSearchIndex.forHymns(listOf(eventide, abide))

        val results = searchOrSorted(index, "eventide", listOf(eventide, abide))

        // Both mention eventide; only hymn 5's heading names the tune, hymn 120 has it in the lyrics.
        assertEquals(listOf(5, 120), results.map { it.number })
    }

    @Test
    fun `a song number match comes first`() {
        val index = SongSearchIndex.forHymns(byNumber)

        val results = searchOrSorted(index, "12", byNumber)

        assertEquals(12, results.first().number)
    }

    @Test
    fun `a query with no words keeps the sorted list`() {
        val index = SongSearchIndex.forHymns(byNumber)

        assertSame(byNumber, searchOrSorted(index, "   ", byNumber))
    }

    @Test
    fun `keerthane search looks at the lyrics`() {
        val sabbath = Keerthane(214, "Aacharisu Vishraantidinavannu", "", "Aacharisu Vishraantidinavannu - Bahu Bhaktibhaavadim", "")
        val other = Keerthane(1, "Yesuve", "", "Kaarunya moorthy", "")
        val index = SongSearchIndex.forKeerthanes(listOf(other, sabbath))

        val results = searchOrSorted(index, "vishrantidina", listOf(other, sabbath))

        assertEquals(214, results.first().number)
    }

    @Test
    fun `grouping keeps the ranked order and skips tune references`() {
        val ranked = listOf(eventide, holy, abide)

        val groups = groupBySignature(ranked) { it.signature }

        assertEquals(listOf("10.10.10.10", "11.12.12.10"), groups.keys.toList())
        assertEquals(listOf(5, 120), groups.getValue("10.10.10.10").map { it.number })
    }

    @Test
    fun `a song with two meters is in both groups`() {
        val twoMeters = Hymn(7, "Two", "8.7.8.7 / 7.7.7.7", "", null)

        val groups = groupBySignature(listOf(twoMeters)) { it.signature }

        assertEquals(listOf("8.7.8.7", "7.7.7.7"), groups.keys.toList())
    }

    @Test
    fun `the index cache builds once per list and rebuilds for a new list`() = runBlocking {
        var builds = 0
        val cache = SearchIndexCache<Hymn>(this, { builds++; SongSearchIndex.forHymns(it) }, Dispatchers.Default)
        assertNull(cache.await())

        cache.prepare(byNumber)
        cache.prepare(byNumber)
        assertEquals(3, cache.await()?.size)

        cache.prepare(listOf(abide))
        assertEquals(1, cache.await()?.size)
        assertEquals(2, builds)
    }
}
