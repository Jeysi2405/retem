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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.retem.app.data.BillingCycleEntity
import com.retem.app.data.MeterReadingEntity
import com.retem.app.data.UtilityType
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemConfirmDialog
import com.retem.app.ui.components.RetemIconButton
import com.retem.app.ui.components.RetemPillChip
import com.retem.app.ui.components.RetemScreenHeader
import com.retem.app.ui.components.retemInputColors
import com.retem.app.ui.formatDecimal
import com.retem.app.ui.formatMillisDate
import com.retem.app.ui.formatReadingInput
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCard
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemCardElevated
import com.retem.app.ui.theme.RetemCardSolid
import com.retem.app.ui.theme.RetemDanger
import com.retem.app.ui.theme.RetemFloatingNavClearance
import com.retem.app.ui.theme.RetemInputRadius
import com.retem.app.ui.theme.RetemScreenPadding
import com.retem.app.ui.theme.RetemTextMuted
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite
import java.io.File
import kotlin.math.max

private data class CycleHistoryGroup(
    val cycleId: Long,
    val cycle: BillingCycleEntity?,
    val readings: List<MeterReadingEntity>
)

@Composable
fun HistoryScreen(
    uiState: RetemUiState,
    viewModel: RetemViewModel
) {
    val haptic = LocalHapticFeedback.current
    var filter by remember { mutableStateOf<UtilityType?>(null) }
    var readingToDelete by remember { mutableStateOf<MeterReadingEntity?>(null) }
    var readingToEdit by remember { mutableStateOf<MeterReadingEntity?>(null) }
    var photoPreviewReading by remember { mutableStateOf<MeterReadingEntity?>(null) }

    val filteredReadings = remember(uiState.allReadings, filter) {
        uiState.allReadings.filter {
            filter == null || it.utilityType == filter!!.name
        }
    }

    val cycleGroups = remember(filteredReadings, uiState.allCycles) {
        val cyclesById = uiState.allCycles.associateBy { it.id }
        val cycleOrder = uiState.allCycles.mapIndexed { index, c -> c.id to index }.toMap()
        filteredReadings
            .groupBy { it.cycleId }
            .map { (cycleId, items) ->
                CycleHistoryGroup(
                    cycleId = cycleId,
                    cycle = cyclesById[cycleId],
                    readings = items.sortedByDescending { it.recordedAtMillis }
                )
            }
            .sortedBy { cycleOrder[it.cycleId] ?: Int.MAX_VALUE }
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
                    if (entry.weekNumber == 0) {
                        previous = entry.readingValue
                    } else {
                        if (previous != null) {
                            result[entry.id] = max(0.0, entry.readingValue - previous!!)
                        }
                        previous = entry.readingValue
                    }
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
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.deleteReading(reading)
                readingToDelete = null
            },
            onDismiss = { readingToDelete = null }
        )
    }

    readingToEdit?.let { reading ->
        EditReadingDialog(
            reading = reading,
            onSave = { newValue, newNote ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.updateReading(reading, newValue, newNote)
                readingToEdit = null
            },
            onDismiss = { readingToEdit = null }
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
                                    text = "${if (reading.weekNumber == 0) "Baseline" else "W${reading.weekNumber}"} · ${formatMillisDate(reading.recordedAtMillis)}",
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

        if (cycleGroups.isEmpty()) {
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
                cycleGroups.forEachIndexed { index, group ->
                    item(key = "cycle_header_${group.cycleId}") {
                        CycleGroupHeader(
                            label = group.cycle?.label ?: "Billing Cycle",
                            isActive = group.cycle?.isActive == true,
                            count = group.readings.size,
                            modifier = Modifier.padding(top = if (index == 0) 0.dp else 8.dp, bottom = 2.dp)
                        )
                    }
                    items(group.readings, key = { it.id }) { reading ->
                        ReadingHistoryCard(
                            reading = reading,
                            delta = deltaByReadingId[reading.id],
                            onCardClick = { readingToEdit = reading },
                            onPhotoClick = { photoPreviewReading = reading },
                            onDelete = { readingToDelete = reading }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleGroupHeader(
    label: String,
    isActive: Boolean,
    count: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = RetemWhite
            )
            if (isActive) {
                Surface(
                    shape = CircleShape,
                    color = RetemBlueSubtle
                ) {
                    Text(
                        text = "Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetemBlueLight,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Text(
            text = "$count ${if (count == 1) "reading" else "readings"}",
            style = MaterialTheme.typography.labelSmall,
            color = RetemTextMuted
        )
    }
}

@Composable
private fun ReadingHistoryCard(
    reading: MeterReadingEntity,
    delta: Double?,
    onCardClick: () -> Unit,
    onPhotoClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isElec = reading.utilityType == UtilityType.ELECTRICITY.name
    val unit = if (isElec) "kWh" else "m³"
    val hasPhoto = !reading.photoPath.isNullOrBlank() && File(reading.photoPath).exists()
    val isBaseline = reading.weekNumber == 0

    RetemCardSurface(
        modifier = Modifier.clickable { onCardClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                    if (isBaseline) {
                        Surface(
                            shape = CircleShape,
                            color = RetemCardElevated
                        ) {
                            Text(
                                text = "Baseline",
                                style = MaterialTheme.typography.labelSmall,
                                color = RetemTextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else if (delta != null && delta > 0.0) {
                        Text(
                            text = "+${formatDecimal(delta, 1)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemBlueLight
                        )
                    }
                }
                Text(
                    text = if (isBaseline) {
                        formatMillisDate(reading.recordedAtMillis)
                    } else {
                        "W${reading.weekNumber} · ${formatMillisDate(reading.recordedAtMillis)}"
                    },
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

@Composable
private fun EditReadingDialog(
    reading: MeterReadingEntity,
    onSave: (Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val isElec = reading.utilityType == UtilityType.ELECTRICITY.name
    val unit = if (isElec) "kWh" else "m³"
    var valueText by remember { mutableStateOf(formatReadingInput(reading.readingValue)) }
    var noteText by remember { mutableStateOf(reading.note) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCardSolid),
            border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Edit Reading",
                    style = MaterialTheme.typography.titleLarge,
                    color = RetemWhite
                )
                Text(
                    text = "${if (isElec) "Kuryente" else "Tubig"} · ${formatMillisDate(reading.recordedAtMillis)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RetemTextSecondary
                )

                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it
                        errorText = null
                    },
                    label = { Text("Reading ($unit)") },
                    singleLine = true,
                    isError = errorText != null,
                    shape = RoundedCornerShape(RetemInputRadius),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = retemInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note") },
                    singleLine = true,
                    shape = RoundedCornerShape(RetemInputRadius),
                    colors = retemInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = RetemDanger
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, RetemCardBorder),
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Cancel", color = RetemWhite)
                    }
                    Button(
                        onClick = {
                            val parsed = valueText.toDoubleOrNull()
                            if (parsed == null || parsed < 0.0) {
                                errorText = "Enter a valid non-negative reading"
                                return@Button
                            }
                            onSave(parsed, noteText)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(46.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
