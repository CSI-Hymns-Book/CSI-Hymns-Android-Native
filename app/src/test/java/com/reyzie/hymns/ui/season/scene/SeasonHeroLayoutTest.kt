package com.reyzie.hymns.ui.season.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

/** Same cases as iOS SeasonHeroLayoutTests. */
class SeasonHeroLayoutTest {

    // iPhone 17 Pro Max class: 440 x 956, 62 status bar, 34 home indicator.
    private val width = 440f
    private val topInset = 62f
    private val available = 956f - 34f
    private val eps = 0.001f

    @Test
    fun `hero shows the whole scene below the status bar when the panel fits`() {
        val h = seasonHeroHeight(width, available, topInset, panelHeight = 300f, minimum = 220f)
        assertEquals(topInset + width * 1.2f, h, eps)
    }

    @Test
    fun `hero shrinks so the panel still fits`() {
        val h = seasonHeroHeight(375f, 667f, 20f, panelHeight = 300f, minimum = 220f)
        assertEquals(367f, h, eps)
    }

    @Test
    fun `hero never goes below the minimum`() {
        val h = seasonHeroHeight(375f, 400f, 20f, panelHeight = 300f, minimum = 220f)
        assertEquals(220f, h, eps)
    }

    @Test
    fun `whole scene fits the area below the band without cropping`() {
        val fit = SceneFit(width, topInset + width * 1.2f, topInset)
        assertEquals(width / 300f, fit.scale, 0.0001f)
        assertEquals(0f, fit.dx, 0.0001f)
        assertEquals(topInset, fit.dy, 0.001f)
    }

    @Test
    fun `shorter hero crops only the scene top`() {
        val fit = SceneFit(width, topInset + 400f, topInset)
        assertEquals(width / 300f, fit.scale, 0.0001f)
        assertEquals(0f, fit.dx, 0.0001f)
        assertEquals(topInset + 400f, fit.dy + 360f * fit.scale, 0.001f)
        assertTrue(fit.dy < topInset)
    }

    @Test
    fun `no band keeps the plain cover fit`() {
        val fit = SceneFit(400f, 300f)
        assertEquals(0f, fit.band, 0f)
        assertEquals(max(400f / 300f, 300f / 360f), fit.scale, 0.0001f)
        assertEquals(300f - 360f * fit.scale, fit.dy, 0.001f)
    }

    @Test
    fun `band colour is the top of each scene sky`() {
        assertEquals(rgb(0x3A74B8), sceneTopSky(SeasonSceneKind.ASCENSION, SETTLED_PROGRESS))
        assertEquals(rgb(0x7EA8D6), sceneTopSky(SeasonSceneKind.GARDEN, SETTLED_PROGRESS))
        assertEquals(rgb(0x0E0A1D), sceneTopSky(SeasonSceneKind.ROAD, 0f))
    }

    @Test
    fun `tomb band follows the night to day blend`() {
        assertEquals(rgb(0x05040E), sceneTopSky(SeasonSceneKind.TOMB, BEFORE_PROGRESS))
        assertEquals(rgb(0x7EA8D6), sceneTopSky(SeasonSceneKind.TOMB, SETTLED_PROGRESS))
        val mid = sceneTopSky(SeasonSceneKind.TOMB, 2f)
        assertNotEquals(rgb(0x05040E), mid)
        assertNotEquals(rgb(0x7EA8D6), mid)
    }
}
