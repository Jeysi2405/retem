package com.retem.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.retem.app.data.MeterReadingEntity
import com.retem.app.data.UtilityType
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.formatMillisDate
import com.retem.app.ui.theme.RetemBlack
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCard
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite
import java.io.File

@Composable
fun HistoryScreen(
    uiState: RetemUiState,
    viewModel: RetemViewModel
) {
    var filter by remember { mutableStateOf<UtilityType?>(null) }

    val filteredReadings = uiState.allReadings.filter {
        filter == null || it.utilityType == filter!!.name
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RetemBlack)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Meter Reading History",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Lahat ng weekly meter logs kasama ang saved photo proof.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filter == null,
                onClick = { filter = null },
                label = { Text("All") },
                colors = retemChipColors()
            )
            FilterChip(
                selected = filter == UtilityType.ELECTRICITY,
                onClick = { filter = UtilityType.ELECTRICITY },
                label = { Text("Kuryente") },
                colors = retemChipColors()
            )
            FilterChip(
                selected = filter == UtilityType.WATER,
                onClick = { filter = UtilityType.WATER },
                label = { Text("Tubig") },
                colors = retemChipColors()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredReadings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Wala pang naka-log na meter reading.\nPindutin ang Scan tab para picturan ang metro!",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredReadings, key = { it.id }) { reading ->
                    ReadingHistoryCard(
                        reading = reading,
                        onDelete = { viewModel.deleteReading(reading) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingHistoryCard(
    reading: MeterReadingEntity,
    onDelete: () -> Unit
) {
    val isElec = reading.utilityType == UtilityType.ELECTRICITY.name
    val unit = if (isElec) "kWh" else "m³"
    val label = if (isElec) "Kuryente" else "Tubig"

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RetemCard),
        border = BorderStroke(1.dp, RetemCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!reading.photoPath.isNullOrBlank() && File(reading.photoPath).exists()) {
                AsyncImage(
                    model = File(reading.photoPath),
                    contentDescription = "Meter photo proof",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isElec) RetemBlack else RetemBlueSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isElec) Icons.Default.Bolt else Icons.Default.WaterDrop,
                        contentDescription = null,
                        tint = if (isElec) RetemWhite else RetemBlueLight,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = RetemBlueSubtle
                    ) {
                        Text(
                            text = "Week ${reading.weekNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemBlueLight,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemTextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${formatReadingInput(reading.readingValue)} $unit",
                    style = MaterialTheme.typography.titleLarge,
                    color = RetemWhite
                )
                Text(
                    text = formatMillisDate(reading.recordedAtMillis),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (reading.note.isNotBlank()) {
                    Text(
                        text = reading.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RetemBlueLight
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete reading",
                    tint = RetemTextSecondary
                )
            }
        }
    }
}

@Composable
private fun retemChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = RetemBlue,
    selectedLabelColor = RetemWhite,
    containerColor = RetemCard,
    labelColor = RetemTextSecondary
)
