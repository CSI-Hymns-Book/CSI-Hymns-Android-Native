package com.reyzie.hymns.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import com.reyzie.hymns.ui.motion.ExpressiveOverlayScreen
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import com.reyzie.hymns.data.*
import com.reyzie.hymns.data.displayMessage
import com.reyzie.hymns.data.imageUrl
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.reyzie.hymns.ui.widgets.ExpressiveCircularProgress
import com.reyzie.hymns.ui.widgets.StandardButtonGroup
import com.reyzie.hymns.utils.HapticFeedbackManager
import com.reyzie.hymns.ui.viewmodels.SettingsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

enum class AdminTab {
    Main,
    Lyrics,
    Announcements,
    AppConfig,
    FreeShowAnalytics
}

enum class LyricSongType {
    Hymn,
    Keerthane,
    OrderOfService,
    MangaloreHymn
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminControlsScreen(
    onBackClick: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val remoteConfig by settingsViewModel.remoteAppConfig.collectAsState()
    val currentUserEmail = com.reyzie.hymns.data.SupabaseService.getInstance().currentUser?.email

    LaunchedEffect(Unit) {
        settingsViewModel.refreshAppConfig()
    }

    val hasLyrics = AdminPrefs.hasRole(context, currentUserEmail, remoteConfig.adminEmails, AdminPrefs.AdminRole.LYRICS)
    val hasAnnouncements = AdminPrefs.hasRole(context, currentUserEmail, remoteConfig.adminEmails, AdminPrefs.AdminRole.PR_MANAGER)
    val hasAppConfig = AdminPrefs.hasRole(context, currentUserEmail, remoteConfig.adminEmails, AdminPrefs.AdminRole.APP_CONFIG)
    val hasFreeShowAnalytics = hasAppConfig || hasLyrics || AdminPrefs.isSudoAdminEnabled(context) || AdminPrefs.hasRole(context, currentUserEmail, remoteConfig.adminEmails, AdminPrefs.AdminRole.ADMIN)

    var currentTab by remember { mutableStateOf(AdminTab.Main) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Admin Controls", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = {
                            HapticFeedbackManager.smoothClick(context)
                            onBackClick()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                AdminMenuSelection(
                    hasLyrics = hasLyrics,
                    hasAnnouncements = hasAnnouncements,
                    hasAppConfig = hasAppConfig,
                    hasFreeShowAnalytics = hasFreeShowAnalytics,
                    onSelectTab = { currentTab = it }
                )
            }
        }

        if (hasLyrics) {
            ExpressiveOverlayScreen(
                visible = currentTab == AdminTab.Lyrics,
                onDismiss = { currentTab = AdminTab.Main }
            ) {
                LyricCorrectionPanel(onBackClick = { currentTab = AdminTab.Main })
            }
        }

        if (hasAnnouncements) {
            ExpressiveOverlayScreen(
                visible = currentTab == AdminTab.Announcements,
                onDismiss = { currentTab = AdminTab.Main }
            ) {
                AnnouncementsManagerPanel(onBackClick = { currentTab = AdminTab.Main })
            }
        }

        if (hasAppConfig) {
            ExpressiveOverlayScreen(
                visible = currentTab == AdminTab.AppConfig,
                onDismiss = { currentTab = AdminTab.Main }
            ) {
                AppConfigManagerPanel(onBackClick = { currentTab = AdminTab.Main })
            }
        }

        if (hasFreeShowAnalytics) {
            ExpressiveOverlayScreen(
                visible = currentTab == AdminTab.FreeShowAnalytics,
                onDismiss = { currentTab = AdminTab.Main }
            ) {
                FreeShowAnalyticsPanel(onBackClick = { currentTab = AdminTab.Main })
            }
        }
    }
}

@Composable
private fun AdminMenuSelection(
    hasLyrics: Boolean,
    hasAnnouncements: Boolean,
    hasAppConfig: Boolean,
    hasFreeShowAnalytics: Boolean = false,
    onSelectTab: (AdminTab) -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (hasLyrics) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clickable {
                        HapticFeedbackManager.smoothClick(context)
                        onSelectTab(AdminTab.Lyrics)
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Lyric Correction",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Directly modify stanzas & bilingual texts for Hymns, Keerthanes & Order of Service.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        if (hasAnnouncements) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clickable {
                        HapticFeedbackManager.smoothClick(context)
                        onSelectTab(AdminTab.Announcements)
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Announcements Manager",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Trigger, modify, or archive dynamic in-app announcements & popup warnings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        if (hasAppConfig) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clickable {
                        HapticFeedbackManager.smoothClick(context)
                        onSelectTab(AdminTab.AppConfig)
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SettingsSuggest,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "App Configuration",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Toggle dynamic feature switches, API parameters & remote app configuration.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        if (hasFreeShowAnalytics) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clickable {
                        HapticFeedbackManager.smoothClick(context)
                        onSelectTab(AdminTab.FreeShowAnalytics)
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "FreeShow Analytics",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Real-time daily download stats, popular songs leaderboard & presentation metrics.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricCorrectionPanel(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 4 })
    var searchQuery by remember { mutableStateOf("") }

    val settingsViewModel: SettingsViewModel = viewModel()
    val remoteConfig by settingsViewModel.remoteAppConfig.collectAsState()
    val gitHubSyncService = remember { GitHubSyncService(context) }

    val hymnsRepo = remember { HymnsRepository(context) }
    val orderServiceRepo = remember { OrderOfServiceRepository(context) }

    fun syncFileToGitHub(filePath: String, content: String, message: String) {
        val rawToken = remoteConfig.githubMidiToken
        if (rawToken.isNullOrBlank()) {
            Toast.makeText(context, "GitHub Token is missing in app_config! Cannot sync to remote.", Toast.LENGTH_LONG).show()
            return
        }
        val token = rawToken.replace("[", "").replace("]", "").replace("\"", "").replace("'", "").trim()
        Log.d("GitHubSync", "Token length=${token.length}, prefix=${token.take(10)}…, rawLen=${rawToken.length}")
        val userEmail = com.reyzie.hymns.data.SupabaseService.getInstance().currentUser?.email
        val commitMsg = if (!userEmail.isNullOrBlank()) "$message by $userEmail" else message
        scope.launch {
            val error = gitHubSyncService.pushFileToGitHub(
                token = token,
                repo = "Reynold29/csi-hymns-vault",
                filePath = filePath,
                content = content,
                commitMessage = commitMsg
            )
            if (error == null) {
                Toast.makeText(context, "Successfully updated GitHub remote repo!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to update GitHub remote: $error", Toast.LENGTH_LONG).show()
            }
        }
    }

    var allHymns by remember { mutableStateOf<List<Hymn>>(emptyList()) }
    var allKeerthanes by remember { mutableStateOf<List<Keerthane>>(emptyList()) }
    var allOrderPages by remember { mutableStateOf<List<OrderPage>>(emptyList()) }
    var allMangaloreHymns by remember { mutableStateOf<List<Hymn>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Editor target states
    var editingHymn by remember { mutableStateOf<Hymn?>(null) }
    var editingKeerthane by remember { mutableStateOf<Keerthane?>(null) }
    var editingOrderPage by remember { mutableStateOf<OrderPage?>(null) }
    var editingMangaloreHymn by remember { mutableStateOf<Hymn?>(null) }

    fun loadData() {
        scope.launch {
            isLoading = true
            allHymns = hymnsRepo.loadHymns()
            allKeerthanes = hymnsRepo.loadKeerthanes()
            allMangaloreHymns = hymnsRepo.loadHymns(AppSection.MT)
            
            val regular = orderServiceRepo.loadPages("regular").pages
            val festival = orderServiceRepo.loadPages("festival").pages
            allOrderPages = regular + festival
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    if (editingHymn != null) {
        LyricEditorForm(
            title = "Edit Hymn ${editingHymn!!.number}",
            initialTitle = editingHymn!!.title,
            initialSignature = editingHymn!!.signature,
            initialLyrics = editingHymn!!.lyrics,
            initialKannadaLyrics = editingHymn!!.kannadaLyrics ?: "",
            onDismiss = { editingHymn = null },
            onSave = { title, signature, lyrics, kannada ->
                scope.launch {
                    val updated = editingHymn!!.copy(
                        title = title,
                        signature = signature,
                        lyrics = lyrics,
                        kannadaLyrics = kannada.takeIf { it.isNotBlank() }
                    )
                    hymnsRepo.saveHymn(updated)
                    Toast.makeText(context, "Hymn updated locally!", Toast.LENGTH_SHORT).show()
                    editingHymn = null
                    loadData()
                    ContentSyncManager(context).invalidateVaultSha()
                    ContentUpdateBus.notifyHymnsUpdated()

                    // Read updated json content and push to github
                    val store = ContentLocalStore(context)
                    val json = store.readHymnsJson()
                    if (json != null) {
                        syncFileToGitHub("hymns_data.json", json, "Update Hymn ${updated.number} lyrics via App")
                    }
                }
            }
        )
    } else if (editingKeerthane != null) {
        LyricEditorForm(
            title = "Edit Keerthane ${editingKeerthane!!.number}",
            initialTitle = editingKeerthane!!.title,
            initialSignature = editingKeerthane!!.signature,
            initialLyrics = editingKeerthane!!.lyrics,
            initialKannadaLyrics = editingKeerthane!!.kannadaLyrics ?: "",
            onDismiss = { editingKeerthane = null },
            onSave = { title, signature, lyrics, kannada ->
                scope.launch {
                    val updated = editingKeerthane!!.copy(
                        title = title,
                        signature = signature,
                        lyrics = lyrics,
                        kannadaLyrics = kannada.takeIf { it.isNotBlank() }
                    )
                    hymnsRepo.saveKeerthane(updated)
                    Toast.makeText(context, "Keerthane updated locally!", Toast.LENGTH_SHORT).show()
                    editingKeerthane = null
                    loadData()
                    ContentSyncManager(context).invalidateVaultSha()
                    ContentUpdateBus.notifyKeerthanesUpdated()

                    // Read updated json content and push to github
                    val store = ContentLocalStore(context)
                    val json = store.readKeerthaneJson()
                    if (json != null) {
                        syncFileToGitHub("keerthane_data.json", json, "Update Keerthane ${updated.number} lyrics via App")
                    }
                }
            }
        )
    } else if (editingOrderPage != null) {
        LyricEditorForm(
            title = "Edit Page ${editingOrderPage!!.pageNo} (${editingOrderPage!!.type.uppercase()})",
            initialTitle = editingOrderPage!!.title ?: "",
            initialSignature = "",
            initialLyrics = editingOrderPage!!.content,
            initialKannadaLyrics = "",
            showSignatureAndKannada = false,
            onDismiss = { editingOrderPage = null },
            onSave = { title, _, content, _ ->
                scope.launch {
                    val updated = editingOrderPage!!.copy(
                        title = title.takeIf { it.isNotBlank() },
                        content = content
                    )
                    orderServiceRepo.savePage(updated)
                    Toast.makeText(context, "Order Page updated locally!", Toast.LENGTH_SHORT).show()
                    editingOrderPage = null
                    loadData()
                    ContentSyncManager(context).invalidateVaultSha()
                    ContentUpdateBus.notifyOrderUpdated()

                    // Read updated json content and push to github
                    val store = ContentLocalStore(context)
                    val json = store.readOrderOfServiceJson()
                    if (json != null) {
                        syncFileToGitHub("order-of-service_data.json", json, "Update Order Page ${updated.pageNo} content via App")
                    }
                }
            }
        )
    } else if (editingMangaloreHymn != null) {
        LyricEditorForm(
            title = "Edit MT Hymn ${editingMangaloreHymn!!.number}",
            initialTitle = editingMangaloreHymn!!.title,
            initialSignature = editingMangaloreHymn!!.signature,
            initialLyrics = editingMangaloreHymn!!.lyrics,
            initialKannadaLyrics = editingMangaloreHymn!!.kannadaLyrics ?: "",
            onDismiss = { editingMangaloreHymn = null },
            onSave = { title, signature, lyrics, kannada ->
                scope.launch {
                    val updated = editingMangaloreHymn!!.copy(
                        title = title,
                        signature = signature,
                        lyrics = lyrics,
                        kannadaLyrics = kannada.takeIf { it.isNotBlank() }
                    )
                    hymnsRepo.saveHymn(updated, AppSection.MT)
                    Toast.makeText(context, "MT Hymn updated locally!", Toast.LENGTH_SHORT).show()
                    editingMangaloreHymn = null
                    loadData()
                    ContentSyncManager(context).invalidateVaultSha()
                    ContentUpdateBus.notifyMangaloreHymnsUpdated()

                    // Read updated json content and push to github
                    val store = ContentLocalStore(context)
                    val json = store.readMangaloreHymnsJson()
                    if (json != null) {
                        syncFileToGitHub("mangalore_hymns_data.json", json, "Update MT Hymn ${updated.number} lyrics via App")
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lyric Correction", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onBackClick()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StandardButtonGroup(
            buttonCount = 4,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Button(
                index = 0,
                onClick = {
                    HapticFeedbackManager.smoothClick(context)
                    scope.launch { pagerState.animateScrollToPage(0) }
                },
                icon = Icons.Default.FormatListNumbered,
                label = "Hymns",
                isSelected = pagerState.currentPage == 0
            )
            Button(
                index = 1,
                onClick = {
                    HapticFeedbackManager.smoothClick(context)
                    scope.launch { pagerState.animateScrollToPage(1) }
                },
                icon = Icons.Default.MusicNote,
                label = "Keerthanes",
                isSelected = pagerState.currentPage == 1
            )
            Button(
                index = 2,
                onClick = {
                    HapticFeedbackManager.smoothClick(context)
                    scope.launch { pagerState.animateScrollToPage(2) }
                },
                icon = Icons.Default.Book,
                label = "Order",
                isSelected = pagerState.currentPage == 2,
                autoSizeLabel = true
            )
            Button(
                index = 3,
                onClick = {
                    HapticFeedbackManager.smoothClick(context)
                    scope.launch { pagerState.animateScrollToPage(3) }
                },
                icon = Icons.Default.LibraryMusic,
                label = "MT Tunes",
                isSelected = pagerState.currentPage == 3,
                autoSizeLabel = true
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by title or number...") },
                modifier = Modifier.weight(1f),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            var isRefreshing by remember { mutableStateOf(false) }
            IconButton(
                onClick = {
                    HapticFeedbackManager.smoothClick(context)
                    if (!isRefreshing) {
                        isRefreshing = true
                        Toast.makeText(context, "Fetching latest lyrics from GitHub...", Toast.LENGTH_SHORT).show()
                        scope.launch {
                            val result = com.reyzie.hymns.data.ContentSyncManager(context).syncAll(force = true)
                            isRefreshing = false
                            if (result.anyUpdated) {
                                Toast.makeText(context, "Successfully updated from remote!", Toast.LENGTH_SHORT).show()
                                loadData()
                            } else if (result.errorMessage != null) {
                                Toast.makeText(context, "Error: ${result.errorMessage}", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Local lyrics are already up to date.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                enabled = !isRefreshing,
                modifier = Modifier.size(48.dp)
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh from remote")
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                ExpressiveCircularProgress(size = 50.dp)
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                beyondViewportPageCount = 1
            ) { page ->
                when (page) {
                    0 -> {
                        val filtered = allHymns.filter {
                            it.number.toString().contains(searchQuery) ||
                                    it.title.contains(searchQuery, ignoreCase = true)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered) { hymn ->
                                Surface(
                                    onClick = {
                                        HapticFeedbackManager.smoothClick(context)
                                        editingHymn = hymn
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = "${hymn.number}. ${hymn.title}",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        },
                                        supportingContent = {
                                            Text(
                                                text = hymn.signature,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        },
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    HapticFeedbackManager.smoothClick(context)
                                                    editingHymn = hymn
                                                },
                                                colors = IconButtonDefaults.filledTonalIconButtonColors()
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                                            }
                                        },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        val filtered = allKeerthanes.filter {
                            it.number.toString().contains(searchQuery) ||
                                    it.title.contains(searchQuery, ignoreCase = true)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered) { keerthane ->
                                Surface(
                                    onClick = {
                                        HapticFeedbackManager.smoothClick(context)
                                        editingKeerthane = keerthane
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = "${keerthane.number}. ${keerthane.title}",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        },
                                        supportingContent = {
                                            Text(
                                                text = keerthane.signature,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        },
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    HapticFeedbackManager.smoothClick(context)
                                                    editingKeerthane = keerthane
                                                },
                                                colors = IconButtonDefaults.filledTonalIconButtonColors()
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                                            }
                                        },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                    )
                                }
                            }
                        }
                    }
                    2 -> {
                        val filtered = allOrderPages.filter {
                            it.pageNo.toString().contains(searchQuery) ||
                                    (it.title?.contains(searchQuery, ignoreCase = true) == true)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered) { page ->
                                Surface(
                                    onClick = {
                                        HapticFeedbackManager.smoothClick(context)
                                        editingOrderPage = page
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = "Page ${page.pageNo}. ${page.title ?: "Untitled"}",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        },
                                        supportingContent = {
                                            Text(
                                                text = "Type: ${page.type.uppercase()}",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        },
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    HapticFeedbackManager.smoothClick(context)
                                                    editingOrderPage = page
                                                },
                                                colors = IconButtonDefaults.filledTonalIconButtonColors()
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                                            }
                                        },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                    )
                                }
                            }
                        }
                    }
                    3 -> {
                        val filtered = allMangaloreHymns.filter {
                            it.number.toString().contains(searchQuery) ||
                                    it.title.contains(searchQuery, ignoreCase = true)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered) { hymn ->
                                Surface(
                                    onClick = {
                                        HapticFeedbackManager.smoothClick(context)
                                        editingMangaloreHymn = hymn
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = "${hymn.number}. ${hymn.title}",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        },
                                        supportingContent = {
                                            Text(
                                                text = hymn.signature,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        },
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    HapticFeedbackManager.smoothClick(context)
                                                    editingMangaloreHymn = hymn
                                                },
                                                colors = IconButtonDefaults.filledTonalIconButtonColors()
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                                            }
                                        },
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }
}
}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricEditorForm(
    title: String,
    initialTitle: String,
    initialSignature: String,
    initialLyrics: String,
    initialKannadaLyrics: String,
    showSignatureAndKannada: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (title: String, signature: String, lyrics: String, kannadaLyrics: String) -> Unit
) {
    val context = LocalContext.current
    var songTitle by remember { mutableStateOf(initialTitle) }
    var signature by remember { mutableStateOf(initialSignature) }
    var lyrics by remember { mutableStateOf(initialLyrics) }
    var kannadaLyrics by remember { mutableStateOf(initialKannadaLyrics) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            topBar = {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = {
                            HapticFeedbackManager.smoothClick(context)
                            onDismiss()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                HapticFeedbackManager.smoothClick(context)
                                onSave(songTitle, signature, lyrics, kannadaLyrics)
                            },
                            enabled = songTitle.isNotBlank() && lyrics.isNotBlank()
                        ) {
                            Text("SAVE", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = songTitle,
                    onValueChange = { songTitle = it },
                    label = { Text("Song Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                if (showSignatureAndKannada) {
                    OutlinedTextField(
                        value = signature,
                        onValueChange = { signature = it },
                        label = { Text("Signature") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                    )
                }

                OutlinedTextField(
                    value = lyrics,
                    onValueChange = { lyrics = it },
                    label = { Text("Lyrics (English / Rom)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    maxLines = 100,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                if (showSignatureAndKannada) {
                    OutlinedTextField(
                        value = kannadaLyrics,
                        onValueChange = { kannadaLyrics = it },
                        label = { Text("Lyrics (Kannada)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        maxLines = 100,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnnouncementsManagerPanel(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val service = remember { BroadcastMessageService(context) }

    var announcements by remember { mutableStateOf<List<InAppMessage>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingAnnouncement by remember { mutableStateOf<InAppMessage?>(null) }

    fun refresh() {
        scope.launch {
            isLoading = true
            announcements = service.getAllBroadcasts()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    if (showFormDialog || editingAnnouncement != null) {
        val activeModel = editingAnnouncement
        AnnouncementEditorDialog(
            announcement = activeModel,
            onDismiss = {
                showFormDialog = false
                editingAnnouncement = null
            },
            onSave = { item ->
                scope.launch {
                    val error = if (editingAnnouncement == null) {
                        service.createBroadcast(item)
                    } else {
                        service.updateBroadcast(item)
                    }
                    if (error == null) {
                        Toast.makeText(context, "Announcement saved to Supabase!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to save: $error", Toast.LENGTH_LONG).show()
                    }
                    showFormDialog = false
                    editingAnnouncement = null
                    refresh()
                }
            },
            onDelete = { id ->
                scope.launch {
                    val active = announcements.firstOrNull { it.id == id }
                    if (active != null && !active.imageUrl.isNullOrBlank()) {
                        service.deleteAnnouncementImage(active.imageUrl!!)
                    }
                    val error = service.deleteBroadcast(id)
                    if (error == null) {
                        Toast.makeText(context, "Announcement deleted!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to delete: $error", Toast.LENGTH_LONG).show()
                    }
                    editingAnnouncement = null
                    refresh()
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Announcements Manager", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onBackClick()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    HapticFeedbackManager.smoothClick(context)
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Announcement")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ExpressiveCircularProgress(size = 56.dp)
                }
            } else if (announcements.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No announcements created yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(announcements) { broadcast ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    HapticFeedbackManager.smoothClick(context)
                                    editingAnnouncement = broadcast
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = broadcast.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = broadcast.isActive,
                                        onCheckedChange = { isChecked ->
                                            scope.launch {
                                                val error = service.toggleBroadcastActive(broadcast.id, isChecked)
                                                if (error != null) {
                                                    Toast.makeText(context, "Failed to toggle status: $error", Toast.LENGTH_LONG).show()
                                                }
                                                refresh()
                                            }
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = broadcast.displayMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!broadcast.actionText.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = "${broadcast.actionText}: ${broadcast.actionUrl}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Created ${broadcast.createdAt.substringBefore("T")} • ${if (broadcast.isActive) "Active" else "Inactive"}" +
                                                (if (broadcast.targetVersion.isNullOrBlank()) "" else " • Target: v${broadcast.targetVersion}"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    var isRetriggering by remember { mutableStateOf(false) }
                                    TextButton(
                                        onClick = {
                                            HapticFeedbackManager.smoothClick(context)
                                            if (!isRetriggering) {
                                                isRetriggering = true
                                                scope.launch {
                                                    val newId = java.util.UUID.randomUUID().toString()
                                                    val error = service.retriggerBroadcast(broadcast.id, newId, broadcast)
                                                    isRetriggering = false
                                                    if (error == null) {
                                                        Toast.makeText(context, "Alert re-triggered successfully for all users!", Toast.LENGTH_SHORT).show()
                                                        refresh()
                                                    } else {
                                                        Toast.makeText(context, "Failed to re-trigger: $error", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isRetriggering && broadcast.isActive,
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Re-trigger Alert", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnnouncementEditorDialog(
    announcement: InAppMessage?,
    onDismiss: () -> Unit,
    onSave: (InAppMessage) -> Unit,
    onDelete: (id: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val service = remember { BroadcastMessageService(context) }
    
    var title by remember { mutableStateOf(announcement?.title ?: "") }
    var imageUrl by remember { mutableStateOf(announcement?.imageUrl ?: "") }
    var message by remember { mutableStateOf(announcement?.displayMessage ?: "") }
    var actionText by remember { mutableStateOf(announcement?.actionText ?: "") }
    var actionUrl by remember { mutableStateOf(announcement?.actionUrl ?: "") }
    var targetVersion by remember { mutableStateOf(announcement?.targetVersion ?: "") }
    var isActive by remember { mutableStateOf(announcement?.isActive ?: true) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val bytes = context.contentResolver.openInputStream(uri)?.readBytes()
                    if (bytes != null) {
                        Toast.makeText(context, "Uploading image to storage...", Toast.LENGTH_SHORT).show()
                        val fileName = "${java.util.UUID.randomUUID()}.jpg"
                        val url = service.uploadAnnouncementImage(fileName, bytes)
                        if (imageUrl.isNotBlank()) {
                            service.deleteAnnouncementImage(imageUrl)
                        }
                        imageUrl = url
                        Toast.makeText(context, "Image uploaded successfully!", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Upload failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            topBar = {
                TopAppBar(
                    title = { Text(if (announcement == null) "New Announcement" else "Edit Announcement", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = {
                            HapticFeedbackManager.smoothClick(context)
                            onDismiss()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        if (announcement != null) {
                            IconButton(onClick = {
                                HapticFeedbackManager.smoothClick(context)
                                onDelete(announcement.id)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        TextButton(
                            onClick = {
                                HapticFeedbackManager.smoothClick(context)
                                val item = InAppMessage(
                                    id = announcement?.id ?: java.util.UUID.randomUUID().toString(),
                                    title = title,
                                    message = if (imageUrl.isNotBlank()) "$message ||image_url=$imageUrl" else message,
                                    actionText = actionText.takeIf { it.isNotBlank() },
                                    actionUrl = actionUrl.takeIf { it.isNotBlank() },
                                    targetVersion = targetVersion.takeIf { it.isNotBlank() },
                                    isActive = isActive,
                                    createdAt = announcement?.createdAt ?: java.time.Instant.now().toString()
                                )
                                onSave(item)
                            },
                            enabled = title.isNotBlank() && message.isNotBlank()
                        ) {
                            Text("SAVE", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Announcement Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                // Image Selection Section
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Alert Image (Optional)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (imageUrl.isNotBlank()) {
                        Box(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                            coil.compose.AsyncImage(
                                model = imageUrl,
                                contentDescription = "Uploaded image",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        service.deleteAnnouncementImage(imageUrl)
                                        imageUrl = ""
                                        Toast.makeText(context, "Image removed!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove Image", tint = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Image")
                        }
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Announcement Message") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    maxLines = 20,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                OutlinedTextField(
                    value = actionText,
                    onValueChange = { actionText = it },
                    label = { Text("Button Text (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                OutlinedTextField(
                    value = actionUrl,
                    onValueChange = { actionUrl = it },
                    label = { Text("Button URL (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                OutlinedTextField(
                    value = targetVersion,
                    onValueChange = { targetVersion = it },
                    label = { Text("Target App Version (Optional)") },
                    placeholder = { Text("e.g. 5.0.0") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Active Status", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        Text(text = "Show this announcement popup to all users.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppConfigManagerPanel(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsViewModel: SettingsViewModel = viewModel()
    val remoteConfig by settingsViewModel.remoteAppConfig.collectAsState()
    val isLocalOverrides by settingsViewModel.isLocalOverridesEnabled.collectAsState()

    var castAppId by remember(remoteConfig.castAppId) { mutableStateOf(remoteConfig.castAppId ?: "") }
    var castReceiverUrl by remember(remoteConfig.castReceiverUrl) { mutableStateOf(remoteConfig.castReceiverUrl ?: "") }
    var forceMinVersion by remember(remoteConfig.forceUpdateMinVersion) { mutableStateOf(remoteConfig.forceUpdateMinVersion ?: "") }
    var forceMinBuild by remember(remoteConfig.forceUpdateMinBuildNumber) { mutableStateOf(remoteConfig.forceUpdateMinBuildNumber?.toString() ?: "") }
    var forceMessage by remember(remoteConfig.forceUpdateMessage) { mutableStateOf(remoteConfig.forceUpdateMessage ?: "") }
    var forceStoreUrl by remember(remoteConfig.forceUpdateAndroidStoreUrl) { mutableStateOf(remoteConfig.forceUpdateAndroidStoreUrl ?: "") }
    var adminEmails by remember(remoteConfig.adminEmails) {
        mutableStateOf(AdminPrefs.prettifyAdminEmailsConfig(remoteConfig.adminEmails))
    }
    var githubToken by remember(remoteConfig.githubMidiToken) { mutableStateOf(remoteConfig.githubMidiToken ?: "") }
    var midiHymnsRanges by remember(remoteConfig.midiHymnsRanges) { mutableStateOf(remoteConfig.midiHymnsRanges ?: "") }
    var midiKeerthanesRanges by remember(remoteConfig.midiKeerthanesRanges) { mutableStateOf(remoteConfig.midiKeerthanesRanges ?: "") }
    var masterRootPasscode by remember(remoteConfig.masterRootPasscode) { mutableStateOf(remoteConfig.masterRootPasscode ?: "2026") }

    var showGithubToken by remember { mutableStateOf(false) }

    fun saveValue(key: String, value: Any?) {
        settingsViewModel.saveConfigValue(key, value) { error ->
            if (error == null) {
                Toast.makeText(context, "Saved successfully!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to save: $error", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            TopAppBar(
                title = { Text("App Configuration", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onBackClick()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        settingsViewModel.refreshAppConfig()
                        Toast.makeText(context, "Refreshed configuration!", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isLocalOverrides) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(0.85f)) {
                                Text(
                                    "Local Testing Mode (On-Device)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLocalOverrides) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Saves config updates ONLY on this local device. Toggled off writes directly to the live Supabase database.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isLocalOverrides,
                                onCheckedChange = { settingsViewModel.setLocalOverridesEnabled(it) }
                            )
                        }
                        if (isLocalOverrides) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    HapticFeedbackManager.smoothClick(context)
                                    settingsViewModel.clearLocalOverrides()
                                    Toast.makeText(context, "Cleared local overrides!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                )
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Clear On-Device Overrides", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Feature Toggles",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            item {
                ConfigSwitchRow(
                    label = "Donations / Support Section Enabled",
                    subtitle = "Show or hide the 'Support the Project' section in Settings globally.",
                    checked = remoteConfig.paymentsEnabled == true,
                    onCheckedChange = { saveValue(com.reyzie.hymns.data.AppConfigKeys.PAYMENTS_ENABLED, it) }
                )
            }

            item {
                ConfigSwitchRow(
                    label = "Razorpay Payment Gateway Enabled",
                    subtitle = "Enable Razorpay (UPI, GPay, PhonePe, Cards) on Donation screen.",
                    checked = remoteConfig.isRazorpayEnabled != false,
                    onCheckedChange = { enabled ->
                        saveValue(com.reyzie.hymns.data.AppConfigKeys.IS_RAZORPAY_ENABLED, enabled)
                        scope.launch {
                            com.reyzie.hymns.data.SupabaseService.getInstance().updatePaymentGatewayEnabled("razorpay", enabled)
                        }
                    }
                )
            }

            item {
                ConfigSwitchRow(
                    label = "Adyen Payment Gateway Enabled",
                    subtitle = "Enable Adyen Global Payments on Donation screen.",
                    checked = remoteConfig.isAdyenEnabled == true,
                    onCheckedChange = { enabled ->
                        saveValue(com.reyzie.hymns.data.AppConfigKeys.IS_ADYEN_ENABLED, enabled)
                        scope.launch {
                            com.reyzie.hymns.data.SupabaseService.getInstance().updatePaymentGatewayEnabled("adyen", enabled)
                        }
                    }
                )
            }

            item {
                ConfigTextField(
                    label = "Master Root Access Passcode",
                    subtitle = "Passcode required to unlock Sudo Root Admin Mode (stored in Supabase app_config).",
                    value = masterRootPasscode,
                    onValueChange = { masterRootPasscode = it },
                    onSave = { saveValue(com.reyzie.hymns.data.AppConfigKeys.MASTER_ROOT_PASSCODE, masterRootPasscode.trim()) }
                )
            }

            item {
                ConfigSwitchRow(
                    label = "Christmas Time Active",
                    subtitle = "Enable Christmas theme, styling and carols globally.",
                    checked = remoteConfig.isChristmasTime == true,
                    onCheckedChange = { saveValue(AppConfigKeys.IS_CHRISTMAS_TIME, it) }
                )
            }

            item {
                ForceChristmasPushRow(
                    currentVersion = remoteConfig.christmasForcePushVersion ?: 0L,
                    onPush = { next -> saveValue(AppConfigKeys.CHRISTMAS_FORCE_PUSH_VERSION, next) }
                )
            }

            item {
                SeasonModeRow(
                    current = com.reyzie.hymns.ui.season.SeasonMode.parse(remoteConfig.seasonMode),
                    onSelect = { mode -> saveValue(AppConfigKeys.SEASON_MODE, mode.storageValue) }
                )
            }

            item {
                ForceSeasonPushRow(
                    currentVersion = remoteConfig.seasonForcePushVersion ?: 0L,
                    onPush = { next -> saveValue(AppConfigKeys.SEASON_FORCE_PUSH_VERSION, next) }
                )
            }

            item {
                ConfigSwitchRow(
                    label = "Mangalore Hymns Enabled",
                    subtitle = "Enable access to the Mangalore Hymns book.",
                    checked = remoteConfig.isMangaloreHymnsEnabled == true,
                    onCheckedChange = { saveValue(AppConfigKeys.IS_MANGALORE_HYMNS_ENABLED, it) }
                )
            }

            item {
                ConfigSwitchRow(
                    label = "Page Flip Option Visible",
                    subtitle = "Show page-turn transition settings for users.",
                    checked = remoteConfig.pageFlipVisible == true,
                    onCheckedChange = { saveValue(AppConfigKeys.PAGE_FLIP_VISIBLE, it) }
                )
            }

            item {
                ConfigSwitchRow(
                    label = "Presenter Mode (FreeShow Export)",
                    subtitle = "Enable church presentation slides & FreeShow export (Admin only).",
                    checked = remoteConfig.presenterModeEnabled == true,
                    onCheckedChange = { saveValue(AppConfigKeys.PRESENTER_MODE_ENABLED, it) }
                )
            }

            item {
                ConfigTextField(
                    label = "MIDI Hymns Ranges",
                    subtitle = "Gradually migrate hymns to .mid format (e.g. 1-10, 15, 20-30).",
                    value = midiHymnsRanges,
                    onValueChange = { midiHymnsRanges = it },
                    onSave = { saveValue(AppConfigKeys.MIDI_HYMNS_RANGES, midiHymnsRanges.trim()) }
                )
            }

            item {
                ConfigTextField(
                    label = "MIDI Keerthanes Ranges",
                    subtitle = "Gradually migrate keerthanes to .mid format (e.g. 1-5, 8).",
                    value = midiKeerthanesRanges,
                    onValueChange = { midiKeerthanesRanges = it },
                    onSave = { saveValue(AppConfigKeys.MIDI_KEERTHANES_RANGES, midiKeerthanesRanges.trim()) }
                )
            }

            item {
                ForceMidiRefreshCard(
                    onPush = {
                        // A new version number makes every device drop its saved tunes and tune list.
                        saveValue(AppConfigKeys.MIDI_REFRESH_VERSION, System.currentTimeMillis().toString())
                    },
                )
            }

            item {
                Text(
                    text = "Google Cast Configuration",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 16.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            item {
                ConfigSwitchRow(
                    label = "Google Cast Enabled",
                    subtitle = "Enable Google Cast media streaming capabilities.",
                    checked = remoteConfig.castEnabled == true,
                    onCheckedChange = { saveValue(AppConfigKeys.CAST_ENABLED, it) }
                )
            }

            item {
                ConfigTextField(
                    label = "Cast Application ID",
                    subtitle = "Application ID registered in Google Cast Console.",
                    value = castAppId,
                    onValueChange = { castAppId = it },
                    onSave = { saveValue(AppConfigKeys.CAST_APP_ID, castAppId.takeIf { it.isNotBlank() }) }
                )
            }

            item {
                ConfigTextField(
                    label = "Cast Receiver URL",
                    subtitle = "Receiver HTML custom web player address.",
                    value = castReceiverUrl,
                    onValueChange = { castReceiverUrl = it },
                    onSave = { saveValue(AppConfigKeys.CAST_RECEIVER_URL, castReceiverUrl.takeIf { it.isNotBlank() }) }
                )
            }

            item {
                Text(
                    text = "App Updates & Force Control",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 16.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            item {
                ConfigSwitchRow(
                    label = "Force App Update Active",
                    subtitle = "Prevent app usage if user is below required build version.",
                    checked = remoteConfig.forceUpdateEnabled == true,
                    onCheckedChange = { saveValue(AppConfigKeys.FORCE_UPDATE_ENABLED, it) }
                )
            }

            item {
                ConfigTextField(
                    label = "Minimum Required Version",
                    subtitle = "Minimum semantic version code (e.g. 1.2.0).",
                    value = forceMinVersion,
                    onValueChange = { forceMinVersion = it },
                    onSave = { saveValue(AppConfigKeys.FORCE_UPDATE_MIN_VERSION, forceMinVersion.takeIf { it.isNotBlank() }) }
                )
            }

            item {
                ConfigTextField(
                    label = "Minimum Required Build Number",
                    subtitle = "Minimum internal version code integer.",
                    value = forceMinBuild,
                    onValueChange = { forceMinBuild = it },
                    onSave = { saveValue(AppConfigKeys.FORCE_UPDATE_MIN_BUILD_NUMBER, forceMinBuild.toLongOrNull() ?: 0L) }
                )
            }

            item {
                ConfigTextField(
                    label = "Google Play Store URL",
                    subtitle = "URL to redirect users to download updates.",
                    value = forceStoreUrl,
                    onValueChange = { forceStoreUrl = it },
                    onSave = { saveValue(AppConfigKeys.FORCE_UPDATE_ANDROID_STORE_URL, forceStoreUrl.takeIf { it.isNotBlank() }) }
                )
            }

            item {
                ConfigTextField(
                    label = "Force Update Message",
                    subtitle = "Information card shown to users requesting update.",
                    value = forceMessage,
                    onValueChange = { forceMessage = it },
                    onSave = { saveValue(AppConfigKeys.FORCE_UPDATE_MESSAGE, forceMessage.takeIf { it.isNotBlank() }) }
                )
            }

            item {
                Text(
                    text = "System Settings & Keys",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 16.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            item {
                ConfigTextField(
                    label = "Admin Emails",
                    subtitle = "JSON object: email → roles array. Expand to edit / Prettify. Saved as jsonb object (not a string).",
                    value = adminEmails,
                    onValueChange = { adminEmails = it },
                    onSave = {
                        val pretty = AdminPrefs.prettifyAdminEmailsConfig(adminEmails)
                        if (pretty.isBlank()) {
                            Toast.makeText(context, "Admin emails cannot be empty", Toast.LENGTH_SHORT).show()
                            return@ConfigTextField
                        }
                        try {
                            org.json.JSONObject(pretty)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Invalid admin emails JSON: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            return@ConfigTextField
                        }
                        adminEmails = pretty
                        saveValue(AppConfigKeys.ADMIN_EMAILS, pretty)
                    }
                )
            }

            item {
                ConfigTextField(
                    label = "GitHub Sync Token",
                    subtitle = "Personal Access Token for committing lyric changes.",
                    value = githubToken,
                    onValueChange = { githubToken = it },
                    onSave = { saveValue(AppConfigKeys.GITHUB_MIDI_TOKEN, githubToken.takeIf { it.isNotBlank() }) },
                    visualTransformation = if (showGithubToken) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGithubToken = !showGithubToken }) {
                            Icon(
                                imageVector = if (showGithubToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ConfigSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(0.85f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ConfigTextField(
    label: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    var showExpandedDialog by remember { mutableStateOf(false) }

    if (showExpandedDialog) {
        ExpandedJsonEditorDialog(
            title = label,
            subtitle = subtitle,
            initialValue = value,
            onDismiss = { showExpandedDialog = false },
            onSave = { newValue ->
                onValueChange(newValue)
                onSave()
            }
        )
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = visualTransformation,
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
                    if (trailingIcon != null) {
                        trailingIcon()
                    }
                    IconButton(onClick = { showExpandedDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "Expand Editor",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onSave) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Save Value",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun ExpandedJsonEditorDialog(
    title: String,
    subtitle: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }

    val jsonStatus = remember(text) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@remember null
        try {
            if (trimmed.startsWith("{")) {
                org.json.JSONObject(trimmed)
                "Valid JSON Object ✓"
            } else if (trimmed.startsWith("[")) {
                org.json.JSONArray(trimmed)
                "Valid JSON Array ✓"
            } else null
        } catch (e: Exception) {
            "Invalid JSON: ${e.localizedMessage}"
        }
    }

    val isValidJson = jsonStatus?.startsWith("Valid JSON") == true
    val isInvalidJson = jsonStatus?.startsWith("Invalid JSON") == true

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Toolbar / Quick Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val trimmed = text.trim()
                            try {
                                // Prefer admin-emails normalizer so legacy "\n" string values format correctly.
                                val pretty = AdminPrefs.prettifyAdminEmailsConfig(trimmed)
                                if (pretty.isNotBlank()) {
                                    text = pretty
                                } else if (trimmed.startsWith("{")) {
                                    text = org.json.JSONObject(trimmed).toString(2)
                                } else if (trimmed.startsWith("[")) {
                                    text = org.json.JSONArray(trimmed).toString(2)
                                }
                            } catch (_: Exception) {}
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Prettify / Format JSON", style = MaterialTheme.typography.labelMedium)
                    }

                    jsonStatus?.let { status ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isValidJson) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            contentColor = if (isValidJson) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        ) {
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Monospace Multiline Editor Area
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f),
                    border = BorderStroke(
                        1.dp,
                        if (isInvalidJson) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            onSave(text)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save & Apply")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FreeShowAnalyticsPanel(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloads by remember { mutableStateOf<List<com.reyzie.hymns.data.FreeShowDownloadRow>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf("all") } // "all", "30d", "7d", "today"

    fun loadData() {
        scope.launch {
            isLoading = true
            downloads = com.reyzie.hymns.data.SupabaseService.getInstance().fetchFreeShowDownloads(limitCount = 1000)
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    val todayStr = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }

    val filteredDownloads = remember(downloads, selectedFilter, todayStr) {
        when (selectedFilter) {
            "today" -> downloads.filter { (it.downloadedAt?.take(10)) == todayStr }
            "7d" -> {
                val cal = java.util.Calendar.getInstance()
                cal.add(java.util.Calendar.DAY_OF_YEAR, -7)
                val cutoff = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
                downloads.filter { (it.downloadedAt?.take(10) ?: "") >= cutoff }
            }
            "30d" -> {
                val cal = java.util.Calendar.getInstance()
                cal.add(java.util.Calendar.DAY_OF_YEAR, -30)
                val cutoff = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
                downloads.filter { (it.downloadedAt?.take(10) ?: "") >= cutoff }
            }
            else -> downloads
        }
    }

    val dailyCounts = remember(filteredDownloads) {
        filteredDownloads.groupBy { it.downloadedAt?.take(10) ?: "Unknown" }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.first }
    }

    val maxDailyCount = remember(dailyCounts) {
        dailyCounts.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    }

    val topSongs = remember(filteredDownloads) {
        filteredDownloads.filter { !it.songTitle.isNullOrBlank() }
            .groupBy {
                val cat = it.category?.lowercase() ?: "song"
                val num = it.songNumber ?: 0
                "$cat:$num:${it.songTitle}"
            }
            .map { (key, list) ->
                val parts = key.split(":")
                val cat = parts.getOrNull(0) ?: "song"
                val num = parts.getOrNull(1)?.toIntOrNull() ?: 0
                val title = parts.drop(2).joinToString(":")
                Triple(cat, num, title) to list.size
            }
            .sortedByDescending { it.second }
            .take(15)
    }

    val totalCount = filteredDownloads.size
    val todayCount = downloads.count { (it.downloadedAt?.take(10)) == todayStr }
    val sundayBundlesCount = filteredDownloads.count { it.downloadType == "setlist" }
    val androidCount = filteredDownloads.count { it.source.equals("android", ignoreCase = true) }
    val webCount = filteredDownloads.count { it.source.equals("web", ignoreCase = true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("FreeShow Analytics", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "Live presentation download statistics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onBackClick()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        loadData()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading && downloads.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveCircularProgress()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Timeframe Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "All Time",
                            "30d" to "30 Days",
                            "7d" to "7 Days",
                            "today" to "Today"
                        ).forEach { (key, label) ->
                            val isSelected = selectedFilter == key
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    HapticFeedbackManager.smoothClick(context)
                                    selectedFilter = key
                                },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }

                    // Key Metric Cards (2x2 Grid)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Total Downloads", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("$totalCount", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("in selected period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f))
                                }
                            }

                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Today", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("$todayCount", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(todayStr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.65f))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Sunday Bundles", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("$sundayBundlesCount", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Multi-song packs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.65f))
                                }
                            }

                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Source Split", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("$androidCount / $webCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Android / Web", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f))
                                }
                            }
                        }
                    }

                    // Daily Downloads Trend Section
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Downloads by Day",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (dailyCounts.isEmpty()) {
                                Text(
                                    "No downloads logged yet for this period.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                dailyCounts.take(14).forEach { (dayString, count) ->
                                    val isToday = dayString == todayStr
                                    val ratio = count.toFloat() / maxDailyCount.toFloat()

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isToday) "$dayString (Today)" else dayString,
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                fontSize = 13.sp
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isToday) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = "$count ${if (count == 1) "download" else "downloads"}",
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isToday) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        LinearProgressIndicator(
                                            progress = { ratio.coerceIn(0.05f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Top Downloaded Songs Leaderboard
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Stars, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Top Downloaded Songs",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (topSongs.isEmpty()) {
                                Text(
                                    "No song downloads recorded in this timeframe.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                topSongs.forEachIndexed { index, (triple, count) ->
                                    val (cat, num, title) = triple
                                    val catLabel = when (cat) {
                                        "keerthane" -> "Keerthane"
                                        "mt" -> "M.T."
                                        else -> "Hymn"
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (index < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    "#${index + 1}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (index < 3) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "$catLabel $num — $title",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "$count",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Recent Downloads Feed
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Recent Activity Log",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (filteredDownloads.isEmpty()) {
                                Text(
                                    "No activity to display.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                filteredDownloads.take(15).forEach { row ->
                                    val dateDisplay = row.downloadedAt?.replace("T", " ")?.take(16) ?: "Just now"
                                    val isSetlist = row.downloadType == "setlist"
                                    val title = if (isSetlist) "Sunday Service Bundle" else (row.songTitle ?: "Custom Slide Deck")

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(dateDisplay, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(row.source.uppercase(), fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSetlist) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = if (isSetlist) "SETLIST" else (row.language?.uppercase() ?: ".PROJECT"),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSetlist) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Admin action: force the server's Christmas value onto every device once. */
@Composable
private fun ForceChristmasPushRow(currentVersion: Long, onPush: (Long) -> Unit) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(0.65f)) {
            Text("Force Christmas config push", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Push version: $currentVersion. Applies the Christmas Time value above to every phone once.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Button(onClick = {
            HapticFeedbackManager.smoothClick(context)
            confirm = true
        }) { Text("Force push") }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Force Christmas config push?") },
            text = { Text("Every phone will be set to the server's Christmas value once, overriding what users chose. Users can still change it afterwards.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onPush(currentVersion + 1)
                }) { Text("Push") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

private fun seasonModeLabel(mode: com.reyzie.hymns.ui.season.SeasonMode): String = when (mode) {
    com.reyzie.hymns.ui.season.SeasonMode.Auto -> "Automatic (church calendar)"
    com.reyzie.hymns.ui.season.SeasonMode.Off -> "Off for everyone"
    is com.reyzie.hymns.ui.season.SeasonMode.Forced -> "Force: " + mode.season.name
        .lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

/** Admin setting: Lent to Pentecost theme mode (automatic, off, or force one season to preview). */
@Composable
private fun SeasonModeRow(
    current: com.reyzie.hymns.ui.season.SeasonMode,
    onSelect: (com.reyzie.hymns.ui.season.SeasonMode) -> Unit,
) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val options = listOf(
        com.reyzie.hymns.ui.season.SeasonMode.Auto,
        com.reyzie.hymns.ui.season.SeasonMode.Off,
    ) + com.reyzie.hymns.ui.season.LiturgicalSeason.entries.map { com.reyzie.hymns.ui.season.SeasonMode.Forced(it) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(0.6f)) {
            Text("Season theme (Lent to Pentecost)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Now: ${seasonModeLabel(current)}. Force a season to preview it on every phone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            OutlinedButton(onClick = {
                HapticFeedbackManager.smoothClick(context)
                open = true
            }) { Text("Change") }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(seasonModeLabel(mode)) },
                        onClick = {
                            open = false
                            if (mode != current) onSelect(mode)
                        }
                    )
                }
            }
        }
    }
}

/** Admin action: switch the season theme back on for every phone once. */
@Composable
private fun ForceSeasonPushRow(currentVersion: Long, onPush: (Long) -> Unit) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(0.65f)) {
            Text("Force season theme push", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Push version: $currentVersion. Turns the season theme back on for users who switched it off.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Button(onClick = {
            HapticFeedbackManager.smoothClick(context)
            confirm = true
        }) { Text("Force push") }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Force season theme push?") },
            text = { Text("Every phone will turn the season theme back on once, overriding users who switched it off. They can still switch it off afterwards.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onPush(currentVersion + 1)
                }) { Text("Push") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

/** Admin action: make every device re-download MIDI tunes so newly added files show up. */
@Composable
private fun ForceMidiRefreshCard(onPush: () -> Unit) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Force push MIDI updates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Made a change in the MIDI repo? This makes every device clear its saved tunes and tune list the next time it opens the app, so new and changed files appear automatically.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            Button(onClick = {
                HapticFeedbackManager.smoothClick(context)
                confirm = true
            }) { Text("Push MIDI refresh to all devices") }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Push MIDI refresh?") },
            text = { Text("Every device will re-download MIDI tunes the next time it connects. This is safe, but uses a little data.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onPush()
                }) { Text("Push") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}
