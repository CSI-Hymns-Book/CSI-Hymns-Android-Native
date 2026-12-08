package com.reyzie.hymns.ui.season.scene

import android.util.Log
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** The painted season scenes that can be shown in the hero and in bands. */
enum class SeasonSceneKind { ROAD, FRIDAY, TOMB, GARDEN, EMMAUS, GALILEE, ASCENSION }

private const val TAG = "SeasonHeroScene"
private const val AMBIENT_DELAY_MS = 28L
private const val IDLE_TIMEOUT_NS = 45_000_000_000L

/**
 * Animated, procedurally painted season hero. Textures are generated once per scene on a
 * background dispatcher (plain sky shown until ready) and dropped when this leaves composition.
 * Ambient motion runs at about 30 fps while composed and [animate] is true, and pauses after
 * 45 s without a touch (a touch resumes it). TOMB and ASCENSION can play their intro once
 * ([intro]); tapping during the intro skips to its end. [onIntroFlip] reports whether the
 * text should show the after state (emitted once at start and again when it changes).
 */
@Composable
fun SeasonHeroScene(
    scene: SeasonSceneKind,
    modifier: Modifier = Modifier,
    lentDay: Int = 1,
    intro: Boolean = false,
    settled: Boolean = false,
    animate: Boolean = true,
    topBand: Dp = 0.dp,
    onIntroFlip: (Boolean) -> Unit = {},
) {
    val texScale = rememberHeroTextureScale()
    val env = remember(scene, intro, settled, texScale) { heroEnv(scene, intro, settled, texScale) }
    val renderer by rememberSceneRenderer(scene, env)
    val clock = remember(scene, intro, settled) {
        SceneClock(introTimingFor(scene), startPhaseFor(scene, intro, settled, animate))
    }
    val painter = remember { ScenePainter() }
    val frame = remember(clock) { HeroFrame(clock.t, clock.progress) }
    val touch = remember { TouchState() }
    val flipCallback by rememberUpdatedState(onIntroFlip)
    val lastFlip = remember(clock) { arrayOfNulls<Boolean>(1) }

    fun publish() {
        frame.t = clock.t
        frame.progress = clock.progress
        val flipped = clock.flipped
        if (lastFlip[0] != flipped) {
            lastFlip[0] = flipped
            flipCallback(flipped)
        }
    }

    LaunchedEffect(clock, renderer != null, animate, touch.idle) {
        if (renderer == null) return@LaunchedEffect
        if (!animate) {
            clock.still()
            publish()
            return@LaunchedEffect
        }
        runFrameLoop(clock, touch) { publish() }
    }

    val sky = remember(scene, clock) {
        placeholderSky(scene, clock.phase == IntroPhase.SETTLED).map { Color(it) }
    }
    Spacer(
        modifier
            .clipToBounds()
            .pointerInput(clock) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) touch.onTouch(clock)
                    }
                }
            }
            .drawBehind {
                val r = renderer
                if (r == null) {
                    drawRect(Brush.verticalGradient(sky))
                } else {
                    (r as? RoadScene)?.day = lentDay.coerceIn(1, 40)
                    drawScene(r, painter, frame.t, frame.progress, topBand.toPx(), sceneTopSky(scene, frame.progress))
                }
            },
    )
}

/** Frame state read only inside the draw lambda, so ticks invalidate drawing, not composition. */
private class HeroFrame(t: Float, progress: Float) {
    var t by mutableFloatStateOf(t)
    var progress by mutableFloatStateOf(progress)
}

/** Last touch time and the idle (paused) flag for the 45 s inactivity rule. */
private class TouchState {
    var lastTouchNanos: Long = System.nanoTime()
    var idle by mutableStateOf(false)

    fun onTouch(clock: SceneClock) {
        lastTouchNanos = System.nanoTime()
        clock.skip()
        if (idle) idle = false
    }
}

private suspend fun runFrameLoop(clock: SceneClock, touch: TouchState, publish: () -> Unit) {
    clock.resetGap()
    touch.lastTouchNanos = System.nanoTime()
    while (kotlinx.coroutines.currentCoroutineContext().isActive) {
        val now = withFrameNanos { it }
        clock.frame(now)
        publish()
        if (!clock.introRunning && now - touch.lastTouchNanos > IDLE_TIMEOUT_NS) {
            touch.idle = true
            return
        }
        if (!clock.fullRate) delay(AMBIENT_DELAY_MS)
    }
}

/**
 * Draws [r] with object-fit: cover, anchored at the bottom centre of the area below the top
 * [band] pixels. The band (status bar) is filled with [bandColor], the sky colour at the top of
 * the scene, which fades into the scene over [SceneFit.FADE_DP].
 */
private fun DrawScope.drawScene(r: SceneRenderer, painter: ScenePainter, t: Float, progress: Float, band: Float, bandColor: Int) {
    val fit = SceneFit(size.width, size.height, band)
    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        val count = nc.save()
        nc.clipRect(0f, fit.band, size.width, size.height)
        nc.translate(fit.dx, fit.dy)
        nc.scale(fit.scale, fit.scale)
        painter.canvas = nc
        painter.alpha = 1f
        painter.additive = false
        r.draw(painter, t, progress)
        nc.restoreToCount(count)
    }
    if (fit.band <= 0f) return
    val color = Color(bandColor)
    drawRect(color, size = Size(size.width, fit.band))
    val fade = SceneFit.FADE_DP.dp.toPx()
    drawRect(
        Brush.verticalGradient(listOf(color, color.copy(alpha = 0f)), startY = fit.band, endY = fit.band + fade),
        topLeft = Offset(0f, fit.band),
        size = Size(size.width, fade),
    )
}

private fun heroEnv(scene: SeasonSceneKind, intro: Boolean, settled: Boolean, texScale: Float): SceneEnv = when (scene) {
    SeasonSceneKind.TOMB -> SceneEnv(texScale, needNight = !settled, needDay = settled || intro)
    SeasonSceneKind.ASCENSION -> SceneEnv(texScale, needNight = false, needDay = settled || intro)
    else -> SceneEnv(texScale)
}

@Composable
private fun rememberHeroTextureScale(): Float {
    val config = LocalConfiguration.current
    val density = LocalDensity.current.density
    return remember(config.screenWidthDp, density) {
        textureScaleFor(config.screenWidthDp * density / SCENE_W)
    }
}

/** Builds the renderer off the main thread; drops it (and its bitmaps) when keys change or on dispose. */
@Composable
private fun rememberSceneRenderer(scene: SeasonSceneKind, env: SceneEnv) =
    produceState<SceneRenderer?>(initialValue = null, scene, env) {
        value = try {
            withContext(Dispatchers.Default) { buildScene(scene, env) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not build season scene $scene; showing plain sky", e)
            null
        } catch (e: OutOfMemoryError) {
            Log.w(TAG, "Out of memory building season scene $scene; showing plain sky", e)
            null
        }
        awaitDispose { value = null }
    }
