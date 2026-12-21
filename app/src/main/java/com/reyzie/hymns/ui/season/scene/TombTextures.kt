package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Pre-painted tomb textures: the rock face (height field lit from the upper left, strata,
 * cracks, moss, dressed facade, ivy, grass and shrubs) and the chiselled rolling stone.
 * The per-pixel lighting is computed once and then coloured for each palette needed.
 */

internal class RockPalette(
    val dark: Int, val light: Int, val warm: Int?, val moss: Int, val groove: Int,
    val lip: Int, val ivy: Int, val ivyLight: Int, val grass: Int,
)

internal val ROCK_NIGHT = RockPalette(
    rgb(0x0E0C17), rgb(0x5C5674), null, rgb(0x1B2130), rgb(0x0B0A12),
    rgb(0x3A3450), rgb(0x10141E), rgb(0x262C3C), rgb(0x181D2A),
)
internal val ROCK_DAY = RockPalette(
    rgb(0x5A4836), rgb(0xF6E8CC), rgb(0xD8A676), rgb(0x7F8C4C), rgb(0x6A5844),
    rgb(0xEFE0C2), rgb(0x3F5A2C), rgb(0x94AC6A), rgb(0x6F8A48),
)

/** Tomb geometry constants shared by textures and the scene (logical units). */
internal object TombGeo {
    const val FX0 = 157f
    const val FX1 = 223f
    const val FY0 = 204f
    const val FY1 = 290f
    const val SR = 32f
    const val ROCK_X0 = 80f
    const val ROCK_X1 = 310f
    const val ROCK_Y0 = 140f
    const val ROCK_Y1 = 300f
    const val TOP_X0 = 86f
    const val TOP_X1 = 308f
    private val bumps = arrayOf(floatArrayOf(118f, 12f, 16f), floatArrayOf(150f, 13f, 22f), floatArrayOf(204f, 18f, 30f), floatArrayOf(258f, 14f, 24f), floatArrayOf(298f, 10f, 18f))

    /** Rock silhouette top line: rounded boulders sloping down to the left. */
    fun rockTop(n: SceneNoise): FloatArray = samplePoints(TOP_X0, TOP_X1, 2f) { x ->
        var b = 0f
        for (q in bumps) {
            val d = (x - q[0]) / q[2]
            b += q[1] * kotlin.math.exp(-(d * d))
        }
        minOf(298f, 182f - b + (n.fbm(x * 0.06f, 7.1f, 4) - 0.5f) * 9f + max(0f, 132f - x).pow(1.55f) * 0.42f)
    }

    fun inFacade(px: Float, py: Float) = px > FX0 && px < FX1 && py > FY0 && py < FY1
}

private const val LX = -0.55f
private const val LY = -0.5f
private const val LZ = 0.67f

/** Palette-independent lighting terms per rock pixel. */
private class RockField(val bw: Int, val bh: Int) {
    val shade = FloatArray(bw * bh)
    val warm = FloatArray(bw * bh)
    val moss = FloatArray(bw * bh)
    val alpha = FloatArray(bw * bh)
}

/** Builds rock bitmaps for each requested palette, at [s] pixels per logical unit. */
internal fun rockTextures(n: SceneNoise, top: FloatArray, s: Float, palettes: List<RockPalette>): List<Bitmap> {
    val field = rockField(n, top, s)
    return palettes.map { pal -> paintRock(field, pal, top, s) }
}

private fun rockField(n: SceneNoise, top: FloatArray, s: Float): RockField {
    val bw = ((TombGeo.ROCK_X1 - TombGeo.ROCK_X0) * s).toInt()
    val bh = ((TombGeo.ROCK_Y1 - TombGeo.ROCK_Y0) * s).toInt()
    val hgt = FloatArray(bw * bh)
    for (j in 0 until bh) for (i in 0 until bw) {
        val px = TombGeo.ROCK_X0 + i / s
        val py = TombGeo.ROCK_Y0 + j / s
        hgt[j * bw + i] = if (TombGeo.inFacade(px, py)) 0.55f + 0.06f * n.fbm(px * 0.22f, py * 0.22f, 3)
        else n.fbm(px * 0.045f, py * 0.045f, 5) + 0.1f * n.fbm(px * 0.1f + 3, py * 0.1f, 3)
    }
    val f = RockField(bw, bh)
    val slope = 96f / s
    for (j in 1 until bh - 1) for (i in 1 until bw - 1) {
        val idx = j * bw + i
        val px = TombGeo.ROCK_X0 + i / s
        val py = TombGeo.ROCK_Y0 + j / s
        val topY = yAt(top, clampTo(px, TombGeo.TOP_X0, TombGeo.TOP_X1))
        val inside = px >= TombGeo.TOP_X0 && px <= TombGeo.TOP_X1
        f.alpha[idx] = if (inside) clamp01(py - topY + 0.5f) else 0f
        if (f.alpha[idx] <= 0f) continue
        var nx = (hgt[idx - 1] - hgt[idx + 1]) * slope
        var ny = (hgt[idx - bw] - hgt[idx + bw]) * slope
        val inv = 1f / sqrt(nx * nx + ny * ny + 1f)
        nx *= inv
        ny *= inv
        val lam = max(0f, nx * LX + ny * LY + inv * LZ)
        f.shade[idx] = rockShade(n, px, py, lam, topY)
        f.warm[idx] = clamp01(n.fbm(px * 0.015f, py * 0.015f + 4, 3) - 0.4f) * 0.6f
        val mossK = clamp01((-ny - 0.3f) * 2.5f) * clamp01((n.fbm(px * 0.09f, py * 0.09f + 11, 3) - 0.56f) * 4f)
        f.moss[idx] = if (!TombGeo.inFacade(px, py) && mossK > 0f) mossK * 0.5f else 0f
    }
    return f
}

private fun rockShade(n: SceneNoise, px: Float, py: Float, lam: Float, topY: Float): Float {
    val inF = TombGeo.inFacade(px, py)
    var shade = 0.2f + 0.85f * lam
    shade += 0.06f * sin(py * 0.45f + n.n(px * 0.03f, py * 0.03f) * 5f)
    if (!inF) {
        val cr = clamp01(1f - abs(n.fbm(px * 0.028f + 9, py * 0.024f, 4) - 0.5f) * 24f)
        shade *= 1f - 0.5f * cr
    } else {
        if (px - TombGeo.FX0 < 3f) shade *= 0.5f else if (TombGeo.FX1 - px < 3f) shade *= 1.2f
        if (py - TombGeo.FY0 < 3.5f) shade *= 0.45f
    }
    if (!inF && px > TombGeo.FX0 - 4 && px < TombGeo.FX1 + 4 && py > TombGeo.FY0 - 5 && py <= TombGeo.FY0) {
        shade = shade * 0.55f + 0.42f
    }
    val dTop = py - topY
    if (dTop < 2.5f) shade += 0.25f * (1f - dTop / 2.5f)
    shade *= 0.55f + 0.45f * clamp01((299f - py) / 16f)
    return shade
}

private fun paintRock(f: RockField, pal: RockPalette, top: FloatArray, s: Float): Bitmap {
    val pixels = IntArray(f.bw * f.bh)
    for (idx in pixels.indices) {
        val a = f.alpha[idx]
        if (a <= 0f) continue
        var col = mixColor(pal.dark, pal.light, clamp01(f.shade[idx]))
        if (pal.warm != null) col = mixColor(col, pal.warm, f.warm[idx])
        if (f.moss[idx] > 0f) col = mixColor(col, pal.moss, f.moss[idx])
        pixels[idx] = withAlpha(col, a)
    }
    val bmp = Bitmap.createBitmap(f.bw, f.bh, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, f.bw, 0, 0, f.bw, f.bh)
    val c = Canvas(bmp)
    c.scale(s, s)
    c.translate(-TombGeo.ROCK_X0, -TombGeo.ROCK_Y0)
    rockDressing(c, pal, top)
    return bmp
}

/** Groove for the stone, ivy strands, grass tufts on the rim and shrubs at the foot. */
private fun rockDressing(c: Canvas, pal: RockPalette, top: FloatArray) {
    val p = ScenePainter().also { it.canvas = c }
    p.rect(112f, 284f, 196f, 9f, pal.groove)
    p.rect(112f, 285f, 196f, 2.5f, withAlpha(0, 0.35f))
    p.rect(112f, 283.4f, 196f, 0.9f, withAlpha(pal.lip, 0.75f))
    val ir = SceneRng(19)
    val vines = arrayOf(intArrayOf(128, 26), intArrayOf(166, 30), intArrayOf(214, 18), intArrayOf(236, 40), intArrayOf(254, 22), intArrayOf(288, 30))
    for (v in vines) ivyStrand(p, pal, ir, v[0].toFloat(), v[1], yAt(top, v[0].toFloat()) + 1)
    var gx = 90f
    while (gx < 306f) {
        if (ir.next() < 0.4f) { gx += 1.4f; continue }
        val gy = yAt(top, gx) + 1
        val color = mixColor(pal.grass, pal.ivyLight, ir.next())
        p.path.reset()
        p.path.moveTo(gx, gy)
        p.path.lineTo(gx + (ir.next() - 0.5f) * 3, gy - 2 - ir.next() * 5)
        c.drawPath(p.path, p.stroke(color, 0.7f))
        gx += 1.4f
    }
    val shrubs = arrayOf(floatArrayOf(100f, 297f, 12f), floatArrayOf(296f, 295f, 15f), floatArrayOf(136f, 296f, 7f))
    for (bb in shrubs) {
        repeat(70) {
            val a = ir.next() * Math.PI.toFloat()
            val rr = sqrt(ir.next()) * bb[2]
            val lx = bb[0] + cos(a) * rr * 1.3f
            val ly = bb[1] - sin(a) * rr
            val col = mixColor(pal.ivy, pal.ivyLight, clamp01((bb[1] - ly) / bb[2] * 0.8f + ir.next() * 0.3f))
            p.ellipse(lx, ly, 2.4f, 1.3f, ir.next() * 3, p.fill(col))
        }
    }
}

private fun ivyStrand(p: ScenePainter, pal: RockPalette, ir: SceneRng, x0: Float, len: Int, y0: Float) {
    val pts = FloatArray((len / 2 + 1) * 2)
    var count = 0
    p.path.reset()
    p.path.moveTo(x0, y0)
    var s = 0
    while (s <= len) {
        val xx = x0 + sin(s * 0.18f + x0) * 2.5f
        val yy = y0 + s
        pts[count * 2] = xx
        pts[count * 2 + 1] = yy
        count++
        p.path.lineTo(xx, yy)
        s += 2
    }
    p.canvas.drawPath(p.path, p.stroke(withAlpha(pal.ivy, 0.9f), 0.7f))
    for (q in 0 until count) {
        if (q % 2 == 1) continue
        val sd = if (ir.next() < 0.5f) -1f else 1f
        val col = mixColor(pal.ivy, pal.ivyLight, ir.next())
        p.ellipse(pts[q * 2] + sd * 2, pts[q * 2 + 1], 2.2f, 1.4f, sd * 0.6f, p.fill(col))
    }
}

/** Rolling stone faces (night and/or day palettes) with chipped rim; lighting is added live. */
internal fun stoneTextures(n: SceneNoise, s: Float, palettes: List<Pair<Int, Int>>): List<Bitmap> {
    val r = TombGeo.SR
    val size = ((r * 2 + 2) * s).toInt()
    val cx = size / 2f
    val value = FloatArray(size * size)
    val alpha = FloatArray(size * size)
    for (j in 0 until size) for (i in 0 until size) {
        val dx = (i - cx) / s
        val dy = (j - cx) / s
        val rr = sqrt(dx * dx + dy * dy)
        val an = atan2(dy, dx)
        val edge = r - n.fbm(cos(an) * 2 + 20, sin(an) * 2 + 20, 3) * 2.4f
        if (rr > edge) continue
        val v = n.fbm(i / s * 0.11f + 40, j / s * 0.11f, 5)
        val rings = 0.93f + 0.07f * sin(rr * 1.7f + v * 3)
        val bevel = if (rr > edge - 4) 0.8f + 0.2f * (edge - rr) / 4f else 1f
        val speck = if (n.n(i * 1.8f / s + 5, j * 1.8f / s) > 0.86f) 0.82f else 1f
        val idx = j * size + i
        value[idx] = clamp01((0.46f + (v - 0.5f) * 1.3f) * rings * bevel * speck)
        alpha[idx] = if (rr > edge - 0.7f) (edge - rr) / 0.7f else 1f
    }
    return palettes.map { (dark, light) ->
        val pixels = IntArray(size * size) { idx -> if (alpha[idx] <= 0f) 0 else withAlpha(mixColor(dark, light, value[idx]), alpha[idx]) }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }
}

/** Radial "sun behind the tree" tint used by the day olive tree (source-atop). */
internal fun treeGlowPaint(glow: Int): Paint = Paint().apply {
    shader = RadialGradient(
        62f, 196f, 74f,
        intArrayOf(withAlpha(glow, 0.6f), withAlpha(glow, 0.6f), withAlpha(glow, 0f)),
        floatArrayOf(0f, 4f / 74f, 1f),
        Shader.TileMode.CLAMP,
    )
    xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP)
}
