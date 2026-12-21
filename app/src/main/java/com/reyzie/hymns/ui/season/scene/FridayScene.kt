package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Good Friday: three crosses on the hill under a darkened sun and a slow storm with lightning. */
internal class FridayScene(@Suppress("UNUSED_PARAMETER") env: SceneEnv) : SceneRenderer {
    private val n = SceneNoise(21)
    private val r = SceneRng(41)
    private val stormNoise = SceneNoise(9)
    private val storm: Bitmap = cloudTexture(stormNoise, stormSpec(rgb(0x6C4A5A), rgb(0x140C14)), CLOUD_RES)
    private val flash: Bitmap = cloudTexture(stormNoise, stormSpec(rgb(0xE6D8FF), rgb(0x5A4A7A)), CLOUD_RES)
    private val grain = grainTexture()
    private val finish = SceneFinish(grain, 0.72f, 0.08f, rgb(0x08040C))

    private val hill = samplePoints(-4f, SCENE_W + 4, 3f) { hillY(it) }
    private val far = ridgePoints(n, 252f, 14f, 0.02f, 30f)
    private val specks = Array(260) {
        val sx = r.next() * SCENE_W
        val sy = hillY(sx) + 4 + r.next() * (SCENE_H - hillY(sx))
        Speck(sx, sy, r.next() > 0.6f)
    }
    private val grass = Array(110) { Blade(r.next() * SCENE_W, 8 + r.next() * 26, (r.next() - 0.5f) * 8, r.next() * 6) }
    private val motes = Array(34) { Mote(r.next() * SCENE_W, 150 + r.next() * 200, 3 + r.next() * 6, r.next() * 6) }
    private val crossLeftBase = hillY(103f) + 4
    private val crossRightBase = hillY(197f) + 4
    private val crossCenterBase = hillY(150f) + 5

    private val sky = vGradient(0f, 272f, intArrayOf(rgb(0x07050B), rgb(0x1D1320), rgb(0x4A2A31), rgb(0x77453A)), floatArrayOf(0f, 0.4f, 0.76f, 1f))
    private val hillFill = vGradient(210f, SCENE_H, intArrayOf(rgb(0x251519), rgb(0x0B0609)), floatArrayOf(0f, 1f))

    override fun textures(): List<Bitmap> = listOf(storm, flash, grain)

    /** The sun's bright core and the top of the centre cross (with its title board). */
    override val keepClearTop: Float get() = min(SUN_Y - SUN_CORE, crossCenterBase - CENTER_CROSS_H - 2f)

    private fun hillY(x: Float): Float {
        val d = (x - 150f) / 72f
        return 274f - 56f * exp(-(d * d)) - n.fbm(x * 0.03f, 1f, 4) * 12f
    }

    override fun draw(p: ScenePainter, t: Float, progress: Float) {
        val c = p.canvas
        c.drawRect(0f, 0f, SCENE_W, SCENE_H, p.fillShader(sky))
        val br = 0.9f + 0.1f * sin(t * 0.8f)
        p.glow(212f, SUN_Y, 110f, rgb(0xE29A72), 0.26f * br)
        p.glow(212f, SUN_Y, SUN_CORE, rgb(0xFFD8AA), 0.6f * br)
        p.circle(212f, SUN_Y, 22f, rgb(0x130B10))
        c.drawCircle(212f, SUN_Y, 22f, p.stroke(withAlpha(0xFFCD96, 0.6f), 1.1f))
        p.scrollTex(storm, 600f, t * 4, 4f, 210f, 0.96f)
        val lt = t % 11f
        val f = if (lt < 0.07f) 1f else if (lt > 0.15f && lt < 0.27f) 0.65f else 0f
        if (f > 0f) {
            p.additive = true
            p.scrollTex(flash, 600f, t * 4, 4f, 210f, 0.45f * f)
            p.additive = false
        }
        p.fillUnder(far, SCENE_H, p.fill(rgb(0x3A2228)))
        val town = rgb(0x2C1A20)
        p.rect(238f, 236f, 50f, 10f, town); p.rect(244f, 230f, 8f, 8f, town); p.rect(268f, 228f, 9f, 10f, town)
        p.rect(0f, 0f, SCENE_W, SCENE_H, withAlpha(0, 0.3f * (0.5f - 0.5f * cos(t / 16f * TWO_PI))))
        p.fillUnder(hill, SCENE_H, p.fillShader(hillFill))
        p.rim(hill, rgb(0xD88A66), 0.32f, 1f)
        val light = withAlpha(0xA0645A, 0.18f)
        val dark = withAlpha(0, 0.35f)
        for (s in specks) p.rect(s.x, s.y, 1.2f, 0.8f, if (s.light) light else dark)
        cross(p, 103f, crossLeftBase, 86f, -0.035f, false)
        cross(p, 197f, crossRightBase, 86f, 0.04f, false)
        cross(p, 150f, crossCenterBase, CENTER_CROSS_H, 0f, true)
        drawGrassAndMotes(p, t)
        finish.draw(c, t)
    }

    private fun drawGrassAndMotes(p: ScenePainter, t: Float) {
        val c = p.canvas
        val paint = p.stroke(rgb(0x090508), 1.2f)
        val gust = sin(t * 0.5f) * 1.5f
        for (g in grass) {
            val sw = sin(t * 1.3f + g.ph) * 2.2f + gust
            p.path.reset()
            p.path.moveTo(g.x, SCENE_H + 2)
            p.path.quadTo(g.x + g.lean * 0.4f, SCENE_H - g.h * 0.5f, g.x + g.lean + sw, SCENE_H - g.h)
            c.drawPath(p.path, paint)
        }
        p.additive = true
        for (m in motes) {
            var y = m.y - (t * m.v) % 200f
            if (y < 120f) y += 200f
            val a = 0.25f + 0.2f * sin(t * 1.5f + m.ph)
            p.rect(m.x + sin(t * 0.6f + m.ph) * 8, y, 1.3f, 1.3f, withAlpha(0xF0BEA0, a))
        }
        p.additive = false
    }

    private fun cross(p: ScenePainter, x: Float, base: Float, h: Float, ang: Float, center: Boolean) {
        val c = p.canvas
        c.save()
        c.translate(x, base)
        p.rotate(ang)
        val wood = rgb(0x0E080B)
        p.rect(-3.3f, -h, 6.6f, h + 6, wood)
        p.rect(-h * 0.32f, -h * 0.78f, h * 0.64f, 6f, wood)
        if (center) p.rect(-6f, -h - 2, 12f, 7f, rgb(0x261712))
        p.additive = true
        val rimC = withAlpha(0xFFA573, 0.42f)
        p.rect(2.6f, -h, 0.8f, h, rimC)
        p.rect(-h * 0.32f, -h * 0.78f, h * 0.64f, 0.7f, rimC)
        p.rect(h * 0.32f - 0.8f, -h * 0.78f, 0.8f, 6f, rimC)
        p.additive = false
        c.restore()
    }

    private class Speck(val x: Float, val y: Float, val light: Boolean)
    private class Blade(val x: Float, val h: Float, val lean: Float, val ph: Float)
    private class Mote(val x: Float, val y: Float, val v: Float, val ph: Float)

    private companion object {
        fun stormSpec(light: Int, shadow: Int) =
            CloudSpec(600, 210, 0.007f, 0.016f, 0.36f, 0.32f, light, shadow, lx = -4f, ly = 3f)

        const val SUN_Y = 116f
        const val SUN_CORE = 36f
        const val CENTER_CROSS_H = 124f
    }
}
