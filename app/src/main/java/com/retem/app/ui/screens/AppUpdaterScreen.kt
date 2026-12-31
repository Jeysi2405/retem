package com.retem.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.ArrowCircleDown as UpdateFill
import com.adamglin.phosphoricons.fill.CheckCircle as CheckFill
import com.adamglin.phosphoricons.regular.ArrowSquareOut
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.retem.app.BuildConfig
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemScreenHeader
import com.retem.app.ui.theme.RetemBlack
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemCardElevated
import com.retem.app.ui.theme.RetemDivider
import com.retem.app.ui.theme.RetemScreenPadding
import com.retem.app.ui.theme.RetemSuccess
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite
import com.retem.app.updater.AppUpdater

@Composable
fun AppUpdaterScreen(
    viewModel: RetemViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RetemScreenPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        RetemScreenHeader(title = "App Updates", onBack = onBack)

        // Current Version & Status Card
        RetemCardSurface(
            borderColor = if (updaterState.availableUpdate != null) RetemBlue.copy(alpha = 0.6f) else RetemCardBorder
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (updaterState.availableUpdate != null) PhosphorIcons.Fill.UpdateFill else PhosphorIcons.Fill.CheckFill,
                            contentDescription = null,
                            tint = if (updaterState.availableUpdate != null) RetemBlue else RetemSuccess,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Retem v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = updaterState.lastStatusText ?: "GitHub Releases",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (updaterState.availableUpdate != null) RetemBlueLight else RetemTextSecondary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = RetemBlueSubtle
                    ) {
                        Text(
                            text = "Build ${BuildConfig.VERSION_CODE}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RetemBlueLight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Available update details & download progress
                updaterState.availableUpdate?.let { info ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RetemBlack,
                        border = BorderStroke(1.dp, RetemCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "v${info.latestVersion}",
                                style = MaterialTheme.typography.titleMedium,
                                color = RetemBlueLight
                            )
                            Text(
                                text = info.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RetemWhite
                            )
                        }
                    }

                    if (updaterState.isDownloading) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { updaterState.downloadProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = RetemBlue,
                                trackColor = RetemCardElevated,
                                strokeCap = StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                            Text(
                                text = "Downloading ${(updaterState.downloadProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = RetemTextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (updaterState.needsInstallPermission) {
                                viewModel.openInstallPermissionSettings(context)
                            } else {
                                viewModel.downloadAndInstallUpdate(context)
                            }
                        },
                        enabled = !updaterState.isDownloading,
                        colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.DownloadSimple,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (updaterState.needsInstallPermission) "Allow Install" else "Download & Install v${info.latestVersion}",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Check for updates button
                OutlinedButton(
                    onClick = { viewModel.checkForUpdates(silent = false) },
                    enabled = !updaterState.isChecking && !updaterState.isDownloading,
                    border = BorderStroke(1.dp, RetemBlue),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (updaterState.isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = RetemWhite
                        )
                    } else {
                        Text("Check for Updates", color = RetemWhite, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Updater Preferences Card
        RetemCardSurface {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Auto-Check", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Check on launch",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemTextSecondary
                        )
                    }
                    Switch(
                        checked = updaterState.autoCheckEnabled,
                        onCheckedChange = { viewModel.setAutoCheckUpdates(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RetemWhite,
                            checkedTrackColor = RetemBlue,
                            uncheckedThumbColor = RetemTextSecondary,
                            uncheckedTrackColor = RetemBlack,
                            uncheckedBorderColor = RetemCardBorder
                        )
                    )
                }

                HorizontalDivider(
                    color = RetemDivider,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            val url = "https://github.com/${AppUpdater.GITHUB_OWNER}/${AppUpdater.GITHUB_REPO}/releases"
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Release Channel", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${AppUpdater.GITHUB_OWNER}/${AppUpdater.GITHUB_REPO}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemBlueLight
                        )
                    }
                    Icon(
                        imageVector = PhosphorIcons.Regular.ArrowSquareOut,
                        contentDescription = "Open GitHub Releases",
                        tint = RetemTextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(
            modifier = Modifier
                .navigationBarsPadding()
                .height(24.dp)
        )
    }
}
