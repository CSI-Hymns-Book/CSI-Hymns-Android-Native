package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val BAND_TAG = "SeasonSceneBand"

/** Band bitmaps are rendered at half the layout resolution and scaled up when drawn. */
private const val BAND_RES = 0.5f

/**
 * Static strip of a scene for inner screens and the drawer: one still frame (t = 8 s,
 * TOMB/GARDEN in day, ASCENSION in 'after'; TOMB at night when [night]), cropped to a horizontal band centred on
 * logical y = [cropCenterY]. Fills the width; height comes from [modifier]. The strip is
 * rendered once into a small bitmap off the main thread and cached; it never animates.
 */
@Composable
fun SeasonSceneBand(
    scene: SeasonSceneKind,
    cropCenterY: Float,
    modifier: Modifier = Modifier,
    lentDay: Int = 12,
    night: Boolean = false,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val nightTomb = night && scene == SeasonSceneKind.TOMB
    val image by produceState<ImageBitmap?>(initialValue = BandCache.get(BandKey(scene, lentDay, size, cropCenterY, nightTomb)), scene, lentDay, size, cropCenterY, nightTomb) {
        if (size.width <= 0 || size.height <= 0) return@produceState
        val key = BandKey(scene, lentDay, size, cropCenterY, nightTomb)
        value = BandCache.get(key) ?: renderBandSafely(key)?.also { BandCache.put(key, it) }
    }
    val sky = remember(scene, nightTomb) { placeholderSky(scene, settled = !nightTomb).map { Color(it) } }
    Spacer(
        modifier
            .clipToBounds()
            .onSizeChanged { size = it }
            .drawBehind {
                val img = image
                if (img == null) {
                    drawRect(Brush.verticalGradient(sky))
                } else {
                    drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset.Zero, IntSize(this.size.width.toInt(), this.size.height.toInt()))
                }
            },
    )
}

private data class BandKey(
    val scene: SeasonSceneKind,
    val lentDay: Int,
    val size: IntSize,
    val cropCenterY: Float,
    val nightTomb: Boolean = false,
)

/** Single-entry cache so moving between inner screens does not re-render the same band. */
private object BandCache {
    private var key: BandKey? = null
    private var image: ImageBitmap? = null

    @Synchronized
    fun get(k: BandKey): ImageBitmap? = if (k == key) image else null

    @Synchronized
    fun put(k: BandKey, img: ImageBitmap) {
        key = k
        image = img
    }
}

private suspend fun renderBandSafely(key: BandKey): ImageBitmap? = try {
    withContext(Dispatchers.Default) { renderBand(key).asImageBitmap() }
} catch (e: CancellationException) {
    throw e
} catch (e: RuntimeException) {
    Log.w(BAND_TAG, "Could not render band for ${key.scene}", e)
    null
} catch (e: OutOfMemoryError) {
    Log.w(BAND_TAG, "Out of memory rendering band for ${key.scene}", e)
    null
}

/** Renders the cropped still frame; scene textures are recycled straight after (software canvas only). */
private fun renderBand(key: BandKey): Bitmap {
    val w = (key.size.width * BAND_RES).toInt().coerceAtLeast(1)
    val h = (key.size.height * BAND_RES).toInt().coerceAtLeast(1)
    val env = SceneEnv(texScale = 1f, lentDay = key.lentDay, needNight = key.nightTomb, needDay = !key.nightTomb)
    val renderer = buildScene(key.scene, env)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val scale = w / SCENE_W
    val cropH = h / scale
    val top = bandTop(key.cropCenterY, cropH)
    val canvas = Canvas(bmp)
    canvas.scale(scale, scale)
    canvas.translate(0f, -top)
    val painter = ScenePainter().also { it.canvas = canvas }
    val progress = if (introTimingFor(key.scene) != null && !key.nightTomb) SETTLED_PROGRESS else BEFORE_PROGRESS
    renderer.draw(painter, STILL_T, progress)
    recycleAll(*renderer.textures().toTypedArray())
    return bmp
}

/** Top of the crop window (logical y), clamped to the scene like the mockup. */
internal fun bandTop(cropCenterY: Float, cropH: Float): Float =
    if (cropH >= SCENE_H) 0f else clampTo(cropCenterY - cropH / 2f, 0f, SCENE_H - cropH)
