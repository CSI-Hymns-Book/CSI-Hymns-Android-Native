package com.reyzie.hymns.data

/** What to do with the admin's "force Christmas config push" counter on a remote config fetch. */
sealed interface ChristmasForcePushOutcome {
    /** Nothing to do; normal behavior (a manual user choice still wins). */
    data object NoOp : ChristmasForcePushOutcome

    /** First run of this build: remember the server version without touching the user's choice. */
    data class AdoptVersion(val version: Long) : ChristmasForcePushOutcome

    /** A newer push: clear the manual override, apply [christmasValue], and remember [version]. */
    data class ForceApply(val version: Long, val christmasValue: Boolean) : ChristmasForcePushOutcome
}

/**
 * Pure decision for the force push.
 *
 * @param serverVersion `christmas_force_push_version` from the server, null when missing/fetch failed.
 * @param appliedVersion last version this device applied (or adopted), null before the first run.
 * @param serverChristmas `is_christmas_time` from the same fetch, null when unavailable.
 */
fun decideChristmasForcePush(
    serverVersion: Long?,
    appliedVersion: Long?,
    serverChristmas: Boolean?,
): ChristmasForcePushOutcome = when {
    serverVersion == null -> ChristmasForcePushOutcome.NoOp
    appliedVersion == null -> ChristmasForcePushOutcome.AdoptVersion(serverVersion)
    serverVersion == appliedVersion -> ChristmasForcePushOutcome.NoOp
    serverChristmas == null -> ChristmasForcePushOutcome.NoOp
    else -> ChristmasForcePushOutcome.ForceApply(serverVersion, serverChristmas)
}
