package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Lent: the road to Jerusalem at dusk. [day] (1..40) lights one lamp per day and brings the
 * city closer; Laetare Sunday (days 22 and 23) eases the sky to rose.
 */
internal class RoadScene(env: SceneEnv) : SceneRenderer {
    var day: Int = env.lentDay.coerceIn(1, 40)

    private val n = SceneNoise(11)
    private val r = SceneRng(23)
    private val stars = makeStars(r, 110, HY * 0.8f)
    private val m1 = ridgePoints(n, HY + 2, 30f, 0.008f, 3f)
    private val m2 = ridgePoints(n, HY + 16, 26f, 0.013f, 17f)
    private val streak: Bitmap = cloudTexture(
        SceneNoise(5),
        CloudSpec(600, 90, 0.006f, 0.05f, 0.52f, 0.2f, rgb(0xFFD6AC), rgb(0x8A4A6C), lx = 2f, ly = 4f, alpha = 0.85f),
        CLOUD_RES,
    )
    private val grain = grainTexture()
    private val finish = SceneFinish(grain, 0.55f, 0.07f, rgb(0x08040C))

    private val pebbles = Array(220) { Pebble(r) }
    private val lamps = Array(40) { i -> Lamp(i, r) }
    private val sand = Array(46) { Sand(r) }
    private val shrubs = arrayOf(Shrub(22f, SCENE_H + 2, 1.2f), Shrub(64f, SCENE_H - 14, 0.8f), Shrub(288f, SCENE_H - 8, 1f), Shrub(258f, SCENE_H - 30, 0.55f))
    private val shrubStems = Array(shrubs.size) { b -> Array(16) { Stem(r, shrubs[b].s) } }
    private val cityLights = Array(12) { CityLight(-40 + r.next() * 80, -4 - r.next() * 20, r.next() * 6) }
    private val roadLeft: FloatArray
    private val roadRight: FloatArray
    private val roadPath = Path()
    private val ground1 = Path()
    private val ground2 = Path()
    private val cornerL = Path()
    private val cornerR = Path()

    private val skyBase = skyShader(0f)
    private val skyRose = skyShader(1f)
    private val m1Fill = vGradient(HY - 30, HY + 30, intArrayOf(mixColor(rgb(0xE3986E), rgb(0x6A3F5F), 0.55f), mixColor(rgb(0xC07A68), rgb(0x4A2C48), 0.7f)), floatArrayOf(0f, 1f))
    private val m2Fill = vGradient(HY, HY + 40, intArrayOf(mixColor(rgb(0xB86E5C), rgb(0x3A2340), 0.7f), rgb(0x2A1930)), floatArrayOf(0f, 1f))
    private val g1Fill = vGradient(222f, SCENE_H, intArrayOf(rgb(0x9C5C54), rgb(0x5A3040), rgb(0x1A1020)), floatArrayOf(0f, 0.25f, 1f))
    private val g2Fill = vGradient(262f, SCENE_H, intArrayOf(rgb(0x7A4246), rgb(0x3C2232), rgb(0x140C16)), floatArrayOf(0f, 0.3f, 1f))
    private val roadFill = vGradient(HY, SCENE_H, intArrayOf(rgb(0xFFD29A), rgb(0xE2A679), rgb(0xA06A58), rgb(0x5A3A3C)), floatArrayOf(0f, 0.25f, 0.7f, 1f))

    private var rose = if (isLaetare(day)) 1f else 0f
    private var lastT = Float.NaN

    init {
        val count = 51
        roadLeft = FloatArray(count * 2)
        roadRight = FloatArray(count * 2)
        for (i in 0 until count) {
            val s = i * 0.02f
            val x = roadX(s)
            val y = roadY(s)
            val w = roadW(s)
            roadLeft[i * 2] = x - w / 2; roadLeft[i * 2 + 1] = y
            roadRight[i * 2] = x + w / 2; roadRight[i * 2 + 1] = y
        }
        roadPath.moveTo(roadLeft[0], roadLeft[1])
        for (i in 1 until count) roadPath.lineTo(roadLeft[i * 2], roadLeft[i * 2 + 1])
        for (i in count - 1 downTo 0) roadPath.lineTo(roadRight[i * 2], roadRight[i * 2 + 1])
        roadPath.close()
        groundCurve(ground1, 240f)
        ground1.cubicTo(80f, 222f, 150f, 236f, 212f, 228f); ground1.cubicTo(250f, 223f, 280f, 230f, 300f, 226f)
        closeDown(ground1)
        groundCurve(ground2, 282f)
        ground2.cubicTo(70f, 262f, 140f, 276f, 196f, 268f); ground2.cubicTo(250f, 262f, 280f, 268f, 300f, 272f)
        closeDown(ground2)
        cornerL.moveTo(0f, 318f); cornerL.cubicTo(40f, 306f, 80f, 320f, 110f, SCENE_H); cornerL.lineTo(0f, SCENE_H); cornerL.close()
        cornerR.moveTo(300f, 300f); cornerR.cubicTo(270f, 304f, 250f, 330f, 244f, SCENE_H); cornerR.lineTo(300f, SCENE_H); cornerR.close()
    }

    override fun textures(): List<Bitmap> = listOf(streak, grain)

    override fun draw(p: ScenePainter, t: Float, progress: Float) {
        val d = day
        val dt = if (lastT.isNaN()) 0f else (t - lastT).coerceIn(0f, 1f)
        lastT = t
        val target = if (isLaetare(d)) 1f else 0f
        rose += (target - rose) * (1f - ROSE_KEEP.pow(dt * 60f))
        drawSky(p, t)
        drawCity(p, t, d)
        drawGround(p)
        drawLamps(p, t, d)
        drawForeground(p, t)
        finish.draw(p.canvas, t)
    }

    private fun drawSky(p: ScenePainter, t: Float) {
        val c = p.canvas
        c.drawRect(0f, 0f, SCENE_W, HY + 30, p.fillShader(skyBase))
        if (rose > 0.002f) c.drawRect(0f, 0f, SCENE_W, HY + 30, p.fillShader(skyRose, rose))
        p.drawStars(stars, t, 1f, HY * 0.8f)
        p.glow(JX, HY - 2, 170f, SUN_HALO, 0.42f)
        p.glow(JX, HY - 2, 46f, SUN_CORE, 0.75f)
        p.circle(JX, HY + 1, 12f, rgb(0xFFE6B8))
        p.scrollTex(streak, 600f, t * 3, HY - 132, 110f, 0.8f)
        p.fillUnder(m1, SCENE_H, p.fillShader(m1Fill))
        p.rim(m1, rgb(0xFFC896), 0.4f, 0.9f)
    }

    private fun drawCity(p: ScenePainter, t: Float, d: Int) {
        val k = 0.55f + 0.6f * d / 40f
        val c = p.canvas
        c.save()
        c.translate(JX, HY + 13)
        c.scale(k, k)
        val wall = rgb(0x2C1B2E)
        p.rect(-48f, -13f, 96f, 14f, wall)
        var cx = -48f
        while (cx < 48f) { p.rect(cx, -16f, 2.6f, 3f, wall); cx += 5f }
        p.rect(-46f, -25f, 10f, 13f, wall); p.rect(37f, -27f, 11f, 15f, wall); p.rect(-20f, -33f, 8f, 21f, wall)
        p.rect(-4f, -36f, 34f, 24f, wall); p.rect(5f, -46f, 16f, 11f, wall); p.rect(-8f, -38f, 42f, 3f, wall)
        p.additive = true
        val edge = withAlpha(0xFFBE82, 0.55f)
        p.rect(-4f, -36.6f, 34f, 0.8f, edge); p.rect(5f, -46.6f, 16f, 0.8f, edge)
        p.rect(-48f, -13.6f, 96f, 0.6f, edge); p.rect(37f, -27.6f, 11f, 0.7f, edge)
        for (l in cityLights) {
            val f = 0.6f + 0.4f * sin(t * 2.3f + l.ph)
            p.rect(l.x, l.y, 1.2f, 1.2f, withAlpha(0xFFC46E, 0.75f * f))
        }
        p.additive = false
        c.restore()
        p.glow(JX + 13 * k, HY + 13 - 40 * k, 24 * k, rgb(0xFFD890), 0.35f)
    }

    private fun drawGround(p: ScenePainter) {
        val c = p.canvas
        p.fillUnder(m2, SCENE_H, p.fillShader(m2Fill))
        p.rim(m2, rgb(0xFFA878), 0.3f, 0.8f)
        c.drawPath(ground1, p.fillShader(g1Fill))
        p.additive = true
        c.drawPath(ground1Edge, p.stroke(withAlpha(0xFFAA78, 0.35f), 1f))
        p.additive = false
        c.drawPath(ground2, p.fillShader(g2Fill))
        c.drawPath(roadPath, p.fillShader(roadFill))
        val edge = p.stroke(withAlpha(0x1E0E18, 0.45f), 1.6f)
        p.polyline(roadLeft, edge)
        p.polyline(roadRight, edge)
        for (pb in pebbles) p.rect(pb.x, pb.y, pb.size, pb.size * 0.6f, pb.color)
    }

    private val ground1Edge = Path().apply {
        moveTo(0f, 240f); cubicTo(80f, 222f, 150f, 236f, 212f, 228f); cubicTo(250f, 223f, 280f, 230f, 300f, 226f)
    }

    private fun drawLamps(p: ScenePainter, t: Float, d: Int) {
        val c = p.canvas
        for (i in lamps.indices.reversed()) {
            val lp = lamps[i]
            val sc = lp.sc
            val lit = i < d
            val fl = 0.86f + 0.1f * sin(t * 9 + lp.ph) + 0.06f * sin(t * 23 + lp.ph * 2)
            if (lit) {
                c.save(); c.translate(lp.x, lp.y); c.scale(1f, 0.32f)
                p.glow(0f, 0f, 34 * sc * fl, LAMP_POOL, 0.42f)
                c.restore()
                p.glow(lp.x, lp.y - 11 * sc, 30 * sc * fl, LAMP_GLOW, 0.5f)
            }
            val dark = rgb(0x1B1018)
            p.rect(lp.x - 1.3f * sc, lp.y - 10 * sc, 2.6f * sc, 10 * sc, dark)
            p.ellipse(lp.x, lp.y - 10 * sc, 3.4f * sc, 1.3f * sc, 0f, p.fill(dark))
            if (lit) p.flame(lp.x, lp.y - 10.6f * sc, 6.5f * sc * fl, 2.2f * sc, rgb(0xFFCF7A), rgb(0xFFF6D8))
        }
    }

    private fun drawForeground(p: ScenePainter, t: Float) {
        val c = p.canvas
        p.additive = true
        for (g in sand) {
            val x = (g.x + t * g.v) % (SCENE_W + 20) - 10
            val a = 0.18f + 0.12f * sin(t * 2 + g.ph)
            p.rect(x, g.y + sin(t + g.ph) * 2, g.l, 0.7f, withAlpha(0xFFC896, a))
        }
        p.additive = false
        c.drawPath(cornerL, p.fill(rgb(0x120A12)))
        c.drawPath(cornerR, p.fill(rgb(0x120A12)))
        for (bi in shrubs.indices) {
            val b = shrubs[bi]
            val paint = p.stroke(rgb(0x0D070D), 0.9f * b.s)
            for (st in shrubStems[bi]) {
                val a = st.ang + sin(t * 1.4f + st.ph) * 0.06f
                p.path.reset()
                p.path.moveTo(b.x, b.y)
                p.path.quadTo(b.x + cos(a) * st.len * 0.5f + 2, b.y + sin(a) * st.len * 0.5f, b.x + cos(a) * st.len, b.y + sin(a) * st.len)
                c.drawPath(p.path, paint)
            }
        }
    }

    private class Pebble(r: SceneRng) {
        val x: Float
        val y: Float
        val size: Float
        val color: Int

        init {
            val s = r.next().pow(1.4f) * 0.92f
            val u = r.next() - 0.5f
            val z = r.next()
            x = roadX(s) + u * roadW(s) * 0.9f
            y = roadY(s)
            size = (1 - s) * 1.5f + 0.2f
            color = if (z > 0.5f) withAlpha(0x3C2028, 0.45f) else withAlpha(0xFFDCAA, 0.25f)
        }
    }

    private class Lamp(i: Int, r: SceneRng) {
        val ph = r.next() * 6
        val x: Float
        val y: Float
        val sc: Float

        init {
            val s = 0.04f + 0.88f * (i / 39f).pow(0.78f)
            val side = if (i % 2 == 1) 1 else -1
            x = roadX(s) + side * (roadW(s) / 2 + 3 + 10 * (1 - s))
            y = roadY(s)
            sc = 0.22f + 1.15f * (1 - s).pow(1.3f)
        }
    }

    private class Sand(r: SceneRng) {
        val x = r.next() * SCENE_W
        val y = HY + 30 + r.next() * (SCENE_H - HY - 30)
        val v = 8 + r.next() * 20
        val l = 2 + r.next() * 6
        val ph = r.next() * 6
    }

    private class Shrub(val x: Float, val y: Float, val s: Float)

    private class Stem(r: SceneRng, s: Float) {
        val ang = (-PI / 2).toFloat() + (r.next() - 0.5f) * 1.8f
        val len = (10 + r.next() * 16) * s
        val ph = r.next() * 6
    }

    private class CityLight(val x: Float, val y: Float, val ph: Float)

    private companion object {
        const val HY = 204f
        const val JX = 204f
        const val ROSE_KEEP = 0.94f
        val SUN_HALO = rgb(0xFFAE72)
        val SUN_CORE = rgb(0xFFF2CC)
        val LAMP_POOL = rgb(0xFFB86A)
        val LAMP_GLOW = rgb(0xFFC070)

        fun isLaetare(d: Int) = d == 22 || d == 23

        fun roadX(s: Float) = 150 + 78 * sin(s * 3.4f + 0.9f) * (1 - s).pow(0.9f) + (JX - 150) * s * s
        fun roadY(s: Float) = HY + 6 + (SCENE_H - HY - 6) * (1 - s).pow(2.1f)
        fun roadW(s: Float) = 74 * (1 - s).pow(1.7f) + 1.5f

        fun skyShader(rose: Float): Shader = vGradient(
            0f, HY + 12,
            intArrayOf(
                mixColor(rgb(0x0E0A1D), rgb(0x251433), rose),
                mixColor(rgb(0x2A1C45), rgb(0x5C2E5C), rose),
                mixColor(rgb(0x7D4769), rgb(0xC66B8F), rose),
                mixColor(rgb(0xD8825E), rgb(0xEE8F8D), rose),
                mixColor(rgb(0xF7BA76), rgb(0xF9BB9E), rose),
            ),
            floatArrayOf(0f, 0.38f, 0.66f, 0.87f, 1f),
        )

        fun groundCurve(path: Path, y: Float) = path.moveTo(0f, y)

        fun closeDown(path: Path) {
            path.lineTo(300f, SCENE_H)
            path.lineTo(0f, SCENE_H)
            path.close()
        }
    }
}
