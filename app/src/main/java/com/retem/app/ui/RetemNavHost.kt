package com.retem.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.retem.app.data.UtilityType
import com.retem.app.ui.components.UpdateDialog
import com.retem.app.ui.screens.DashboardScreen
import com.retem.app.ui.screens.HistoryScreen
import com.retem.app.ui.screens.RatesSetupScreen
import com.retem.app.ui.screens.ScannerScreen
import com.retem.app.ui.theme.RetemBlack
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemSurface
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite

private enum class RetemTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Home", Icons.Default.Dashboard),
    SCAN("scan", "Scan", Icons.Default.CameraAlt),
    RATES("rates", "Rates", Icons.Default.Tune),
    HISTORY("history", "History", Icons.Default.History)
}

@Composable
fun RetemNavHost(viewModel: RetemViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var scanUtilityTarget by remember { mutableStateOf(UtilityType.ELECTRICITY) }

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

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: RetemTab.DASHBOARD.route

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        containerColor = RetemBlack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = RetemSurface) {
                RetemTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(RetemTab.DASHBOARD.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = RetemWhite,
                            selectedTextColor = RetemBlue,
                            indicatorColor = RetemBlueSubtle,
                            unselectedIconColor = RetemTextSecondary,
                            unselectedTextColor = RetemTextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RetemTab.DASHBOARD.route,
            modifier = Modifier.padding(innerPadding)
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
                    viewModel = viewModel
                )
            }
            composable(RetemTab.HISTORY.route) {
                HistoryScreen(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}
