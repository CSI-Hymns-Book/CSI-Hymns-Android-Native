package com.reyzie.hymns.ui.season.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Same cases as iOS SeasonHeroLayoutTests. */
class SeasonHeroLayoutTest {

    // iPhone 17 Pro Max class: 440 x 956, 62 status bar, 34 home indicator.
    private val width = 440f
    private val topInset = 62f
    private val available = 956f - 34f
    private val clearance = SceneFit.CLEARANCE_DP
    private val eps = 0.001f

    @Test
    fun `hero is a little shorter than the scene when the panel fits`() {
        val h = seasonHeroHeight(width, available, panelHeight = 300f, minimum = 220f)
        assertEquals(width * 1.08f, h, eps)
    }

    @Test
    fun `hero shrinks so the panel still fits`() {
        val h = seasonHeroHeight(375f, 667f, panelHeight = 300f, minimum = 220f)
        assertEquals(367f, h, eps)
    }

    @Test
    fun `hero never goes below the minimum`() {
        val h = seasonHeroHeight(375f, 400f, panelHeight = 300f, minimum = 220f)
        assertEquals(220f, h, eps)
    }

    @Test
    fun `full height hero shows the whole scene from the screen top`() {
        val fit = SceneFit(width, width * 1.2f, topInset)
        assertEquals(width / 300f, fit.scale, 0.0001f)
        assertEquals(0f, fit.dx, 0.0001f)
        assertEquals(0f, fit.dy, eps)
    }

    @Test
    fun `shorter hero without a keep line crops the top`() {
        val fit = SceneFit(375f, 367f, 20f)
        assertEquals(1.25f, fit.scale, 0.0001f)
        assertEquals(-83f, fit.dy, eps)
    }

    @Test
    fun `keep line moves the scene below the status bar and crops the bottom`() {
        val fit = SceneFit(375f, 367f, 20f, keepTop = 80f, clearance = clearance)
        assertEquals(20f + clearance, fit.dy + 80f * fit.scale, eps)
        assertTrue(fit.dy + 360f * fit.scale >= 367f)
    }

    @Test
    fun `keep line already clear leaves the fit alone`() {
        val fit = SceneFit(width, width * 1.2f, topInset, keepTop = 80f, clearance = clearance)
        assertEquals(0f, fit.dy, eps)
        assertTrue(fit.dy + 80f * fit.scale > topInset + clearance)
    }

    @Test
    fun `keep line never uncovers the top`() {
        val fit = SceneFit(300f, 360f, 200f, keepTop = 80f, clearance = clearance)
        assertEquals(0f, fit.dy, eps)
    }

    @Test
    fun `no safe top ignores the keep line`() {
        val fit = SceneFit(375f, 367f, 0f, keepTop = 80f, clearance = clearance)
        assertEquals(-83f, fit.dy, eps)
    }
}
