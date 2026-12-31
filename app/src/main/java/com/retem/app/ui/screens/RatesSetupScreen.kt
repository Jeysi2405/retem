package com.retem.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.CheckCircle as CheckCircleFill
import com.adamglin.phosphoricons.fill.Drop as DropFill
import com.adamglin.phosphoricons.fill.Lightning as LightningFill
import com.adamglin.phosphoricons.fill.Receipt as ReceiptFill
import com.adamglin.phosphoricons.regular.ArrowSquareOut
import com.adamglin.phosphoricons.regular.ArrowsClockwise
import com.adamglin.phosphoricons.regular.CalendarBlank
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.ListBullets
import com.retem.app.BuildConfig
import com.retem.app.data.OfficialTariffEngine
import com.retem.app.data.UtilityProvider
import com.retem.app.ocr.LearnedReceiptResult
import com.retem.app.ocr.ReceiptOcrLearner
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemConfirmDialog
import com.retem.app.ui.components.RetemIconButton
import com.retem.app.ui.components.RetemPillChip
import com.retem.app.ui.components.RetemScreenHeader
import com.retem.app.ui.components.RetemSectionLabel
import com.retem.app.ui.components.retemInputColors
import com.retem.app.ui.formatDecimal
import com.retem.app.ui.formatMillisDate
import com.retem.app.ui.formatPeso
import com.retem.app.ui.formatReadingInput
import com.retem.app.ui.localDateMillisToUtcPickerMillis
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemCardElevated
import com.retem.app.ui.theme.RetemCardSolid
import com.retem.app.ui.theme.RetemDanger
import com.retem.app.ui.theme.RetemDivider
import com.retem.app.ui.theme.RetemFloatingNavClearance
import com.retem.app.ui.theme.RetemInputRadius
import com.retem.app.ui.theme.RetemScreenPadding
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite
import com.retem.app.ui.utcPickerMillisToLocalStartOfDayMillis
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RatesSetupScreen(
    uiState: RetemUiState,
    viewModel: RetemViewModel,
    onOpenUpdater: () -> Unit,
    onOpenChangelog: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val cycle = uiState.activeCycle ?: return

    var startDateMillis by remember(cycle.id) { mutableStateOf(cycle.startDateMillis) }
    var durationDaysText by remember(cycle.id) { mutableStateOf(uiState.totalDays.toString()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNewCycleConfirm by remember { mutableStateOf(false) }

    var elecProvider by remember(cycle.id) {
        mutableStateOf(UtilityProvider.fromName(cycle.electricityProvider, UtilityProvider.MERALCO))
    }
    var elecRateText by remember(cycle.id) { mutableStateOf(formatDecimal(cycle.electricityRatePerKwh, 4).trimEnd('0').trimEnd('.')) }
    var elecInitialText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.electricityInitialReading)) }
    var elecFixedText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.electricityFixedCharge)) }

    var waterProvider by remember(cycle.id) {
        mutableStateOf(UtilityProvider.fromName(cycle.waterProvider, UtilityProvider.MAYNILAD))
    }
    var waterRateText by remember(cycle.id) { mutableStateOf(formatDecimal(cycle.waterRatePerCubicMeter, 2)) }
    var waterFcdaText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.waterFcdaPercent)) }
    var waterInitialText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.waterInitialReading)) }
    var waterFixedText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.waterFixedCharge)) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var isScanningReceipt by remember { mutableStateOf(false) }
    var learnedReceipt by remember { mutableStateOf<LearnedReceiptResult?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isScanningReceipt = true
            scope.launch {
                learnedReceipt = ReceiptOcrLearner.analyzeReceiptUri(context, uri)
                isScanningReceipt = false
            }
        }
    }

    LaunchedEffect(cycle, uiState.totalDays) {
        startDateMillis = cycle.startDateMillis
        durationDaysText = uiState.totalDays.toString()
        elecProvider = UtilityProvider.fromName(cycle.electricityProvider, UtilityProvider.MERALCO)
        elecRateText = formatDecimal(cycle.electricityRatePerKwh, 4).trimEnd('0').trimEnd('.')
        elecInitialText = formatReadingInput(cycle.electricityInitialReading)
        elecFixedText = formatReadingInput(cycle.electricityFixedCharge)
        waterProvider = UtilityProvider.fromName(cycle.waterProvider, UtilityProvider.MAYNILAD)
        waterRateText = formatDecimal(cycle.waterRatePerCubicMeter, 2)
        waterFcdaText = formatReadingInput(cycle.waterFcdaPercent)
        waterInitialText = formatReadingInput(cycle.waterInitialReading)
        waterFixedText = formatReadingInput(cycle.waterFixedCharge)
        validationError = null
    }

    val daysParsed = durationDaysText.toLongOrNull()
    val elecRateParsed = elecRateText.toDoubleOrNull()
    val elecInitialParsed = elecInitialText.toDoubleOrNull()
    val elecFixedParsed = elecFixedText.toDoubleOrNull()
    val waterRateParsed = waterRateText.toDoubleOrNull()
    val waterFcdaParsed = waterFcdaText.toDoubleOrNull()
    val waterInitialParsed = waterInitialText.toDoubleOrNull()
    val waterFixedParsed = waterFixedText.toDoubleOrNull()

    val hasUnsavedChanges = remember(
        startDateMillis,
        durationDaysText,
        elecProvider,
        elecRateText,
        elecInitialText,
        elecFixedText,
        waterProvider,
        waterRateText,
        waterFcdaText,
        waterInitialText,
        waterFixedText,
        cycle,
        uiState.totalDays
    ) {
        val currentElecProvider = UtilityProvider.fromName(cycle.electricityProvider, UtilityProvider.MERALCO)
        val currentWaterProvider = UtilityProvider.fromName(cycle.waterProvider, UtilityProvider.MAYNILAD)
        startDateMillis != cycle.startDateMillis ||
            durationDaysText != uiState.totalDays.toString() ||
            elecProvider != currentElecProvider ||
            (elecRateParsed == null || abs(elecRateParsed - cycle.electricityRatePerKwh) > 0.00005) ||
            (elecInitialParsed == null || abs(elecInitialParsed - cycle.electricityInitialReading) > 0.005) ||
            (elecFixedParsed == null || abs(elecFixedParsed - cycle.electricityFixedCharge) > 0.005) ||
            waterProvider != currentWaterProvider ||
            (waterRateParsed == null || abs(waterRateParsed - cycle.waterRatePerCubicMeter) > 0.005) ||
            (waterFcdaParsed == null || abs(waterFcdaParsed - cycle.waterFcdaPercent) > 0.005) ||
            (waterInitialParsed == null || abs(waterInitialParsed - cycle.waterInitialReading) > 0.005) ||
            (waterFixedParsed == null || abs(waterFixedParsed - cycle.waterFixedCharge) > 0.005)
    }

    // Start Date Picker Dialog (timezone-safe UTC midnight conversion)
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDateMillisToUtcPickerMillis(startDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            startDateMillis = utcPickerMillisToLocalStartOfDayMillis(utcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = RetemBlueLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = RetemTextSecondary)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // Confirm New Billing Cycle Dialog
    if (showNewCycleConfirm) {
        val days = durationDaysText.toLongOrNull()?.coerceIn(1L, 730L) ?: 30L
        RetemConfirmDialog(
            title = "Start New Cycle?",
            message = "Begin a fresh $days-day billing cycle starting ${formatMillisDate(startDateMillis)}? Past readings remain saved in History.",
            confirmLabel = "Start Cycle",
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.startNewCustomCycle(startDateMillis, days)
                showNewCycleConfirm = false
            },
            onDismiss = { showNewCycleConfirm = false }
        )
    }

    // Learned Receipt Confirmation Dialog
    learnedReceipt?.let { result ->
        ReceiptLearnDialog(
            result = result,
            onApply = { confirmedRate, confirmedDays ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.applyLearnedReceipt(result, confirmedRate, confirmedDays)
                if (confirmedDays != null) durationDaysText = confirmedDays.toString()
                learnedReceipt = null
            },
            onDismiss = { learnedReceipt = null }
        )
    }

    val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()
    val hasLearnedReceipt = cycle.waterReceiptEffectiveRate != null || cycle.receiptLearnedNote.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RetemScreenPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RetemScreenHeader(
            title = "Settings",
            trailing = {
                if (hasUnsavedChanges) {
                    Surface(
                        shape = CircleShape,
                        color = RetemBlueSubtle,
                        border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Unsaved",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = RetemBlueLight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        )

        // Section 1: Billing Cycle
        RetemSectionLabel("Billing Cycle")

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
                            imageVector = PhosphorIcons.Regular.CalendarBlank,
                            contentDescription = null,
                            tint = RetemWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Billing Period", style = MaterialTheme.typography.titleMedium)
                    }

                    Surface(
                        shape = CircleShape,
                        color = RetemBlueSubtle,
                        border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { showNewCycleConfirm = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = PhosphorIcons.Regular.ArrowsClockwise,
                                contentDescription = null,
                                tint = RetemBlueLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "New Cycle",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = RetemWhite
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .clip(RoundedCornerShape(RetemInputRadius))
                            .clickable(role = Role.Button) { showDatePicker = true }
                    ) {
                        OutlinedTextField(
                            value = formatMillisDate(startDateMillis),
                            onValueChange = {},
                            label = { Text("Start Date") },
                            readOnly = true,
                            enabled = false,
                            singleLine = true,
                            shape = RoundedCornerShape(RetemInputRadius),
                            colors = retemInputColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = {
                            durationDaysText = it.filter(Char::isDigit)
                            validationError = null
                        },
                        label = { Text("Days") },
                        singleLine = true,
                        isError = daysParsed == null || daysParsed !in 1L..730L,
                        shape = RoundedCornerShape(RetemInputRadius),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = retemInputColors(),
                        modifier = Modifier.weight(0.75f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30, 60, 90, 180, 365).forEach { preset ->
                        RetemPillChip(
                            label = "${preset}d",
                            selected = durationDaysText == preset.toString(),
                            onClick = {
                                durationDaysText = preset.toString()
                                validationError = null
                            },
                            horizontalPadding = 13.dp,
                            verticalPadding = 6.dp
                        )
                    }
                }
            }
        }

        // Section 2: Utility Rates
        Spacer(modifier = Modifier.height(2.dp))
        RetemSectionLabel("Utility Rates")

        // Learn Rates from Billing Receipt
        RetemCardSurface(borderColor = RetemBlue.copy(alpha = 0.45f)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Fill.ReceiptFill,
                            contentDescription = null,
                            tint = RetemBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Learn from Receipt", style = MaterialTheme.typography.titleMedium)
                            if (cycle.receiptLearnedNote.isNotBlank()) {
                                Text(
                                    text = cycle.receiptLearnedNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RetemBlueLight
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { receiptPicker.launch("image/*") },
                        enabled = !isScanningReceipt,
                        colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        if (isScanningReceipt) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = RetemWhite
                            )
                        } else {
                            Text("Scan Bill", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (hasLearnedReceipt) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Clear learned rate",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = RetemTextSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    viewModel.clearLearnedReceiptRate()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Kuryente Provider & Rate
        RetemCardSurface {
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
                        Icon(
                            imageVector = PhosphorIcons.Fill.LightningFill,
                            contentDescription = null,
                            tint = RetemWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kuryente", style = MaterialTheme.typography.titleMedium)
                    }
                    if (elecProvider.officialSourceUrl.isNotBlank()) {
                        RetemIconButton(
                            icon = PhosphorIcons.Regular.ArrowSquareOut,
                            contentDescription = "Open official tariff page",
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(elecProvider.officialSourceUrl)))
                            },
                            tint = RetemTextSecondary,
                            iconSize = 19.dp,
                            touchSize = 36.dp
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UtilityProvider.electricityProviders().forEach { p ->
                        RetemPillChip(
                            label = p.shortName,
                            selected = elecProvider == p,
                            onClick = {
                                elecProvider = p
                                validationError = null
                                if (p == UtilityProvider.MERALCO) {
                                    elecRateText = OfficialTariffEngine.DEFAULT_MERALCO_RATE_PER_KWH.toString()
                                }
                            }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = elecRateText,
                        onValueChange = {
                            elecRateText = it
                            validationError = null
                        },
                        label = { Text("₱/kWh") },
                        singleLine = true,
                        isError = elecRateParsed == null || elecRateParsed <= 0.0,
                        shape = RoundedCornerShape(RetemInputRadius),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = elecInitialText,
                        onValueChange = {
                            elecInitialText = it
                            validationError = null
                        },
                        label = { Text("Start kWh") },
                        singleLine = true,
                        isError = elecInitialParsed == null || elecInitialParsed < 0.0,
                        shape = RoundedCornerShape(RetemInputRadius),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (elecProvider == UtilityProvider.CUSTOM_ELECTRICITY) {
                    OutlinedTextField(
                        value = elecFixedText,
                        onValueChange = {
                            elecFixedText = it
                            validationError = null
                        },
                        label = { Text("Fixed Monthly Charge (₱)") },
                        singleLine = true,
                        isError = elecFixedParsed == null || elecFixedParsed < 0.0,
                        shape = RoundedCornerShape(RetemInputRadius),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemInputColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Tubig Provider & Rate
        RetemCardSurface {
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
                        Icon(
                            imageVector = PhosphorIcons.Fill.DropFill,
                            contentDescription = null,
                            tint = RetemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tubig", style = MaterialTheme.typography.titleMedium)
                    }
                    if (waterProvider.officialSourceUrl.isNotBlank()) {
                        RetemIconButton(
                            icon = PhosphorIcons.Regular.ArrowSquareOut,
                            contentDescription = "Open official tariff page",
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waterProvider.officialSourceUrl)))
                            },
                            tint = RetemTextSecondary,
                            iconSize = 19.dp,
                            touchSize = 36.dp
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UtilityProvider.waterProviders().forEach { p ->
                        RetemPillChip(
                            label = p.shortName,
                            selected = waterProvider == p,
                            onClick = {
                                waterProvider = p
                                validationError = null
                            }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (waterProvider.isTieredOfficial) {
                        OutlinedTextField(
                            value = waterFcdaText,
                            onValueChange = {
                                waterFcdaText = it
                                validationError = null
                            },
                            label = { Text("FCDA %") },
                            singleLine = true,
                            isError = waterFcdaParsed == null,
                            shape = RoundedCornerShape(RetemInputRadius),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = retemInputColors(),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        OutlinedTextField(
                            value = waterRateText,
                            onValueChange = {
                                waterRateText = it
                                validationError = null
                            },
                            label = { Text("₱/m³") },
                            singleLine = true,
                            isError = waterRateParsed == null || waterRateParsed <= 0.0,
                            shape = RoundedCornerShape(RetemInputRadius),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = retemInputColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = waterInitialText,
                        onValueChange = {
                            waterInitialText = it
                            validationError = null
                        },
                        label = { Text("Start m³") },
                        singleLine = true,
                        isError = waterInitialParsed == null || waterInitialParsed < 0.0,
                        shape = RoundedCornerShape(RetemInputRadius),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (waterProvider == UtilityProvider.CUSTOM_WATER) {
                    OutlinedTextField(
                        value = waterFixedText,
                        onValueChange = {
                            waterFixedText = it
                            validationError = null
                        },
                        label = { Text("Fixed Monthly Charge (₱)") },
                        singleLine = true,
                        isError = waterFixedParsed == null || waterFixedParsed < 0.0,
                        shape = RoundedCornerShape(RetemInputRadius),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemInputColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (validationError != null) {
            Text(
                text = validationError!!,
                style = MaterialTheme.typography.labelMedium,
                color = RetemDanger,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Save Settings Action
        Button(
            onClick = {
                val validDays = daysParsed?.takeIf { it in 1L..730L }
                if (validDays == null) {
                    validationError = "Billing days must be between 1 and 730"
                    return@Button
                }
                if (elecRateParsed == null || elecRateParsed <= 0.0) {
                    validationError = "Enter a valid electricity rate above 0"
                    return@Button
                }
                if (elecInitialParsed == null || elecInitialParsed < 0.0) {
                    validationError = "Starting kWh must be 0 or higher"
                    return@Button
                }
                val safeElecFixed = if (elecProvider == UtilityProvider.CUSTOM_ELECTRICITY) {
                    if (elecFixedParsed == null || elecFixedParsed < 0.0) {
                        validationError = "Electricity fixed charge must be 0 or higher"
                        return@Button
                    }
                    elecFixedParsed
                } else {
                    0.0
                }
                if (!waterProvider.isTieredOfficial && (waterRateParsed == null || waterRateParsed <= 0.0)) {
                    validationError = "Enter a valid water rate above 0"
                    return@Button
                }
                if (waterProvider.isTieredOfficial && waterFcdaParsed == null) {
                    validationError = "Enter a valid FCDA percentage"
                    return@Button
                }
                if (waterInitialParsed == null || waterInitialParsed < 0.0) {
                    validationError = "Starting m³ must be 0 or higher"
                    return@Button
                }
                val safeWaterFixed = if (waterProvider == UtilityProvider.CUSTOM_WATER) {
                    if (waterFixedParsed == null || waterFixedParsed < 0.0) {
                        validationError = "Water fixed charge must be 0 or higher"
                        return@Button
                    }
                    waterFixedParsed
                } else {
                    0.0
                }

                validationError = null
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val zone = ZoneId.systemDefault()
                val startDate = Instant.ofEpochMilli(startDateMillis).atZone(zone).toLocalDate()
                val endDate = startDate.plusDays(validDays)
                val label = "${startDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))} - ${endDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))}"
                val updated = cycle.copy(
                    label = label,
                    startDateMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                    endDateMillis = endDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                    electricityProvider = elecProvider.name,
                    electricityRatePerKwh = elecRateParsed,
                    electricityFixedCharge = safeElecFixed,
                    electricityInitialReading = elecInitialParsed,
                    waterProvider = waterProvider.name,
                    waterRatePerCubicMeter = waterRateParsed ?: cycle.waterRatePerCubicMeter,
                    waterFixedCharge = safeWaterFixed,
                    waterFcdaPercent = waterFcdaParsed ?: 0.0,
                    waterInitialReading = waterInitialParsed
                )
                viewModel.updateCycleSettings(updated)
            },
            enabled = hasUnsavedChanges,
            colors = ButtonDefaults.buttonColors(
                containerColor = RetemBlue,
                disabledContainerColor = RetemCardElevated,
                disabledContentColor = RetemTextSecondary
            ),
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                imageVector = PhosphorIcons.Fill.CheckCircleFill,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (hasUnsavedChanges) "Save Changes" else "Saved",
                fontWeight = FontWeight.SemiBold
            )
        }

        // Section 3: App
        Spacer(modifier = Modifier.height(2.dp))
        RetemSectionLabel("App")

        RetemCardSurface {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onOpenUpdater() }
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.DownloadSimple,
                            contentDescription = null,
                            tint = RetemWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("App Updates", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = updaterState.availableUpdate?.let { "v${it.latestVersion} available" }
                                    ?: "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (updaterState.availableUpdate != null) RetemBlueLight else RetemTextSecondary
                            )
                        }
                    }
                    Icon(
                        imageVector = PhosphorIcons.Regular.CaretRight,
                        contentDescription = null,
                        tint = RetemTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                HorizontalDivider(
                    color = RetemDivider,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onOpenChangelog() }
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.ListBullets,
                            contentDescription = null,
                            tint = RetemWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Changelog", style = MaterialTheme.typography.titleMedium)
                    }
                    Icon(
                        imageVector = PhosphorIcons.Regular.CaretRight,
                        contentDescription = null,
                        tint = RetemTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(
            modifier = Modifier
                .navigationBarsPadding()
                .height(RetemFloatingNavClearance)
        )
    }
}

@Composable
private fun ReceiptLearnDialog(
    result: LearnedReceiptResult,
    onApply: (Double?, Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var rateText by remember {
        mutableStateOf(result.learnedRatePerUnit?.let { formatDecimal(it, 4).trimEnd('0').trimEnd('.') } ?: "")
    }
    var daysText by remember {
        mutableStateOf(result.billingDays?.toString() ?: "")
    }
    val unit = result.utilityType.unit

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCardSolid),
            border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = PhosphorIcons.Fill.ReceiptFill,
                        contentDescription = null,
                        tint = RetemBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = result.provider.shortName,
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                if (result.totalAmount != null || result.consumption != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        result.totalAmount?.let {
                            Text("Bill ${formatPeso(it)}", style = MaterialTheme.typography.bodyMedium, color = RetemWhite)
                        }
                        result.consumption?.let {
                            Text("${formatDecimal(it, 1)} $unit", style = MaterialTheme.typography.bodyMedium, color = RetemBlueLight)
                        }
                    }
                }

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Rate (₱/$unit)") },
                    singleLine = true,
                    shape = RoundedCornerShape(RetemInputRadius),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = retemInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter(Char::isDigit) },
                    label = { Text("Billing Days") },
                    singleLine = true,
                    shape = RoundedCornerShape(RetemInputRadius),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = retemInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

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
                            onApply(rateText.toDoubleOrNull(), daysText.toIntOrNull())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(46.dp)
                    ) {
                        Text("Apply", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
