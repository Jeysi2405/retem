package com.retem.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.retem.app.R
import com.retem.app.data.UtilityEstimate
import com.retem.app.data.UtilityType
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.WeeklyPoint
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemIconButton
import com.retem.app.ui.formatPeso
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCardElevated
import com.retem.app.ui.theme.RetemDivider
import com.retem.app.ui.theme.RetemFloatingNavClearance
import com.retem.app.ui.theme.RetemScreenPadding
import com.retem.app.ui.theme.RetemTextMuted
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
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RetemScreenPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Header (tapping cycle pill opens Billing Period settings)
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
                        .size(32.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Retem",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RetemWhite
                )
            }

            Surface(
                shape = CircleShape,
                color = RetemBlueSubtle,
                border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onOpenRates() }
            ) {
                Text(
                    text = "${uiState.daysRemaining}d left",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = RetemBlueLight,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                )
            }
        }

        // Hero Estimate Card
        RetemCardSurface(borderColor = RetemBlue.copy(alpha = 0.45f)) {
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
                        text = "Est. Bill",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemBlueLight
                    )
                    if (!cycle?.label.isNullOrBlank()) {
                        Text(
                            text = cycle?.label ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = RetemTextSecondary
                        )
                    }
                }

                Text(
                    text = formatPeso(uiState.combinedProjectedBill),
                    style = MaterialTheme.typography.displayLarge,
                    color = RetemWhite
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "So far",
                            style = MaterialTheme.typography.labelSmall,
                            color = RetemTextMuted
                        )
                        Text(
                            text = formatPeso(uiState.combinedCurrentBill),
                            style = MaterialTheme.typography.titleMedium,
                            color = RetemWhite
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Cycle",
                            style = MaterialTheme.typography.labelSmall,
                            color = RetemTextMuted
                        )
                        Text(
                            text = "Day ${uiState.daysElapsed} / ${uiState.totalDays}",
                            style = MaterialTheme.typography.titleMedium,
                            color = RetemWhite
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { uiState.progressFraction },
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
            }
        }

        // Primary Scan CTA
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
                modifier = Modifier.size(19.dp)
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

        Spacer(
            modifier = Modifier
                .navigationBarsPadding()
                .height(RetemFloatingNavClearance)
        )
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

    RetemCardSurface {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isElec) PhosphorIcons.Fill.LightningFill else PhosphorIcons.Fill.DropFill,
                        contentDescription = null,
                        tint = if (isElec) RetemWhite else RetemBlue,
                        modifier = Modifier.size(21.dp)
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

                RetemIconButton(
                    icon = PhosphorIcons.Regular.Camera,
                    contentDescription = "Scan ${estimate.utilityType.displayName}",
                    onClick = onScanClick,
                    tint = RetemWhite,
                    iconSize = 21.dp,
                    touchSize = 38.dp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Projected",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetemTextMuted
                    )
                    Text(
                        text = formatPeso(estimate.projectedBill.totalBill),
                        style = MaterialTheme.typography.headlineMedium,
                        color = RetemWhite
                    )
                    Text(
                        text = "~${"%.1f".format(estimate.projectedTotalConsumption)} ${estimate.utilityType.unit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemTextSecondary
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Used so far",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetemTextMuted
                    )
                    Text(
                        text = "${"%.2f".format(estimate.consumedSoFar)} ${estimate.utilityType.unit}",
                        style = MaterialTheme.typography.titleMedium,
                        color = RetemBlueLight
                    )
                    Text(
                        text = formatPeso(estimate.currentBill.totalBill),
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemTextSecondary
                    )
                }
            }

            // Aligned Weekly Trend Bars
            if (weeklyPoints.isNotEmpty()) {
                val maxDelta = weeklyPoints.maxOf { it.delta }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    weeklyPoints.takeLast(4).forEach { point ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "W${point.weekNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RetemTextSecondary,
                                modifier = Modifier.width(28.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(RetemCardElevated)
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
                                color = RetemWhite,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(52.dp)
                            )
                        }
                    }
                }
            }

            if (estimate.projectedBill.lineItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = RetemDivider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { expanded = !expanded }
                            .padding(vertical = 4.dp),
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
                            contentDescription = if (expanded) "Hide breakdown" else "Show breakdown",
                            tint = Color(0xD9FFFFFF),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            estimate.projectedBill.lineItems.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RetemTextSecondary
                                    )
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
}
