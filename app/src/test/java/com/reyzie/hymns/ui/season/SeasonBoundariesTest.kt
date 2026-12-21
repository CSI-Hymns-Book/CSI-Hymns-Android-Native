package com.reyzie.hymns.ui.season

import com.reyzie.hymns.ui.season.LiturgicalSeason.ASCENSION
import com.reyzie.hymns.ui.season.LiturgicalSeason.EASTERTIDE
import com.reyzie.hymns.ui.season.LiturgicalSeason.EASTER_WEEK
import com.reyzie.hymns.ui.season.LiturgicalSeason.GOOD_FRIDAY
import com.reyzie.hymns.ui.season.LiturgicalSeason.HOLY_SATURDAY
import com.reyzie.hymns.ui.season.LiturgicalSeason.HOLY_WEEK
import com.reyzie.hymns.ui.season.LiturgicalSeason.LENT
import com.reyzie.hymns.ui.season.scene.SeasonSceneKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

/** Every season edge, checked on both sides, across years with early, late and edge Easters. */
class SeasonBoundariesTest {

    private val years = listOf(2000, 2008, 2011, 2026, 2027, 2028, 2038, 2285)

    private fun at(year: Int, offset: Long): SeasonDay? =
        LiturgicalCalendar.seasonOn(LiturgicalCalendar.easter(year).plusDays(offset))

    private fun season(year: Int, offset: Long): LiturgicalSeason? = at(year, offset)?.season

    private fun day(year: Int, offset: Long): SeasonDay = requireNotNull(at(year, offset)) { "$year E$offset" }

    @Test
    fun `ash wednesday opens lent and the day before is plain`() = years.forEach { y ->
        assertNull("$y E-47", at(y, -47))
        val ash = day(y, -46)
        assertEquals(LENT, ash.season)
        assertEquals(DayOfWeek.WEDNESDAY, ash.date.dayOfWeek)
        assertEquals(1, ash.lentDay)
        assertEquals(0, ash.eastertideDay)
    }

    @Test
    fun `laetare is the fourth sunday of lent only`() = years.forEach { y ->
        assertFalse(day(y, -22).isLaetare)
        val laetare = day(y, -21)
        assertTrue(laetare.isLaetare)
        assertEquals(DayOfWeek.SUNDAY, laetare.date.dayOfWeek)
        assertEquals(22, laetare.lentDay)
        assertFalse(day(y, -20).isLaetare)
    }

    @Test
    fun `palm sunday starts holy week`() = years.forEach { y ->
        assertEquals(LENT, season(y, -8))
        assertEquals(34, day(y, -8).lentDay)
        val palm = day(y, -7)
        assertEquals(HOLY_WEEK, palm.season)
        assertTrue(palm.isPalmSunday)
        assertEquals(34, palm.lentDay)
        assertEquals(0L, palm.daysToPalmSunday)
        assertFalse(day(y, -6).isPalmSunday)
        assertEquals(35, day(y, -6).lentDay)
    }

    @Test
    fun `maundy thursday is the last day of holy week`() = years.forEach { y ->
        assertEquals(HOLY_WEEK, season(y, -4))
        val maundy = day(y, -3)
        assertEquals(HOLY_WEEK, maundy.season)
        assertEquals(DayOfWeek.THURSDAY, maundy.date.dayOfWeek)
        assertEquals(38, maundy.lentDay)
        assertEquals("Maundy Thursday", SeasonTexts.present(maundy).chip)
        assertEquals("Holy Week", SeasonTexts.present(day(y, -4)).chip)
    }

    @Test
    fun `good friday and holy saturday are single days`() = years.forEach { y ->
        assertEquals(HOLY_WEEK, season(y, -3))
        assertEquals(GOOD_FRIDAY, season(y, -2))
        assertEquals(39, day(y, -2).lentDay)
        assertEquals(HOLY_SATURDAY, season(y, -1))
        assertEquals(40, day(y, -1).lentDay)
        assertEquals(0, day(y, -1).eastertideDay)
        assertEquals(EASTER_WEEK, season(y, 0))
    }

    @Test
    fun `easter day starts the forty days`() = years.forEach { y ->
        val easter = day(y, 0)
        assertTrue(easter.isEasterDay)
        assertEquals(DayOfWeek.SUNDAY, easter.date.dayOfWeek)
        assertEquals(1, easter.eastertideDay)
        assertEquals(0, easter.lentDay)
        assertEquals(39L, easter.daysToAscension)
        assertFalse(day(y, 1).isEasterDay)
    }

    @Test
    fun `easter week is eight days then eastertide`() = years.forEach { y ->
        assertEquals(EASTER_WEEK, season(y, 7))
        assertEquals(8, day(y, 7).eastertideDay)
        assertEquals(EASTERTIDE, season(y, 8))
        assertEquals(9, day(y, 8).eastertideDay)
    }

    @Test
    fun `emmaus until day 21 then galilee from day 22`() = years.forEach { y ->
        assertEquals(21, day(y, 20).eastertideDay)
        assertEquals(SeasonSceneKind.EMMAUS, SeasonTexts.present(day(y, 20)).scene)
        assertEquals(22, day(y, 21).eastertideDay)
        assertEquals(SeasonSceneKind.GALILEE, SeasonTexts.present(day(y, 21)).scene)
    }

    @Test
    fun `ascension day is the fortieth day`() = years.forEach { y ->
        val eve = day(y, 38)
        assertEquals(EASTERTIDE, eve.season)
        assertEquals(39, eve.eastertideDay)
        assertEquals(1L, eve.daysToAscension)
        val asc = day(y, 39)
        assertEquals(ASCENSION, asc.season)
        assertTrue(asc.isAscensionDay)
        assertEquals(DayOfWeek.THURSDAY, asc.date.dayOfWeek)
        assertEquals(40, asc.eastertideDay)
        assertEquals(10L, asc.daysToPentecost)
        assertFalse(day(y, 40).isAscensionDay)
    }

    @Test
    fun `pentecost and the day after return null`() = years.forEach { y ->
        val eve = day(y, 48)
        assertEquals(ASCENSION, eve.season)
        assertEquals(1L, eve.daysToPentecost)
        assertNull("$y Pentecost", at(y, 49))
        assertNull("$y Pentecost Monday", at(y, 50))
    }

    @Test
    fun `the window has fixed lengths per season`() = years.forEach { y ->
        val counts = (-60L..60L).mapNotNull { season(y, it) }.groupingBy { it }.eachCount()
        assertEquals(
            mapOf(LENT to 39, HOLY_WEEK to 5, GOOD_FRIDAY to 1, HOLY_SATURDAY to 1, EASTER_WEEK to 8, EASTERTIDE to 31, ASCENSION to 10),
            counts,
        )
    }

    @Test
    fun `lent day counts weekdays only and sundays repeat saturday`() = years.forEach { y ->
        var previous = 0
        for (offset in -46L..-1L) {
            val d = day(y, offset)
            if (d.date.dayOfWeek == DayOfWeek.SUNDAY) {
                assertEquals("$y E$offset", previous, d.lentDay)
            } else {
                assertEquals("$y E$offset", previous + 1, d.lentDay)
            }
            previous = d.lentDay
        }
        assertEquals(40, previous)
    }

    @Test
    fun `new year and christmas are outside the window`() {
        assertNull(LiturgicalCalendar.seasonOn(LocalDate.of(2027, 1, 1)))
        assertNull(LiturgicalCalendar.seasonOn(LocalDate.of(2026, 12, 25)))
        assertNull(LiturgicalCalendar.seasonOn(LocalDate.of(2285, 1, 31)))
    }

    @Test
    fun `representative day lands in the forced season`() {
        val todays = listOf(LocalDate.of(2026, 12, 7), LocalDate.of(2027, 1, 10), LocalDate.of(2027, 4, 2))
        for (today in todays) {
            for (s in LiturgicalSeason.entries) {
                assertEquals("$s from $today", s, LiturgicalCalendar.representative(s, today).season)
            }
        }
    }

    @Test
    fun `representative day is today when today is already in that season`() {
        val goodFriday = LocalDate.of(2027, 3, 26)
        assertEquals(goodFriday, LiturgicalCalendar.representative(GOOD_FRIDAY, goodFriday).date)
    }

    @Test
    fun `representative day uses next easter after pentecost`() {
        val june = LocalDate.of(2027, 6, 1)
        assertEquals(LiturgicalCalendar.easter(2028), LiturgicalCalendar.representative(LENT, june).easter)
        val march = LocalDate.of(2027, 1, 5)
        assertEquals(LiturgicalCalendar.easter(2027), LiturgicalCalendar.representative(LENT, march).easter)
    }

    @Test
    fun `representative days used for forced previews`() {
        val easter = LiturgicalCalendar.easter(2027)
        val today = LocalDate.of(2026, 12, 7)
        fun rep(s: LiturgicalSeason) = LiturgicalCalendar.representative(s, today).date
        assertEquals(easter.minusDays(35), rep(LENT))
        assertEquals(easter.minusDays(7), rep(HOLY_WEEK))
        assertEquals(easter.minusDays(2), rep(GOOD_FRIDAY))
        assertEquals(easter.minusDays(1), rep(HOLY_SATURDAY))
        assertEquals(easter, rep(EASTER_WEEK))
        assertEquals(easter.plusDays(25), rep(EASTERTIDE))
        assertEquals(easter.plusDays(39), rep(ASCENSION))
    }
}
