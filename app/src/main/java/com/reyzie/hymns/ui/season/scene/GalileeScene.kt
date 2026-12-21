package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

/** Eastertide: breakfast by the Sea of Galilee, a fishing boat and a charcoal fire on the shore. */
internal class GalileeScene(@Suppress("UNUSED_PARAMETER") env: SceneEnv) : SceneRenderer {
    private val n = SceneNoise(51)
    private val r = SceneRng(61)
    private val cloud: Bitmap = cloudTexture(
        SceneNoise(12),
        CloudSpec(600, 100, 0.007f, 0.05f, 0.55f, 0.2f, rgb(0xFFF3E2), rgb(0xD89A9E), lx = -2f, ly = 4f, alpha = 0.75f),
        CLOUD_RES,
    )
    private val grain = grainTexture()
    private val finish = SceneFinish(grain, 0.36f, 0.05f, rgb(0x141428))
    private val hills = ridgePoints(n, HY, 26f, 0.012f, 4f)
    private val ripples = Array(56) { floatArrayOf(HY + 4 + r.next().pow(1.5f) * (SEA - HY - 6), r.next() * SCENE_W, 6 + r.next() * 22, r.next() * 6) }
    private val glints = Array(70) { floatArrayOf(HY + 2 + r.next().pow(1.3f) * (SEA - HY - 4), r.next() - 0.5f, r.next() * 6) }
    private val embers = Array(26) { floatArrayOf(14 + r.next() * 20, r.next() * 6, r.next() * 40, (r.next() - 0.5f) * 10) }
    private val pebbles = Array(160) { floatArrayOf(r.next() * SCENE_W, SEA + 6 + r.next() * (SCENE_H - SEA), 0.6f + r.next() * 1.6f, r.next()) }

    /** Lattice rows of n(w * 3.1, y) for the smoke wisps, so draw() needs no noise calls. */
    private val wispRows = Array(WISPS) { w -> FloatArray(LATTICE) { y -> n.n(w * 3.1f, y.toFloat()) } }

    private val sky = vGradient(0f, HY, intArrayOf(rgb(0x7894C4), rgb(0xC7B2C4), rgb(0xF6C8A4), rgb(0xFFDCAA)), floatArrayOf(0f, 0.45f, 0.8f, 1f))
    private val hillFill = vGradient(HY - 30, HY, intArrayOf(rgb(0x8A86AA), rgb(0xB9A2B2)), floatArrayOf(0f, 1f))
    private val seaFill = vGradient(HY, SEA, intArrayOf(rgb(0xE2BCA8), rgb(0xA3AEC4), rgb(0x6584A6), rgb(0x3C5C80)), floatArrayOf(0f, 0.12f, 0.55f, 1f))
    private val sunPath = LinearGradient(0f, HY, 0f, SEA, withAlpha(0xFFDCAA, 0.55f), withAlpha(0xFFDCAA, 0.05f), Shader.TileMode.CLAMP)
    private val shoreFill = vGradient(SEA, SCENE_H, intArrayOf(rgb(0xB7A48A), rgb(0xD9C09A), rgb(0x9A7E60)), floatArrayOf(0f, 0.08f, 1f))
    private val boat = GalileeBoat()

    override fun textures(): List<Bitmap> = listOf(cloud, grain)

    override fun draw(p: ScenePainter, t: Float, progress: Float) {
        val c = p.canvas
        c.drawRect(0f, 0f, SCENE_W, HY + 2, p.fillShader(sky))
        p.glow(230f, HY - 4, 180f, rgb(0xFFCF8C), 0.5f)
        p.glow(230f, HY - 4, 44f, rgb(0xFFF6DC), 0.85f)
        p.rect.set(217f, HY - 15, 243f, HY + 11)
        c.drawArc(p.rect, 180f, 180f, false, p.fill(rgb(0xFFF6E0)))
        p.scrollTex(cloud, 600f, t * 2, 30f, 110f, 0.9f)
        p.fillUnder(hills, HY + 2, p.fillShader(hillFill))
        p.rim(hills, rgb(0xFFD6B0), 0.35f, 0.8f)
        c.drawRect(0f, HY, SCENE_W, SEA + 4, p.fillShader(seaFill))
        drawWater(p, t)
        p.scrollTex(cloud, 600f, -t * 4, HY - 4, 26f, 0.22f)
        val rock = sin(t * 1.1f) * 0.03f
        val by = 238 + sin(t * 1.1f + 1) * 0.8f
        c.save(); c.translate(92f, by + 16); c.scale(1f, -0.7f); p.rotate(-rock)
        p.alpha = 0.28f; boat.draw(p); p.alpha = 1f
        c.restore()
        c.save(); c.translate(92f, by); p.rotate(rock); boat.draw(p); c.restore()
        drawShore(p, t)
        drawFire(p, t)
        for (gi in 0 until 3) {
            val gx = SCENE_W + 20 - ((t * 14 + gi * 120) % 380f)
            val gy = 70 + gi * 18 + sin(t * 0.6f + gi) * 5
            p.bird(gx, gy, 0.8f, t * 0.7f, gi * 2f, withAlpha(0x46465A, 0.65f))
        }
        finish.draw(c, t)
    }

    private fun drawWater(p: ScenePainter, t: Float) {
        val c = p.canvas
        p.additive = true
        p.path.reset()
        p.path.moveTo(222f, HY); p.path.lineTo(238f, HY); p.path.lineTo(262f, SEA); p.path.lineTo(198f, SEA); p.path.close()
        c.drawPath(p.path, p.fillShader(sunPath))
        for (g in glints) {
            val a = 0.5f + 0.5f * sin(t * 4 + g[2])
            val wd = 3 + (g[0] - HY) * 0.25f
            p.rect(230 + g[1] * (10 + (g[0] - HY) * 0.6f) - wd / 2, g[0], wd, 0.8f, withAlpha(0xFFF0D2, a * 0.7f))
        }
        for (rp in ripples) {
            val x = rp[1] + sin(t * 0.5f + rp[3]) * 10
            val a = 0.12f + 0.1f * sin(t * 1.6f + rp[3])
            p.rect(x, rp[0], rp[2] * (0.4f + (rp[0] - HY) / 80f), 0.7f, withAlpha(0xE1EEFF, a))
        }
        p.additive = false
    }

    private fun drawShore(p: ScenePainter, t: Float) {
        val c = p.canvas
        val path = p.path
        path.reset()
        path.moveTo(0f, SEA + 2)
        var xx = 0f
        while (xx <= SCENE_W) { path.lineTo(xx, SEA + sin(xx * 0.05f + t * 0.9f) * 1.4f - xx * 0.02f); xx += 6f }
        path.lineTo(SCENE_W, SCENE_H); path.lineTo(0f, SCENE_H); path.close()
        c.drawPath(path, p.fillShader(shoreFill))
        p.additive = true
        path.reset()
        xx = 0f
        val swell = sin(t * 1.2f) * 1.2f
        while (xx <= SCENE_W) {
            val yy = SEA + 1 + sin(xx * 0.05f + t * 0.9f) * 1.4f - xx * 0.02f + swell
            if (xx == 0f) path.moveTo(xx, yy) else path.lineTo(xx, yy)
            xx += 6f
        }
        c.drawPath(path, p.stroke(withAlpha(0xFFFFFF, 0.45f), 1f))
        p.additive = false
        for (pb in pebbles) {
            val col = if (pb[3] > 0.6f) PEBBLE_DARK else PEBBLE_LIGHT
            p.ellipse(pb[0], pb[1], pb[2], pb[2] * 0.6f, 0f, p.fill(col))
        }
    }

    private fun drawFire(p: ScenePainter, t: Float) {
        val c = p.canvas
        val fx = 198f
        val fy = 312f
        val fl = 0.85f + 0.15f * sin(t * 11) + 0.08f * sin(t * 27)
        c.save(); c.translate(fx, fy + 4); c.scale(1f, 0.4f)
        p.glow(0f, 0f, 80 * fl, rgb(0xFF8A3A), 0.42f)
        c.restore()
        p.glow(fx, fy - 6, 46 * fl, rgb(0xFFA850), 0.45f)
        for (si in 0 until 8) {
            val a = si / 8f * TWO_PI
            p.ellipse(fx + cos(a) * 16, fy + sin(a) * 5, 4.4f, 3f, 0f, p.fill(if (si % 2 == 1) rgb(0x5A5048) else rgb(0x6C6056)))
        }
        for (si in 0 until 9) {
            val cf = 0.6f + 0.4f * sin(t * 5 + si * 1.7f)
            val coal = (0xFF shl 24) or ((200 + 55 * cf).toInt() shl 16) or ((60 + 60 * cf).toInt() shl 8) or 30
            p.ellipse(fx - 9 + (si % 5) * 4.5f, fy - 1 + ((si * 7) % 3), 2.6f, 1.6f, 0f, p.fill(coal))
        }
        p.flame(fx - 4, fy - 1, 11 * fl, 3.4f, withAlpha(0xFF963C, 0.9f), withAlpha(0xFFE6A0, 0.95f))
        p.flame(fx + 5, fy - 1, 8 * (1.8f - fl), 2.8f, withAlpha(0xFF963C, 0.85f), withAlpha(0xFFE6A0, 0.9f))
        p.ellipse(fx - 3, fy - 5, 6f, 1.6f, 0.1f, p.fill(rgb(0xB88A58)))
        p.quad(fx + 3, fy - 5, fx + 6, fy - 7, fx + 6, fy - 3, fx + 3, fy - 5, rgb(0xB88A58))
        for (b in BREAD) {
            p.ellipse(b[0], b[1], 5f, 3.2f, 0f, p.fill(rgb(0xD6A05A)))
            p.rect(b[0] - 3, b[1] - 2, 3f, 0.8f, withAlpha(0xFFDCAA, 0.5f))
        }
        drawSmokeAndEmbers(p, t, fx, fy)
    }

    private fun drawSmokeAndEmbers(p: ScenePainter, t: Float, fx: Float, fy: Float) {
        for (w in 0 until WISPS) {
            val ag = (t * 0.16f + w / 10f) % 1f
            val wy = fy - 10 - ag * 110
            val wx = fx + wispNoise(w, t * 0.3f) * 14 - 7 + ag * 26
            p.circle(wx, wy, 2.4f + ag * 9, withAlpha(0xDCD6D2, 0.16f * (1 - ag)))
        }
        p.additive = true
        for (e in embers) {
            val ag = ((t * e[0] + e[2]) % 60f) / 60f
            val ey = fy - 6 - ag * 60
            val ex = fx + e[3] + sin(t * 2 + e[1]) * 4 * ag
            p.rect(ex, ey, 1.2f, 1.2f, withAlpha(0xFFAA50, 0.9f * (1 - ag)))
        }
        p.additive = false
    }

    /** Exact n(w * 3.1, y): value noise is a smoothstep blend of its integer-y rows. */
    private fun wispNoise(w: Int, y: Float): Float {
        val y0 = floor(y)
        val f = y - y0
        val row = wispRows[w]
        val i = y0.toInt() and (LATTICE - 1)
        val a = row[i]
        val b = row[(i + 1) and (LATTICE - 1)]
        return a + (b - a) * (f * f * (3 - 2 * f))
    }

    private companion object {
        const val HY = 194f
        const val SEA = 270f
        const val WISPS = 10
        const val LATTICE = 256
        val PEBBLE_DARK = withAlpha(0x5A4638, 0.45f)
        val PEBBLE_LIGHT = withAlpha(0xFFF0DC, 0.3f)
        val BREAD = arrayOf(floatArrayOf(224f, 316f), floatArrayOf(231f, 318f), floatArrayOf(227f, 321f))
    }
}
