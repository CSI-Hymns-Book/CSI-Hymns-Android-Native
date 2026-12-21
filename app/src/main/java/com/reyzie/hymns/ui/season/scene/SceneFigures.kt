package com.reyzie.hymns.ui.season.scene

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Small figures shared by several scenes (stars, flames, lilies, petals, birds, robed figures),
 * ported from the mockup helpers. Particle data is generated once into arrays; drawing
 * reuses the painter's Paint and Path.
 */

internal class Star(val x: Float, val y: Float, val s: Float, val ph: Float, val sp: Float)

internal fun makeStars(r: SceneRng, n: Int, maxY: Float): Array<Star> =
    Array(n) { Star(r.next() * SCENE_W, r.next() * maxY, r.next() * 1.1f + 0.35f, r.next() * 6.28f, 0.8f + r.next() * 2f) }

private const val STAR_COLOR = 0xFFF6E8
private val STAR_GLOW = rgb(0xFFF0DC)

internal fun ScenePainter.drawStars(list: Array<Star>, t: Float, alpha: Float, maxY: Float) {
    for (s in list) {
        val a = alpha * (1 - s.y / maxY) * (0.55f + 0.45f * sin(t * s.sp + s.ph))
        if (a <= 0.02f) continue
        rect(s.x, s.y, s.s, s.s, withAlpha(STAR_COLOR, a))
        if (s.s > 1.2f) glow(s.x + 0.5f, s.y + 0.5f, 4f, STAR_GLOW, a * 0.4f)
    }
}

/** Teardrop flame with optional inner core (mockup flameShape). */
internal fun ScenePainter.flame(x: Float, y: Float, h: Float, w: Float, col: Int, inner: Int?) {
    val p = path
    p.reset()
    p.moveTo(x, y - h)
    p.cubicTo(x + w, y - h * 0.45f, x + w * 0.8f, y, x, y)
    p.cubicTo(x - w * 0.8f, y, x - w, y - h * 0.45f, x, y - h)
    canvas.drawPath(p, fill(col))
    if (inner == null) return
    p.reset()
    p.moveTo(x, y - h * 0.55f)
    p.cubicTo(x + w * 0.45f, y - h * 0.25f, x + w * 0.35f, y, x, y)
    p.cubicTo(x - w * 0.35f, y, x - w * 0.45f, y - h * 0.25f, x, y - h * 0.55f)
    canvas.drawPath(p, fill(inner))
}

private val LILY_STEM = rgb(0x4C7A34)
private val LILY_LEAF = rgb(0x5D8C3E)
private val LILY_PETAL_A = rgb(0xFFFAF0)
private val LILY_PETAL_B = rgb(0xFBF2E0)
private val LILY_EDGE = withAlpha(0xD6BE8C, 0.6f)
private val LILY_HEART = rgb(0xE6B84A)

/** Easter lily with [bloom] 0..1 and a sway offset (mockup lily). */
internal fun ScenePainter.lily(x: Float, y: Float, s: Float, bloom: Float, sway: Float) {
    val c = canvas
    c.save()
    c.translate(x, y)
    path.reset()
    path.moveTo(0f, 0f)
    path.quadTo(sway * 0.4f, -16 * s, sway, -32 * s)
    c.drawPath(path, stroke(LILY_STEM, 1.6f * s))
    ellipse(-5 * s, -10 * s, 2.2f * s, 9 * s, -0.5f, fill(LILY_LEAF))
    ellipse(5 * s, -14 * s, 2 * s, 8 * s, 0.6f, fill(LILY_LEAF))
    if (bloom > 0.01f) {
        c.translate(sway, -32 * s)
        for (i in 0 until 6) {
            val a = (-PI / 2).toFloat() + (i - 2.5f) * 0.42f * (0.55f + 0.45f * bloom)
            c.save()
            rotate(a + (PI / 2).toFloat())
            ellipse(0f, -6 * s * bloom, 2.4f * s, 7 * s * bloom, 0f, fill(if (i % 2 == 1) LILY_PETAL_A else LILY_PETAL_B))
            ellipse(0f, -6 * s * bloom, 2.4f * s, 7 * s * bloom, 0f, stroke(LILY_EDGE, 0.5f))
            c.restore()
        }
        circle(0f, -3 * s * bloom, 1.3f * s, LILY_HEART)
    }
    c.restore()
}

internal class Petal(
    val x: Float, val y0: Float, val sp: Float, val dr: Float,
    val ph: Float, val rot: Float, val vr: Float, val sz: Float,
)

internal fun makePetals(r: SceneRng, n: Int): Array<Petal> = Array(n) {
    Petal(
        r.next() * SCENE_W, r.next() * SCENE_H, 18 + r.next() * 22, 10 + r.next() * 14,
        r.next() * 6.28f, r.next() * 6.28f, 0.6f + r.next() * 1.6f, 0.7f + r.next() * 0.7f,
    )
}

private const val PETAL_COLOR = 0xFFFAEE

internal fun ScenePainter.drawPetals(list: Array<Petal>, t: Float, alpha: Float) {
    if (alpha <= 0f) return
    val paint = fill(withAlpha(PETAL_COLOR, 0.92f * alpha))
    val c = canvas
    for (p in list) {
        val y = (p.y0 + t * p.sp) % (SCENE_H + 30) - 15
        var x = p.x + sin(t * 0.7f + p.ph) * p.dr - (t * 6 % SCENE_W)
        x = ((x % (SCENE_W + 20)) + SCENE_W + 20) % (SCENE_W + 20) - 10
        c.save()
        c.translate(x, y)
        rotate(p.rot + t * p.vr)
        c.scale(cos(t * p.vr * 1.7f + p.ph), 1f)
        ellipse(0f, 0f, 2.6f * p.sz, 4.2f * p.sz, 0f, paint)
        c.restore()
    }
}

/** Gull-wing bird stroke (mockup bird). */
internal fun ScenePainter.bird(x: Float, y: Float, s: Float, t: Float, ph: Float, col: Int) {
    val f = sin(t * 9 + ph) * 3.2f * s
    path.reset()
    path.moveTo(x - 6 * s, y - f)
    path.quadTo(x - 2.5f * s, y - 2 * s, x, y)
    path.quadTo(x + 2.5f * s, y - 2 * s, x + 6 * s, y - f)
    canvas.drawPath(path, stroke(col, 1.2f * s))
}

/** Options for [robeFigure] (mockup robeFigure opts). */
internal class RobeStyle(
    val robe: Int,
    val mantle: Int,
    val light: Int? = null,
    val staff: Boolean = false,
    val skin: Int = rgb(0x7A5038),
    val hood: Int? = null,
)

private val STAFF_COLOR = rgb(0x3A2618)

/** Robed, hooded figure standing at x,y (feet). [arm] raises an arm 0..1, [tilt] tilts the head. */
internal fun ScenePainter.robeFigure(x: Float, y: Float, s: Float, st: RobeStyle, arm: Float = 0f, tilt: Float = 0f) {
    val c = canvas
    c.save()
    c.translate(x, y)
    c.scale(s, s)
    quad(-5f, -17f, 5f, -17f, 7.5f, 0f, -7.5f, 0f, st.robe)
    quad(-5.5f, -17f, 1f, -17f, -2f, 0f, -7.5f, 0f, st.mantle)
    st.light?.let { quad(-5f, -17f, -3.6f, -17f, -6f, 0f, -7.5f, 0f, it) }
    if (arm != 0f) {
        path.reset()
        path.moveTo(3.5f, -14f)
        path.lineTo(7f, -18 - arm * 7)
        c.drawPath(path, stroke(st.robe, 2.2f, round = true))
    }
    if (st.staff) {
        path.reset()
        path.moveTo(6.5f, 1f)
        path.lineTo(8.5f, -26f)
        c.drawPath(path, stroke(STAFF_COLOR, 0.9f))
    }
    c.translate(0f, -17f)
    rotate(tilt)
    circle(0f, -3.6f, 3.2f, st.skin)
    path.reset()
    path.moveTo(-3.8f, -2f)
    path.quadTo(-4.4f, -8f, 0f, -8.2f)
    path.quadTo(4.4f, -8f, 3.8f, -2f)
    path.lineTo(3.4f, 0.5f)
    path.lineTo(-3.4f, 0.5f)
    path.close()
    c.drawPath(path, fill(st.hood ?: st.mantle))
    c.restore()
}

/** Filled quadrilateral helper. */
internal fun ScenePainter.quad(
    x0: Float, y0: Float, x1: Float, y1: Float,
    x2: Float, y2: Float, x3: Float, y3: Float, color: Int,
) {
    path.reset()
    path.moveTo(x0, y0)
    path.lineTo(x1, y1)
    path.lineTo(x2, y2)
    path.lineTo(x3, y3)
    path.close()
    canvas.drawPath(path, fill(color))
}
