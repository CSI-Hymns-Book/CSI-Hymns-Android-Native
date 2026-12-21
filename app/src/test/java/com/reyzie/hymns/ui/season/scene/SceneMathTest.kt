package com.reyzie.hymns.ui.season.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneMathTest {

    @Test
    fun `rng with same seed yields same sequence in 0 to 1`() {
        val a = SceneRng(23)
        val b = SceneRng(23)
        repeat(1000) {
            val x = a.next()
            assertEquals(x, b.next(), 0f)
            assertTrue(x >= 0f && x < 1f)
        }
    }

    @Test
    fun `rng matches the mockup xorshift for seed 1`() {
        // JS: s=1; s^=s<<13 -> 8193; s^=s>>>17 -> 8193; s^=s<<5 -> 270369; 270369 / 2^32
        assertEquals(270369.0 / 4294967296.0, SceneRng(1).next().toDouble(), 1e-9)
    }

    @Test
    fun `noise is deterministic per seed and differs between seeds`() {
        val n1 = SceneNoise(11)
        val n2 = SceneNoise(11)
        val other = SceneNoise(12)
        for (i in 0 until 50) {
            val x = i * 0.37f
            val y = i * 0.11f + 3f
            assertEquals(n1.fbm(x, y), n2.fbm(x, y), 0f)
        }
        assertNotEquals(n1.fbm(1.3f, 2.7f), other.fbm(1.3f, 2.7f))
    }

    @Test
    fun `noise and fbm stay within 0 to 1`() {
        val n = SceneNoise(31)
        for (i in -200 until 200) {
            val v = n.n(i * 0.173f, i * -0.29f)
            val f = n.fbm(i * 0.05f, i * 0.07f, 5)
            assertTrue(v in 0f..1f)
            assertTrue(f in 0f..1f)
        }
    }

    @Test
    fun `noise equals lattice values at integer points`() {
        val n = SceneNoise(4)
        val a = n.n(3f, 5f)
        val near = n.n(3.0001f, 5.0001f)
        assertEquals(a, near, 1e-3f)
    }

    @Test
    fun `easing curves map 0 to 0 and 1 to 1 and stay in range`() {
        val curves = listOf<(Float) -> Float>(::sm, ::eo, ::ei, ::eio)
        for (f in curves) {
            assertEquals(0f, f(0f), 1e-6f)
            assertEquals(1f, f(1f), 1e-6f)
            for (i in 0..100) assertTrue(f(i / 100f) in -1e-6f..1.000001f)
        }
        assertEquals(0.5f, eio(0.5f), 1e-6f)
    }

    @Test
    fun `seg clamps and bell peaks at centre`() {
        assertEquals(0f, seg(-5f, 1f, 3f), 0f)
        assertEquals(0.5f, seg(2f, 1f, 3f), 1e-6f)
        assertEquals(1f, seg(99f, 1f, 3f), 0f)
        assertEquals(1f, bell(1.3f, 1.3f, 0.25f), 1e-6f)
        assertTrue(bell(2f, 1.3f, 0.25f) < 0.1f)
    }

    @Test
    fun `mixColor interpolates channels`() {
        val c = mixColor(rgb(0x000000), rgb(0xFF8040), 0.5f)
        assertEquals(127, colorR(c))
        assertEquals(64, colorG(c))
        assertEquals(32, colorB(c))
        assertEquals(0x80, (withAlpha(0xFFFFFF, 0.5f) ushr 24) and 0xFF)
    }

    @Test
    fun `yAt interpolates packed polyline`() {
        val pts = floatArrayOf(0f, 0f, 10f, 10f, 20f, 0f)
        assertEquals(5f, yAt(pts, 5f), 1e-6f)
        assertEquals(5f, yAt(pts, 15f), 1e-6f)
    }

    @Test
    fun `band crop window is clamped to the scene`() {
        assertEquals(0f, bandTop(20f, 100f), 0f)
        assertEquals(SCENE_H - 100f, bandTop(350f, 100f), 0f)
        assertEquals(146f, bandTop(196f, 100f), 0f)
    }

    @Test
    fun `tomb intro flips at 2_4 s and settles at 4_2 s`() {
        val clock = SceneClock(TOMB_TIMING, IntroPhase.PLAYING)
        var nanos = 0L
        clock.frame(nanos)
        while (clock.progress < 2.3f) { nanos += 16_000_000; clock.frame(nanos) }
        assertFalse(clock.flipped)
        assertTrue(clock.fullRate)
        repeat(20) { nanos += 16_000_000; clock.frame(nanos) }
        assertTrue(clock.flipped)
        repeat(200) { nanos += 16_000_000; clock.frame(nanos) }
        assertEquals(IntroPhase.SETTLED, clock.phase)
        assertEquals(SETTLED_PROGRESS, clock.progress, 0f)
    }

    @Test
    fun `skip settles intro and long pauses do not jump progress`() {
        val clock = SceneClock(ASCENSION_TIMING, IntroPhase.PLAYING)
        clock.frame(0L)
        clock.frame(60_000_000_000L)
        assertTrue(clock.progress <= 0.25f)
        clock.skip()
        assertTrue(clock.flipped)
        assertEquals(SETTLED_PROGRESS, clock.progress, 0f)
    }

    @Test
    fun `start phase follows hero parameters`() {
        assertEquals(IntroPhase.NONE, startPhaseFor(SeasonSceneKind.ROAD, intro = true, settled = false, animate = true))
        assertEquals(IntroPhase.BEFORE, startPhaseFor(SeasonSceneKind.TOMB, intro = false, settled = false, animate = true))
        assertEquals(IntroPhase.PLAYING, startPhaseFor(SeasonSceneKind.TOMB, intro = true, settled = false, animate = true))
        assertEquals(IntroPhase.SETTLED, startPhaseFor(SeasonSceneKind.ASCENSION, intro = true, settled = false, animate = false))
        assertEquals(IntroPhase.SETTLED, startPhaseFor(SeasonSceneKind.ASCENSION, intro = false, settled = true, animate = true))
    }

    @Test
    fun `replay runs a settled intro again from the start`() {
        val clock = SceneClock(TOMB_TIMING, IntroPhase.SETTLED)
        clock.replay()
        assertEquals(IntroPhase.PLAYING, clock.phase)
        assertEquals(0f, clock.progress, 0f)
        assertEquals(false, clock.flipped)
    }

    @Test
    fun `replay does nothing for a scene without an intro`() {
        val clock = SceneClock(null, IntroPhase.PLAYING)
        clock.replay()
        assertEquals(IntroPhase.NONE, clock.phase)
    }
}
