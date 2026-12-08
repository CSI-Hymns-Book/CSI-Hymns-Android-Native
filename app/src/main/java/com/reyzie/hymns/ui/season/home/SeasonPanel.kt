package com.reyzie.hymns.ui.season.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reyzie.hymns.ui.season.SeasonCardIcon
import com.reyzie.hymns.ui.season.SeasonPresentation
import com.reyzie.hymns.ui.season.vector
import com.reyzie.hymns.utils.HapticFeedbackManager

private val CardShape = RoundedCornerShape(16.dp)
private val IconShape = RoundedCornerShape(12.dp)

/** Title block, the three cards and the M.T. row under the hero. Never scrolls. */
@Composable
fun SeasonPanel(
    presentation: SeasonPresentation,
    colors: SeasonPanelColors,
    onOpenHymns: () -> Unit,
    onOpenKeerthanes: () -> Unit,
    onOpenOrderOfService: () -> Unit,
    onOpenMtHymns: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TitleBlock(presentation, colors)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val cardModifier = Modifier.weight(1f)
            HomeCard(SeasonCardIcon.BOOK.vector(), "Hymns", "CSI hymn book", colors, onOpenHymns, cardModifier)
            HomeCard(SeasonCardIcon.NOTE.vector(), "Keerthane", "ಕೀರ್ತನೆಗಳು", colors, onOpenKeerthanes, cardModifier)
            HomeCard(SeasonCardIcon.ORDER.vector(), "Order", presentation.order, colors, onOpenOrderOfService, cardModifier)
        }
        onOpenMtHymns?.let { MtRow(colors, it) }
    }
}

@Composable
private fun TitleBlock(p: SeasonPresentation, colors: SeasonPanelColors) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            p.small.uppercase(),
            color = colors.ink.copy(alpha = 0.7f),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            maxLines = 1,
        )
        Text(
            p.title,
            color = colors.ink,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 30.sp,
            lineHeight = 32.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(p.sub, color = colors.ink.copy(alpha = 0.75f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun Modifier.panelTile(colors: SeasonPanelColors, onClick: () -> Unit, haptic: () -> Unit) = this
    .clip(CardShape)
    .background(colors.card)
    .border(1.dp, colors.cardBorder, CardShape)
    .clickable(role = Role.Button) {
        haptic()
        onClick()
    }

@Composable
private fun IconTile(icon: ImageVector, colors: SeasonPanelColors) {
    Box(
        Modifier.size(42.dp).clip(IconShape).background(colors.iconBackground),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.icon, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun HomeCard(
    icon: ImageVector,
    label: String,
    sub: String,
    colors: SeasonPanelColors,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .panelTile(colors, onClick) { HapticFeedbackManager.smoothClick(context) }
            .padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconTile(icon, colors)
        Text(label, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(
            sub,
            color = colors.ink.copy(alpha = 0.75f),
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MtRow(colors: SeasonPanelColors, onClick: () -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .panelTile(colors, onClick) { HapticFeedbackManager.smoothClick(context) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(SeasonCardIcon.NOTE.vector(), colors)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("M.T. Hymns", color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Mangalore tunes", color = colors.ink.copy(alpha = 0.7f), fontSize = 11.5.sp)
        }
        Text("›", color = colors.ink.copy(alpha = 0.55f), fontSize = 20.sp)
    }
}
