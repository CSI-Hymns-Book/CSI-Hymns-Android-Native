package com.reyzie.hymns.ui.season

import androidx.compose.runtime.staticCompositionLocalOf
import com.reyzie.hymns.ui.season.scene.SeasonSceneKind

/** The season day being themed, or null for the normal app. */
val LocalSeasonDay = staticCompositionLocalOf<SeasonDay?> { null }

enum class SeasonEmblem { LAMP, PALM, CROSS, LILY, FISH, CLOUD }

/** Home panel look under the painted scene (the mockup's ui-* themes). */
enum class SeasonPanelLook { DARK, LIGHT, DUSK, SEA, SKY }

/** Words and pictures for one season day. [intro] marks a day that plays a one-time intro. */
data class SeasonPresentation(
    val scene: SeasonSceneKind,
    val emblem: SeasonEmblem,
    val chip: String,
    val small: String,
    val title: String,
    val sub: String,
    val order: String,
    val panel: SeasonPanelLook,
    /** Name of the list/strip badge on inner screens. */
    val badge: String,
    /** Logical y the inner-screen strip is cropped around. */
    val bandCenterY: Float,
    val introKey: String? = null,
)

private const val TOWARD_JERUSALEM_FROM = 35
private const val EMMAUS_UNTIL = 21
private const val MAUNDY_THURSDAY_OFFSET = 3L

private fun plural(n: Long, word: String) = if (n == 1L) "$n $word" else "$n ${word}s"

object SeasonTexts {

    /** What the home and inner screens show. [introDone] = the intro has passed its switch point. */
    fun present(day: SeasonDay, introDone: Boolean = true): SeasonPresentation = when (day.season) {
        LiturgicalSeason.LENT -> lent(day)
        LiturgicalSeason.HOLY_WEEK -> holyWeek(day)
        LiturgicalSeason.GOOD_FRIDAY -> SeasonPresentation(
            scene = SeasonSceneKind.FRIDAY, emblem = SeasonEmblem.CROSS, chip = "Good Friday",
            small = "Holy Week · Good Friday", title = "It is finished",
            sub = "John 19:30 · the sixth to the ninth hour", order = "Three hours",
            panel = SeasonPanelLook.DARK, badge = "Good Friday", bandCenterY = 128f,
        )
        LiturgicalSeason.HOLY_SATURDAY -> holySaturday()
        LiturgicalSeason.EASTER_WEEK -> easterWeek(day, introDone)
        LiturgicalSeason.EASTERTIDE -> eastertide(day)
        LiturgicalSeason.ASCENSION -> ascension(day, introDone)
    }

    private fun lent(day: SeasonDay): SeasonPresentation {
        val n = day.lentDay
        val near = n >= TOWARD_JERUSALEM_FROM
        return SeasonPresentation(
            scene = SeasonSceneKind.ROAD, emblem = SeasonEmblem.LAMP,
            chip = if (day.isLaetare) "Laetare Sunday" else "Day $n of 40",
            small = if (day.isLaetare) "Lent · Laetare Sunday" else "Lent · day $n of 40",
            title = when {
                near -> "Toward Jerusalem"
                day.isLaetare -> "Rejoice"
                else -> "The wilderness"
            },
            sub = when {
                near -> "He stedfastly set his face to go · Luke 9:51"
                day.isLaetare -> "Rejoice ye with Jerusalem · Isaiah 66:10"
                else -> "Forty days and forty nights · Matthew 4:2"
            },
            order = "Lenten service", panel = SeasonPanelLook.DUSK,
            badge = "Day $n", bandCenterY = 196f,
        )
    }

    private fun holyWeek(day: SeasonDay): SeasonPresentation {
        val maundy = day.date == day.easter.minusDays(MAUNDY_THURSDAY_OFFSET)
        val (chip, title, sub) = when {
            day.isPalmSunday -> Triple("Palm Sunday", "Hosanna", "Blessed is he that cometh · Matthew 21:9")
            maundy -> Triple("Maundy Thursday", "In remembrance", "This do in remembrance of me · Luke 22:19")
            else -> Triple("Holy Week", "Toward Jerusalem", "He stedfastly set his face to go · Luke 9:51")
        }
        return SeasonPresentation(
            scene = SeasonSceneKind.ROAD,
            emblem = if (day.isPalmSunday) SeasonEmblem.PALM else SeasonEmblem.LAMP,
            chip = chip, small = if (day.isPalmSunday || maundy) "Holy Week · $chip" else "Holy Week · day ${day.lentDay} of 40",
            title = title, sub = sub,
            order = "Holy Week", panel = SeasonPanelLook.DUSK, badge = chip, bandCenterY = 196f,
        )
    }

    private fun holySaturday() = SeasonPresentation(
        scene = SeasonSceneKind.TOMB, emblem = SeasonEmblem.LILY, chip = "Holy Saturday",
        small = "Holy Week · Holy Saturday", title = "The stone is sealed",
        sub = "Matthew 27:66 · Easter dawns tomorrow", order = "Easter vigil",
        panel = SeasonPanelLook.DARK, badge = "Holy Saturday", bandCenterY = 200f,
    )

    private fun easterWeek(day: SeasonDay, introDone: Boolean): SeasonPresentation {
        if (day.isEasterDay) {
            val key = "easter_${day.easter}"
            if (!introDone) return holySaturday().copy(introKey = key)
            return SeasonPresentation(
                scene = SeasonSceneKind.TOMB, emblem = SeasonEmblem.LILY, chip = "He is risen",
                small = "Easter Sunday", title = "He is risen", sub = "Matthew 28:6 · Christ is risen indeed",
                order = "Easter service", panel = SeasonPanelLook.LIGHT, badge = "He is risen",
                bandCenterY = 200f, introKey = key,
            )
        }
        return SeasonPresentation(
            scene = SeasonSceneKind.GARDEN, emblem = SeasonEmblem.LILY, chip = "Day ${day.eastertideDay} of 40",
            small = "Easter week · day ${day.eastertideDay} of 40", title = "He is risen",
            sub = "Matthew 28:6 · Ascension in ${plural(day.daysToAscension, "day")}",
            order = "Easter service", panel = SeasonPanelLook.LIGHT, badge = "He is risen", bandCenterY = 200f,
        )
    }

    private fun eastertide(day: SeasonDay): SeasonPresentation {
        val emmaus = day.eastertideDay <= EMMAUS_UNTIL
        val ref = if (emmaus) "Luke 24:32" else "John 21:12"
        return SeasonPresentation(
            scene = if (emmaus) SeasonSceneKind.EMMAUS else SeasonSceneKind.GALILEE,
            emblem = SeasonEmblem.FISH, chip = "Day ${day.eastertideDay} of 40",
            small = "Eastertide · day ${day.eastertideDay} of 40",
            title = if (emmaus) "The road to Emmaus" else "Breakfast by the sea",
            sub = "$ref · Ascension in ${plural(day.daysToAscension, "day")}",
            order = "Sunday", panel = if (emmaus) SeasonPanelLook.DUSK else SeasonPanelLook.SEA,
            badge = "Day ${day.eastertideDay}", bandCenterY = 236f,
        )
    }

    private fun ascension(day: SeasonDay, introDone: Boolean): SeasonPresentation {
        val risen = introDone || !day.isAscensionDay
        return SeasonPresentation(
            scene = SeasonSceneKind.ASCENSION, emblem = SeasonEmblem.CLOUD, chip = "Ascension",
            small = if (day.isAscensionDay) "Ascension Day · the fortieth day" else "Ascensiontide",
            title = if (risen) "He ascended" else "He was taken up",
            sub = if (risen) {
                "Acts 1:11 · Pentecost in ${plural(day.daysToPentecost, "day")}"
            } else {
                "Acts 1:9 · Pentecost in ${plural(day.daysToPentecost, "day")}"
            },
            order = "Ascension", panel = SeasonPanelLook.SKY, badge = "Ascension", bandCenterY = 120f,
            introKey = if (day.isAscensionDay) "ascension_${day.date}" else null,
        )
    }

    /** Header for the season hymn list (inner screens). */
    fun listTitle(season: LiturgicalSeason): String = when (season) {
        LiturgicalSeason.LENT -> "Lenten hymns"
        LiturgicalSeason.HOLY_WEEK, LiturgicalSeason.GOOD_FRIDAY -> "Passion hymns"
        LiturgicalSeason.HOLY_SATURDAY, LiturgicalSeason.EASTER_WEEK -> "Easter hymns"
        LiturgicalSeason.EASTERTIDE -> "Eastertide hymns"
        LiturgicalSeason.ASCENSION -> "Ascension hymns"
    }

    /** Season name shown in the drawer header. */
    fun seasonName(day: SeasonDay): String = when (day.season) {
        LiturgicalSeason.LENT -> "Lent"
        LiturgicalSeason.HOLY_WEEK -> "Holy Week"
        LiturgicalSeason.GOOD_FRIDAY -> "Good Friday"
        LiturgicalSeason.HOLY_SATURDAY -> "Holy Saturday"
        LiturgicalSeason.EASTER_WEEK -> "Easter"
        LiturgicalSeason.EASTERTIDE -> "Eastertide"
        LiturgicalSeason.ASCENSION -> "Ascension"
    }
}
