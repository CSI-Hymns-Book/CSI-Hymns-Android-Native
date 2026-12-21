package com.reyzie.hymns.search

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.reyzie.hymns.data.Hymn
import com.reyzie.hymns.data.Keerthane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Real song files: the ranking holds up and voice partials stay fast. */
class SongSearchAssetsTest {
    private val gson = Gson()

    private fun assetFile(name: String): File {
        val candidates = listOf("src/main/assets/content/$name", "app/src/main/assets/content/$name")
        return candidates.map(::File).firstOrNull { it.exists() }
            ?: error("Cannot find asset $name from ${File(".").absolutePath}")
    }

    private inline fun <reified T> load(name: String): List<T> =
        gson.fromJson(assetFile(name).readText(), object : TypeToken<List<T>>() {}.type)

    private fun <T> timed(label: String, block: () -> T): Pair<T, Double> {
        val start = System.nanoTime()
        val result = block()
        val ms = (System.nanoTime() - start) / 1_000_000.0
        println("SongSearch timing: $label = ${"%.2f".format(ms)} ms")
        return result to ms
    }

    @Test
    fun `vishrantidina finds keerthane 214 first`() {
        val keerthanes = load<Keerthane>("keerthane_data.json")
        val (index, _) = timed("build keerthane index (${keerthanes.size})") { SongSearchIndex.forKeerthanes(keerthanes) }

        val results = index.search("vishrantidina").orEmpty()

        assertEquals(214, results.firstOrNull()?.number)
    }

    @Test
    fun `hymn number 212 puts the number 212 songs first`() {
        val hymns = load<Hymn>("hymns_data.json") + load<Hymn>("mangalore_hymns_data.json")
        val index = SongSearchIndex.forHymns(hymns)
        val exact = hymns.count { it.number == 212 }

        val results = index.search("hymn number 212").orEmpty()

        assertTrue("expected at least one hymn 212", exact > 0)
        assertEquals(List(exact) { 212 }, results.take(exact).map { it.number })
    }

    @Test
    fun `searching about a thousand songs is fast`() {
        val songs = load<Hymn>("hymns_data.json") + load<Hymn>("mangalore_hymns_data.json") +
            load<Keerthane>("keerthane_data.json").map { Hymn(it.number, it.title, it.signature, it.lyrics, it.kannadaLyrics) }
        timed("cold build index (${songs.size} songs)") { SongSearchIndex.forHymns(songs) }
        val (index, buildMs) = timed("warm build index (${songs.size} songs)") { SongSearchIndex.forHymns(songs) }
        val partials = listOf("y", "ye", "yesu", "yesu kris", "yesu kristanu", "abide with me", "परिशुद्ध", "hymn number 212", "jagadoddharana")
        repeat(WARM_UP_ROUNDS) { partials.forEach(index::search) }

        val worstMs = partials.maxOf { query -> timed("search '$query'") { index.search(query) }.second }

        println("SongSearch timing: build=${"%.1f".format(buildMs)} ms, worst search=${"%.2f".format(worstMs)} ms")
        assertTrue("worst search took $worstMs ms", worstMs < MAX_SEARCH_MS)
    }

    private companion object {
        const val WARM_UP_ROUNDS = 3
        const val MAX_SEARCH_MS = 50.0
    }
}
