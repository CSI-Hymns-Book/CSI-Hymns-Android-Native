package com.reyzie.hymns.ui.season.scene

import kotlin.math.max
import kotlin.math.min

/**
 * Where a SCENE_W x SCENE_H scene lands in a [w] x [h] hero whose top [band] pixels sit under the
 * status bar (iOS SceneFit). The scene covers the area below the band, anchored at the bottom
 * centre; the band is filled with the scene's top sky colour, fading into the scene.
 */
internal class SceneFit(w: Float, h: Float, band: Float = 0f) {
    /** Height of the band (0 = no band). */
    val band: Float = band.coerceIn(0f, max(h - 1f, 0f))

    /** Uniform scale from scene units to pixels. */
    val scale: Float = max(w / SCENE_W, max(h - this.band, 1f) / SCENE_H)

    /** Scene origin on screen. */
    val dx: Float = (w - SCENE_W * scale) / 2f
    val dy: Float = h - SCENE_H * scale

    companion object {
        /** Points (dp) over which the band colour fades into the top of the scene. */
        const val FADE_DP = 64f
    }
}

/**
 * Portrait hero height (iOS seasonHeroHeight): the status bar band plus the whole scene at the
 * screen width, made shorter only when the panel under it would not fit, and never below [minimum].
 */
internal fun seasonHeroHeight(width: Float, available: Float, topInset: Float, panelHeight: Float, minimum: Float): Float {
    val ideal = topInset + width * SCENE_H / SCENE_W
    return max(min(ideal, available - panelHeight), minimum)
}
