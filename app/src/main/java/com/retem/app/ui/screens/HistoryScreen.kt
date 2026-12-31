package com.retem.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Drop as DropFill
import com.adamglin.phosphoricons.fill.Lightning as LightningFill
import com.adamglin.phosphoricons.regular.ClockCounterClockwise
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.X
import com.retem.app.data.MeterReadingEntity
import com.retem.app.data.UtilityType
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemConfirmDialog
import com.retem.app.ui.components.RetemIconButton
import com.retem.app.ui.components.RetemPillChip
import com.retem.app.ui.components.RetemScreenHeader
import com.retem.app.ui.formatMillisDate
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemCard
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemCardSolid
import com.retem.app.ui.theme.RetemFloatingNavClearance
import com.retem.app.ui.theme.RetemScreenPadding
import com.retem.app.ui.theme.RetemTextMuted
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite
import java.io.File
import kotlin.math.max

@Composable
fun HistoryScreen(
    uiState: RetemUiState,
    viewModel: RetemViewModel
) {
    var filter by remember { mutableStateOf<UtilityType?>(null) }
    var readingToDelete by remember { mutableStateOf<MeterReadingEntity?>(null) }
    var photoPreviewReading by remember { mutableStateOf<MeterReadingEntity?>(null) }

    val filteredReadings = remember(uiState.allReadings, filter) {
        uiState.allReadings.filter {
            filter == null || it.utilityType == filter!!.name
        }
    }

    val deltaByReadingId = remember(uiState.allReadings, uiState.allCycles) {
        val cyclesById = uiState.allCycles.associateBy { it.id }
        val result = mutableMapOf<Long, Double>()
        uiState.allReadings
            .groupBy { it.cycleId to it.utilityType }
            .forEach { (key, list) ->
                val cycle = cyclesById[key.first]
                val initial = when (key.second) {
                    UtilityType.ELECTRICITY.name -> cycle?.electricityInitialReading
                    UtilityType.WATER.name -> cycle?.waterInitialReading
                    else -> null
                }
                var previous = initial
                list.sortedBy { it.recordedAtMillis }.forEach { entry ->
                    if (previous != null) {
                        result[entry.id] = max(0.0, entry.readingValue - previous!!)
                    }
                    previous = entry.readingValue
                }
            }
        result
    }

    readingToDelete?.let { reading ->
        val unit = if (reading.utilityType == UtilityType.ELECTRICITY.name) "kWh" else "m³"
        RetemConfirmDialog(
            title = "Delete Reading?",
            message = "Remove ${formatReadingInput(reading.readingValue)} $unit recorded on ${formatMillisDate(reading.recordedAtMillis)}?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteReading(reading)
                readingToDelete = null
            },
            onDismiss = { readingToDelete = null }
        )
    }

    photoPreviewReading?.let { reading ->
        reading.photoPath?.takeIf { it.isNotBlank() && File(it).exists() }?.let { path ->
            val unit = if (reading.utilityType == UtilityType.ELECTRICITY.name) "kWh" else "m³"
            Dialog(onDismissRequest = { photoPreviewReading = null }) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = RetemCardSolid),
                    border = BorderStroke(1.dp, RetemCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${formatReadingInput(reading.readingValue)} $unit",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = RetemWhite
                                )
                                Text(
                                    text = "W${reading.weekNumber} · ${formatMillisDate(reading.recordedAtMillis)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RetemTextSecondary
                                )
                            }
                            RetemIconButton(
                                icon = PhosphorIcons.Regular.X,
                                contentDescription = "Close",
                                onClick = { photoPreviewReading = null },
                                iconSize = 20.dp
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        AsyncImage(
                            model = File(path),
                            contentDescription = "Meter photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .padding(horizontal = RetemScreenPadding, vertical = 14.dp)
    ) {
        RetemScreenHeader(
            title = "History",
            trailing = {
                if (filteredReadings.isNotEmpty()) {
                    Text(
                        text = "${filteredReadings.size} ${if (filteredReadings.size == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemTextSecondary
                    )
                }
            }
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                null to "All",
                UtilityType.ELECTRICITY to "Kuryente",
                UtilityType.WATER to "Tubig"
            ).forEach { (type, label) ->
                RetemPillChip(
                    label = label,
                    selected = filter == type,
                    onClick = { filter = type },
                    unselectedColor = RetemCard
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredReadings.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = RetemFloatingNavClearance),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = PhosphorIcons.Regular.ClockCounterClockwise,
                    contentDescription = null,
                    tint = RetemTextMuted,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "No readings yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RetemTextSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = RetemFloatingNavClearance)
            ) {
                items(filteredReadings, key = { it.id }) { reading ->
                    ReadingHistoryCard(
                        reading = reading,
                        delta = deltaByReadingId[reading.id],
                        onPhotoClick = { photoPreviewReading = reading },
                        onDelete = { readingToDelete = reading }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingHistoryCard(
    reading: MeterReadingEntity,
    delta: Double?,
    onPhotoClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isElec = reading.utilityType == UtilityType.ELECTRICITY.name
    val unit = if (isElec) "kWh" else "m³"
    val hasPhoto = !reading.photoPath.isNullOrBlank() && File(reading.photoPath).exists()

    RetemCardSurface {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Fixed 48dp leading slot keeps text aligned cleanly across photo and manual rows
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (hasPhoto) {
                    AsyncImage(
                        model = File(reading.photoPath!!),
                        contentDescription = "Meter photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPhotoClick() }
                    )
                } else {
                    Icon(
                        imageVector = if (isElec) PhosphorIcons.Fill.LightningFill else PhosphorIcons.Fill.DropFill,
                        contentDescription = null,
                        tint = if (isElec) RetemWhite else RetemBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${formatReadingInput(reading.readingValue)} $unit",
                        style = MaterialTheme.typography.titleLarge,
                        color = RetemWhite
                    )
                    if (delta != null && delta > 0.0) {
                        Text(
                            text = "+${"%.1f".format(delta)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemBlueLight
                        )
                    }
                }
                Text(
                    text = "W${reading.weekNumber} · ${formatMillisDate(reading.recordedAtMillis)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RetemTextSecondary
                )
                if (reading.note.isNotBlank()) {
                    Text(
                        text = reading.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = RetemBlueLight
                    )
                }
            }

            RetemIconButton(
                icon = PhosphorIcons.Regular.Trash,
                contentDescription = "Delete reading",
                onClick = onDelete,
                tint = RetemTextSecondary,
                iconSize = 20.dp
            )
        }
    }
}
