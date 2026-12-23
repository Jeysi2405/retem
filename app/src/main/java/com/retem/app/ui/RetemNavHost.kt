package com.retem.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.retem.app.ui.screens.RatesSetupScreen
import com.retem.app.ui.screens.ScannerScreen
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemCardSolid
import com.retem.app.ui.theme.RetemDotVignetteBackground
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
    RATES("rates", "Settings", PhosphorIcons.Regular.SlidersHorizontal, PhosphorIcons.Fill.SlidersFill),
    HISTORY("history", "History", PhosphorIcons.Regular.ClockCounterClockwise, PhosphorIcons.Fill.HistoryFill)
}

@Composable
fun RetemNavHost(viewModel: RetemViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var scanUtilityTarget by remember { mutableStateOf(UtilityType.ELECTRICITY) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: RetemTab.DASHBOARD.route
    val showFloatingNav = currentRoute != ROUTE_UPDATER && currentRoute != ROUTE_CHANGELOG

    // Show update dialog only when not already viewing the dedicated App Updates screen
    if (currentRoute != ROUTE_UPDATER) {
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

    RetemDotVignetteBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = RetemTab.DASHBOARD.route,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (currentRoute == RetemTab.SCAN.route) Modifier
                        else Modifier.statusBarsPadding()
                    )
            ) {
                composable(RetemTab.DASHBOARD.route) {
                    DashboardScreen(
                        uiState = uiState,
                        onScanClick = { utility ->
                            scanUtilityTarget = utility
                            navController.navigate(RetemTab.SCAN.route) {
                                launchSingleTop = true
                            }
                        },
                        onOpenRates = {
                            navController.navigate(RetemTab.RATES.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(RetemTab.SCAN.route) {
                    ScannerScreen(
                        viewModel = viewModel,
                        initialUtility = scanUtilityTarget,
                        onSaved = {
                            navController.navigate(RetemTab.DASHBOARD.route) {
                                popUpTo(RetemTab.DASHBOARD.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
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
                composable(RetemTab.HISTORY.route) {
                    HistoryScreen(
                        uiState = uiState,
                        viewModel = viewModel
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

            // Snackbar above floating nav bar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showFloatingNav) 88.dp else 18.dp, start = 16.dp, end = 16.dp)
            )

            // Floating rounded pill nav bar with active screen indicator + compact whiter icons & labels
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
                        color = RetemCardSolid.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, RetemCardBorder),
                        shadowElevation = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RetemTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val tintColor = if (selected) RetemWhite else Color(0xCCFFFFFF)

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (selected) RetemBlueSubtle else Color.Transparent)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            navController.navigate(tab.route) {
                                                popUpTo(RetemTab.DASHBOARD.route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                        .padding(vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.fillIcon else tab.regularIcon,
                                        contentDescription = tab.label,
                                        tint = if (selected) RetemBlue else tintColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = tintColor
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
