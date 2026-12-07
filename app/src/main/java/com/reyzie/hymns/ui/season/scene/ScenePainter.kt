package com.reyzie.hymns.ui.season.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

/*
 * Thin Canvas2D-like layer over android.graphics.Canvas. One instance lives per scene
 * renderer and is reused for every frame: Paint, Path, RectF and Matrix objects are
 * allocated once, glow shaders are cached per colour, so drawing a frame allocates nothing.
 *
 * [alpha] mirrors Canvas2D's globalAlpha (applied per draw, not as a layer) and
 * [additive] mirrors globalCompositeOperation = 'lighter'.
 */
internal class ScenePainter {
    lateinit var canvas: Canvas
    var alpha: Float = 1f
    var additive: Boolean = false

    val path = Path()
    val rect = RectF()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val addMode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    private val glowCache = HashMap<Int, Shader>()
    private val unitGradients = HashMap<Long, Shader>()

    /** Fill paint set to [color] times [alpha]; no shader. */
    fun fill(color: Int): Paint = fillPaint.apply {
        shader = null
        xfermode = if (additive) addMode else null
        this.color = color
        this.alpha = (Color8.alpha(color) * this@ScenePainter.alpha + 0.5f).toInt()
    }

    /** Fill paint using [shader], modulated by [a] and [alpha]. */
    fun fillShader(shader: Shader, a: Float = 1f): Paint = fillPaint.apply {
        this.shader = shader
        xfermode = if (additive) addMode else null
        color = OPAQUE_BLACK
        this.alpha = (clamp01(a * this@ScenePainter.alpha) * 255f + 0.5f).toInt()
    }

    fun stroke(color: Int, width: Float, round: Boolean = false): Paint = strokePaint.apply {
        shader = null
        xfermode = if (additive) addMode else null
        strokeWidth = width
        strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        this.color = color
        this.alpha = (Color8.alpha(color) * this@ScenePainter.alpha + 0.5f).toInt()
    }

    fun rect(x: Float, y: Float, w: Float, h: Float, color: Int) {
        canvas.drawRect(x, y, x + w, y + h, fill(color))
    }

    fun circle(x: Float, y: Float, r: Float, color: Int) {
        canvas.drawCircle(x, y, r, fill(color))
    }

    /** Filled ellipse with radii [rx], [ry] rotated by [rot] radians. */
    fun ellipse(x: Float, y: Float, rx: Float, ry: Float, rot: Float, paint: Paint) {
        val c = canvas
        if (rot != 0f) {
            c.save()
            c.translate(x, y)
            c.rotate(rot * RAD_TO_DEG)
            rect.set(-rx, -ry, rx, ry)
            c.drawOval(rect, paint)
            c.restore()
        } else {
            rect.set(x - rx, y - ry, x + rx, y + ry)
            c.drawOval(rect, paint)
        }
    }

    fun rotate(rad: Float) = canvas.rotate(rad * RAD_TO_DEG)

    /** Radial glow like the mockup's glow(): additive unless [additiveGlow] is false. */
    fun glow(x: Float, y: Float, r: Float, color: Int, a: Float, additiveGlow: Boolean = true) {
        if (a <= 0.001f || r <= 0f) return
        val shader = glowCache.getOrPut(color and 0xFFFFFF) { unitGlowShader(color) }
        val saved = additive
        additive = additiveGlow
        val c = canvas
        c.save()
        c.translate(x, y)
        c.scale(r, r)
        c.drawRect(-1f, -1f, 1f, 1f, fillShader(shader, a))
        c.restore()
        additive = saved
    }

    /**
     * Vertical 0..1 gradient from [top] to [bottom] (both colours with their own alpha),
     * cached per colour pair. Draw it after scaling the canvas so that y 0..1 spans the area.
     */
    fun unitVertical(top: Int, bottom: Int): Shader {
        val key = (top.toLong() shl 32) or (bottom.toLong() and 0xFFFFFFFFL)
        return unitGradients.getOrPut(key) {
            LinearGradient(0f, 0f, 0f, 1f, top, bottom, Shader.TileMode.CLAMP)
        }
    }

    /** Fills the region under a packed x,y polyline down to [bottom] (pathPts + fill). */
    fun fillUnder(pts: FloatArray, bottom: Float, paint: Paint) {
        buildUnder(pts, bottom)
        canvas.drawPath(path, paint)
    }

    fun buildUnder(pts: FloatArray, bottom: Float) {
        val p = path
        p.reset()
        p.moveTo(pts[0], bottom)
        var i = 0
        while (i < pts.size) {
            p.lineTo(pts[i], pts[i + 1])
            i += 2
        }
        p.lineTo(pts[pts.size - 2], bottom)
        p.close()
    }

    /** Polyline stroke through packed points. */
    fun polyline(pts: FloatArray, paint: Paint, dx: Float = 0f) {
        val p = path
        p.reset()
        p.moveTo(pts[0] + dx, pts[1])
        var i = 2
        while (i < pts.size) {
            p.lineTo(pts[i] + dx, pts[i + 1])
            i += 2
        }
        canvas.drawPath(p, paint)
    }

    /** Additive rim light along a ridge, like the mockup's rim(). */
    fun rim(pts: FloatArray, color: Int, a: Float, width: Float = 1f) {
        val saved = additive
        additive = true
        polyline(pts, stroke(withAlpha(color, a), width))
        additive = saved
    }

    /** Draws a bitmap into a logical rectangle with [a] opacity. */
    fun bitmap(bmp: Bitmap, x: Float, y: Float, w: Float, h: Float, a: Float = 1f) {
        if (a <= 0.002f) return
        bitmapPaint.xfermode = if (additive) addMode else null
        bitmapPaint.alpha = (clamp01(a * alpha) * 255f + 0.5f).toInt()
        rect.set(x, y, x + w, y + h)
        canvas.drawBitmap(bmp, null, rect, bitmapPaint)
    }

    /** Horizontally wrapping texture (mockup scrollTex); [logicalW] is the texture's width in scene units. */
    fun scrollTex(tex: Bitmap, logicalW: Float, offset: Float, y: Float, h: Float, a: Float) {
        if (a <= 0.002f) return
        val ox = ((offset % logicalW) + logicalW) % logicalW
        bitmap(tex, -ox, y, logicalW, h, a)
        bitmap(tex, logicalW - ox, y, logicalW, h, a)
    }

    private fun unitGlowShader(color: Int): Shader {
        val rgb = color and 0xFFFFFF
        return RadialGradient(
            0f, 0f, 1f,
            intArrayOf(OPAQUE_BLACK or rgb, (102 shl 24) or rgb, rgb),
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    companion object {
        const val RAD_TO_DEG = 57.29578f
        const val OPAQUE_BLACK = -0x1000000
    }
}

/** Alpha channel helper without pulling in android.graphics.Color (keeps JVM tests simple). */
internal object Color8 {
    fun alpha(c: Int): Int = (c ushr 24) and 0xFF
}

/** Vertical linear gradient across [y0]..[y1] with colour [stops] at [positions]. */
internal fun vGradient(y0: Float, y1: Float, stops: IntArray, positions: FloatArray): Shader =
    LinearGradient(0f, y0, 0f, y1, stops, positions, Shader.TileMode.CLAMP)

/**
 * The mockup's finish(): a radial vignette plus animated film grain (overlay blend).
 * Shaders and matrix are built once per scene.
 */
internal class SceneFinish(grain: Bitmap, vig: Float, private val grainA: Float, vc: Int) {
    private val vignette: Shader = RadialGradient(
        SCENE_W / 2f, SCENE_H * 0.48f, SCENE_H * 0.82f,
        intArrayOf(vc and 0xFFFFFF, vc and 0xFFFFFF, withAlpha(vc, vig)),
        floatArrayOf(0f, 0.28f / 0.82f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val grainShader = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    private val grainPaint = Paint().apply {
        shader = grainShader
        xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
    }
    private val vigPaint = Paint().apply { shader = vignette }
    private val matrix = Matrix()

    fun draw(canvas: Canvas, t: Float, a: Float = 1f) {
        if (a <= 0.002f) return
        vigPaint.alpha = (clamp01(a) * 255f).toInt()
        canvas.drawRect(0f, 0f, SCENE_W, SCENE_H, vigPaint)
        val ox = ((t * 157f).toInt() % GRAIN_SIZE).toFloat()
        val oy = ((t * 91f).toInt() % GRAIN_SIZE).toFloat()
        matrix.setTranslate(-ox, -oy)
        grainShader.setLocalMatrix(matrix)
        grainPaint.alpha = (clamp01(grainA * a) * 255f).toInt()
        canvas.drawRect(0f, 0f, SCENE_W, SCENE_H, grainPaint)
    }

    companion object {
        const val GRAIN_SIZE = 128
    }
}
