package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap

/** One painted season scene. Built off the main thread, drawn on it. */
internal interface SceneRenderer {
    /**
     * Draws one frame in the logical [SCENE_W] x [SCENE_H] space.
     * [t] is ambient time in seconds; [progress] is intro progress in seconds
     * (-1 = before/night state, [SETTLED_PROGRESS] = after/day state).
     */
    fun draw(p: ScenePainter, t: Float, progress: Float)

    /** Bitmaps owned by this scene, for accounting and explicit recycling. */
    fun textures(): List<Bitmap>
}

internal const val SETTLED_PROGRESS = 99f
internal const val BEFORE_PROGRESS = -1f

/** What a scene build needs: texture resolution and which tomb/ascension states will be shown. */
internal data class SceneEnv(
    val texScale: Float,
    val lentDay: Int = 12,
    val needNight: Boolean = true,
    val needDay: Boolean = true,
)

/** Builds the renderer for [kind]. Heavy (texture generation); call on Dispatchers.Default. */
internal fun buildScene(kind: SeasonSceneKind, env: SceneEnv): SceneRenderer = when (kind) {
    SeasonSceneKind.ROAD -> RoadScene(env)
    SeasonSceneKind.FRIDAY -> FridayScene(env)
    SeasonSceneKind.TOMB -> TombScene(env)
    SeasonSceneKind.GARDEN -> TombScene(env.copy(needNight = false, needDay = true))
    SeasonSceneKind.EMMAUS -> EmmausScene(env)
    SeasonSceneKind.GALILEE -> GalileeScene(env)
    SeasonSceneKind.ASCENSION -> AscensionScene(env)
}

/** Sky colours shown (top to bottom) while a scene's textures are being generated. */
internal fun placeholderSky(kind: SeasonSceneKind, settled: Boolean): IntArray = when (kind) {
    SeasonSceneKind.ROAD -> intArrayOf(rgb(0x0E0A1D), rgb(0x7D4769), rgb(0x1A1020))
    SeasonSceneKind.FRIDAY -> intArrayOf(rgb(0x07050B), rgb(0x4A2A31), rgb(0x0B0609))
    SeasonSceneKind.TOMB -> if (settled) dayTombSky() else intArrayOf(rgb(0x05040E), rgb(0x211E3C), rgb(0x0A0810))
    SeasonSceneKind.GARDEN -> dayTombSky()
    SeasonSceneKind.EMMAUS -> intArrayOf(rgb(0x45498A), rgb(0xE68E6C), rgb(0x3A2228))
    SeasonSceneKind.GALILEE -> intArrayOf(rgb(0x7894C4), rgb(0xF6C8A4), rgb(0x9A7E60))
    SeasonSceneKind.ASCENSION -> intArrayOf(rgb(0x3A74B8), rgb(0xCFE5F4), rgb(0x5F6E44))
}

private fun dayTombSky() = intArrayOf(rgb(0x7EA8D6), rgb(0xFFCF8E), rgb(0x5E8044))

/**
 * Sky colour at the very top of each scene (the first stop of its sky gradient), for the status
 * bar band. The tomb follows its night-to-day blend, which runs over intro progress 1..3.
 */
internal fun sceneTopSky(kind: SeasonSceneKind, progress: Float): Int = when (kind) {
    SeasonSceneKind.ROAD -> rgb(0x0E0A1D)
    SeasonSceneKind.FRIDAY -> rgb(0x07050B)
    SeasonSceneKind.TOMB -> mixColor(rgb(0x05040E), rgb(0x7EA8D6), sm(seg(progress, 1f, 3f)))
    SeasonSceneKind.GARDEN -> rgb(0x7EA8D6)
    SeasonSceneKind.EMMAUS -> rgb(0x45498A)
    SeasonSceneKind.GALILEE -> rgb(0x7894C4)
    SeasonSceneKind.ASCENSION -> rgb(0x3A74B8)
}

/** Texture resolution rule shared by hero and band: about half the display density, 1..2 px per unit. */
internal fun textureScaleFor(pxPerUnit: Float): Float = clampTo(pxPerUnit / 2f, 1f, 2f)

/** Cloud textures stay at the mockup's 1 px per unit: they are soft and scaled anyway. */
internal const val CLOUD_RES = 1f
