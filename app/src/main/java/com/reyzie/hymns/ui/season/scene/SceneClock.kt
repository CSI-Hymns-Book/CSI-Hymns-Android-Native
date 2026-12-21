package com.reyzie.hymns.ui.season.scene

/** Intro state of a hero scene. */
internal enum class IntroPhase { NONE, BEFORE, PLAYING, SETTLED }

/**
 * Intro timings in seconds: run at full frame rate until [fullRateUntil], switch the
 * hero text at [flipAt], and treat the scene as settled from [settleAt] (where every
 * curve has saturated, so jumping to [SETTLED_PROGRESS] is invisible).
 */
internal data class IntroTiming(val fullRateUntil: Float, val flipAt: Float, val settleAt: Float)

internal val TOMB_TIMING = IntroTiming(fullRateUntil = 4.2f, flipAt = 2.4f, settleAt = 4.2f)
internal val ASCENSION_TIMING = IntroTiming(fullRateUntil = 7.6f, flipAt = 4.2f, settleAt = 14f)

internal fun introTimingFor(kind: SeasonSceneKind): IntroTiming? = when (kind) {
    SeasonSceneKind.TOMB -> TOMB_TIMING
    SeasonSceneKind.ASCENSION -> ASCENSION_TIMING
    else -> null
}

/** Ambient time used for still frames (matches the mockup's reduced-motion frame). */
internal const val STILL_T = 8f

/** Largest frame gap the clock will accept; longer gaps (app paused, idle) are treated as this. */
private const val MAX_FRAME_GAP_S = 0.25f

/**
 * Plain (non-Compose) clock for a hero scene: ambient time plus intro progress.
 * Pure logic so it can be unit tested; the composable copies its values into state.
 */
internal class SceneClock(private val timing: IntroTiming?, startPhase: IntroPhase) {
    var phase: IntroPhase = if (timing == null) IntroPhase.NONE else startPhase
        private set
    var t: Float = STILL_T
        private set
    var progress: Float = progressFor(phase, 0f)
        private set
    private var lastNanos = -1L

    /** True once the hero text should show the after/risen state. */
    val flipped: Boolean
        get() = when (phase) {
            IntroPhase.SETTLED -> true
            IntroPhase.PLAYING -> timing != null && progress >= timing.flipAt
            else -> false
        }

    /** True while the intro wants every frame (not throttled to the ambient rate). */
    val fullRate: Boolean
        get() = phase == IntroPhase.PLAYING && timing != null && progress < timing.fullRateUntil

    val introRunning: Boolean get() = phase == IntroPhase.PLAYING

    /** Advances to the frame at [nanos]. */
    fun frame(nanos: Long) {
        val dt = if (lastNanos < 0) 0f else ((nanos - lastNanos) / 1e9f).coerceIn(0f, MAX_FRAME_GAP_S)
        lastNanos = nanos
        t += dt
        if (phase == IntroPhase.PLAYING) {
            progress += dt
            if (timing != null && progress >= timing.settleAt) settle()
        }
    }

    /** Forget the last frame time so a pause does not show up as a jump. */
    fun resetGap() {
        lastNanos = -1L
    }

    /** Plays the intro again from the start (play button, or coming back to the app). */
    fun replay() {
        if (timing == null) return
        phase = IntroPhase.PLAYING
        progress = 0f
        resetGap()
    }

    /** Tap during the intro: jump to the end. */
    fun skip() {
        if (phase == IntroPhase.PLAYING) settle()
    }

    /** Still frame for Effects Off: ambient time fixed, any running intro completed. */
    fun still() {
        t = STILL_T
        skip()
    }

    private fun settle() {
        phase = IntroPhase.SETTLED
        progress = SETTLED_PROGRESS
    }

    private fun progressFor(p: IntroPhase, elapsed: Float): Float = when (p) {
        IntroPhase.NONE, IntroPhase.BEFORE -> BEFORE_PROGRESS
        IntroPhase.PLAYING -> elapsed
        IntroPhase.SETTLED -> SETTLED_PROGRESS
    }
}

/** Resolves the starting phase from the hero's parameters. */
internal fun startPhaseFor(kind: SeasonSceneKind, intro: Boolean, settled: Boolean, animate: Boolean): IntroPhase = when {
    introTimingFor(kind) == null -> IntroPhase.NONE
    settled -> IntroPhase.SETTLED
    intro && animate -> IntroPhase.PLAYING
    intro -> IntroPhase.SETTLED
    else -> IntroPhase.BEFORE
}
