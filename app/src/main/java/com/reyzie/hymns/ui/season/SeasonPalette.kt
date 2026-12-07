package com.reyzie.hymns.ui.season

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/** The six tokens of one season look (from the approved mockup). */
data class SeasonTones(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val line: Color,
)

/** A season's inner-screen colours in both light and dark. */
data class SeasonPalette(val light: SeasonTones, val dark: SeasonTones) {
    fun tones(dark: Boolean): SeasonTones = if (dark) this.dark else light
}

private val LentPalette = SeasonPalette(
    dark = SeasonTones(
        background = Color(0xFF1B1420), surface = Color(0xFF261C2C), ink = Color(0xFFF2E6EE),
        muted = Color(0xFFB9A6B8), accent = Color(0xFFE8A86E), line = Color(0xFF3A2C40),
    ),
    light = SeasonTones(
        background = Color(0xFFF6F0F4), surface = Color(0xFFFFFFFF), ink = Color(0xFF2A1F2E),
        muted = Color(0xFF6F5F70), accent = Color(0xFF9A5A1E), line = Color(0xFFE6DBE3),
    ),
)

private val FridayPalette = SeasonPalette(
    dark = SeasonTones(
        background = Color(0xFF0F0B0E), surface = Color(0xFF1A1317), ink = Color(0xFFECE2E4),
        muted = Color(0xFFA38E94), accent = Color(0xFFD0564C), line = Color(0xFF2C2026),
    ),
    light = SeasonTones(
        background = Color(0xFFF5EFEF), surface = Color(0xFFFFFFFF), ink = Color(0xFF2A1A1E),
        muted = Color(0xFF7A6468), accent = Color(0xFFA83A32), line = Color(0xFFE8DCDC),
    ),
)

private val EasterPalette = SeasonPalette(
    light = SeasonTones(
        background = Color(0xFFFBF7EF), surface = Color(0xFFFFFFFF), ink = Color(0xFF2A2230),
        muted = Color(0xFF7B6F80), accent = Color(0xFFA87A1C), line = Color(0xFFEEE2C8),
    ),
    dark = SeasonTones(
        background = Color(0xFF1A1612), surface = Color(0xFF241F19), ink = Color(0xFFF4ECDC),
        muted = Color(0xFFB6AA96), accent = Color(0xFFE2B24E), line = Color(0xFF3A3226),
    ),
)

private val TidePalette = SeasonPalette(
    light = SeasonTones(
        background = Color(0xFFF5F3EE), surface = Color(0xFFFFFFFF), ink = Color(0xFF22262D),
        muted = Color(0xFF6E7480), accent = Color(0xFF3B6488), line = Color(0xFFE2DDD0),
    ),
    dark = SeasonTones(
        background = Color(0xFF11161C), surface = Color(0xFF1A212A), ink = Color(0xFFE6EBF1),
        muted = Color(0xFF98A4B2), accent = Color(0xFF86B2D8), line = Color(0xFF2A3440),
    ),
)

private val AscensionPalette = SeasonPalette(
    light = SeasonTones(
        background = Color(0xFFF4F8FC), surface = Color(0xFFFFFFFF), ink = Color(0xFF1D2836),
        muted = Color(0xFF66768A), accent = Color(0xFF2D6AA6), line = Color(0xFFDCE8F4),
    ),
    dark = SeasonTones(
        background = Color(0xFF0F1622), surface = Color(0xFF172133), ink = Color(0xFFE8EEF6),
        muted = Color(0xFF94A3B8), accent = Color(0xFF8CBCEC), line = Color(0xFF26344A),
    ),
)

fun seasonPalette(season: LiturgicalSeason): SeasonPalette = when (season) {
    LiturgicalSeason.LENT, LiturgicalSeason.HOLY_WEEK, LiturgicalSeason.HOLY_SATURDAY -> LentPalette
    LiturgicalSeason.GOOD_FRIDAY -> FridayPalette
    LiturgicalSeason.EASTER_WEEK -> EasterPalette
    LiturgicalSeason.EASTERTIDE -> TidePalette
    LiturgicalSeason.ASCENSION -> AscensionPalette
}

private const val CONTAINER_TINT = 0.18f
private const val VARIANT_TINT = 0.06f

private fun Color.readableOn(): Color = if (luminance() > 0.45f) Color(0xFF15110F) else Color.White

/** Material colour scheme built from the season tones, so every screen recolours. */
fun SeasonTones.toColorScheme(dark: Boolean): ColorScheme {
    val container = accent.copy(alpha = CONTAINER_TINT).compositeOver(surface)
    val variant = accent.copy(alpha = VARIANT_TINT).compositeOver(line.copy(alpha = 0.5f).compositeOver(surface))
    return if (dark) {
        darkColorScheme(
            primary = accent, onPrimary = accent.readableOn(),
            primaryContainer = container, onPrimaryContainer = ink,
            secondary = muted, onSecondary = background,
            secondaryContainer = variant, onSecondaryContainer = ink,
            tertiary = accent, onTertiary = accent.readableOn(),
            tertiaryContainer = container, onTertiaryContainer = ink,
            background = background, onBackground = ink,
            surface = surface, onSurface = ink,
            surfaceVariant = variant, onSurfaceVariant = muted,
            outline = muted, outlineVariant = line,
        )
    } else {
        lightColorScheme(
            primary = accent, onPrimary = accent.readableOn(),
            primaryContainer = container, onPrimaryContainer = ink,
            secondary = muted, onSecondary = Color.White,
            secondaryContainer = variant, onSecondaryContainer = ink,
            tertiary = accent, onTertiary = accent.readableOn(),
            tertiaryContainer = container, onTertiaryContainer = ink,
            background = background, onBackground = ink,
            surface = background, onSurface = ink,
            surfaceVariant = variant, onSurfaceVariant = muted,
            outline = muted, outlineVariant = line,
        )
    }
}
