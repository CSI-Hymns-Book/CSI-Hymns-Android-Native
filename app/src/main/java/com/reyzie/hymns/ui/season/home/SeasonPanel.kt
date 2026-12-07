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

private val CardShape = RoundedCornerShape(14.dp)
private val IconShape = RoundedCornerShape(10.dp)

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
        modifier = modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TitleBlock(presentation, colors)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            p.small.uppercase(),
            color = colors.ink.copy(alpha = 0.7f),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            letterSpacing = 1.4.sp,
            maxLines = 1,
        )
        Text(
            p.title,
            color = colors.ink,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 27.sp,
            lineHeight = 28.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(p.sub, color = colors.ink.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        Modifier.size(32.dp).clip(IconShape).background(colors.iconBackground),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.icon, modifier = Modifier.size(19.dp))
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
            .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconTile(icon, colors)
        Text(label, color = colors.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(
            sub,
            color = colors.ink.copy(alpha = 0.75f),
            fontSize = 10.sp,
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
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconTile(SeasonCardIcon.NOTE.vector(), colors)
        Column(Modifier.weight(1f)) {
            Text("M.T. Hymns", color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("Mangalore tunes", color = colors.ink.copy(alpha = 0.7f), fontSize = 10.sp)
        }
        Text("›", color = colors.ink.copy(alpha = 0.55f), fontSize = 18.sp)
    }
}
