package com.reyzie.hymns.ui.season.home

import androidx.compose.ui.graphics.Color
import com.reyzie.hymns.ui.season.SeasonPanelLook

/** Home panel colours under the painted scene (the mockup's ui-dark/light/dusk/sky/sea). */
data class SeasonPanelColors(
    val background: Color,
    val ink: Color,
    val card: Color,
    val cardBorder: Color,
    val iconBackground: Color,
    val icon: Color,
)

fun SeasonPanelLook.colors(): SeasonPanelColors = when (this) {
    SeasonPanelLook.DARK -> SeasonPanelColors(
        background = Color(0xFF141017), ink = Color(0xFFECE4EF),
        card = Color(0x09FFFFFF), cardBorder = Color(0x12FFFFFF),
        iconBackground = Color(0x2BA07AB5), icon = Color(0xFFDCC2E8),
    )
    SeasonPanelLook.LIGHT -> SeasonPanelColors(
        background = Color(0xFFFBF7EF), ink = Color(0xFF2A2230),
        card = Color.White, cardBorder = Color(0xFFEEE2C8),
        iconBackground = Color(0xFFF6E8C8), icon = Color(0xFF946510),
    )
    SeasonPanelLook.DUSK -> SeasonPanelColors(
        background = Color(0xFF1D1420), ink = Color(0xFFF3E6E0),
        card = Color(0x0AFFFFFF), cardBorder = Color(0x12FFFFFF),
        iconBackground = Color(0x26F0A07A), icon = Color(0xFFF6C4A2),
    )
    SeasonPanelLook.SKY -> SeasonPanelColors(
        background = Color(0xFFF4F8FC), ink = Color(0xFF1D2836),
        card = Color.White, cardBorder = Color(0xFFDCE8F4),
        iconBackground = Color(0xFFE1EEFA), icon = Color(0xFF2D6AA6),
    )
    SeasonPanelLook.SEA -> SeasonPanelColors(
        background = Color(0xFFF5F3EE), ink = Color(0xFF22262D),
        card = Color.White, cardBorder = Color(0xFFE4DFD2),
        iconBackground = Color(0xFFE3EBF2), icon = Color(0xFF3B6488),
    )
}

val SeasonPanelLook.isDark: Boolean
    get() = this == SeasonPanelLook.DARK || this == SeasonPanelLook.DUSK
