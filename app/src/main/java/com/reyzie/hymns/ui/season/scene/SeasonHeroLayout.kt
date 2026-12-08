package com.reyzie.hymns.ui.season.scene

import kotlin.math.max
import kotlin.math.min

/**
 * Where a SCENE_W x SCENE_H scene lands in a [w] x [h] hero (iOS SceneFit). The scene covers the
 * whole hero, status bar included, anchored at the bottom centre. A scene may name a [keepTop] line
 * (scene units) whose content must stay clear of the status bar, notch or punch hole: when it
 * would land above [safeTop] + [clearance], the scene moves down and the bottom is cropped instead,
 * never leaving the top uncovered.
 */
internal class SceneFit(w: Float, h: Float, safeTop: Float = 0f, keepTop: Float? = null, clearance: Float = 0f) {
    /** Uniform scale from scene units to pixels. */
    val scale: Float = max(w / SCENE_W, h / SCENE_H)

    /** Scene origin on screen. */
    val dx: Float = (w - SCENE_W * scale) / 2f
    val dy: Float = run {
        val bottomAnchored = h - SCENE_H * scale
        if (keepTop == null || safeTop <= 0f) return@run bottomAnchored
        max(bottomAnchored, min(safeTop + clearance - keepTop * scale, 0f))
    }

    companion object {
        /** Gap (dp) kept between the status bar / cutout and a scene's keep-clear content. */
        const val CLEARANCE_DP = 10f
    }
}

/**
 * Portrait hero height (iOS seasonHeroHeight): the whole scene at the screen width, its top running
 * up under the status bar, made shorter only when the panel under it would not fit, and never below
 * [minimum].
 */
internal fun seasonHeroHeight(width: Float, available: Float, panelHeight: Float, minimum: Float): Float {
    val ideal = width * SCENE_H / SCENE_W
    return max(min(ideal, available - panelHeight), minimum)
}
