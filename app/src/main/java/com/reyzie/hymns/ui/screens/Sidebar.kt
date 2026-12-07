@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.reyzie.hymns.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.reyzie.hymns.ui.theme.contentOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reyzie.hymns.ui.viewmodels.AuthViewModel
import com.reyzie.hymns.utils.HapticFeedbackManager
import io.github.jan.supabase.auth.status.SessionStatus

@Composable
fun Sidebar(
    navController: NavHostController,
    onCloseDrawer: () -> Unit,
    onSettingsClick: () -> Unit,
    onPraiseAppClick: () -> Unit = {},
    onTicketsClick: () -> Unit = {},
    onAboutDeveloperClick: () -> Unit = {},
    onProfileEditClick: () -> Unit = {},
    onAdminControlsClick: () -> Unit = {},
    isAdmin: Boolean = false,
    authViewModel: AuthViewModel = viewModel(),
    isMangaloreHymnsEnabled: Boolean = false,
    onChangeSectionClick: () -> Unit = {},
    onSignInClick: () -> Unit = {}
) {
    val sessionStatus by authViewModel.sessionStatus.collectAsState()
    val isLoggedIn = sessionStatus is SessionStatus.Authenticated
    val accountLabel by authViewModel.accountDisplayName.collectAsState()
    var resolvedName by remember { mutableStateOf(accountLabel) }
    LaunchedEffect(isLoggedIn, accountLabel) {
        if (isLoggedIn) {
            resolvedName = authViewModel.resolveAccountDisplayName()
        }
    }

    ModalDrawerSheet(
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.width(320.dp)
    ) {
        val scrollState = rememberScrollState()
        val context = LocalContext.current
        var exitTapCount by remember { mutableIntStateOf(0) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(vertical = 12.dp)
        ) {
            com.reyzie.hymns.ui.season.SeasonDrawerHeader()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable {
                        if (com.reyzie.hymns.data.AdminPrefs.isSudoAdminEnabled(context)) {
                            exitTapCount++
                            if (exitTapCount >= 3) {
                                exitTapCount = 0
                                com.reyzie.hymns.data.AdminPrefs.setSudoAdminEnabled(context, false)
                                Toast.makeText(context, "🔒 Sudo Admin Mode Exited", Toast.LENGTH_LONG).show()
                                onCloseDrawer()
                            }
                        }
                    },
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        val iconBg = MaterialTheme.colorScheme.primary
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Church,
                                contentDescription = "App Icon",
                                tint = iconBg.contentOn(),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        val headerBg = MaterialTheme.colorScheme.primaryContainer
                        Text(
                            text = "CSI Hymns & Lyrics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = headerBg.contentOn()
                        )
                        Text(
                            text = "Praise The Lord!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = headerBg.contentOn().copy(alpha = 0.8f)
                        )
                    }
                }
            }

            SidebarSectionLabel("Account")
            SidebarListBlock {
                if (!isLoggedIn) {
                    SidebarDrawerItem(
                        icon = Icons.AutoMirrored.Outlined.Login,
                        label = "Login / Sign up",
                        onClick = {
                            HapticFeedbackManager.smoothClick(context)
                            onCloseDrawer()
                            onSignInClick()
                        }
                    )
                } else {
                    SidebarDrawerItem(
                        icon = Icons.Outlined.AccountCircle,
                        label = resolvedName,
                        onClick = {
                            HapticFeedbackManager.smoothClick(context)
                            onCloseDrawer()
                            onProfileEditClick()
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    SidebarDrawerItem(
                        icon = Icons.Outlined.Edit,
                        label = "Profile",
                        onClick = {
                            HapticFeedbackManager.smoothClick(context)
                            onCloseDrawer()
                            onProfileEditClick()
                        }
                    )
                }
            }



            SidebarSectionLabel("Explore")
            SidebarListBlock {
                SidebarDrawerItem(
                    icon = Icons.Outlined.Storefront,
                    label = "Praise and Worship App",
                    onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onCloseDrawer()
                        onPraiseAppClick()
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SidebarDrawerItem(
                    icon = Icons.Outlined.ConfirmationNumber,
                    label = "Tickets Submitted",
                    onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onCloseDrawer()
                        onTicketsClick()
                    }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            SidebarSectionLabel("More")
            SidebarListBlock {
                SidebarDrawerItem(
                    icon = Icons.Outlined.Settings,
                    label = "Settings",
                    onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onCloseDrawer()
                        onSettingsClick()
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                SidebarDrawerItem(
                    icon = Icons.Outlined.Person,
                    label = "About Developer",
                    onClick = {
                        HapticFeedbackManager.smoothClick(context)
                        onCloseDrawer()
                        onAboutDeveloperClick()
                    }
                )
            }

            if (isAdmin) {
                SidebarSectionLabel("Admin")
                SidebarListBlock {
                    SidebarDrawerItem(
                        icon = Icons.Outlined.AdminPanelSettings,
                        label = "Admin Controls",
                        onClick = {
                            HapticFeedbackManager.smoothClick(context)
                            onCloseDrawer()
                            onAdminControlsClick()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SidebarSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun SidebarDrawerItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
        },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
        shape = MaterialTheme.shapes.large
    )
}

@Composable
private fun SidebarListBlock(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp),
            content = content
        )
    }
}

// Legacy alias
@Composable
fun SidebarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) = SidebarDrawerItem(icon = icon, label = label, onClick = onClick)
