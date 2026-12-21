package com.reyzie.hymns.ui.season

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The seasons the app themes, from Ash Wednesday to the eve of Pentecost. */
enum class LiturgicalSeason {
    LENT,
    HOLY_WEEK,
    GOOD_FRIDAY,
    HOLY_SATURDAY,
    EASTER_WEEK,
    EASTERTIDE,
    ASCENSION,
}

/** One day inside the season window, with the counts the home screen shows. */
data class SeasonDay(
    val date: LocalDate,
    val season: LiturgicalSeason,
    val easter: LocalDate,
    /** 1..40 from Ash Wednesday to Holy Saturday, Sundays not counted; 0 after Easter. */
    val lentDay: Int,
    /** 1..40 from Easter Day to Ascension Day; 0 before Easter. */
    val eastertideDay: Int,
) {
    val isLaetare: Boolean get() = date == easter.minusDays(LAETARE_OFFSET)
    val isPalmSunday: Boolean get() = date == easter.minusDays(PALM_SUNDAY_OFFSET)
    val isEasterDay: Boolean get() = date == easter
    val isAscensionDay: Boolean get() = date == easter.plusDays(ASCENSION_OFFSET)
    val daysToPalmSunday: Long get() = ChronoUnit.DAYS.between(date, easter.minusDays(PALM_SUNDAY_OFFSET))
    val daysToAscension: Long get() = ChronoUnit.DAYS.between(date, easter.plusDays(ASCENSION_OFFSET))
    val daysToPentecost: Long get() = ChronoUnit.DAYS.between(date, easter.plusDays(PENTECOST_OFFSET))

    internal companion object {
        const val ASH_WEDNESDAY_OFFSET = 46L
        const val LAETARE_OFFSET = 21L
        const val PALM_SUNDAY_OFFSET = 7L
        const val ASCENSION_OFFSET = 39L
        const val PENTECOST_OFFSET = 49L
    }
}

object LiturgicalCalendar {

    private const val EASTER_WEEK_LAST = 7L
    private const val REPRESENTATIVE_LENT_DAY = 11L
    private const val REPRESENTATIVE_TIDE_DAY = 25L

    /** Western (Gregorian) Easter Sunday, anonymous Gregorian algorithm. */
    fun easter(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    /** The season for [date], or null outside Ash Wednesday .. Pentecost eve. */
    fun seasonOn(date: LocalDate): SeasonDay? {
        val easter = easter(date.year)
        val offset = ChronoUnit.DAYS.between(easter, date)
        val season = seasonForOffset(offset) ?: return null
        return SeasonDay(
            date = date,
            season = season,
            easter = easter,
            lentDay = if (offset < 0) lentDayFor(date, easter) else 0,
            eastertideDay = if (offset >= 0) (offset + 1).toInt() else 0,
        )
    }

    /**
     * A day to show when an admin forces [season]: today if it already falls in it,
     * otherwise a typical day of that season around the next Easter.
     */
    fun representative(season: LiturgicalSeason, today: LocalDate): SeasonDay {
        seasonOn(today)?.takeIf { it.season == season }?.let { return it }
        val thisEaster = easter(today.year)
        val easter = if (today.isAfter(thisEaster.plusDays(SeasonDay.PENTECOST_OFFSET))) {
            easter(today.year + 1)
        } else {
            thisEaster
        }
        val date = when (season) {
            LiturgicalSeason.LENT -> easter.minusDays(SeasonDay.ASH_WEDNESDAY_OFFSET - REPRESENTATIVE_LENT_DAY)
            LiturgicalSeason.HOLY_WEEK -> easter.minusDays(SeasonDay.PALM_SUNDAY_OFFSET)
            LiturgicalSeason.GOOD_FRIDAY -> easter.minusDays(2)
            LiturgicalSeason.HOLY_SATURDAY -> easter.minusDays(1)
            LiturgicalSeason.EASTER_WEEK -> easter
            LiturgicalSeason.EASTERTIDE -> easter.plusDays(REPRESENTATIVE_TIDE_DAY)
            LiturgicalSeason.ASCENSION -> easter.plusDays(SeasonDay.ASCENSION_OFFSET)
        }
        return requireNotNull(seasonOn(date)) { "Representative date $date fell outside the season window" }
    }

    private fun seasonForOffset(offset: Long): LiturgicalSeason? = when {
        offset < -SeasonDay.ASH_WEDNESDAY_OFFSET -> null
        offset < -SeasonDay.PALM_SUNDAY_OFFSET -> LiturgicalSeason.LENT
        offset < -2 -> LiturgicalSeason.HOLY_WEEK
        offset == -2L -> LiturgicalSeason.GOOD_FRIDAY
        offset == -1L -> LiturgicalSeason.HOLY_SATURDAY
        offset <= EASTER_WEEK_LAST -> LiturgicalSeason.EASTER_WEEK
        offset < SeasonDay.ASCENSION_OFFSET -> LiturgicalSeason.EASTERTIDE
        offset < SeasonDay.PENTECOST_OFFSET -> LiturgicalSeason.ASCENSION
        else -> null
    }

    private fun lentDayFor(date: LocalDate, easter: LocalDate): Int {
        val ash = easter.minusDays(SeasonDay.ASH_WEDNESDAY_OFFSET)
        val span = ChronoUnit.DAYS.between(ash, date)
        var counted = 0
        for (i in 0..span) {
            if (ash.plusDays(i).dayOfWeek != DayOfWeek.SUNDAY) counted++
        }
        return counted
    }
}
