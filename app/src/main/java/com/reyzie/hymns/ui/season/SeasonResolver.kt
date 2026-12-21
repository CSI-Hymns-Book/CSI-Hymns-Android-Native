package com.reyzie.hymns.ui.season

import com.reyzie.hymns.data.ChristmasForcePushOutcome
import com.reyzie.hymns.data.decideChristmasForcePush
import java.time.LocalDate
import java.util.Locale

/** Admin setting `season_mode` in app_config. */
sealed interface SeasonMode {
    val storageValue: String

    /** Follow the church calendar (default). */
    data object Auto : SeasonMode {
        override val storageValue = "auto"
    }

    /** Season theme off for everyone. */
    data object Off : SeasonMode {
        override val storageValue = "off"
    }

    /** Show this season on every phone, whatever the date (previews and testing). */
    data class Forced(val season: LiturgicalSeason) : SeasonMode {
        override val storageValue: String get() = season.name.lowercase(Locale.ROOT)
    }

    companion object {
        fun parse(raw: String?): SeasonMode {
            val value = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when (value) {
                "", Auto.storageValue -> Auto
                Off.storageValue -> Off
                else -> LiturgicalSeason.entries
                    .firstOrNull { it.name.lowercase(Locale.ROOT) == value }
                    ?.let(::Forced)
                    ?: Auto
            }
        }
    }
}

/**
 * Which season day to theme, or null for the normal app.
 * Christmas always wins; then the user's switch; then the admin mode.
 */
fun resolveSeason(
    today: LocalDate,
    mode: SeasonMode,
    userEnabled: Boolean,
    christmasOn: Boolean,
): SeasonDay? {
    if (christmasOn || !userEnabled) return null
    return when (mode) {
        SeasonMode.Auto -> LiturgicalCalendar.seasonOn(today)
        SeasonMode.Off -> null
        is SeasonMode.Forced -> LiturgicalCalendar.representative(mode.season, today)
    }
}

/** The user's season switch and the last season force-push version this device applied. */
data class SeasonPushState(val userEnabled: Boolean, val appliedVersion: Long?)

/**
 * Admin "force season theme push" (`season_force_push_version`), run after each successful
 * config fetch. Same versioning as the Christmas push: the first version seen is only adopted,
 * a different later version switches the user's theme back on once, and a missing version
 * changes nothing. The user can switch it off again afterwards.
 */
fun SeasonPushState.afterFetch(serverVersion: Long?): SeasonPushState =
    when (val outcome = decideChristmasForcePush(serverVersion, appliedVersion, serverChristmas = true)) {
        ChristmasForcePushOutcome.NoOp -> this
        is ChristmasForcePushOutcome.AdoptVersion -> copy(appliedVersion = outcome.version)
        is ChristmasForcePushOutcome.ForceApply -> SeasonPushState(userEnabled = true, appliedVersion = outcome.version)
    }
