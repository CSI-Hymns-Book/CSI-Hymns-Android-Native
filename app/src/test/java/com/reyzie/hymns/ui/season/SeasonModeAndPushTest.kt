package com.reyzie.hymns.ui.season

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SeasonModeAndPushTest {

    private val lentDay = LocalDate.of(2027, 2, 20)
    private val december = LocalDate.of(2026, 12, 7)
    private val goodFriday = LocalDate.of(2027, 3, 26)

    @Test
    fun `parses every season name in any case`() {
        val expected = mapOf(
            "lent" to LiturgicalSeason.LENT,
            "holy_week" to LiturgicalSeason.HOLY_WEEK,
            "good_friday" to LiturgicalSeason.GOOD_FRIDAY,
            "holy_saturday" to LiturgicalSeason.HOLY_SATURDAY,
            "easter_week" to LiturgicalSeason.EASTER_WEEK,
            "eastertide" to LiturgicalSeason.EASTERTIDE,
            "ascension" to LiturgicalSeason.ASCENSION,
        )
        expected.forEach { (raw, season) ->
            assertEquals(SeasonMode.Forced(season), SeasonMode.parse(raw))
            assertEquals(SeasonMode.Forced(season), SeasonMode.parse(raw.uppercase()))
            assertEquals(SeasonMode.Forced(season), SeasonMode.parse("  ${raw.replaceFirstChar { it.uppercase() }}\t"))
            assertEquals(raw, SeasonMode.Forced(season).storageValue)
        }
        assertEquals(SeasonMode.Forced(LiturgicalSeason.EASTERTIDE), SeasonMode.parse("EasterTide"))
    }

    @Test
    fun `auto and off parse in any case`() {
        listOf("auto", "AUTO", " Auto ", "aUtO").forEach { assertEquals(SeasonMode.Auto, SeasonMode.parse(it)) }
        listOf("off", "OFF", " Off\n", "oFf").forEach { assertEquals(SeasonMode.Off, SeasonMode.parse(it)) }
        assertEquals("auto", SeasonMode.Auto.storageValue)
        assertEquals("off", SeasonMode.Off.storageValue)
    }

    @Test
    fun `null blank and unknown values fall back to auto`() {
        listOf(null, "", "   ", "pentecost", "good friday", "holy-week", "lent!", "true", "1").forEach {
            assertEquals("value '$it'", SeasonMode.Auto, SeasonMode.parse(it))
        }
    }

    @Test
    fun `christmas wins over every mode and user choice`() {
        val modes = listOf(SeasonMode.Auto, SeasonMode.Off) + LiturgicalSeason.entries.map { SeasonMode.Forced(it) }
        for (mode in modes) {
            for (user in listOf(true, false)) {
                assertNull("$mode user=$user", resolveSeason(lentDay, mode, userEnabled = user, christmasOn = true))
            }
        }
    }

    @Test
    fun `user switch off hides every mode`() {
        val modes = listOf(SeasonMode.Auto, SeasonMode.Off) + LiturgicalSeason.entries.map { SeasonMode.Forced(it) }
        modes.forEach { assertNull(resolveSeason(lentDay, it, userEnabled = false, christmasOn = false)) }
    }

    @Test
    fun `admin off hides the season even inside its dates`() {
        assertNull(resolveSeason(lentDay, SeasonMode.Off, userEnabled = true, christmasOn = false))
        assertNull(resolveSeason(goodFriday, SeasonMode.Off, userEnabled = true, christmasOn = false))
    }

    @Test
    fun `auto follows the calendar`() {
        assertEquals(LiturgicalSeason.LENT, resolveSeason(lentDay, SeasonMode.Auto, true, false)?.season)
        assertEquals(goodFriday, resolveSeason(goodFriday, SeasonMode.Auto, true, false)?.date)
        assertNull(resolveSeason(december, SeasonMode.Auto, true, false))
    }

    @Test
    fun `forced mode shows the season outside its dates and today inside them`() {
        LiturgicalSeason.entries.forEach { s ->
            assertEquals(s, resolveSeason(december, SeasonMode.Forced(s), true, false)?.season)
        }
        val inside = resolveSeason(goodFriday, SeasonMode.Forced(LiturgicalSeason.GOOD_FRIDAY), true, false)
        assertEquals(goodFriday, inside?.date)
        val other = resolveSeason(lentDay, SeasonMode.Forced(LiturgicalSeason.ASCENSION), true, false)
        assertEquals(LiturgicalSeason.ASCENSION, other?.season)
    }

    @Test
    fun `force push adopts the first version without touching the switch`() {
        val off = SeasonPushState(userEnabled = false, appliedVersion = null)
        assertEquals(SeasonPushState(false, 3L), off.afterFetch(3L))
        assertEquals(SeasonPushState(true, 0L), SeasonPushState(true, null).afterFetch(0L))
    }

    @Test
    fun `missing server version changes nothing`() {
        assertEquals(SeasonPushState(false, null), SeasonPushState(false, null).afterFetch(null))
        assertEquals(SeasonPushState(false, 2L), SeasonPushState(false, 2L).afterFetch(null))
    }

    @Test
    fun `a newer version switches the theme back on once`() {
        assertEquals(SeasonPushState(true, 2L), SeasonPushState(false, 1L).afterFetch(2L))
        assertEquals(SeasonPushState(true, 2L), SeasonPushState(true, 1L).afterFetch(2L))
    }

    @Test
    fun `the same version is a no-op so the user can switch off again`() {
        assertEquals(SeasonPushState(false, 2L), SeasonPushState(false, 2L).afterFetch(2L))
    }

    @Test
    fun `full force push flow across fetches`() {
        var state = SeasonPushState(userEnabled = true, appliedVersion = null)
        state = state.afterFetch(1L) // first run: adopt
        assertEquals(SeasonPushState(true, 1L), state)
        state = state.copy(userEnabled = false) // user switches off
        state = state.afterFetch(1L) // nothing new
        assertEquals(SeasonPushState(false, 1L), state)
        state = state.afterFetch(null) // failed fetch
        assertEquals(SeasonPushState(false, 1L), state)
        state = state.afterFetch(2L) // admin pushes
        assertEquals(SeasonPushState(true, 2L), state)
        state = state.copy(userEnabled = false).afterFetch(2L) // user off again, stays off
        assertEquals(SeasonPushState(false, 2L), state)
        state = state.afterFetch(3L)
        assertEquals(SeasonPushState(true, 3L), state)
    }
}
