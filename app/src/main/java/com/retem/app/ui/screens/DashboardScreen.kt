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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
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
            .background(RetemBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header with exact Concept 3 Logo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.retem_logo),
                    contentDescription = "Retem Logo",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Retem",
                        style = MaterialTheme.typography.headlineMedium,
                        color = RetemWhite
                    )
                    Text(
                        text = cycle?.label ?: "Active Billing Cycle",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemTextSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = RetemCard,
                border = BorderStroke(1.dp, RetemCardBorder),
                modifier = Modifier.clickable { onOpenRates() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Rates",
                        tint = RetemBlueLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rates", style = MaterialTheme.typography.labelMedium, color = RetemWhite)
                }
            }
        }

        // Combined Estimated Bill Hero Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ESTIMATED END-OF-CYCLE BILL",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemBlueLight
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = RetemBlueSubtle
                    ) {
                        Text(
                            text = "${uiState.daysRemaining} days left",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemBlueLight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = formatPeso(uiState.combinedProjectedBill),
                    style = MaterialTheme.typography.displaySmall,
                    color = RetemWhite
                )

                Text(
                    text = "Current bill so far: ${formatPeso(uiState.combinedCurrentBill)} (Day ${uiState.daysElapsed} of ${uiState.totalDays})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RetemTextSecondary
                )

                LinearProgressIndicator(
                    progress = { uiState.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = RetemBlue,
                    trackColor = RetemCardBorder
                )
            }
        }

        // Primary Scan CTA
        Button(
            onClick = { onScanClick(UtilityType.ELECTRICITY) },
            colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Scan Weekly Meter Photo",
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

        Spacer(modifier = Modifier.height(12.dp))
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
        shape = RoundedCornerShape(18.dp),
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
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isElec) RetemWhite.copy(alpha = 0.1f) else RetemBlueSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isElec) Icons.Default.Bolt else Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = if (isElec) RetemWhite else RetemBlueLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = estimate.utilityType.displayName,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = estimate.provider.shortName,
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemBlueLight
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RetemBlack,
                    border = BorderStroke(1.dp, RetemCardBorder),
                    modifier = Modifier.clickable { onScanClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Scan",
                            tint = RetemBlueLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan", style = MaterialTheme.typography.labelMedium, color = RetemWhite)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Estimated Final Bill", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = formatPeso(estimate.projectedBill.totalBill),
                        style = MaterialTheme.typography.headlineMedium,
                        color = RetemWhite
                    )
                    Text(
                        text = "≈ ${"%.1f".format(estimate.projectedTotalConsumption)} ${estimate.utilityType.unit} total",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Consumed So Far", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${"%.2f".format(estimate.consumedSoFar)} ${estimate.utilityType.unit}",
                        style = MaterialTheme.typography.titleLarge,
                        color = RetemBlueLight
                    )
                    Text(
                        text = "Current: ${formatPeso(estimate.currentBill.totalBill)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Readings summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(RetemBlack)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Start: ${formatReadingInput(estimate.initialReading)}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "Latest: ${formatReadingInput(estimate.latestReading)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RetemWhite
                )
                Text(
                    text = "Avg: ${"%.2f".format(estimate.averageDailyUsage)}/day",
                    style = MaterialTheme.typography.labelMedium,
                    color = RetemBlueLight
                )
            }

            // Simple Weekly Trend Bars if readings exist
            if (weeklyPoints.isNotEmpty()) {
                val maxDelta = weeklyPoints.maxOf { it.delta }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Weekly Usage Trend", style = MaterialTheme.typography.labelMedium)
                    weeklyPoints.takeLast(5).forEach { point ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "W${point.weekNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(30.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(RetemBlack)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((point.delta / maxDelta).toFloat().coerceIn(0.05f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isElec) RetemWhite else RetemBlue)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "+${"%.1f".format(point.delta)} ${estimate.utilityType.unit}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RetemWhite
                            )
                        }
                    }
                }
            }

            // Expandable Official Tariff Breakdown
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
                        text = "Official Tariff Breakdown (${estimate.provider.shortName})",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemBlueLight
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = RetemBlueLight,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
