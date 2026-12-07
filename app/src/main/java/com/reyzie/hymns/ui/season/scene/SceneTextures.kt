package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap

/*
 * Procedural textures shared by the scenes. Generated once per scene on a background
 * dispatcher, then only drawn (scaled) every frame. Pixels are written as an IntArray and
 * handed to Bitmap in one go.
 */

/** Options for [cloudTexture], mirroring the mockup's cloudTex options object. */
internal data class CloudSpec(
    val w: Int,
    val h: Int,
    val sx: Float,
    val sy: Float,
    val cover: Float,
    val soft: Float,
    val light: Int,
    val shadow: Int,
    val lx: Float = -3f,
    val ly: Float = -3f,
    val alpha: Float = 1f,
    val contrast: Float = 9f,
    val blob: Boolean = false,
)

/**
 * Lit cloud texture: fBm coverage with a directional "emboss" for light and shadow.
 * Non-blob textures wrap seamlessly horizontally so they can scroll.
 * [res] is pixels per logical unit (the mockup uses 1).
 */
internal fun cloudTexture(noise: SceneNoise, spec: CloudSpec, res: Float = 1f): Bitmap {
    val pw = (spec.w * res).toInt().coerceAtLeast(1)
    val ph = (spec.h * res).toInt().coerceAtLeast(1)
    val pixels = IntArray(pw * ph)
    val w = spec.w.toFloat()
    val h = spec.h.toFloat()
    for (pj in 0 until ph) {
        val j = pj / res
        for (pi in 0 until pw) {
            val i = pi / res
            pixels[pj * pw + pi] = cloudPixel(noise, spec, i, j, w, h)
        }
    }
    return Bitmap.createBitmap(pixels, pw, ph, Bitmap.Config.ARGB_8888)
}

private fun cloudPixel(noise: SceneNoise, o: CloudSpec, i: Float, j: Float, w: Float, h: Float): Int {
    val v: Float
    val v2: Float
    if (o.blob) {
        v = noise.fbm(i * o.sx, j * o.sy, 5)
        v2 = noise.fbm((i + o.lx) * o.sx, (j + o.ly) * o.sy, 5)
    } else {
        val f = i / w
        v = noise.fbm(i * o.sx, j * o.sy, 5) * (1 - f) + noise.fbm((i - w) * o.sx, j * o.sy, 5) * f
        v2 = noise.fbm((i + o.lx) * o.sx, (j + o.ly) * o.sy, 5) * (1 - f) +
            noise.fbm((i + o.lx - w) * o.sx, (j + o.ly) * o.sy, 5) * f
    }
    var cover = o.cover
    if (o.blob) {
        val ex = (i - w / 2) / (w / 2)
        val ey = (j - h * 0.55f) / (h * 0.5f)
        cover += (ex * ex + ey * ey * 1.3f) * 0.32f
    }
    var a = sm(clamp01((v - cover) / o.soft))
    if (!o.blob) {
        val e = minOf(j / (h * 0.3f), (h - j) / (h * 0.35f), 1f)
        a *= clamp01(e)
    }
    if (a < 0.004f) return 0
    val s = clamp01(0.55f + (v - v2) * o.contrast)
    return withAlpha(mixColor(o.shadow, o.light, s), a * o.alpha)
}

/** 128 x 128 grey noise for the film grain overlay (mockup GRAIN, seed 7). */
internal fun grainTexture(): Bitmap {
    val size = SceneFinish.GRAIN_SIZE
    val r = SceneRng(7)
    val pixels = IntArray(size * size) {
        val v = (r.next() * 255f).toInt()
        (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

/** Recycles every non-null bitmap; used by scenes when they leave composition. */
internal fun recycleAll(vararg bitmaps: Bitmap?) {
    for (b in bitmaps) if (b != null && !b.isRecycled) b.recycle()
}
