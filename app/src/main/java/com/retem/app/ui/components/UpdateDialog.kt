package com.retem.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.retem.app.BuildConfig
import com.retem.app.ui.theme.RetemBlack
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCard
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite
import com.retem.app.updater.AppUpdateInfo

@Composable
fun UpdateDialog(
    updateInfo: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Float,
    needsInstallPermission: Boolean,
    onDownloadAndInstall: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = { if (!isDownloading) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = RetemBlueLight,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "May Bagong Update!",
                            style = MaterialTheme.typography.titleLarge,
                            color = RetemWhite
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} → v${updateInfo.latestVersion}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemBlueLight
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RetemBlack,
                    border = BorderStroke(1.dp, RetemCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Ano ang Bago:",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemBlueLight
                        )
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RetemWhite
                        )
                    }
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = RetemBlue,
                            trackColor = RetemCardBorder
                        )
                        Text(
                            text = "Dina-download ang update... ${(downloadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemTextSecondary
                        )
                    }
                } else if (needsInstallPermission) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RetemBlueSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "I-enable muna ang \"Allow from this source\" sa Android Settings para ma-install ng Retem ang update.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RetemBlueLight,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isDownloading,
                        border = BorderStroke(1.dp, RetemCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Mamaya", color = RetemWhite)
                    }

                    Button(
                        onClick = {
                            if (needsInstallPermission) onOpenPermissionSettings()
                            else onDownloadAndInstall()
                        },
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text(
                            text = if (needsInstallPermission) "Allow Install" else "Update Now",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
