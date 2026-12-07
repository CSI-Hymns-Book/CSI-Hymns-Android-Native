package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The olive tree beside the tomb: twisted trunk, recursively branching limbs, silver leaf
 * clusters, rim-lit from behind. Geometry is generated once; each palette is painted into
 * its own bitmap with a software Canvas off the main thread.
 */

internal class TreePalette(
    val bark: Int, val barkDark: Int, val rim: Int, val rimA: Float,
    val leafDark: Int, val leafLight: Int, val glow: Int?,
)

internal val TREE_NIGHT = TreePalette(rgb(0x07060C), rgb(0x000000), rgb(0x9AA4D8), 0.22f, rgb(0x08080F), rgb(0x262A3E), null)
internal val TREE_DAY = TreePalette(rgb(0x4A3A2A), rgb(0x2A2018), rgb(0xFFD9A0), 0.6f, rgb(0x3C4A2E), rgb(0xB2C096), rgb(0xFFECAA))

/** Tree bitmap placement in logical units. */
internal object TreeBox {
    const val OX = -26f
    const val OY = 146f
    const val W = 152f
    const val H = 156f
}

private class Limb(
    val x: Float, val y: Float, val cx: Float, val cy: Float,
    val ex: Float, val ey: Float, val w0: Float, val w1: Float,
)

/** Olive tree geometry (mockup TombScene tree section), seeded identically. */
internal class OliveTree(n: SceneNoise) {
    private val tr = SceneRng(99)
    private val limbs = ArrayList<Limb>()
    private val tips = ArrayList<FloatArray>()
    private val trunkL: FloatArray
    private val trunkR: FloatArray

    init {
        val rows = 26
        trunkL = FloatArray(rows * 2)
        trunkR = FloatArray(rows * 2)
        for (k in 0 until rows) {
            val ty = 296f - k * 2f
            val u = (296f - ty) / 50f
            val cxT = 34f + sin(u * 3.2f) * 4f + u * 4f
            val hw = 6.5f + 5f * (1 - u).pow(3) + (n.n(ty * 0.2f, 3f) - 0.5f) * 2.5f
            trunkL[k * 2] = cxT - hw; trunkL[k * 2 + 1] = ty
            trunkR[k * 2] = cxT + hw * 0.85f; trunkR[k * 2 + 1] = ty
        }
        val topX = 34f + sin(3.2f) * 4f + 4f
        val up = (-PI / 2).toFloat()
        grow(topX - 3, 249f, up - 0.8f, 24f, 6f, 3)
        grow(topX, 247f, up - 0.08f, 25f, 6.5f, 3)
        grow(topX + 3, 249f, up + 0.72f, 23f, 5.5f, 3)
    }

    private fun grow(x0: Float, y0: Float, ang: Float, len: Float, w: Float, depth: Int) {
        val ex = x0 + cos(ang) * len
        val ey = y0 + sin(ang) * len
        val bend = (tr.next() - 0.5f) * len * 0.5f
        limbs.add(Limb(x0, y0, (x0 + ex) / 2 - sin(ang) * bend, (y0 + ey) / 2 + cos(ang) * bend, ex, ey, w, w * 0.6f))
        if (depth == 0) { tips.add(floatArrayOf(ex, ey, 1f)); return }
        if (depth <= 1) tips.add(floatArrayOf(ex, ey, 0.6f))
        val nb = 2 + if (tr.next() < 0.4f) 1 else 0
        for (b in 0 until nb) {
            val a = ang + (b - (nb - 1) / 2f) * 0.62f + (tr.next() - 0.5f) * 0.35f
            grow(ex, ey, a, len * (0.66f + tr.next() * 0.14f), w * 0.6f, depth - 1)
        }
    }

    /** Paints the tree for [pal] at [s] px per unit. When [under] is given it is painted first (baked night tree). */
    fun paint(pal: TreePalette, s: Float, under: TreePalette? = null): Bitmap {
        val bmp = Bitmap.createBitmap((TreeBox.W * s).toInt(), (TreeBox.H * s).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(s, s)
        c.translate(-TreeBox.OX, -TreeBox.OY)
        val p = ScenePainter().also { it.canvas = c }
        if (under != null) paintInto(p, under)
        paintInto(p, pal)
        return bmp
    }

    private fun paintInto(p: ScenePainter, pal: TreePalette) {
        val lr = SceneRng(123)
        drawTrunk(p, pal)
        drawLimbs(p, pal)
        drawBark(p, pal)
        drawRim(p, pal)
        drawLeaves(p, pal, lr)
        pal.glow?.let { glow ->
            p.canvas.drawRect(TreeBox.OX, TreeBox.OY, TreeBox.OX + TreeBox.W, TreeBox.OY + TreeBox.H, treeGlowPaint(glow))
        }
    }

    private fun drawTrunk(p: ScenePainter, pal: TreePalette) {
        val path = p.path
        path.reset()
        path.moveTo(trunkL[0], trunkL[1])
        for (k in 1 until trunkL.size / 2) path.lineTo(trunkL[k * 2], trunkL[k * 2 + 1])
        for (k in trunkR.size / 2 - 1 downTo 0) path.lineTo(trunkR[k * 2], trunkR[k * 2 + 1])
        path.close()
        p.canvas.drawPath(path, p.fill(pal.bark))
        path.reset()
        path.moveTo(trunkL[0] - 9, 298f)
        path.quadTo(trunkL[0], 293f, trunkL[6], 290f)
        path.lineTo(trunkR[6], 290f)
        path.quadTo(trunkR[0] + 2, 293f, trunkR[0] + 10, 298f)
        path.close()
        p.canvas.drawPath(path, p.fill(pal.bark))
    }

    private fun drawLimbs(p: ScenePainter, pal: TreePalette) {
        for (s in limbs) {
            for (k in 0 until LIMB_STEPS) {
                val t0 = k / LIMB_STEPS.toFloat()
                val t1 = (k + 1) / LIMB_STEPS.toFloat()
                val paint = p.stroke(pal.bark, s.w0 + (s.w1 - s.w0) * t0, round = true)
                p.path.reset()
                p.path.moveTo(bez(s.x, s.cx, s.ex, t0), bez(s.y, s.cy, s.ey, t0))
                p.path.lineTo(bez(s.x, s.cx, s.ex, t1), bez(s.y, s.cy, s.ey, t1))
                p.canvas.drawPath(p.path, paint)
            }
        }
    }

    private fun drawBark(p: ScenePainter, pal: TreePalette) {
        val paint = p.stroke(withAlpha(pal.barkDark, 0.8f), 0.8f)
        for (f in 0 until 5) {
            p.path.reset()
            for (k in 0 until trunkL.size / 2) {
                val lx = trunkL[k * 2]
                val xx = lx + (trunkR[k * 2] - lx) * (0.18f + f * 0.16f) + sin(k * 0.5f + f) * 1.3f
                if (k == 0) p.path.moveTo(xx, trunkL[1]) else p.path.lineTo(xx, trunkL[k * 2 + 1])
            }
            p.canvas.drawPath(p.path, paint)
        }
    }

    private fun drawRim(p: ScenePainter, pal: TreePalette) {
        p.additive = true
        p.polyline(trunkR, p.stroke(withAlpha(pal.rim, pal.rimA), 1.1f), dx = -0.6f)
        for (s in limbs) {
            if (s.w0 < 2f) continue
            p.path.reset()
            p.path.moveTo(s.x + s.w0 * 0.35f, s.y)
            p.path.quadTo(s.cx + s.w0 * 0.3f, s.cy, s.ex + s.w1 * 0.3f, s.ey)
            p.canvas.drawPath(p.path, p.stroke(withAlpha(pal.rim, pal.rimA), max(0.6f, s.w0 * 0.22f)))
        }
        p.additive = false
    }

    private fun drawLeaves(p: ScenePainter, pal: TreePalette, lr: SceneRng) {
        for (tp in tips) p.ellipse(tp[0], tp[1], 11 * tp[2] + 3, 7 * tp[2] + 2, 0f, p.fill(withAlpha(pal.leafDark, 0.55f)))
        for (tp in tips) {
            val count = (26 * tp[2]).roundToInt()
            for (q in 0 until count) {
                val a = lr.next() * TWO_PI
                val rr = sqrt(lr.next()) * (13 * tp[2] + 3)
                val lx = tp[0] + cos(a) * rr * 1.2f
                val ly = tp[1] + sin(a) * rr * 0.75f
                val col = mixColor(pal.leafDark, pal.leafLight, clamp01(0.5f - (ly - tp[1]) / 20f + (lr.next() - 0.5f) * 0.6f))
                p.ellipse(lx, ly, 3.3f, 1.05f, lr.next() * 3.14f, p.fill(col))
            }
        }
    }

    private companion object {
        const val LIMB_STEPS = 6
        fun bez(a: Float, c: Float, b: Float, t: Float): Float {
            val u = 1 - t
            return u * u * a + 2 * u * t * c + t * t * b
        }
    }
}
