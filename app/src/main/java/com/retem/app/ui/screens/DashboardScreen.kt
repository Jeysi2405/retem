package com.retem.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Drop as DropFill
import com.adamglin.phosphoricons.fill.Lightning as LightningFill
import com.adamglin.phosphoricons.regular.ArrowsClockwise
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.CaretUp
import com.adamglin.phosphoricons.regular.ShareNetwork
import com.retem.app.R
import com.retem.app.data.UtilityEstimate
import com.retem.app.data.UtilityType
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.WeeklyPoint
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemConfirmDialog
import com.retem.app.ui.components.RetemIconButton
import com.retem.app.ui.components.RetemSkeletonBlock
import com.retem.app.ui.formatDecimal
import com.retem.app.ui.formatPeso
import com.retem.app.ui.formatReadingInput
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCardBorder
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
    onOpenRates: () -> Unit,
    onShareBill: () -> Unit,
    onStartNextCycle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showRolloverConfirm by remember { mutableStateOf(false) }

    if (uiState.isLoading) {
        DashboardLoadingSkeleton()
        return
    }

    val cycle = uiState.activeCycle
    val animatedProjectedBill by animateFloatAsState(
        targetValue = uiState.combinedProjectedBill.toFloat(),
        animationSpec = tween(durationMillis = 360),
        label = "projected_bill_anim"
    )

    if (showRolloverConfirm) {
        RetemConfirmDialog(
            title = "Start New Cycle?",
            message = "Start a new ${uiState.totalDays}-day billing cycle today? Your last meter readings carry over automatically and past entries stay in History.",
            confirmLabel = "Start Cycle",
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onStartNextCycle()
                showRolloverConfirm = false
            },
            onDismiss = { showRolloverConfirm = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RetemScreenPadding, vertical = 14.dp),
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (uiState.isCycleExpired) RetemBlue else RetemBlueSubtle,
                    border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            if (uiState.isCycleExpired) showRolloverConfirm = true else onOpenRates()
                        }
                ) {
                    Text(
                        text = if (uiState.isCycleExpired) "Cycle ended" else "${uiState.daysRemaining}d left",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (uiState.isCycleExpired) RetemWhite else RetemBlueLight,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                    )
                }

                RetemIconButton(
                    icon = PhosphorIcons.Regular.ShareNetwork,
                    contentDescription = "Share bill summary",
                    onClick = onShareBill,
                    tint = Color(0xE0FFFFFF),
                    iconSize = 20.dp,
                    touchSize = 38.dp
                )
            }
        }

        // Expired Cycle Rollover Banner
        if (uiState.isCycleExpired) {
            RetemCardSurface(borderColor = RetemBlue.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Billing cycle ended",
                            style = MaterialTheme.typography.titleMedium,
                            color = RetemWhite
                        )
                        Text(
                            text = "Start a fresh ${uiState.totalDays}-day cycle",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { showRolloverConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.ArrowsClockwise,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Cycle", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Hero Estimate Card
        RetemCardSurface(borderColor = RetemBlue.copy(alpha = 0.5f)) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    text = formatPeso(animatedProjectedBill.toDouble()),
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
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Daily avg",
                            style = MaterialTheme.typography.labelSmall,
                            color = RetemTextMuted
                        )
                        Text(
                            text = if (uiState.combinedDailyAverageCost > 0.0) {
                                "${formatPeso(uiState.combinedDailyAverageCost)}/d"
                            } else {
                                "--"
                            },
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
                            text = "Day ${uiState.daysElapsed}/${uiState.totalDays}",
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

        // Direct 2-Button Quick Scan Row (Kuryente / Tubig)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onScanClick(UtilityType.ELECTRICITY)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = PhosphorIcons.Fill.LightningFill,
                    contentDescription = null,
                    tint = RetemWhite,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Scan Kuryente",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onScanClick(UtilityType.WATER)
                },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = RetemCardElevated,
                    contentColor = RetemWhite
                ),
                border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.55f)),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = PhosphorIcons.Fill.DropFill,
                    contentDescription = null,
                    tint = RetemBlueLight,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Scan Tubig",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = RetemWhite,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Kuryente Card
        uiState.electricityEstimate?.let { est ->
            UtilityEstimateCard(
                estimate = est,
                hasBaselineOnly = uiState.electricityHasBaselineOnly,
                weeklyPoints = uiState.electricityWeeklyPoints
            )
        }

        // Tubig Card
        uiState.waterEstimate?.let { est ->
            UtilityEstimateCard(
                estimate = est,
                hasBaselineOnly = uiState.waterHasBaselineOnly,
                weeklyPoints = uiState.waterWeeklyPoints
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
private fun DashboardLoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .padding(horizontal = RetemScreenPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RetemSkeletonBlock(modifier = Modifier.width(120.dp).height(32.dp), radius = 12.dp)
            RetemSkeletonBlock(modifier = Modifier.width(86.dp).height(30.dp), radius = 16.dp)
        }
        RetemSkeletonBlock(modifier = Modifier.fillMaxWidth().height(190.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RetemSkeletonBlock(modifier = Modifier.weight(1f).height(48.dp), radius = 24.dp)
            RetemSkeletonBlock(modifier = Modifier.weight(1f).height(48.dp), radius = 24.dp)
        }
        RetemSkeletonBlock(modifier = Modifier.fillMaxWidth().height(148.dp))
        RetemSkeletonBlock(modifier = Modifier.fillMaxWidth().height(148.dp))
    }
}

@Composable
private fun UtilityEstimateCard(
    estimate: UtilityEstimate,
    hasBaselineOnly: Boolean,
    weeklyPoints: List<WeeklyPoint>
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
                        modifier = Modifier.size(20.dp)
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

                if (estimate.consumedSoFar > 0.0) {
                    Text(
                        text = "${formatDecimal(estimate.averageDailyUsage, 1)} ${estimate.utilityType.unit}/d",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemTextSecondary
                    )
                }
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
                        text = "~${formatDecimal(estimate.projectedTotalConsumption, 1)} ${estimate.utilityType.unit}",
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
                        text = "${formatDecimal(estimate.consumedSoFar, 2)} ${estimate.utilityType.unit}",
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

            if (hasBaselineOnly) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RetemCardElevated,
                    border = BorderStroke(1.dp, RetemCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Baseline ${formatReadingInput(estimate.initialReading)} ${estimate.utilityType.unit} set · Scan again next week to track usage",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetemTextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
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
                                text = "+${formatDecimal(point.delta, 1)}",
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
