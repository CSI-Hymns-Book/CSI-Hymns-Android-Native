package com.reyzie.hymns.ui.season.scene

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow

/*
 * Pure maths shared by every season scene: the logical canvas size, easing curves,
 * a deterministic xorshift RNG and value noise with fBm. Ported 1:1 from the approved
 * HTML mockup so the procedural shapes (ridges, clouds, rock) come out identical.
 * No Android imports here so it can be unit tested on the JVM.
 */

/** Logical scene width; every scene draws in a fixed [SCENE_W] x [SCENE_H] space. */
internal const val SCENE_W = 300f

/** Logical scene height. */
internal const val SCENE_H = 360f

internal const val TWO_PI = 6.2831855f

internal fun clamp01(x: Float): Float = if (x < 0f) 0f else if (x > 1f) 1f else x

internal fun clampTo(x: Float, lo: Float, hi: Float): Float = if (x < lo) lo else if (x > hi) hi else x

/** Normalised position of [p] inside [a, b], clamped to 0..1. */
internal fun seg(p: Float, a: Float, b: Float): Float = clamp01((p - a) / (b - a))

/** Smoothstep. */
internal fun sm(t: Float): Float = t * t * (3f - 2f * t)

/** Ease out cubic. */
internal fun eo(t: Float): Float = 1f - (1f - t).pow(3)

/** Ease in cubic. */
internal fun ei(t: Float): Float = t * t * t

/** Ease in-out cubic. */
internal fun eio(t: Float): Float =
    if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f

/** Gaussian bump centred on [c] with width [w]. */
internal fun bell(p: Float, c: Float, w: Float): Float = exp(-((p - c) * (p - c)) / (2f * w * w))

internal fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/** Deterministic xorshift32 generator, identical to the mockup's `rng(seed)`. */
internal class SceneRng(seed: Int) {
    private var s: Int = if (seed == 0) 1 else seed

    /** Next value in [0, 1). */
    fun next(): Float {
        s = s xor (s shl 13)
        s = s xor (s ushr 17)
        s = s xor (s shl 5)
        return ((s.toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0).toFloat()
    }
}

/** 2D value noise with smooth interpolation and fBm, identical to the mockup's `Noise(seed)`. */
internal class SceneNoise(seed: Int) {
    private val perm = IntArray(PERM_SIZE * 2)
    private val values = FloatArray(PERM_SIZE)

    init {
        val r = SceneRng(seed * 7919 + 13)
        for (i in 0 until PERM_SIZE) {
            perm[i] = i
            values[i] = r.next()
        }
        for (i in PERM_SIZE - 1 downTo 1) {
            val j = (r.next() * (i + 1)).toInt()
            val tmp = perm[i]
            perm[i] = perm[j]
            perm[j] = tmp
        }
        for (i in 0 until PERM_SIZE) perm[i + PERM_SIZE] = perm[i]
    }

    private fun hash(a: Int, b: Int): Float = values[perm[(perm[a and 255] + b) and 255]]

    /** Single octave value noise in [0, 1]. */
    fun n(x: Float, y: Float): Float {
        val xf0 = floor(x)
        val yf0 = floor(y)
        val xi = xf0.toInt()
        val yi = yf0.toInt()
        val xf = x - xf0
        val yf = y - yf0
        val u = xf * xf * (3f - 2f * xf)
        val w = yf * yf * (3f - 2f * yf)
        val a = hash(xi, yi)
        val b = hash(xi + 1, yi)
        val c = hash(xi, yi + 1)
        val d = hash(xi + 1, yi + 1)
        return a + (b - a) * u + (c - a) * w + (a - b - c + d) * u * w
    }

    /** Fractal sum of [octaves] noise layers, normalised to [0, 1]. */
    fun fbm(x: Float, y: Float, octaves: Int = 5): Float {
        var sum = 0f
        var amp = 0.5f
        var freq = 1f
        var total = 0f
        for (k in 0 until octaves) {
            sum += amp * n(x * freq, y * freq)
            total += amp
            amp *= 0.5f
            freq *= FBM_LACUNARITY
        }
        return sum / total
    }

    private companion object {
        const val PERM_SIZE = 256
        const val FBM_LACUNARITY = 2.03f
    }
}

/** Ridge line sampled every 3 units across the scene: x, y pairs packed in one array. */
internal fun ridgePoints(noise: SceneNoise, base: Float, amp: Float, freq: Float, off: Float): FloatArray {
    val count = ((SCENE_W + 12f) / 3f).toInt() + 1
    val out = FloatArray(count * 2)
    for (i in 0 until count) {
        val x = -6f + i * 3f
        out[i * 2] = x
        out[i * 2 + 1] = base - noise.fbm(x * freq + off, off * 0.7f, 4) * amp
    }
    return out
}

/** Points from a function y(x) every [step] units between [x0] and [x1] inclusive. */
internal inline fun samplePoints(x0: Float, x1: Float, step: Float, y: (Float) -> Float): FloatArray {
    val count = ((x1 - x0) / step).toInt() + 1
    val out = FloatArray(count * 2)
    for (i in 0 until count) {
        val x = x0 + i * step
        out[i * 2] = x
        out[i * 2 + 1] = y(x)
    }
    return out
}

/** Linear interpolation of y on a packed x,y polyline sorted by x. */
internal fun yAt(pts: FloatArray, x: Float): Float {
    var i = 2
    while (i < pts.size) {
        if (pts[i] >= x) {
            val ax = pts[i - 2]
            val ay = pts[i - 1]
            val t = (x - ax) / (pts[i] - ax)
            return ay + (pts[i + 1] - ay) * t
        }
        i += 2
    }
    return pts[pts.size - 1]
}

/* ---------------- colours (packed ARGB ints) ---------------- */

/** Opaque colour from 0xRRGGBB. */
internal fun rgb(hex: Int): Int = (0xFF shl 24) or (hex and 0xFFFFFF)

internal fun colorR(c: Int): Int = (c shr 16) and 0xFF
internal fun colorG(c: Int): Int = (c shr 8) and 0xFF
internal fun colorB(c: Int): Int = c and 0xFF

/** Same colour with alpha [a] in 0..1. */
internal fun withAlpha(c: Int, a: Float): Int = ((clamp01(a) * 255f + 0.5f).toInt() shl 24) or (c and 0xFFFFFF)

/** Per channel mix of two opaque colours, like the mockup's `mix`. */
internal fun mixColor(a: Int, b: Int, t: Float): Int {
    val r = (colorR(a) + (colorR(b) - colorR(a)) * t).toInt()
    val g = (colorG(a) + (colorG(b) - colorG(a)) * t).toInt()
    val bl = (colorB(a) + (colorB(b) - colorB(a)) * t).toInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
}

/** Mix to RGBA with alpha in one go (rgba(mix(a,b,t), alpha)). */
internal fun mixAlpha(a: Int, b: Int, t: Float, alpha: Float): Int = withAlpha(mixColor(a, b, t), alpha)
