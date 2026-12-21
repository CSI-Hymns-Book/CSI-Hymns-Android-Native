package com.reyzie.hymns.ui.season

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay

class EasterDatesTest {

    private val known = mapOf(
        1818 to "03-22", 1943 to "04-25", 1954 to "04-18", 1961 to "04-02",
        2000 to "04-23", 2001 to "04-15", 2002 to "03-31", 2003 to "04-20", 2004 to "04-11",
        2005 to "03-27", 2006 to "04-16", 2007 to "04-08", 2008 to "03-23", 2009 to "04-12",
        2010 to "04-04", 2011 to "04-24", 2012 to "04-08", 2013 to "03-31", 2014 to "04-20",
        2015 to "04-05", 2016 to "03-27", 2017 to "04-16", 2018 to "04-01", 2019 to "04-21",
        2020 to "04-12", 2021 to "04-04", 2022 to "04-17", 2023 to "04-09", 2024 to "03-31",
        2025 to "04-20", 2026 to "04-05", 2027 to "03-28", 2028 to "04-16", 2029 to "04-01",
        2030 to "04-21", 2031 to "04-13", 2032 to "03-28", 2033 to "04-17", 2034 to "04-09",
        2035 to "03-25", 2036 to "04-13", 2037 to "04-05", 2038 to "04-25", 2039 to "04-10",
        2040 to "04-01", 2049 to "04-18", 2050 to "04-10", 2100 to "03-28", 2285 to "03-22",
    )

    @Test
    fun `matches published western easter dates for many years`() {
        known.forEach { (year, monthDay) ->
            assertEquals("Easter $year", LocalDate.parse("$year-$monthDay"), LiturgicalCalendar.easter(year))
        }
    }

    @Test
    fun `edge years land on the right day`() {
        assertEquals(LocalDate.of(2000, 4, 23), LiturgicalCalendar.easter(2000)) // century leap year
        assertEquals(LocalDate.of(2008, 3, 23), LiturgicalCalendar.easter(2008)) // earliest in a lifetime
        assertEquals(LocalDate.of(2011, 4, 24), LiturgicalCalendar.easter(2011)) // very late
        assertEquals(LocalDate.of(2038, 4, 25), LiturgicalCalendar.easter(2038)) // latest possible date
        assertEquals(LocalDate.of(2285, 3, 22), LiturgicalCalendar.easter(2285)) // earliest possible date
    }

    @Test
    fun `easter is always a sunday between march 22 and april 25`() {
        val earliest = MonthDay.of(3, 22)
        val latest = MonthDay.of(4, 25)
        for (year in 1583..4099) {
            val easter = LiturgicalCalendar.easter(year)
            assertEquals("weekday in $year", DayOfWeek.SUNDAY, easter.dayOfWeek)
            val md = MonthDay.from(easter)
            assertTrue("range in $year", !md.isBefore(earliest) && !md.isAfter(latest))
        }
    }

    @Test
    fun `agrees with the gauss algorithm for every gregorian year`() {
        for (year in 1583..4099) {
            assertEquals("Easter $year", gaussEaster(year), LiturgicalCalendar.easter(year))
        }
    }

    /** Gauss's Easter algorithm with the two Gregorian exceptions; an independent cross-check. */
    private fun gaussEaster(year: Int): LocalDate {
        val a = year % 19
        val b = year % 4
        val c = year % 7
        val k = year / 100
        val p = (13 + 8 * k) / 25
        val q = k / 4
        val m = (15 - p + k - q) % 30
        val n = (4 + k - q) % 7
        val d = (19 * a + m) % 30
        val e = (2 * b + 4 * c + 6 * d + n) % 7
        return when {
            d == 29 && e == 6 -> LocalDate.of(year, 4, 19)
            d == 28 && e == 6 && (11 * m + 11) % 30 < 19 -> LocalDate.of(year, 4, 18)
            else -> LocalDate.of(year, 3, 22).plusDays((d + e).toLong())
        }
    }
}
