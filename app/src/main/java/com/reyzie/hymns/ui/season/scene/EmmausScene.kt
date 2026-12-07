package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Eastertide: the road to Emmaus at sunset, three travellers walking toward the village. */
internal class EmmausScene(@Suppress("UNUSED_PARAMETER") env: SceneEnv) : SceneRenderer {
    private val n = SceneNoise(41)
    private val r = SceneRng(55)
    private val cloud: Bitmap = cloudTexture(
        SceneNoise(8),
        CloudSpec(600, 110, 0.006f, 0.045f, 0.5f, 0.22f, rgb(0xFFE2B4), rgb(0xB4607C), lx = -3f, ly = 4f, alpha = 0.85f),
        CLOUD_RES,
    )
    private val grain = grainTexture()
    private val finish = SceneFinish(grain, 0.45f, 0.06f, rgb(0x1E0A14))
    private val h1 = ridgePoints(n, HY + 2, 34f, 0.01f, 2f)
    private val h2 = ridgePoints(n, HY + 22, 24f, 0.016f, 9f)
    private val houses = arrayOf(House(228f, 12f, 8f, true), House(206f, 14f, 11f), House(220f, 18f, 16f), House(238f, 13f, 10f), House(251f, 17f, 13f), House(266f, 12f, 9f))
    private val groves = Array(70) {
        val gx = r.next() * SCENE_W
        floatArrayOf(gx, yAt(h2, gx) + 4 + r.next() * 18, 1 + r.next() * 2)
    }
    private val roadBase = yAt(h2, 232f) + 10
    private val flowers = Array(80) { Flower(r) }.sortedBy { it.y }.toTypedArray()
    private val motes = Array(40) { floatArrayOf(r.next() * SCENE_W, 120 + r.next() * 200, 2 + r.next() * 5, r.next() * 6) }
    private val cypress = arrayOf(floatArrayOf(124f, 40f, 270f), floatArrayOf(136f, 30f, 268f), floatArrayOf(186f, 26f, 262f), floatArrayOf(290f, 34f, 262f))
    private val walkers = arrayOf(
        RobeStyle(rgb(0x4A3446), rgb(0x6A4A3E), light = WALKER_LIGHT, staff = true, skin = WALKER_SKIN),
        RobeStyle(rgb(0x5A3A30), rgb(0x3E3048), light = WALKER_LIGHT, skin = WALKER_SKIN),
        RobeStyle(rgb(0xECE2D2), rgb(0xC9B89C), light = withAlpha(0xFFE6BE, 0.9f), skin = WALKER_SKIN),
    )
    private val walkerOffsets = floatArrayOf(0f, 0.022f, 0.046f)
    private val roadPath = Path()
    private val fieldPath = Path()

    private val sky = vGradient(0f, HY, intArrayOf(rgb(0x45498A), rgb(0x9A6C92), rgb(0xE68E6C), rgb(0xF8B96C), rgb(0xFFDA94)), floatArrayOf(0f, 0.34f, 0.62f, 0.86f, 1f))
    private val h1Fill = vGradient(HY - 34, HY + 30, intArrayOf(mixColor(rgb(0xF6B07A), rgb(0x8C5A6A), 0.45f), mixColor(rgb(0xE4A07A), rgb(0x7A4A5A), 0.6f)), floatArrayOf(0f, 1f))
    private val h2Fill = vGradient(HY, HY + 60, intArrayOf(rgb(0xC27A5C), rgb(0x6A3C3E)), floatArrayOf(0f, 1f))
    private val fieldFill = vGradient(252f, SCENE_H, intArrayOf(rgb(0xB67A54), rgb(0x7A4A3A), rgb(0x3A2228)), floatArrayOf(0f, 0.4f, 1f))
    private val roadFill = vGradient(230f, SCENE_H, intArrayOf(rgb(0xFFDCA0), rgb(0xEAB680), rgb(0xA06A4C)), floatArrayOf(0f, 0.4f, 1f))

    init {
        for (h in houses) h.base = yAt(h2, h.x + h.w / 2) + 3 - if (h.back) 8f else 0f
        val count = 51
        val left = FloatArray(count * 2)
        val right = FloatArray(count * 2)
        for (i in 0 until count) {
            val s = i * 0.02f
            left[i * 2] = roadX(s) - roadW(s) / 2; left[i * 2 + 1] = roadY(s)
            right[i * 2] = roadX(s) + roadW(s) / 2; right[i * 2 + 1] = roadY(s)
        }
        roadPath.moveTo(left[0], left[1])
        for (i in 1 until count) roadPath.lineTo(left[i * 2], left[i * 2 + 1])
        for (i in count - 1 downTo 0) roadPath.lineTo(right[i * 2], right[i * 2 + 1])
        roadPath.close()
        fieldPath.moveTo(0f, 268f); fieldPath.cubicTo(90f, 252f, 200f, 266f, 300f, 254f)
        fieldPath.lineTo(300f, SCENE_H); fieldPath.lineTo(0f, SCENE_H); fieldPath.close()
    }

    override fun textures(): List<Bitmap> = listOf(cloud, grain)

    override fun draw(p: ScenePainter, t: Float, progress: Float) {
        val c = p.canvas
        c.drawRect(0f, 0f, SCENE_W, SCENE_H, p.fillShader(sky))
        p.glow(74f, HY - 12, 220f, rgb(0xFFAC6C), 0.55f)
        p.glow(74f, HY - 12, 54f, rgb(0xFFF2CC), 0.9f)
        p.circle(74f, HY - 12, 15f, rgb(0xFFF4DC))
        p.scrollTex(cloud, 600f, t * 2.2f, 40f, 120f, 0.95f)
        p.fillUnder(h1, SCENE_H, p.fillShader(h1Fill))
        p.rim(h1, rgb(0xFFD2A0), 0.4f, 0.9f)
        p.fillUnder(h2, SCENE_H, p.fillShader(h2Fill))
        p.rim(h2, rgb(0xFFBE8A), 0.35f, 0.9f)
        drawVillage(p, t)
        c.drawPath(fieldPath, p.fillShader(fieldFill))
        c.drawPath(roadPath, p.fillShader(roadFill))
        drawCypress(p)
        drawWalkers(p, t)
        drawFlowers(p, t)
        p.additive = true
        for (m in motes) {
            val x = (m[0] + t * m[2]) % SCENE_W
            val y = m[1] + sin(t * 0.7f + m[3]) * 8
            p.rect(x, y, 1.4f, 1.4f, withAlpha(0xFFD6A0, 0.28f + 0.2f * sin(t * 2 + m[3])))
        }
        p.additive = false
        finish.draw(c, t)
    }

    private fun drawVillage(p: ScenePainter, t: Float) {
        val shade = withAlpha(0x462E28, 0.55f)
        val lit = withAlpha(0xFFBE8C, 0.25f)
        for (g in groves) {
            p.ellipse(g[0], g[1], g[2] * 1.4f, g[2], 0f, p.fill(shade))
            p.rect(g[0] - g[2], g[1] - g[2] * 0.8f, g[2] * 0.7f, 0.6f, lit)
        }
        for (hi in houses.indices) {
            val hs = houses[hi]
            val bx = hs.x
            val by = hs.base
            p.rect(bx, by - hs.h, hs.w, hs.h, if (hs.back) rgb(0x8A5446) else rgb(0x9E604A))
            p.rect(bx, by - hs.h, 2.4f, hs.h, rgb(0xE8A476))
            p.rect(bx - 1, by - hs.h - 1.4f, hs.w + 2, 1.6f, rgb(0x6A3A34))
            if (hi % 2 == 1) {
                val f = 0.75f + 0.25f * sin(t * 2 + hi)
                p.rect(bx + hs.w * 0.55f, by - hs.h * 0.6f, 2.2f, 2.4f, withAlpha(0xFFC86E, f))
                p.glow(bx + hs.w * 0.55f + 1, by - hs.h * 0.6f + 1, 7f, rgb(0xFFC070), 0.4f * f)
            }
        }
        val ch = houses[2]
        for (w in 0 until 7) {
            val age = (t * 0.18f + w / 7f) % 1f
            val wy = ch.base - ch.h - age * 40
            val wx = ch.x + 12 + sin(age * 5 + t * 0.3f) * 4 + age * 10
            p.circle(wx, wy, 2 + age * 6, withAlpha(0xE6D2C8, 0.16f * (1 - age)))
        }
    }

    private fun drawCypress(p: ScenePainter) {
        val c = p.canvas
        for (cy in cypress) {
            val x = cy[0]
            val h = cy[1]
            val by = cy[2]
            p.path.reset()
            p.path.moveTo(x, by - h); p.path.quadTo(x + 6, by - h * 0.5f, x + 3.5f, by)
            p.path.lineTo(x - 3.5f, by); p.path.quadTo(x - 6, by - h * 0.5f, x, by - h)
            c.drawPath(p.path, p.fill(rgb(0x2E1A20)))
            p.additive = true
            p.path.reset()
            p.path.moveTo(x, by - h); p.path.quadTo(x - 6, by - h * 0.5f, x - 3.5f, by)
            c.drawPath(p.path, p.stroke(withAlpha(0xFFAA6E, 0.4f), 0.8f))
            p.additive = false
        }
    }

    private fun drawWalkers(p: ScenePainter, t: Float) {
        val cyc = (t * 0.012f) % 1f
        val fade = clamp01(sin(cyc * PI.toFloat()) * 4)
        for (fi in walkers.indices) {
            val sPos = 0.22f + cyc * 0.2f + walkerOffsets[fi]
            val qx = roadX(sPos)
            val qy = roadY(sPos)
            val sc = 1.25f * (1 - sPos) + 0.25f
            val bob = abs(sin(t * 3.2f + fi * 1.1f)) * 0.7f * sc
            val fx = qx + (fi - 1) * 3 * sc
            p.alpha = fade
            p.ellipse(fx + 16 * sc, qy, 18 * sc, 1.8f * sc, -0.12f, p.fill(withAlpha(0x281218, 0.35f)))
            p.robeFigure(fx, qy - bob, sc, walkers[fi])
            p.alpha = 1f
        }
    }

    private fun drawFlowers(p: ScenePainter, t: Float) {
        val c = p.canvas
        for (fl in flowers) {
            val sw = sin(t * 1.3f + fl.ph) * 1.4f * fl.s
            c.drawLine(fl.x, fl.y + 8 * fl.s, fl.x + sw, fl.y, p.stroke(rgb(0x4A5A2A), 0.8f * fl.s))
            val petal = p.fill(fl.color)
            for (pp in 0 until 5) {
                val a = pp * 1.256f
                p.ellipse(fl.x + sw + cos(a) * 1.8f * fl.s, fl.y + sin(a) * 1.4f * fl.s, 1.7f * fl.s, 1.2f * fl.s, a, petal)
            }
            p.circle(fl.x + sw, fl.y, 0.9f * fl.s, rgb(0x1A1014))
        }
    }

    private class House(val x: Float, val w: Float, val h: Float, val back: Boolean = false) {
        var base = 0f
    }

    private class Flower(r: SceneRng) {
        val x = r.next() * SCENE_W
        val y = 300 + r.next() * 60
        val s = 0.6f + r.next() * 0.8f
        val ph = r.next() * 6
        val color = if (r.next() > 0.25f) rgb(0xD43A3A) else rgb(0xF2ECE6)
    }

    private fun roadX(s: Float) = 40 + 190 * s + 44 * sin(s * 3.1f) * (1 - s)
    private fun roadY(s: Float) = roadBase + (SCENE_H - roadBase) * (1 - s).pow(2)
    private fun roadW(s: Float) = 50 * (1 - s).pow(1.6f) + 1.5f

    private companion object {
        const val HY = 226f
        val WALKER_SKIN = rgb(0x6A4030)
        val WALKER_LIGHT = withAlpha(0xFFBE82, 0.55f)
    }
}
