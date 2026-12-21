package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Ascension on the Mount of Olives. Progress -1 = Christ among the disciples ('before').
 * 0-0.9 s he lifts his hands in blessing, 0.9-4.2 s he rises into the gathering cloud, then rings
 * of light, the shafts, the two men in white coming down and doves going up.
 * [SETTLED_PROGRESS] = 'after', with doves circling and gold light falling.
 */
internal class AscensionScene(env: SceneEnv) : SceneRenderer {
    private val n = SceneNoise(61)
    private val r = SceneRng(83)
    private val hiCl: Bitmap = cloudTexture(
        SceneNoise(14),
        CloudSpec(600, 110, 0.006f, 0.04f, 0.55f, 0.25f, rgb(0xFFFFFF), rgb(0x9AB6D8), lx = -3f, ly = -4f, alpha = 0.75f),
        CLOUD_RES,
    )
    private val blobsWhite: List<Bitmap>
    private val blobsGold: List<Bitmap>
    private val grain = grainTexture()
    private val finish = SceneFinish(grain, 0.22f, 0.04f, rgb(0x141E32))
    private val ridge = samplePoints(-4f, SCENE_W + 4, 3f) { ridgeY(it) }
    private val farH = ridgePoints(n, HY, 16f, 0.014f, 20f)
    private val olives = Array(70) {
        val ox = r.next() * SCENE_W
        val oy = ridgeY(ox) + 8 + r.next() * 70
        floatArrayOf(ox, oy, 1.4f + 3.2f * clamp01((oy - 250) / 90f) + r.next())
    }.sortedBy { it[1] }.toTypedArray()
    private val disciples = Array(DISC_X.size) { di ->
        val dx = DISC_X[di]
        Disciple(
            dx, ridgeY(dx) + 6 + (di % 3) * 5, 1 + (di % 3) * 0.06f,
            RobeStyle(rgb(ROBES[di]), rgb(ROBES[(di + 4) % 11]), light = withAlpha(0xFFF0D2, 0.35f), skin = rgb(0x8A5A40)),
        )
    }
    private val sparks = Array(40) { floatArrayOf((r.next() - 0.5f) * 30, 30 + r.next() * 50, r.next() * 6, r.next() * 2) }
    private val angel = RobeStyle(rgb(0xFDFBF4), rgb(0xEFE9DA), light = withAlpha(0xFFFFFF, 0.9f), skin = rgb(0xE8D8C0), hood = rgb(0xFFFFFF))
    private val terraces = Array(4) { tl -> terracePath(tl) }

    private val sky = vGradient(0f, HY, intArrayOf(rgb(0x3A74B8), rgb(0x7EB2DF), rgb(0xCFE5F4), rgb(0xF6EFDC)), floatArrayOf(0f, 0.42f, 0.78f, 1f))
    private val farFill = vGradient(HY - 20, HY + 20, intArrayOf(rgb(0xB8C4D4), rgb(0xC9C6B8)), floatArrayOf(0f, 1f))
    private val ridgeFill = vGradient(236f, SCENE_H, intArrayOf(rgb(0xB3BC84), rgb(0x8A9862), rgb(0x5F6E44)), floatArrayOf(0f, 0.5f, 1f))
    private val shaftShader = vGradient(96f, 300f, intArrayOf(rgb(0xFFF6D6), withAlpha(0xFFF6D6, 0f)), floatArrayOf(0f, 1f))
    private val blur = BlurMaskFilter(FIGURE_BLUR, BlurMaskFilter.Blur.NORMAL)
    private val figureFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FIGURE; maskFilter = blur }
    private val figureStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = FIGURE; maskFilter = blur; style = Paint.Style.STROKE; strokeWidth = 3.2f; strokeCap = Paint.Cap.ROUND
    }

    // A gold edge keeps him readable against the bright sky.
    private val figureEdge = edgePaint(2.4f)
    private val armEdge = edgePaint(5.2f)
    private val haloEdge = edgePaint(1.3f)
    private val dovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }

    init {
        if (env.needDay) {
            val noises = List(3) { SceneNoise(70 + it) }
            blobsWhite = noises.map { cloudTexture(it, blobSpec(rgb(0xFFFFFF), rgb(0xA4B8D4), -3f, -5f), CLOUD_RES) }
            blobsGold = noises.map { cloudTexture(it, blobSpec(rgb(0xFFF8E4), rgb(0xF0B860), 3f, 6f), CLOUD_RES) }
        } else {
            blobsWhite = emptyList()
            blobsGold = emptyList()
        }
    }

    override fun textures(): List<Bitmap> = listOf(hiCl, grain) + blobsWhite + blobsGold

    /** The top of the cloud that receives him. */
    override val keepClearTop: Float get() = 32f

    private fun edgePaint(width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = FIGURE_EDGE; style = Paint.Style.STROKE; strokeWidth = width; strokeCap = Paint.Cap.ROUND
    }

    private fun ridgeY(x: Float): Float {
        val d = (x - 150) / 110f
        return 266 - 24 * exp(-(d * d)) - n.fbm(x * 0.02f, 2f, 4) * 8
    }

    private fun terracePath(tl: Int): Path = Path().apply {
        var xx = 0f
        while (xx <= SCENE_W) {
            val ty = ridgeY(xx) + 20 + tl * 18 + sin(xx * 0.02f + tl) * 3
            if (xx == 0f) moveTo(xx, ty) else lineTo(xx, ty)
            xx += 6f
        }
    }

    override fun draw(p: ScenePainter, t: Float, progress: Float) {
        val pr = progress
        val rise = eio(seg(pr, 0.9f, 4.2f))
        val rays = sm(seg(pr, 4.0f, 5.4f))
        val cloudLift = seg(pr, 5.8f, 14f) * 18
        drawLandscape(p, t)
        val blessing = sm(seg(pr, 0f, 0.9f)) * (1 - rays)
        if (blessing > 0f) p.glow(150f, 244f, 90f, rgb(0xFFE9A8), 0.2f * blessing)
        if (rays > 0f) drawShafts(p, t, rays, cloudLift)
        val fy = 226 - 150 * rise
        drawRisingFigure(p, t, pr, fy, rise)
        drawCloud(p, pr, cloudLift)
        drawRings(p, pr, cloudLift)
        drawPeople(p, pr)
        drawDoves(p, t, pr)
        drawFallingLight(p, t, pr)
        val fa = 0.42f * bell(pr, 4.1f, 0.2f)
        if (fa > 0.01f) p.rect(0f, 0f, SCENE_W, SCENE_H, withAlpha(0xFFFCEE, fa))
        finish.draw(p.canvas, t)
    }

    private fun drawLandscape(p: ScenePainter, t: Float) {
        val c = p.canvas
        c.drawRect(0f, 0f, SCENE_W, SCENE_H, p.fillShader(sky))
        p.glow(250f, 40f, 140f, rgb(0xFFFBE8), 0.35f)
        p.scrollTex(hiCl, 600f, t * 3, 10f, 120f, 0.85f)
        p.fillUnder(farH, SCENE_H, p.fillShader(farFill))
        val town = withAlpha(0xB0A084, 0.6f)
        p.rect(10f, HY - 14, 60f, 10f, town); p.rect(26f, HY - 24, 22f, 11f, town)
        p.rect(30f, HY - 30, 12f, 7f, town); p.rect(54f, HY - 20, 8f, 7f, town)
        p.rect(26f, HY - 24, 22f, 0.8f, withAlpha(0xFFECC8, 0.4f))
        p.fillUnder(ridge, SCENE_H, p.fillShader(ridgeFill))
        val terraceLine = p.stroke(withAlpha(0x505A32, 0.35f), 0.8f)
        for (path in terraces) c.drawPath(path, terraceLine)
        for (o in olives) {
            val s = o[2]
            p.ellipse(o[0] + s * 0.8f, o[1] + s * 0.6f, s * 1.3f, s * 0.4f, 0f, p.fill(OLIVE_SHADOW))
            p.ellipse(o[0], o[1], s * 1.2f, s * 0.9f, 0f, p.fill(rgb(0x6F8058)))
            p.ellipse(o[0] - s * 0.3f, o[1] - s * 0.3f, s * 0.6f, s * 0.45f, 0f, p.fill(rgb(0xA7B48C)))
        }
    }

    private fun drawShafts(p: ScenePainter, t: Float, rays: Float, cloudLift: Float) {
        p.additive = true
        for (si in SHAFTS.indices) {
            val sx = SHAFTS[si]
            val a = rays * (0.2f + 0.06f * sin(t * 1.2f + si * 1.7f))
            val w0 = 10f + (si % 2) * 6
            val path = p.path
            path.reset()
            path.moveTo(150 + sx * 0.5f - w0 / 2, 96 - cloudLift)
            path.lineTo(150 + sx * 0.5f + w0 / 2, 96 - cloudLift)
            path.lineTo(150 + sx * 1.9f + w0 * 2.4f, 300f)
            path.lineTo(150 + sx * 1.9f - w0 * 2.4f, 300f)
            path.close()
            p.canvas.drawPath(path, p.fillShader(shaftShader, a))
        }
        p.additive = false
        p.glow(150f, 262f, 110f, rgb(0xFFF2C8), 0.25f * rays)
    }

    private fun drawRisingFigure(p: ScenePainter, t: Float, pr: Float, fy: Float, rise: Float) {
        val c = p.canvas
        if (pr > 0.9f && pr < 6f) {
            val ta = 0.3f * seg(pr, 0.9f, 1.7f) * (1 - seg(pr, 4.2f, 6f))
            if (ta > 0f && fy < 250f) {
                p.additive = true
                c.save(); c.translate(0f, fy); c.scale(1f, 250 - fy)
                val trail = p.unitVertical(rgb(0xFFFAE6), withAlpha(0xFFFAE6, 0f))
                c.drawRect(146f, 0f, 154f, 1f, p.fillShader(trail, ta))
                c.drawRect(137f, 0f, 163f, 1f, p.fillShader(trail, ta * 0.4f))
                c.restore()
                p.additive = false
            }
        }
        // He grows smaller and sways a little as he goes up.
        val x = 150 + sin(rise * TWO_PI) * 3
        val figA = 1 - seg(pr, 3.6f, 4.3f)
        if (figA > 0f) drawFigure(p, t, pr, x, fy, 1 - 0.28f * rise, figA)
        if (pr > 0.3f && pr < 5.6f) {
            val sfade = seg(pr, 0.3f, 0.9f) * (1 - seg(pr, 4.2f, 5.6f))
            p.additive = true
            for (s in sparks) {
                val ag = ((t * 0.6f + s[3]) % 1.6f) / 1.6f
                val y = fy + 10 - ag * s[1] * 0.4f + ag * ag * s[1] * 0.9f * rise
                val sx = x + s[0] * (0.5f + ag * 1.3f) + sin(t * 3 + s[2]) * 3
                val size = 2.2f - ag * 1.2f
                p.rect(sx, y, size, size, withAlpha(0xFFF4C8, (1 - ag) * 0.95f * sfade))
            }
            p.additive = false
        }
    }

    private fun drawFigure(p: ScenePainter, t: Float, pr: Float, x: Float, fy: Float, scale: Float, figA: Float) {
        val c = p.canvas
        val blessing = sm(seg(pr, 0f, 0.9f))
        val pulse = 0.9f + 0.1f * sin(t * 2)
        p.glow(x, fy - 16, (62 + 16 * blessing) * pulse, rgb(0xFFE7A0), 0.34f * figA)
        p.glow(x, fy - 16, 22f, rgb(0xFFFFFF), 0.35f * figA)
        val a = (figA * 255).toInt()
        for (paint in arrayOf(figureFill, figureStroke, figureEdge, armEdge, haloEdge)) paint.alpha = a
        c.save()
        c.translate(x, fy)
        c.scale(scale, scale)
        c.drawCircle(0f, -32f, 8f, haloEdge)
        c.drawCircle(0f, -31f, 4.4f, figureEdge)
        c.drawCircle(0f, -31f, 4.4f, figureFill)
        val arm = 0.4f + 0.6f * blessing
        c.drawLine(-5f, -24f, -14f, -28 - arm * 9, armEdge)
        c.drawLine(5f, -24f, 14f, -28 - arm * 9, armEdge)
        // The robe's hem moves in the air once he has left the ground.
        val flutter = sin(t * 4) * 1.6f * seg(pr, 0.9f, 1.6f)
        p.path.reset()
        p.path.moveTo(-6f, -26f); p.path.lineTo(6f, -26f); p.path.lineTo(10 + flutter, 0f)
        p.path.quadTo(0f, 3 - flutter, -10 + flutter, 0f); p.path.close()
        c.drawPath(p.path, figureEdge)
        c.drawPath(p.path, figureFill)
        c.drawLine(-5f, -24f, -14f, -28 - arm * 9, figureStroke)
        c.drawLine(5f, -24f, 14f, -28 - arm * 9, figureStroke)
        c.restore()
    }

    private fun drawCloud(p: ScenePainter, pr: Float, cloudLift: Float) {
        val gather = eo(seg(pr, 1.8f, 3.8f))
        if (gather <= 0f || blobsWhite.isEmpty()) return
        val inner = clamp01(bell(pr, 4.1f, 0.5f) + 0.35f * seg(pr, 4.1f, 5.4f))
        val cy = 74 - cloudLift
        for (pi in 0 until 3) {
            val x = when (pi) { 0 -> 150 - 70 - 120 * (1 - gather); 1 -> 150 + 70 + 120 * (1 - gather); else -> 150f }
            val y = if (pi == 2) cy else cy + 8
            val w = if (pi == 2) 170 + 50 * gather else 200f
            val h = w * 0.5f
            val a = if (pi == 2) gather else minOf(1f, gather * 1.4f)
            p.bitmap(blobsWhite[pi], x - w / 2, y - h / 2, w, h, a)
            if (inner > 0f) p.bitmap(blobsGold[pi], x - w / 2, y - h / 2, w, h, a * inner)
        }
        p.glow(150f, cy + 10, 110f, rgb(0xFFF0C0), 0.55f * inner)
    }

    /** Rings of light spreading from the cloud as it takes him. */
    private fun drawRings(p: ScenePainter, pr: Float, cloudLift: Float) {
        p.additive = true
        for (start in RING_STARTS) {
            val k = seg(pr, start, start + RING_DURATION)
            if (k <= 0f || k >= 1f) continue
            val color = withAlpha(0xFFF3CC, 0.75f * (1 - k))
            p.canvas.drawCircle(150f, 78 - cloudLift, 16 + 150 * eo(k), p.stroke(color, 3.5f - 2.5f * k))
        }
        p.additive = false
    }

    private fun drawPeople(p: ScenePainter, pr: Float) {
        for (di in disciples.indices) {
            val d = disciples[di]
            // Those nearest him look up first; the wonder spreads outward.
            val delay = abs(di - 5) * 0.13f
            val heads = sm(seg(pr, 1.2f + delay, 2.1f + delay))
            p.ellipse(d.x + 4, d.y, 8f, 1.6f, 0f, p.fill(DISC_SHADOW))
            val lookDir = if (d.x < 150) 1f else -1f
            p.robeFigure(d.x, d.y, d.s * 0.95f, d.style, arm = if (di % 2 == 0) heads else 0f, tilt = 0.35f * heads * lookDir)
        }
        val whites = sm(seg(pr, 4.7f, 5.6f))
        if (whites <= 0f) return
        val descent = (1 - eo(seg(pr, 4.7f, 6.2f))) * 46
        for (wx in ANGEL_X) {
            val wy = ridgeY(wx) + 2 - descent
            p.glow(wx, wy - 14, 26f, rgb(0xFFFFFF), 0.55f * whites)
            p.alpha = whites
            p.robeFigure(wx, wy, 1.15f, angel)
            p.alpha = 1f
        }
    }

    /** Doves fly up from the hill, then keep circling. */
    private fun drawDoves(p: ScenePainter, t: Float, pr: Float) {
        for (i in 0 until DOVE_COUNT) {
            val start = 4.8f + i * 0.18f
            val flight = eo(seg(pr, start, start + 2.2f))
            if (flight <= 0f) continue
            val side = if (i % 2 == 0) -1f else 1f
            val homeX = 150 + side * (44 + (i / 2) * 34f)
            val homeY = 112f + (i * 37) % 64
            val x = lerp(150 + side * 20, homeX, flight) + sin(t * 0.45f + i * 1.9f) * 16 * flight
            val y = lerp(244f, homeY, flight) + cos(t * 0.6f + i) * 7 * flight
            val flap = sin(t * 7 + i * 2.3f)
            val s = 1.15f - (i / 2) * 0.18f
            p.path.reset()
            p.path.moveTo(x - 6 * s, y - flap * 3 * s)
            p.path.quadTo(x - 2.5f * s, y - (2 + flap * 2) * s, x, y)
            p.path.quadTo(x + 2.5f * s, y - (2 + flap * 2) * s, x + 6 * s, y - flap * 3 * s)
            dovePaint.color = withAlpha(0xFFFFFF, 0.95f * seg(flight, 0f, 0.25f))
            dovePaint.strokeWidth = 1.7f * s
            p.canvas.drawPath(p.path, dovePaint)
        }
    }

    /** Soft gold light drifting down over the hill. */
    private fun drawFallingLight(p: ScenePainter, t: Float, pr: Float) {
        val amount = seg(pr, 4.4f, 5.8f)
        if (amount <= 0f) return
        p.additive = true
        for (i in 0 until MOTE_COUNT) {
            val s = sparks[i]
            val ag = (t * 0.07f + s[3] * 0.5f + i * 0.037f) % 1f
            val x = 150 + s[0] * 8 + sin(t * 0.8f + s[2]) * 7
            val y = 92 + ag * 190
            val a = sin(ag * TWO_PI / 2) * 0.75f * amount
            p.rect(x, y, 1.7f, 1.7f, withAlpha(0xFFE9A0, a))
        }
        p.additive = false
    }

    private class Disciple(val x: Float, val y: Float, val s: Float, val style: RobeStyle)

    private companion object {
        const val HY = 246f
        const val FIGURE_BLUR = 1.2f
        val FIGURE = rgb(0xFFFDF4)
        val FIGURE_EDGE = rgb(0xD99A34)
        val OLIVE_SHADOW = withAlpha(0x3C4628, 0.35f)
        val DISC_SHADOW = withAlpha(0x323C1E, 0.3f)
        val SHAFTS = floatArrayOf(-70f, -34f, 0f, 30f, 68f)
        val ANGEL_X = floatArrayOf(62f, 240f)
        val RING_STARTS = floatArrayOf(3.9f, 4.35f, 4.8f)
        const val RING_DURATION = 1.5f
        const val DOVE_COUNT = 6
        const val MOTE_COUNT = 28
        val DISC_X = floatArrayOf(26f, 48f, 70f, 92f, 112f, 128f, 172f, 190f, 210f, 232f, 256f)
        val ROBES = intArrayOf(0x6B5A7A, 0x8A6A44, 0x5A6F8A, 0x7A4A3A, 0x6A7A4A, 0x8A5A6A, 0x4A5A6A, 0x9A7A4A, 0x5A4A3A, 0x6A6A8A, 0x7A5A4A)

        fun blobSpec(light: Int, shadow: Int, lx: Float, ly: Float) =
            CloudSpec(220, 110, 0.022f, 0.034f, 0.38f, 0.2f, light, shadow, lx = lx, ly = ly, contrast = 11f, blob = true)
    }
}
