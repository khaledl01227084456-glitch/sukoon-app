package com.sukoon.appfreezer.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sukoon.appfreezer.ui.theme.SukoonColors

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
fun SukoonMainScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = remember {
        listOf(
            NavTab("الرئيسية", Icons.Rounded.Shield),
            NavTab("التطبيقات", Icons.Rounded.Apps),
            NavTab("الإعدادات", Icons.Rounded.Tune)
        )
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = SukoonColors.Background,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = SukoonColors.SurfaceElevated,
                        contentColor = SukoonColors.TextPrimary
                    )
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = SukoonColors.Surface,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = selectedTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SukoonColors.EmeraldBright,
                                selectedTextColor = SukoonColors.EmeraldBright,
                                indicatorColor = SukoonColors.EmeraldContainer,
                                unselectedIconColor = SukoonColors.TextMuted,
                                unselectedTextColor = SukoonColors.TextMuted
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Crossfade(targetState = selectedTab, label = "tab_crossfade") { tabIndex ->
                    when (tabIndex) {
                        0 -> HomeTab(
                            state = state,
                            onMasterClick = viewModel::onMasterButtonClicked,
                            onLockAgain = viewModel::lockSelected,
                            onUnlockAll = viewModel::unlockAll,
                            onModeSelect = viewModel::setMode,
                            onOpenAppsTab = { selectedTab = 1 },
                            onOpenSettingsTab = { selectedTab = 2 },
                            onGrantShizuku = viewModel::requestShizukuPermission,
                            onOpenAccessibility = viewModel::openAccessibilitySettings,
                            onRefresh = {
                                viewModel.refreshEnvironment()
                                viewModel.loadApps()
                            }
                        )

                        1 -> AppsTab(
                            state = state,
                            onSearchChange = viewModel::onSearchChange,
                            onFilterChange = viewModel::onFilterChange,
                            onToggleSelect = viewModel::toggleAppSelected,
                            onClearSelected = viewModel::clearAllSelected,
                            onLockSingle = viewModel::lockSingleApp,
                            onUnlockSingle = { pkg -> viewModel.unlockSingleApp(pkg, launchAfter = false) },
                            onTempLaunch = { pkg -> viewModel.unlockSingleApp(pkg, launchAfter = true) },
                            onRefresh = viewModel::loadApps
                        )

                        2 -> SettingsTab(
                            state = state,
                            onModeSelect = viewModel::setMode,
                            onShowSystemToggle = viewModel::setShowSystemApps,
                            onConfirmFreezeToggle = viewModel::setConfirmBeforeFreeze,
                            onGrantShizuku = viewModel::requestShizukuPermission,
                            onOpenShizuku = viewModel::openShizukuApp,
                            onOpenAccessibility = viewModel::openAccessibilitySettings,
                            onEmergencyUnlock = viewModel::unlockAll
                        )
                    }
                }
            }

            if (state.showFreezeConfirmDialog) {
                AlertDialog(
                    onDismissRequest = viewModel::dismissFreezeDialog,
                    containerColor = SukoonColors.SurfaceElevated,
                    title = {
                        Text(
                            text = "تأكيد التجميد الكامل",
                            color = SukoonColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Text(
                            text = "هيتجمّد ${state.selectedPackagesCount} تطبيق تماماً — مش هيشتغلوا في الخلفية ومش هيوصل لهم إنترنت، وأيقوناتهم هتختفي مؤقتاً لحد ما تضغط «فتح التطبيقات». بياناتك جوه التطبيقات محفوظة بالكامل ومش بتتمسح.",
                            color = SukoonColors.TextSecondary
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = viewModel::confirmAndLock,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SukoonColors.Emerald,
                                contentColor = SukoonColors.Background
                            )
                        ) {
                            Text("تجميد الآن", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissFreezeDialog) {
                            Text("إلغاء", color = SukoonColors.TextSecondary)
                        }
                    }
                )
            }
        }
    }
}
