package com.retem.app.ui

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Camera as CameraFill
import com.adamglin.phosphoricons.fill.ClockCounterClockwise as HistoryFill
import com.adamglin.phosphoricons.fill.House as HouseFill
import com.adamglin.phosphoricons.fill.SlidersHorizontal as SlidersFill
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.ClockCounterClockwise
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.SlidersHorizontal
import com.retem.app.data.UtilityType
import com.retem.app.ui.components.UpdateDialog
import com.retem.app.ui.screens.AppUpdaterScreen
import com.retem.app.ui.screens.ChangelogScreen
import com.retem.app.ui.screens.DashboardScreen
import com.retem.app.ui.screens.HistoryScreen
import com.retem.app.ui.screens.QuickSetupScreen
import com.retem.app.ui.screens.RatesSetupScreen
import com.retem.app.ui.screens.ScannerScreen
import com.retem.app.ui.theme.RetemBackground
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemCardSolid
import com.retem.app.ui.theme.RetemWhite

private const val ROUTE_UPDATER = "updater"
private const val ROUTE_CHANGELOG = "changelog"

private enum class RetemTab(
    val route: String,
    val label: String,
    val regularIcon: ImageVector,
    val fillIcon: ImageVector
) {
    DASHBOARD("dashboard", "Home", PhosphorIcons.Regular.House, PhosphorIcons.Fill.HouseFill),
    SCAN("scan", "Scan", PhosphorIcons.Regular.Camera, PhosphorIcons.Fill.CameraFill),
    HISTORY("history", "History", PhosphorIcons.Regular.ClockCounterClockwise, PhosphorIcons.Fill.HistoryFill),
    RATES("rates", "Settings", PhosphorIcons.Regular.SlidersHorizontal, PhosphorIcons.Fill.SlidersFill)
}

@Composable
fun RetemNavHost(viewModel: RetemViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var scanUtilityTarget by remember { mutableStateOf(UtilityType.ELECTRICITY) }
    var scanLaunchNonce by remember { mutableIntStateOf(0) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: RetemTab.DASHBOARD.route
    val showQuickSetup = !uiState.isLoading && uiState.showQuickSetup
    val showFloatingNav = !showQuickSetup && currentRoute != ROUTE_UPDATER && currentRoute != ROUTE_CHANGELOG

    fun navigateToTab(route: String) {
        if (currentRoute != route) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        navController.navigate(route) {
            popUpTo(RetemTab.DASHBOARD.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Show update dialog only when not on Quick Setup or the dedicated App Updates screen
    if (!showQuickSetup && currentRoute != ROUTE_UPDATER) {
        updaterState.availableUpdate?.let { updateInfo ->
            UpdateDialog(
                updateInfo = updateInfo,
                isDownloading = updaterState.isDownloading,
                downloadProgress = updaterState.downloadProgress,
                needsInstallPermission = updaterState.needsInstallPermission,
                onDownloadAndInstall = { viewModel.downloadAndInstallUpdate(context) },
                onOpenPermissionSettings = { viewModel.openInstallPermissionSettings(context) },
                onDismiss = { viewModel.dismissUpdateDialog() }
            )
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    RetemBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showQuickSetup) {
                QuickSetupScreen(
                    onComplete = { elecProvider, elecStart, waterProvider, waterStart, days ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.completeQuickSetup(
                            elecProvider = elecProvider,
                            elecInitialReading = elecStart,
                            waterProvider = waterProvider,
                            waterInitialReading = waterStart,
                            durationDays = days
                        )
                    },
                    onSkip = { viewModel.skipQuickSetup() }
                )
            } else {
                NavHost(
                    navController = navController,
                    startDestination = RetemTab.DASHBOARD.route,
                    enterTransition = { fadeIn(animationSpec = tween(170)) },
                    exitTransition = { fadeOut(animationSpec = tween(130)) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(RetemTab.DASHBOARD.route) {
                        DashboardScreen(
                            uiState = uiState,
                            onScanClick = { utility ->
                                scanUtilityTarget = utility
                                scanLaunchNonce += 1
                                navigateToTab(RetemTab.SCAN.route)
                            },
                            onOpenRates = {
                                navigateToTab(RetemTab.RATES.route)
                            },
                            onShareBill = {
                                val summary = viewModel.buildBillSummaryText()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Retem Utility Estimate")
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Bill Summary"))
                            },
                            onStartNextCycle = {
                                val days = uiState.totalDays.toLong().coerceIn(1L, 730L)
                                viewModel.startNewCustomCycle(System.currentTimeMillis(), days)
                            }
                        )
                    }
                    composable(RetemTab.SCAN.route) {
                        ScannerScreen(
                            viewModel = viewModel,
                            initialUtility = scanUtilityTarget,
                            launchNonce = scanLaunchNonce,
                            onSaved = {
                                navController.navigate(RetemTab.DASHBOARD.route) {
                                    popUpTo(RetemTab.DASHBOARD.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable(RetemTab.HISTORY.route) {
                        HistoryScreen(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                    composable(RetemTab.RATES.route) {
                        RatesSetupScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenUpdater = {
                                navController.navigate(ROUTE_UPDATER) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenChangelog = {
                                navController.navigate(ROUTE_CHANGELOG) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable(ROUTE_UPDATER) {
                        AppUpdaterScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(ROUTE_CHANGELOG) {
                        ChangelogScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            // Soft bottom fade behind floating nav bar on non-camera screens
            if (showFloatingNav && currentRoute != RetemTab.SCAN.route) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xE0000000),
                                    Color(0xFF000000)
                                )
                            )
                        )
                )
            }

            // Custom solid dark pill snackbar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showFloatingNav) 92.dp else 20.dp, start = 20.dp, end = 20.dp)
            ) { data ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RetemCardSolid,
                    border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.55f)),
                    shadowElevation = 10.dp
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RetemWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            // Floating solid rounded pill navigation bar
            if (showFloatingNav) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = RetemCardSolid,
                        border = BorderStroke(1.dp, RetemCardBorder),
                        shadowElevation = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RetemTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) RetemBlueSubtle else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "nav_pill_bg"
                                )
                                val pillBorder by animateColorAsState(
                                    targetValue = if (selected) RetemBlue.copy(alpha = 0.4f) else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "nav_pill_border"
                                )
                                val iconTint by animateColorAsState(
                                    targetValue = if (selected) RetemBlueLight else Color(0xCCFFFFFF),
                                    animationSpec = tween(180),
                                    label = "nav_icon_tint"
                                )
                                val labelTint by animateColorAsState(
                                    targetValue = if (selected) RetemWhite else Color(0xB8FFFFFF),
                                    animationSpec = tween(180),
                                    label = "nav_label_tint"
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(pillBg)
                                        .border(1.dp, pillBorder, CircleShape)
                                        .clickable(role = Role.Tab) {
                                            navigateToTab(tab.route)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.fillIcon else tab.regularIcon,
                                        contentDescription = tab.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = labelTint
                                        ),
                                        maxLines = 1,
                                        softWrap = false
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
