package com.reyzie.hymns.ui.season

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LiturgicalCalendarTest {

    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    @Test
    fun `computes western easter for known years`() {
        assertEquals(d(2026, 4, 5), LiturgicalCalendar.easter(2026))
        assertEquals(d(2027, 3, 28), LiturgicalCalendar.easter(2027))
        assertEquals(d(2028, 4, 16), LiturgicalCalendar.easter(2028))
        assertEquals(d(2038, 4, 25), LiturgicalCalendar.easter(2038))
        assertEquals(d(2035, 3, 25), LiturgicalCalendar.easter(2035))
    }

    @Test
    fun `returns null outside the lent to pentecost window`() {
        assertNull(LiturgicalCalendar.seasonOn(d(2026, 12, 7)))
        assertNull(LiturgicalCalendar.seasonOn(d(2027, 2, 9)))
        assertNull(LiturgicalCalendar.seasonOn(d(2027, 5, 16)))
    }

    @Test
    fun `ash wednesday is lent day 1 and sundays are not counted`() {
        val ash = LiturgicalCalendar.seasonOn(d(2027, 2, 10))!!
        assertEquals(LiturgicalSeason.LENT, ash.season)
        assertEquals(1, ash.lentDay)
        // First Sunday of Lent keeps the Saturday count
        assertEquals(4, LiturgicalCalendar.seasonOn(d(2027, 2, 13))!!.lentDay)
        assertEquals(4, LiturgicalCalendar.seasonOn(d(2027, 2, 14))!!.lentDay)
        assertEquals(5, LiturgicalCalendar.seasonOn(d(2027, 2, 15))!!.lentDay)
    }

    @Test
    fun `holy week and the triduum land on the right days`() {
        val palm = LiturgicalCalendar.seasonOn(d(2027, 3, 21))!!
        assertEquals(LiturgicalSeason.HOLY_WEEK, palm.season)
        assertTrue(palm.isPalmSunday)
        assertEquals(LiturgicalSeason.HOLY_WEEK, LiturgicalCalendar.seasonOn(d(2027, 3, 25))!!.season)
        val friday = LiturgicalCalendar.seasonOn(d(2027, 3, 26))!!
        assertEquals(LiturgicalSeason.GOOD_FRIDAY, friday.season)
        assertEquals(39, friday.lentDay)
        val saturday = LiturgicalCalendar.seasonOn(d(2027, 3, 27))!!
        assertEquals(LiturgicalSeason.HOLY_SATURDAY, saturday.season)
        assertEquals(40, saturday.lentDay)
    }

    @Test
    fun `laetare sunday is the fourth sunday of lent`() {
        val laetare = LiturgicalCalendar.seasonOn(d(2027, 3, 7))!!
        assertTrue(laetare.isLaetare)
        assertFalse(LiturgicalCalendar.seasonOn(d(2027, 3, 8))!!.isLaetare)
    }

    @Test
    fun `easter week then eastertide then ascension until pentecost eve`() {
        val easter = LiturgicalCalendar.seasonOn(d(2027, 3, 28))!!
        assertEquals(LiturgicalSeason.EASTER_WEEK, easter.season)
        assertTrue(easter.isEasterDay)
        assertEquals(1, easter.eastertideDay)
        val lowSunday = LiturgicalCalendar.seasonOn(d(2027, 4, 4))!!
        assertEquals(LiturgicalSeason.EASTER_WEEK, lowSunday.season)
        assertEquals(8, lowSunday.eastertideDay)
        val tide = LiturgicalCalendar.seasonOn(d(2027, 4, 5))!!
        assertEquals(LiturgicalSeason.EASTERTIDE, tide.season)
        assertEquals(9, tide.eastertideDay)
        assertEquals(39, LiturgicalCalendar.seasonOn(d(2027, 5, 5))!!.eastertideDay)
        val asc = LiturgicalCalendar.seasonOn(d(2027, 5, 6))!!
        assertEquals(LiturgicalSeason.ASCENSION, asc.season)
        assertTrue(asc.isAscensionDay)
        assertEquals(10, asc.daysToPentecost)
        val eve = LiturgicalCalendar.seasonOn(d(2027, 5, 15))!!
        assertEquals(LiturgicalSeason.ASCENSION, eve.season)
        assertEquals(1, eve.daysToPentecost)
    }

    @Test
    fun `counts down to palm sunday and ascension`() {
        assertEquals(33, LiturgicalCalendar.seasonOn(d(2027, 2, 16))!!.daysToPalmSunday)
        assertEquals(14, LiturgicalCalendar.seasonOn(d(2027, 4, 22))!!.daysToAscension)
    }

    @Test
    fun `2028 dates follow its own easter`() {
        assertEquals(LiturgicalSeason.LENT, LiturgicalCalendar.seasonOn(d(2028, 3, 1))!!.season)
        assertEquals(LiturgicalSeason.GOOD_FRIDAY, LiturgicalCalendar.seasonOn(d(2028, 4, 14))!!.season)
        assertEquals(LiturgicalSeason.ASCENSION, LiturgicalCalendar.seasonOn(d(2028, 5, 25))!!.season)
        assertNull(LiturgicalCalendar.seasonOn(d(2028, 6, 4)))
    }

    @Test
    fun `forced season builds a representative day`() {
        val forced = LiturgicalCalendar.representative(LiturgicalSeason.EASTERTIDE, d(2026, 12, 7))
        assertEquals(LiturgicalSeason.EASTERTIDE, forced.season)
        assertTrue(forced.eastertideDay in 9..39)
    }
}
