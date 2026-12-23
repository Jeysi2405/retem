package com.retem.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Camera as CameraFill
import com.adamglin.phosphoricons.fill.Drop as DropFill
import com.adamglin.phosphoricons.fill.Lightning as LightningFill
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.CaretUp
import com.adamglin.phosphoricons.regular.SlidersHorizontal
import com.retem.app.R
import com.retem.app.data.UtilityEstimate
import com.retem.app.data.UtilityType
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.WeeklyPoint
import com.retem.app.ui.formatPeso
import com.retem.app.ui.theme.RetemBlack
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCard
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite

@Composable
fun DashboardScreen(
    uiState: RetemUiState,
    onScanClick: (UtilityType) -> Unit,
    onOpenRates: () -> Unit
) {
    val cycle = uiState.activeCycle

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.retem_logo),
                    contentDescription = "Retem",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Retem",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RetemWhite
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = RetemBlueSubtle
                ) {
                    Text(
                        text = "${uiState.daysRemaining}d left",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemBlueLight,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Icon(
                    imageVector = PhosphorIcons.Regular.SlidersHorizontal,
                    contentDescription = "Settings",
                    tint = RetemTextSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { onOpenRates() }
                )
            }
        }

        // Minimal Hero Estimate Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Est. Bill",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemBlueLight
                    )
                    Text(
                        text = cycle?.label ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetemTextSecondary
                    )
                }

                Text(
                    text = formatPeso(uiState.combinedProjectedBill),
                    style = MaterialTheme.typography.displayLarge,
                    color = RetemWhite
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Now ${formatPeso(uiState.combinedCurrentBill)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RetemTextSecondary
                    )
                    Text(
                        text = "Day ${uiState.daysElapsed}/${uiState.totalDays}",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemTextSecondary
                    )
                }

                LinearProgressIndicator(
                    progress = { uiState.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = RetemBlue,
                    trackColor = RetemCardBorder
                )
            }
        }

        // Fully Rounded Scan CTA
        Button(
            onClick = { onScanClick(UtilityType.ELECTRICITY) },
            colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                imageVector = PhosphorIcons.Fill.CameraFill,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Scan Meter",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }

        // Kuryente Card
        uiState.electricityEstimate?.let { est ->
            UtilityEstimateCard(
                estimate = est,
                weeklyPoints = uiState.electricityWeeklyPoints,
                onScanClick = { onScanClick(UtilityType.ELECTRICITY) }
            )
        }

        // Tubig Card
        uiState.waterEstimate?.let { est ->
            UtilityEstimateCard(
                estimate = est,
                weeklyPoints = uiState.waterWeeklyPoints,
                onScanClick = { onScanClick(UtilityType.WATER) }
            )
        }

        Spacer(modifier = Modifier.height(84.dp))
    }
}

@Composable
private fun UtilityEstimateCard(
    estimate: UtilityEstimate,
    weeklyPoints: List<WeeklyPoint>,
    onScanClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val isElec = estimate.utilityType == UtilityType.ELECTRICITY

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = RetemCard),
        border = BorderStroke(1.dp, RetemCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Bare Phosphor Fill icon — NO background box!
                    Icon(
                        imageVector = if (isElec) PhosphorIcons.Fill.LightningFill else PhosphorIcons.Fill.DropFill,
                        contentDescription = null,
                        tint = if (isElec) RetemWhite else RetemBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = estimate.utilityType.displayName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = estimate.provider.shortName,
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemBlueLight
                    )
                }

                Icon(
                    imageVector = PhosphorIcons.Regular.Camera,
                    contentDescription = "Scan",
                    tint = RetemBlueLight,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onScanClick() }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = formatPeso(estimate.projectedBill.totalBill),
                        style = MaterialTheme.typography.headlineMedium,
                        color = RetemWhite
                    )
                    Text(
                        text = "≈ ${"%.1f".format(estimate.projectedTotalConsumption)} ${estimate.utilityType.unit}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${"%.2f".format(estimate.consumedSoFar)} ${estimate.utilityType.unit}",
                        style = MaterialTheme.typography.titleMedium,
                        color = RetemBlueLight
                    )
                    Text(
                        text = formatPeso(estimate.currentBill.totalBill),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Minimal Weekly Trend Bars
            if (weeklyPoints.isNotEmpty()) {
                val maxDelta = weeklyPoints.maxOf { it.delta }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    weeklyPoints.takeLast(4).forEach { point ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "W${point.weekNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(26.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(RetemBlack)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((point.delta / maxDelta).toFloat().coerceIn(0.06f, 1f))
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isElec) RetemWhite else RetemBlue)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "+${"%.1f".format(point.delta)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RetemWhite
                            )
                        }
                    }
                }
            }

            if (estimate.projectedBill.lineItems.isNotEmpty()) {
                HorizontalDivider(color = RetemCardBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Breakdown",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemTextSecondary
                    )
                    Icon(
                        imageVector = if (expanded) PhosphorIcons.Regular.CaretUp else PhosphorIcons.Regular.CaretDown,
                        contentDescription = null,
                        tint = RetemTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        estimate.projectedBill.lineItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = formatPeso(item.amount),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RetemWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
