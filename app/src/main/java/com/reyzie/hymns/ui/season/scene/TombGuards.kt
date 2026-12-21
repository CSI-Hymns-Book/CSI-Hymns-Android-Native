package com.reyzie.hymns.ui.season.scene

import kotlin.math.sin

/** Roman guards at the tomb (mockup guard()): silhouettes with crested helmet, shield, spear and torch. */
internal class TombGuards {

    fun draw(p: ScenePainter, x0: Float, y0: Float, ang: Float, a: Float, torch: Boolean, torchI: Float, t: Float) {
        if (a <= 0.01f) return
        val c = p.canvas
        c.save()
        c.translate(x0, y0)
        p.rotate(ang)
        p.alpha = a
        body(p)
        c.drawLine(8f, 2f, 8f, -50f, p.stroke(SILHOUETTE, 1.2f))
        p.quad(8f, -56f, 9.6f, -50f, 6.4f, -50f, 8f, -56f, SILHOUETTE)
        if (torch) {
            c.drawLine(4f, -21f, -2f, -36f, p.stroke(TORCH_STICK, 1.7f))
            if (torchI > 0.02f) {
                val f = 0.85f + 0.15f * sin(t * 14) + 0.08f * sin(t * 31)
                p.alpha = a * torchI
                p.flame(-2.4f, -37f, 9 * f, 3.4f, rgb(0xFFA646), rgb(0xFFE6A2))
            }
        }
        p.alpha = 1f
        c.restore()
    }

    private fun body(p: ScenePainter) {
        val c = p.canvas
        val fill = SILHOUETTE
        p.rect(-3.6f, -9f, 2.6f, 9f, fill)
        p.rect(1f, -9f, 2.6f, 9f, fill)
        p.quad(-7f, -9f, 7f, -9f, 6f, -17f, -6f, -17f, fill)
        p.quad(-6f, -17f, 6f, -17f, 5.6f, -31f, -5.6f, -31f, fill)
        val path = p.path
        path.reset()
        path.moveTo(-6f, -30f); path.quadTo(-11f, -22f, -9f, -10f); path.lineTo(-6f, -11f); path.close()
        c.drawPath(path, p.fill(fill))
        p.circle(0f, -35f, 4.2f, fill)
        path.reset()
        path.moveTo(-5.4f, -35f); path.quadTo(0f, -42.5f, 5.4f, -35f); path.close()
        c.drawPath(path, p.fill(fill))
        path.reset()
        path.moveTo(-4f, -40f); path.quadTo(0.5f, -49f, 6f, -40f); path.quadTo(0.5f, -44.5f, -4f, -40f)
        c.drawPath(path, p.fill(fill))
        path.reset()
        path.moveTo(-13f, -30f); path.quadTo(-15f, -21f, -13f, -12f); path.lineTo(-8f, -12f)
        path.quadTo(-10f, -21f, -8f, -30f); path.close()
        c.drawPath(path, p.fill(fill))
    }

    private companion object {
        val SILHOUETTE = rgb(0x0A0810)
        val TORCH_STICK = rgb(0x2A1A10)
    }
}
