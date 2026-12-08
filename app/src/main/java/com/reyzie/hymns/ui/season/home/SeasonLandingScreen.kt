package com.reyzie.hymns.ui.season.home

import android.content.Context
import android.content.res.Configuration
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reyzie.hymns.ui.christmas.ChristmasEffectsLevel
import com.reyzie.hymns.ui.christmas.ChristmasStatusBar
import com.reyzie.hymns.ui.season.SeasonBadge
import com.reyzie.hymns.ui.season.SeasonDay
import com.reyzie.hymns.ui.season.SeasonTexts
import com.reyzie.hymns.ui.season.scene.SeasonHeroScene
import com.reyzie.hymns.ui.season.scene.SeasonSceneKind
import com.reyzie.hymns.ui.season.scene.seasonHeroHeight
import com.reyzie.hymns.ui.viewmodels.SettingsViewModel
import com.reyzie.hymns.utils.HapticFeedbackManager
import androidx.compose.runtime.collectAsState

private val HERO_MIN = 220.dp
private val ChipScrim = Color(0x33000000)
private val MenuScrim = Color(0x30000000)

/**
 * Lent-to-Pentecost home: painted scene on top, title block, three cards and the
 * M.T. row below. In portrait the hero shows the whole scene below the status bar, and gets
 * shorter only when the panel would not fit. Everything fits one screen.
 */
@Composable
fun SeasonLandingScreen(
    day: SeasonDay,
    onOpenHymns: () -> Unit,
    onOpenKeerthanes: () -> Unit,
    onOpenOrderOfService: () -> Unit,
    onOpenMtHymns: (() -> Unit)?,
    onMenuClick: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel(),
) {
    val baseKey = SeasonTexts.present(day).introKey
    val seenBefore = remember(baseKey) { baseKey != null && settingsViewModel.hasSeenSeasonIntro(baseKey) }
    var flipped by rememberSaveable(baseKey) { mutableStateOf(seenBefore) }
    val presentation = SeasonTexts.present(day, introDone = baseKey == null || flipped)
    val colors = presentation.panel.colors()
    val animate = rememberSeasonAnimationAllowed(settingsViewModel)

    LightStatusIconsOver(dark = presentation.scene.hasDarkSky(flipped))

    val hero: @Composable (Modifier, Dp) -> Unit = { mod, safeTop ->
        Box(mod) {
            SeasonHeroScene(
                scene = presentation.scene,
                modifier = Modifier.fillMaxSize(),
                lentDay = day.lentDay.coerceIn(1, 40),
                intro = baseKey != null && !seenBefore,
                settled = (baseKey != null && seenBefore) || presentation.showsAfterState(),
                animate = animate,
                safeTop = safeTop,
                onIntroFlip = { done ->
                    if (done && !flipped) {
                        flipped = true
                        baseKey?.let(settingsViewModel::markSeasonIntroSeen)
                    }
                },
            )
            HeroOverlay(presentation.emblem, presentation.chip, onMenuClick)
        }
    }
    val panel: @Composable (Modifier) -> Unit = { mod ->
        SeasonPanel(presentation, colors, onOpenHymns, onOpenKeerthanes, onOpenOrderOfService, onOpenMtHymns, mod)
    }

    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                hero(Modifier.weight(1f).fillMaxHeight(), 0.dp)
                panel(Modifier.weight(1.2f).windowInsetsPadding(WindowInsets.statusBars))
            }
        } else {
            val density = LocalDensity.current
            // Status bar or camera cutout, whichever reaches lower.
            val safeTop = with(density) {
                maxOf(WindowInsets.statusBars.getTop(this), WindowInsets.displayCutout.getTop(this)).toDp()
            }
            val navBar = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
            var panelHeight by remember { mutableStateOf(0.dp) }
            val heroHeight = seasonHeroHeight(
                width = maxWidth.value,
                available = (maxHeight - navBar).value,
                panelHeight = panelHeight.value,
                minimum = HERO_MIN.value,
            ).dp
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                hero(Modifier.fillMaxWidth().height(heroHeight), safeTop)
                panel(
                    Modifier
                        .fillMaxWidth()
                        .onSizeChanged { panelHeight = with(density) { it.height.toDp() } },
                )
            }
        }
    }
}

@Composable
private fun HeroOverlay(
    emblem: com.reyzie.hymns.ui.season.SeasonEmblem,
    chip: String,
    onMenuClick: () -> Unit,
) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        IconButton(
            onClick = {
                HapticFeedbackManager.smoothClick(context)
                onMenuClick()
            },
            modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 6.dp).size(40.dp),
            colors = IconButtonDefaults.iconButtonColors(containerColor = MenuScrim, contentColor = Color.White),
            shape = CircleShape,
        ) {
            Icon(Icons.Default.Menu, contentDescription = "Open menu", modifier = Modifier.size(20.dp))
        }
        SeasonBadge(
            emblem = emblem,
            text = chip,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 14.dp, top = 14.dp)
                .background(ChipScrim, CircleShape),
        )
    }
}

/** Ascensiontide after Ascension Day has no intro but shows the 'after' scene (He ascended). */
private fun com.reyzie.hymns.ui.season.SeasonPresentation.showsAfterState(): Boolean =
    introKey == null && scene == SeasonSceneKind.ASCENSION

private fun SeasonSceneKind.hasDarkSky(introFlipped: Boolean): Boolean = when (this) {
    SeasonSceneKind.ROAD, SeasonSceneKind.FRIDAY, SeasonSceneKind.EMMAUS -> true
    SeasonSceneKind.TOMB -> !introFlipped
    SeasonSceneKind.GARDEN, SeasonSceneKind.GALILEE, SeasonSceneKind.ASCENSION -> false
}

/** White status-bar icons while a dark sky sits behind them. */
@Composable
private fun LightStatusIconsOver(dark: Boolean) {
    DisposableEffect(dark) {
        if (!dark) return@DisposableEffect onDispose {}
        ChristmasStatusBar.forceLightIcons = true
        onDispose { ChristmasStatusBar.forceLightIcons = false }
    }
}

/** Animate only when effects are on, battery saver is off and system animations are enabled. */
@Composable
private fun rememberSeasonAnimationAllowed(settingsViewModel: SettingsViewModel): Boolean {
    val context = LocalContext.current
    val effects by settingsViewModel.christmasEffects.collectAsState()
    val systemAllows = remember(context) { systemAllowsAnimation(context) }
    return effects != ChristmasEffectsLevel.OFF && systemAllows
}

private fun systemAllowsAnimation(context: Context): Boolean {
    val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    if (power?.isPowerSaveMode == true) return false
    val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    return scale > 0f
}
