package com.reyzie.hymns.ui.season

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reyzie.hymns.ui.season.scene.SeasonSceneBand

private const val ICON_VIEWPORT = 24f
private const val ICON_STROKE = 1.7f
private const val BADGE_TINT = 0.16f

/** Stroke icons from the approved mockup (24x24 viewBox, round caps). */
private val EmblemPaths: Map<SeasonEmblem, List<String>> = mapOf(
    SeasonEmblem.LAMP to listOf(
        "M12 3c2 3 3 4.5 3 6.5a3 3 0 0 1-6 0C9 7.5 10 6 12 3z",
        "M5 15h14l-2 4H7z",
        "M12 12.5V15",
    ),
    SeasonEmblem.PALM to listOf(
        "M12 21V9",
        "M12 9c-2-3-5-4-8-3",
        "M12 9c2-3 5-4 8-3",
        "M12 9c-1-3-1-5 0-6",
        "M12 9c-3-1-6 0-7 3",
        "M12 9c3-1 6 0 7 3",
    ),
    SeasonEmblem.CROSS to listOf(
        "M12 3v18M7 8h10",
        "M8.6 8a3.4 3.4 0 1 0 6.8 0a3.4 3.4 0 1 0 -6.8 0",
    ),
    SeasonEmblem.LILY to listOf(
        "M12 21v-8",
        "M12 13c-1.5-3-1.5-6 0-9 1.5 3 1.5 6 0 9z",
        "M12 13c-3 0-5.5-1.5-7-4 3 0 5.5 1.5 7 4z",
        "M12 13c3 0 5.5-1.5 7-4-3 0-5.5 1.5-7 4z",
    ),
    SeasonEmblem.FISH to listOf(
        "M3 12c4-5 11-5 15 0-4 5-11 5-15 0z",
        "M18 12l3-3v6z",
    ),
    SeasonEmblem.CLOUD to listOf(
        "M7 18h10a3.5 3.5 0 0 0 0-7 5 5 0 0 0-9.6 1.2A3 3 0 0 0 7 18z",
        "M12 3v3M5 5l1.5 1.5M19 5l-1.5 1.5",
    ),
)

/** Home card icons from the same mockup. */
enum class SeasonCardIcon(val paths: List<String>) {
    BOOK(listOf("M5 4h10a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3z", "M11 8v6M9 10h4")),
    NOTE(listOf("M9 18V6l10-2v12", "M5 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M15 16a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")),
    ORDER(listOf("M6 3h12v18H6z", "M9 8h6M9 12h6M9 16h4")),
}

private fun strokeIcon(name: String, paths: List<String>): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = ICON_VIEWPORT.dp,
        defaultHeight = ICON_VIEWPORT.dp,
        viewportWidth = ICON_VIEWPORT,
        viewportHeight = ICON_VIEWPORT,
    ).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = ICON_STROKE,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

private val emblemVectors: Map<SeasonEmblem, ImageVector> by lazy {
    EmblemPaths.mapValues { (emblem, paths) -> strokeIcon("season_${emblem.name}", paths) }
}

private val cardVectors: Map<SeasonCardIcon, ImageVector> by lazy {
    SeasonCardIcon.entries.associateWith { strokeIcon("season_card_${it.name}", it.paths) }
}

fun SeasonEmblem.vector(): ImageVector = emblemVectors.getValue(this)

fun SeasonCardIcon.vector(): ImageVector = cardVectors.getValue(this)

/** Small accent pill with the season emblem, e.g. "Day 12" or "He is risen". */
@Composable
fun SeasonBadge(
    emblem: SeasonEmblem,
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = modifier
            .background(tint.copy(alpha = BADGE_TINT), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(emblem.vector(), contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(text, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Badge for the current season, or nothing when no season is themed. */
@Composable
fun CurrentSeasonBadge(modifier: Modifier = Modifier) {
    val day = LocalSeasonDay.current ?: return
    val p = SeasonTexts.present(day)
    SeasonBadge(p.emblem, p.badge, modifier)
}

/**
 * Static strip of the season scene, fading into the screen background.
 * Placed behind a top bar; draws nothing when no season is themed.
 */
@Composable
fun SeasonTopStrip(height: Dp, modifier: Modifier = Modifier) {
    val day = LocalSeasonDay.current ?: return
    val p = SeasonTexts.present(day)
    val background = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxWidth().height(height)) {
        SeasonSceneBand(
            scene = p.scene,
            cropCenterY = p.bandCenterY,
            lentDay = day.lentDay.coerceAtLeast(1),
            night = day.season == LiturgicalSeason.HOLY_SATURDAY,
            modifier = Modifier.fillMaxWidth().height(height),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .background(
                    Brush.verticalGradient(
                        0f to background.copy(alpha = 0f),
                        0.45f to background.copy(alpha = 0.35f),
                        0.8f to background.copy(alpha = 0.85f),
                        1f to background,
                    )
                )
        )
    }
}

/** Drawer header: a strip of the season scene with the season name under it. */
@Composable
fun SeasonDrawerHeader(modifier: Modifier = Modifier) {
    val day = LocalSeasonDay.current ?: return
    val p = SeasonTexts.present(day)
    val accent = MaterialTheme.colorScheme.primary
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(20.dp))) {
            SeasonSceneBand(
                scene = p.scene,
                cropCenterY = p.bandCenterY,
                lentDay = day.lentDay.coerceAtLeast(1),
                night = day.season == LiturgicalSeason.HOLY_SATURDAY,
                modifier = Modifier.fillMaxWidth().height(96.dp),
            )
        }
        Row(
            modifier = Modifier.padding(top = 10.dp, start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(p.emblem.vector(), contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
            Text(
                p.small.uppercase(),
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.sp,
                letterSpacing = 1.3.sp,
                maxLines = 1,
            )
        }
        Text(
            SeasonTexts.seasonName(day),
            modifier = Modifier.padding(start = 4.dp),
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            p.sub,
            modifier = Modifier.padding(start = 4.dp),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
