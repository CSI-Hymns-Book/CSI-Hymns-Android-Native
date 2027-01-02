@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.reyzie.hymns.ui.screens

import com.reyzie.hymns.ui.christmas.chrome.FestiveAlertDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import com.reyzie.hymns.data.InAppUpdateManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reyzie.hymns.ui.theme.contentOn
import com.reyzie.hymns.ui.christmas.ChristmasEffectsLevel
import com.reyzie.hymns.ui.christmas.eggs.ChristmasSecret
import com.reyzie.hymns.ui.viewmodels.SettingsViewModel
import com.reyzie.hymns.ui.viewmodels.ThemeMode
import com.reyzie.hymns.ui.viewmodels.AuthViewModel
import com.reyzie.hymns.ui.widgets.ExpressiveSwitch
import com.reyzie.hymns.ui.widgets.GroupButtonVariant
import com.reyzie.hymns.ui.widgets.StandardButtonGroup
import com.reyzie.hymns.utils.HapticFeedbackManager
import io.github.jan.supabase.auth.status.SessionStatus
import com.reyzie.hymns.data.CacheCleaner

private const val DEVELOPER_BOOKING_URL = "https://bookings.itsreynold.website/"

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    onNavigateUp: () -> Unit,
    onPrivacyCentreClick: () -> Unit = {},
    onChangelogClick: () -> Unit = {},
    onAboutAppClick: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    onDonateClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val themeMode by viewModel.themeMode.collectAsState()
    val isAmoledBlack by viewModel.isAmoledBlack.collectAsState()
    val themeColor by viewModel.themeColor.collectAsState()
    val isPageFlipEnabled by viewModel.isPageFlipEnabled.collectAsState()
    val isChristmasMode by viewModel.isChristmasMode.collectAsState()
    val seasonThemeEnabled by viewModel.seasonThemeEnabled.collectAsState()
    val remoteAppConfig by viewModel.remoteAppConfig.collectAsState()
    val isPageFlipOptionVisible = remoteAppConfig.pageFlipVisible == true
    val scope = rememberCoroutineScope()
    var showMidiInstrumentDialog by remember { mutableStateOf(false) }
    val midiInstrument by viewModel.midiInstrument.collectAsState()
    var showChristmasEffectsDialog by remember { mutableStateOf(false) }
    val settingsContext = LocalContext.current
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var cacheSizeBytes by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(showClearCacheDialog) { cacheSizeBytes = CacheCleaner.sizeBytes(settingsContext) }
    val christmasEffects by viewModel.christmasEffects.collectAsState()
    val christmasEasterEggs by viewModel.christmasEasterEggs.collectAsState()
    val christmasSecretsFound by viewModel.christmasSecretsFound.collectAsState()
    
    val sessionStatus by authViewModel.sessionStatus.collectAsState()
    val user = (sessionStatus as? SessionStatus.Authenticated)?.session?.user
    val context = LocalContext.current

    val themeColors = listOf(
        0xFF0061A4, 0xFF6750A4, 0xFFD32F2F, 0xFFC62828, 0xFFE91E63, 0xFF9C27B0, 0xFF673AB7,
        0xFF3F51B5, 0xFF2196F3, 0xFF03A9F4, 0xFF00BCD4, 0xFF009688, 0xFF4CAF50,
        0xFF8BC34A, 0xFFCDDC39, 0xFFFFEB3B, 0xFFFFC107, 0xFFFF9800, 0xFFFF5722,
        0xFF795548, 0xFF9E9E9E, 0xFF607D8B, 0xFF00BFA5, 0xFF7C4DFF
    )

    var isPaymentEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val gateways = com.reyzie.hymns.data.SupabaseService.getInstance().getEnabledPaymentGateways()
        isPaymentEnabled = gateways.any { it.isEnabled }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = { 
                    Text(
                        "Settings", 
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onNavigateUp()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SettingsSectionHeader(title = "Appearance", icon = Icons.Default.Palette)
            SettingsExpressiveCard {
                StandardButtonGroup(
                    buttonCount = 3,
                    modifier = Modifier.fillMaxWidth(),
                    highContrast = true
                ) {
                    Button(
                        index = 0,
                        label = "System",
                        isSelected = themeMode == ThemeMode.SYSTEM,
                        onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) }
                    )
                    Button(
                        index = 1,
                        label = "Light",
                        isSelected = themeMode == ThemeMode.LIGHT,
                        onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                        variant = GroupButtonVariant.Tonal
                    )
                    Button(
                        index = 2,
                        label = "Dark",
                        isSelected = themeMode == ThemeMode.DARK,
                        onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                        variant = GroupButtonVariant.Tonal
                    )
                }

                if (themeMode == ThemeMode.DARK || themeMode == ThemeMode.SYSTEM) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchTile(
                        title = "AMOLED Black Mode",
                        subtitle = "Pure black backgrounds for OLED screens",
                        icon = Icons.Default.FormatPaint,
                        checked = isAmoledBlack,
                        onCheckedChange = { viewModel.setAmoledBlack(it) }
                    )
                }

                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)) {
                    Text(
                        "Accent Color",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Choose a color that matches your mood",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val columns = 6
                    val chunkedColors = themeColors.chunked(columns)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        chunkedColors.forEach { rowColors ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowColors.forEach { color ->
                                    val swatch = Color(color)
                                    val isSelected = themeColor == color.toInt()
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(swatch)
                                            .clickable {
                                                HapticFeedbackManager.smoothClick(context)
                                                viewModel.setThemeColor(color.toInt())
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = swatch.contentOn(),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                if (rowColors.size < columns) {
                                    repeat(columns - rowColors.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsSectionHeader(title = "Experience", icon = Icons.Default.AutoAwesome)
            SettingsExpressiveCard {
                if (isPageFlipOptionVisible) {
                    SettingsSwitchTile(
                        title = "Page Flip Animation",
                        subtitle = "Tactile book-like page turning",
                        icon = Icons.Default.MenuBook,
                        checked = isPageFlipEnabled,
                        onCheckedChange = { viewModel.setPageFlipEnabled(it) }
                    )
                }
                SettingsSwitchTile(
                    title = "Christmas Mode",
                    subtitle = "Seasonal Festive Theme",
                    icon = Icons.Default.AcUnit,
                    checked = isChristmasMode,
                    onCheckedChange = { viewModel.setChristmasMode(it) }
                )
                if (isChristmasMode) {
                    SettingsActionTile(
                        title = "Snow & effects",
                        subtitle = "${christmasEffects.label} · ${christmasEffects.description}",
                        icon = Icons.Default.AutoAwesome,
                        onClick = { showChristmasEffectsDialog = true }
                    )
                    SettingsSwitchTile(
                        title = "Easter eggs",
                        subtitle = "Hidden Christmas surprises · ${christmasSecretsFound.size} of ${ChristmasSecret.entries.size} found",
                        icon = Icons.Default.Celebration,
                        checked = christmasEasterEggs,
                        onCheckedChange = { viewModel.setChristmasEasterEggs(it) }
                    )
                }
            }

            SettingsExpressiveCard {
                SettingsSwitchTile(
                    title = "Season theme",
                    subtitle = if (seasonThemeEnabled) "Automatic · Lent to Pentecost" else "Off",
                    icon = Icons.Default.LocalFlorist,
                    checked = seasonThemeEnabled,
                    onCheckedChange = { viewModel.setSeasonThemeEnabled(it) }
                )
                if (seasonThemeEnabled && !isChristmasMode) {
                    SettingsActionTile(
                        title = "Scene animation",
                        subtitle = "${christmasEffects.label} · Off keeps a still picture and saves battery",
                        icon = Icons.Default.AutoAwesome,
                        onClick = { showChristmasEffectsDialog = true }
                    )
                }
            }

            SettingsSectionHeader(title = "Audio", icon = Icons.Default.VolumeUp)
            SettingsExpressiveCard {
                SettingsActionTile(
                    title = "MIDI Playback Sound",
                    subtitle = when (midiInstrument) {
                        0 -> "Acoustic Grand Piano"
                        16 -> "Drawbar Organ (Hammond)"
                        17 -> "Percussive Organ (Punchy)"
                        18 -> "Rock Organ (Heavy)"
                        19 -> "Church Organ (Pipe Organ)"
                        48 -> "Orchestral Strings (Lush)"
                        14 -> "Church Bells (Tubular)"
                        52 -> "Choir"
                        else -> "Drawbar Organ (Hammond)"
                    },
                    icon = Icons.Default.MusicNote,
                    onClick = { showMidiInstrumentDialog = true }
                )
            }

            SettingsSectionHeader(title = "Account", icon = Icons.Default.AccountCircle)
            SettingsExpressiveCard {
                if (user != null) {
                    SettingsActionTile(
                        title = user.email ?: "Logged In",
                        subtitle = "Profile synced",
                        leadingContent = { 
                            val avatarBg = MaterialTheme.colorScheme.primaryContainer
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = MaterialTheme.shapes.medium,
                                color = avatarBg
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = user.email?.take(1)?.uppercase() ?: "U",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = avatarBg.contentOn()
                                    )
                                }
                            }
                        }
                    )
                    SettingsActionTile(
                        title = "Profile",
                        subtitle = "Name, download your information, deactivate account",
                        icon = Icons.Default.Person,
                        onClick = onProfileClick
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    SettingsActionTile(
                        title = "Sign Out",
                        icon = Icons.Default.Logout,
                        onClick = { authViewModel.signOut() },
                        textColor = MaterialTheme.colorScheme.error,
                        iconTint = MaterialTheme.colorScheme.onErrorContainer,
                        iconBackground = MaterialTheme.colorScheme.errorContainer
                    )
                } else {
                    SettingsActionTile(
                        title = "Sign In",
                        subtitle = "Cloud sync for favorites",
                        icon = Icons.Default.Login,
                        onClick = onSignInClick
                    )
                }
            }

            val remoteConfig by viewModel.remoteAppConfig.collectAsState()
            val isSupportActive = remoteConfig.paymentsEnabled == true

            if (isSupportActive) {
                SettingsSectionHeader(title = "Support", icon = Icons.Default.VolunteerActivism)
                SettingsExpressiveCard {
                    SettingsActionTile(
                        title = "Support the Project",
                        subtitle = "Help cover server costs & keep CSI Hymns ad-free",
                        icon = Icons.Default.Favorite,
                        onClick = onDonateClick
                    )
                }
            }

            SettingsSectionHeader(title = "Storage", icon = Icons.Default.Storage)
            SettingsExpressiveCard {
                SettingsActionTile(
                    title = "Clear all cache",
                    subtitle = cacheSizeBytes?.let { "${CacheCleaner.format(it)} of downloaded tunes and temporary files" }
                        ?: "Downloaded tunes and temporary files",
                    icon = Icons.Default.DeleteSweep,
                    onClick = { showClearCacheDialog = true }
                )
            }

            SettingsSectionHeader(title = "Information", icon = Icons.Default.Info)
            SettingsExpressiveCard {
                SettingsActionTile(
                    title = "Privacy Centre",
                    subtitle = "Policy, optional analytics, and withdrawal",
                    icon = Icons.Default.Security,
                    onClick = onPrivacyCentreClick
                )
                SettingsActionTile(
                    title = "Check for Updates",
                    icon = Icons.Default.CloudDownload,
                    onClick = {
                        scope.launch {
                            val activity = context as? ComponentActivity
                            if (activity == null) {
                                android.widget.Toast.makeText(
                                    context,
                                    "Unable to check for updates",
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                                return@launch
                            }
                            val forceService = com.reyzie.hymns.data.ForceUpdateService(context)
                            val decision = forceService.getDecision()
                            if (decision.requiresUpdate) {
                                InAppUpdateManager.openPlayStore(context)
                                return@launch
                            }
                            InAppUpdateManager.checkForUpdate(
                                activity = activity,
                                onUpToDate = {
                                    android.widget.Toast.makeText(
                                        context,
                                        "You're on the latest version!",
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                onPlayStoreFallback = {
                                    InAppUpdateManager.openPlayStore(context)
                                },
                            )
                        }
                    }
                )
                SettingsActionTile(
                    title = "About App",
                    icon = Icons.Default.HelpCenter,
                    onClick = onAboutAppClick
                )
                SettingsActionTile(
                    title = "Changelog",
                    icon = Icons.Default.History,
                    onClick = onChangelogClick
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "CSI Kannada Hymns v${com.reyzie.hymns.BuildConfig.VERSION_NAME}",
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            DeveloperLink(modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    if (showClearCacheDialog) {
        FestiveAlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("Clear all cache?") },
            text = {
                Text("This removes downloaded MIDI tunes and temporary files so they download fresh next time. Your favourites, settings, sign-in and saved songs stay.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearCacheDialog = false
                    scope.launch {
                        val freed = CacheCleaner.clearAll(settingsContext)
                        cacheSizeBytes = 0L
                        android.widget.Toast.makeText(settingsContext, "Cache cleared · freed ${CacheCleaner.format(freed)}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearCacheDialog = false }) { Text("Cancel") } },
        )
    }

    if (showChristmasEffectsDialog) {
        ChristmasEffectsDialog(
            selected = christmasEffects,
            onSelect = {
                HapticFeedbackManager.smoothClick(context)
                viewModel.setChristmasEffects(it)
                showChristmasEffectsDialog = false
            },
            onDismiss = { showChristmasEffectsDialog = false }
        )
    }

    if (showMidiInstrumentDialog) {
        val instruments = listOf(
            0 to "Acoustic Grand Piano",
            16 to "Drawbar Organ (Hammond)",
            17 to "Percussive Organ (Punchy)",
            18 to "Rock Organ (Heavy)",
            19 to "Church Organ (Pipe Organ)",
            48 to "Orchestral Strings (Lush)",
            14 to "Church Bells (Tubular)",
            52 to "Choir"
        )
        FestiveAlertDialog(
            onDismissRequest = { showMidiInstrumentDialog = false },
            title = { Text("MIDI Playback Sound", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    instruments.forEach { (program, name) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    HapticFeedbackManager.smoothClick(context)
                                    viewModel.onMidiInstrumentChanged(program)
                                    showMidiInstrumentDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = midiInstrument == program,
                                onClick = {
                                    HapticFeedbackManager.smoothClick(context)
                                    viewModel.onMidiInstrumentChanged(program)
                                    showMidiInstrumentDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMidiInstrumentDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsExpressiveCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(12.dp), content = content)
    }
}

@Composable
fun SettingsSectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp,
                color = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
fun SettingsSwitchTile(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Bold) },
        supportingContent = subtitle?.let { { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
        leadingContent = { 
            val iconBg = MaterialTheme.colorScheme.primaryContainer
            Surface(
                modifier = Modifier.size(44.dp),
                shape = MaterialTheme.shapes.medium,
                color = iconBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = iconBg.contentOn())
                }
            }
        },
        trailingContent = {
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = {
                    HapticFeedbackManager.performHapticFeedback(android.view.View(context), android.view.HapticFeedbackConstants.CLOCK_TICK)
                    onCheckedChange(it)
                }
            )
        },
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .clickable { 
                HapticFeedbackManager.smoothClick(context)
                onCheckedChange(!checked) 
            },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun SettingsActionTile(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    iconTint: Color? = null,
    iconBackground: Color = MaterialTheme.colorScheme.primaryContainer,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val context = LocalContext.current
    val resolvedIconTint = iconTint ?: iconBackground.contentOn()
    val clickableModifier = if (onClick != null) {
        Modifier
            .clip(MaterialTheme.shapes.large)
            .clickable {
                HapticFeedbackManager.smoothClick(context)
                onClick()
            }
    } else Modifier

    ListItem(
        headlineContent = { 
            Text(text = title, fontWeight = FontWeight.Bold, color = textColor) 
        },
        supportingContent = subtitle?.let { { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
        leadingContent = leadingContent ?: icon?.let {
            {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = iconBackground
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = it, 
                            contentDescription = null, 
                            modifier = Modifier.size(22.dp), 
                            tint = resolvedIconTint
                        )
                    }
                }
            }
        },
        trailingContent = trailingContent ?: if (onClick != null) {
            { Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else null,
        modifier = clickableModifier,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
private fun DeveloperLink(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    TextButton(
        modifier = modifier,
        onClick = {
            HapticFeedbackManager.smoothClick(context)
            // openUri throws when the phone has no app that can open web links
            runCatching { uriHandler.openUri(DEVELOPER_BOOKING_URL) }.onFailure {
                android.widget.Toast.makeText(context, "Couldn't open the link", android.widget.Toast.LENGTH_SHORT).show()
            }
        },
    ) {
        Text("Made by Reynold. Need an app?", style = MaterialTheme.typography.labelMedium)
    }
}

// Legacy aliases for any external references
@Composable
fun SectionHeader(title: String, icon: ImageVector) = SettingsSectionHeader(title, icon)

@Composable
fun SwitchListTile(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) = SettingsSwitchTile(title, subtitle, icon, checked, onCheckedChange)

@Composable
fun SettingsListTile(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    iconTint: Color? = null,
    iconBackground: Color = MaterialTheme.colorScheme.primaryContainer,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) = SettingsActionTile(title, subtitle, icon, leadingContent, onClick, trailingContent, iconTint, iconBackground, textColor)

@Composable
private fun ChristmasEffectsDialog(
    selected: ChristmasEffectsLevel,
    onSelect: (ChristmasEffectsLevel) -> Unit,
    onDismiss: () -> Unit
) {
    FestiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Snow & effects", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChristmasEffectsLevel.entries.forEach { level ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelect(level) }
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == level, onClick = { onSelect(level) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = level.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = level.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
