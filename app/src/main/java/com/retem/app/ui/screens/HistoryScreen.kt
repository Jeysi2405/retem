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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Drop as DropFill
import com.adamglin.phosphoricons.fill.Lightning as LightningFill
import com.adamglin.phosphoricons.regular.Trash
import com.retem.app.data.MeterReadingEntity
import com.retem.app.data.UtilityType
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.formatMillisDate
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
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
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = "History",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null to "All", UtilityType.ELECTRICITY to "Kuryente", UtilityType.WATER to "Tubig").forEach { (type, label) ->
                val selected = filter == type
                Surface(
                    shape = CircleShape,
                    color = if (selected) RetemBlue else RetemCard,
                    border = BorderStroke(1.dp, if (selected) RetemBlue else RetemCardBorder),
                    modifier = Modifier.clickable { filter = type }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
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
                    text = "No readings yet",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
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

    Card(
        shape = RoundedCornerShape(18.dp),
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
                    contentDescription = "Meter photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Icon(
                    imageVector = if (isElec) PhosphorIcons.Fill.LightningFill else PhosphorIcons.Fill.DropFill,
                    contentDescription = null,
                    tint = if (isElec) RetemWhite else RetemBlue,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${formatReadingInput(reading.readingValue)} $unit",
                    style = MaterialTheme.typography.titleLarge,
                    color = RetemWhite
                )
                Text(
                    text = "W${reading.weekNumber} • ${formatMillisDate(reading.recordedAtMillis)}",
                    style = MaterialTheme.typography.labelMedium
                )
                if (reading.note.isNotBlank()) {
                    Text(
                        text = reading.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = RetemBlueLight
                    )
                }
            }

            Icon(
                imageVector = PhosphorIcons.Regular.Trash,
                contentDescription = "Delete",
                tint = RetemTextSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onDelete() }
            )
        }
    }
}
