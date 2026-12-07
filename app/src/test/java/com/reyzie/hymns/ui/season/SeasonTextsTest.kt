package com.reyzie.hymns.ui.season

import com.reyzie.hymns.ui.season.scene.SeasonSceneKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SeasonTextsTest {

    private fun on(y: Int, m: Int, d: Int) = requireNotNull(LiturgicalCalendar.seasonOn(LocalDate.of(y, m, d)))

    @Test
    fun `lent shows the day count and the wilderness`() {
        val p = SeasonTexts.present(on(2027, 2, 23))
        assertEquals(SeasonSceneKind.ROAD, p.scene)
        assertEquals("Day 12 of 40", p.chip)
        assertEquals("The wilderness", p.title)
    }

    @Test
    fun `laetare sunday rejoices`() {
        val p = SeasonTexts.present(on(2027, 3, 7))
        assertEquals("Laetare Sunday", p.chip)
        assertEquals("Rejoice", p.title)
    }

    @Test
    fun `palm sunday and maundy thursday have their own words`() {
        assertEquals("Hosanna", SeasonTexts.present(on(2027, 3, 21)).title)
        assertEquals("Maundy Thursday", SeasonTexts.present(on(2027, 3, 25)).chip)
    }

    @Test
    fun `easter day shows the sealed tomb until the intro flips`() {
        val day = on(2027, 3, 28)
        val before = SeasonTexts.present(day, introDone = false)
        val after = SeasonTexts.present(day, introDone = true)
        assertEquals("The stone is sealed", before.title)
        assertEquals("He is risen", after.title)
        assertEquals(SeasonPanelLook.LIGHT, after.panel)
        assertNotNull(after.introKey)
        assertEquals(before.introKey, after.introKey)
    }

    @Test
    fun `eastertide moves from emmaus to galilee after day 21`() {
        assertEquals(SeasonSceneKind.EMMAUS, SeasonTexts.present(on(2027, 4, 17)).scene)
        val galilee = SeasonTexts.present(on(2027, 4, 22))
        assertEquals(SeasonSceneKind.GALILEE, galilee.scene)
        assertEquals("John 21:12 · Ascension in 14 days", galilee.sub)
    }

    @Test
    fun `ascension intro only on ascension day`() {
        assertNotNull(SeasonTexts.present(on(2027, 5, 6)).introKey)
        assertEquals("He was taken up", SeasonTexts.present(on(2027, 5, 6), introDone = false).title)
        val later = SeasonTexts.present(on(2027, 5, 10), introDone = false)
        assertNull(later.introKey)
        assertEquals("He ascended", later.title)
        assertEquals("Acts 1:11 · Pentecost in 6 days", later.sub)
    }
}
