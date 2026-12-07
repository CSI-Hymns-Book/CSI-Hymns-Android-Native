package com.reyzie.hymns.ui.season

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SeasonResolverTest {

    private val lentDay = LocalDate.of(2027, 2, 20)
    private val december = LocalDate.of(2026, 12, 7)

    @Test
    fun `parses remote season mode values`() {
        assertEquals(SeasonMode.Auto, SeasonMode.parse(null))
        assertEquals(SeasonMode.Auto, SeasonMode.parse(" auto "))
        assertEquals(SeasonMode.Off, SeasonMode.parse("OFF"))
        assertEquals(SeasonMode.Forced(LiturgicalSeason.GOOD_FRIDAY), SeasonMode.parse("good_friday"))
        assertEquals(SeasonMode.Auto, SeasonMode.parse("nonsense"))
    }

    @Test
    fun `round trips the stored value`() {
        listOf(SeasonMode.Auto, SeasonMode.Off, SeasonMode.Forced(LiturgicalSeason.ASCENSION)).forEach {
            assertEquals(it, SeasonMode.parse(it.storageValue))
        }
    }

    @Test
    fun `automatic mode follows the calendar`() {
        assertEquals(LiturgicalSeason.LENT, resolveSeason(lentDay, SeasonMode.Auto, userEnabled = true, christmasOn = false)?.season)
        assertNull(resolveSeason(december, SeasonMode.Auto, userEnabled = true, christmasOn = false))
    }

    @Test
    fun `user off, admin off and christmas all switch it off`() {
        assertNull(resolveSeason(lentDay, SeasonMode.Auto, userEnabled = false, christmasOn = false))
        assertNull(resolveSeason(lentDay, SeasonMode.Off, userEnabled = true, christmasOn = false))
        assertNull(resolveSeason(lentDay, SeasonMode.Auto, userEnabled = true, christmasOn = true))
    }

    @Test
    fun `admin can force a season outside its dates`() {
        val forced = resolveSeason(december, SeasonMode.Forced(LiturgicalSeason.EASTER_WEEK), userEnabled = true, christmasOn = false)
        assertEquals(LiturgicalSeason.EASTER_WEEK, forced?.season)
    }
}
