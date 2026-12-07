package com.reyzie.hymns.ui.season

import androidx.compose.ui.graphics.Color
import com.reyzie.hymns.ui.season.home.SeasonPanelColors
import com.reyzie.hymns.ui.season.home.colors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SeasonPaletteTest {

    private fun tones(vararg hex: Long) = SeasonTones(
        Color(hex[0]), Color(hex[1]), Color(hex[2]), Color(hex[3]), Color(hex[4]), Color(hex[5]),
    )

    // background, surface, ink, muted, accent, line
    private val lentDark = tones(0xFF1B1420, 0xFF261C2C, 0xFFF2E6EE, 0xFFB9A6B8, 0xFFE8A86E, 0xFF3A2C40)
    private val lentLight = tones(0xFFF6F0F4, 0xFFFFFFFF, 0xFF2A1F2E, 0xFF6F5F70, 0xFF9A5A1E, 0xFFE6DBE3)
    private val fridayDark = tones(0xFF0F0B0E, 0xFF1A1317, 0xFFECE2E4, 0xFFA38E94, 0xFFD0564C, 0xFF2C2026)
    private val fridayLight = tones(0xFFF5EFEF, 0xFFFFFFFF, 0xFF2A1A1E, 0xFF7A6468, 0xFFA83A32, 0xFFE8DCDC)
    private val easterLight = tones(0xFFFBF7EF, 0xFFFFFFFF, 0xFF2A2230, 0xFF7B6F80, 0xFFA87A1C, 0xFFEEE2C8)
    private val easterDark = tones(0xFF1A1612, 0xFF241F19, 0xFFF4ECDC, 0xFFB6AA96, 0xFFE2B24E, 0xFF3A3226)
    private val tideLight = tones(0xFFF5F3EE, 0xFFFFFFFF, 0xFF22262D, 0xFF6E7480, 0xFF3B6488, 0xFFE2DDD0)
    private val tideDark = tones(0xFF11161C, 0xFF1A212A, 0xFFE6EBF1, 0xFF98A4B2, 0xFF86B2D8, 0xFF2A3440)
    private val ascLight = tones(0xFFF4F8FC, 0xFFFFFFFF, 0xFF1D2836, 0xFF66768A, 0xFF2D6AA6, 0xFFDCE8F4)
    private val ascDark = tones(0xFF0F1622, 0xFF172133, 0xFFE8EEF6, 0xFF94A3B8, 0xFF8CBCEC, 0xFF26344A)

    @Test
    fun `every season maps to its light and dark tones`() {
        val expected = mapOf(
            LiturgicalSeason.LENT to (lentLight to lentDark),
            LiturgicalSeason.HOLY_WEEK to (lentLight to lentDark),
            LiturgicalSeason.GOOD_FRIDAY to (fridayLight to fridayDark),
            LiturgicalSeason.HOLY_SATURDAY to (lentLight to lentDark),
            LiturgicalSeason.EASTER_WEEK to (easterLight to easterDark),
            LiturgicalSeason.EASTERTIDE to (tideLight to tideDark),
            LiturgicalSeason.ASCENSION to (ascLight to ascDark),
        )
        expected.forEach { (season, pair) ->
            assertEquals("$season light", pair.first, seasonPalette(season).tones(dark = false))
            assertEquals("$season dark", pair.second, seasonPalette(season).tones(dark = true))
        }
    }

    @Test
    fun `lent holy week and holy saturday share one palette`() {
        assertSame(seasonPalette(LiturgicalSeason.LENT), seasonPalette(LiturgicalSeason.HOLY_WEEK))
        assertSame(seasonPalette(LiturgicalSeason.LENT), seasonPalette(LiturgicalSeason.HOLY_SATURDAY))
    }

    @Test
    fun `colour scheme roles come from the tones`() {
        for (season in LiturgicalSeason.entries) {
            for (dark in listOf(false, true)) {
                val t = seasonPalette(season).tones(dark)
                val scheme = t.toColorScheme(dark)
                assertEquals(t.accent, scheme.primary)
                assertEquals(t.accent, scheme.tertiary)
                assertEquals(t.muted, scheme.secondary)
                assertEquals(t.background, scheme.background)
                assertEquals(t.ink, scheme.onBackground)
                assertEquals(t.ink, scheme.onSurface)
                assertEquals(t.muted, scheme.onSurfaceVariant)
                assertEquals(t.muted, scheme.outline)
                assertEquals(t.line, scheme.outlineVariant)
                // Light mode paints surfaces with the background tone; dark mode uses the surface tone.
                assertEquals(if (dark) t.surface else t.background, scheme.surface)
                assertEquals(if (dark) t.background else Color.White, scheme.onSecondary)
            }
        }
    }

    @Test
    fun `text on the accent is dark ink only on bright accents`() {
        val ink = Color(0xFF15110F)
        val expected = mapOf(
            lentLight to Color.White, lentDark to ink,
            fridayLight to Color.White, fridayDark to Color.White,
            easterLight to Color.White, easterDark to ink,
            tideLight to Color.White, tideDark to Color.White,
            ascLight to Color.White, ascDark to ink,
        )
        expected.forEach { (t, on) ->
            val dark = t.background.red < 0.5f
            assertEquals("${t.accent}", on, t.toColorScheme(dark).onPrimary)
        }
    }

    @Test
    fun `home panel colours per look`() {
        assertEquals(
            SeasonPanelColors(Color(0xFF141017), Color(0xFFECE4EF), Color(0x09FFFFFF), Color(0x12FFFFFF), Color(0x2BA07AB5), Color(0xFFDCC2E8)),
            SeasonPanelLook.DARK.colors(),
        )
        assertEquals(
            SeasonPanelColors(Color(0xFFFBF7EF), Color(0xFF2A2230), Color.White, Color(0xFFEEE2C8), Color(0xFFF6E8C8), Color(0xFF946510)),
            SeasonPanelLook.LIGHT.colors(),
        )
        assertEquals(
            SeasonPanelColors(Color(0xFF1D1420), Color(0xFFF3E6E0), Color(0x0AFFFFFF), Color(0x12FFFFFF), Color(0x26F0A07A), Color(0xFFF6C4A2)),
            SeasonPanelLook.DUSK.colors(),
        )
        assertEquals(
            SeasonPanelColors(Color(0xFFF4F8FC), Color(0xFF1D2836), Color.White, Color(0xFFDCE8F4), Color(0xFFE1EEFA), Color(0xFF2D6AA6)),
            SeasonPanelLook.SKY.colors(),
        )
        assertEquals(
            SeasonPanelColors(Color(0xFFF5F3EE), Color(0xFF22262D), Color.White, Color(0xFFE4DFD2), Color(0xFFE3EBF2), Color(0xFF3B6488)),
            SeasonPanelLook.SEA.colors(),
        )
    }
}
