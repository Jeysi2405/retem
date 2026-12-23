package com.retem.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.ListBullets
import com.retem.app.BuildConfig
import com.retem.app.data.OfficialTariffEngine
import com.retem.app.data.UtilityProvider
import com.retem.app.data.UtilityType
import com.retem.app.ocr.LearnedReceiptResult
import com.retem.app.ocr.ReceiptOcrLearner
import com.retem.app.ui.RetemUiState
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.formatMillisDate
import com.retem.app.ui.formatPeso
import com.retem.app.ui.theme.RetemBlack
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCard
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemCardSolid
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatesSetupScreen(
    uiState: RetemUiState,
    viewModel: RetemViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cycle = uiState.activeCycle ?: return

    var startDateMillis by remember(cycle.id) { mutableStateOf(cycle.startDateMillis) }
    var durationDaysText by remember(cycle.id) { mutableStateOf(uiState.totalDays.toString()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var elecProvider by remember(cycle.id) {
        mutableStateOf(UtilityProvider.fromName(cycle.electricityProvider, UtilityProvider.MERALCO))
    }
    var elecRateText by remember(cycle.id) { mutableStateOf(cycle.electricityRatePerKwh.toString()) }
    var elecInitialText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.electricityInitialReading)) }

    var waterProvider by remember(cycle.id) {
        mutableStateOf(UtilityProvider.fromName(cycle.waterProvider, UtilityProvider.MAYNILAD))
    }
    var waterRateText by remember(cycle.id) { mutableStateOf(cycle.waterRatePerCubicMeter.toString()) }
    var waterFcdaText by remember(cycle.id) { mutableStateOf(cycle.waterFcdaPercent.toString()) }
    var waterInitialText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.waterInitialReading)) }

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

    LaunchedEffect(cycle) {
        startDateMillis = cycle.startDateMillis
        elecProvider = UtilityProvider.fromName(cycle.electricityProvider, UtilityProvider.MERALCO)
        elecRateText = "%.4f".format(cycle.electricityRatePerKwh).trimEnd('0').trimEnd('.')
        elecInitialText = formatReadingInput(cycle.electricityInitialReading)
        waterProvider = UtilityProvider.fromName(cycle.waterProvider, UtilityProvider.MAYNILAD)
        waterRateText = "%.2f".format(cycle.waterRatePerCubicMeter)
        waterFcdaText = cycle.waterFcdaPercent.toString()
        waterInitialText = formatReadingInput(cycle.waterInitialReading)
    }

    // Start Date Picker Dialog
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = startDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { startDateMillis = it }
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

    // Learned Receipt Confirmation Dialog
    learnedReceipt?.let { result ->
        ReceiptLearnDialog(
            result = result,
            onApply = { confirmedRate, confirmedDays ->
                viewModel.applyLearnedReceipt(result, confirmedRate, confirmedDays)
                if (confirmedDays != null) durationDaysText = confirmedDays.toString()
                learnedReceipt = null
            },
            onDismiss = { learnedReceipt = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium
        )

        // 1. Owner-Defined Billing Period (Start Date + Duration)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    OutlinedButton(
                        onClick = {
                            val days = durationDaysText.toLongOrNull()?.coerceIn(1L, 730L) ?: 30L
                            viewModel.startNewCustomCycle(startDateMillis, days)
                        },
                        border = BorderStroke(1.dp, RetemBlue),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.ArrowsClockwise,
                            contentDescription = null,
                            tint = RetemWhite,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Cycle", color = RetemWhite)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RetemBlack,
                        border = BorderStroke(1.dp, RetemCardBorder),
                        modifier = Modifier
                            .weight(1.2f)
                            .clickable { showDatePicker = true }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text("Start Date", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = formatMillisDate(startDateMillis),
                                style = MaterialTheme.typography.titleMedium,
                                color = RetemWhite
                            )
                        }
                    }

                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it.filter(Char::isDigit) },
                        label = { Text("Days") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = retemTextFieldColors(),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90, 180, 365).forEach { preset ->
                        val active = durationDaysText == preset.toString()
                        Surface(
                            shape = CircleShape,
                            color = if (active) RetemBlue else RetemBlack,
                            border = BorderStroke(1.dp, if (active) RetemBlue else RetemCardBorder),
                            modifier = Modifier.clickable { durationDaysText = preset.toString() }
                        ) {
                            Text(
                                text = "${preset}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = RetemWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Learn Rates from Official Company Billing Receipt
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemBlue.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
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
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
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
                Button(
                    onClick = { receiptPicker.launch("image/*") },
                    enabled = !isScanningReceipt,
                    colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                    shape = CircleShape
                ) {
                    if (isScanningReceipt) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = RetemWhite
                        )
                    } else {
                        Text("Scan Bill")
                    }
                }
            }
        }

        // 3. Kuryente Provider & Rate
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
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
                        Icon(
                            imageVector = PhosphorIcons.Regular.ArrowSquareOut,
                            contentDescription = "Official site",
                            tint = RetemWhite,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(elecProvider.officialSourceUrl)))
                                }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtilityProvider.electricityProviders().forEach { p ->
                        val selected = elecProvider == p
                        Surface(
                            shape = CircleShape,
                            color = if (selected) RetemBlue else RetemBlack,
                            border = BorderStroke(1.dp, if (selected) RetemBlue else RetemCardBorder),
                            modifier = Modifier.clickable {
                                elecProvider = p
                                if (p == UtilityProvider.MERALCO) {
                                    elecRateText = OfficialTariffEngine.DEFAULT_MERALCO_RATE_PER_KWH.toString()
                                }
                            }
                        ) {
                            Text(
                                text = p.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = RetemWhite,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = elecRateText,
                        onValueChange = { elecRateText = it },
                        label = { Text("₱/kWh") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = elecInitialText,
                        onValueChange = { elecInitialText = it },
                        label = { Text("Start kWh") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Tubig Provider & Rate
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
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
                        Icon(
                            imageVector = PhosphorIcons.Regular.ArrowSquareOut,
                            contentDescription = "Official site",
                            tint = RetemWhite,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waterProvider.officialSourceUrl)))
                                }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtilityProvider.waterProviders().forEach { p ->
                        val selected = waterProvider == p
                        Surface(
                            shape = CircleShape,
                            color = if (selected) RetemBlue else RetemBlack,
                            border = BorderStroke(1.dp, if (selected) RetemBlue else RetemCardBorder),
                            modifier = Modifier.clickable { waterProvider = p }
                        ) {
                            Text(
                                text = p.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = RetemWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (waterProvider.isTieredOfficial) {
                        OutlinedTextField(
                            value = waterFcdaText,
                            onValueChange = { waterFcdaText = it },
                            label = { Text("FCDA %") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = retemTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        OutlinedTextField(
                            value = waterRateText,
                            onValueChange = { waterRateText = it },
                            label = { Text("₱/m³") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = retemTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = waterInitialText,
                        onValueChange = { waterInitialText = it },
                        label = { Text("Start m³") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Save Rounded Button
        Button(
            onClick = {
                val days = durationDaysText.toLongOrNull()?.coerceIn(1L, 730L) ?: uiState.totalDays.toLong()
                val zone = ZoneId.systemDefault()
                val startDate = Instant.ofEpochMilli(startDateMillis).atZone(zone).toLocalDate()
                val endDate = startDate.plusDays(days)
                val label = "${startDate.format(DateTimeFormatter.ofPattern("MMM d"))} – ${endDate.format(DateTimeFormatter.ofPattern("MMM d"))}"
                val updated = cycle.copy(
                    label = label,
                    startDateMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                    endDateMillis = endDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                    electricityProvider = elecProvider.name,
                    electricityRatePerKwh = elecRateText.toDoubleOrNull() ?: cycle.electricityRatePerKwh,
                    electricityInitialReading = elecInitialText.toDoubleOrNull() ?: cycle.electricityInitialReading,
                    waterProvider = waterProvider.name,
                    waterRatePerCubicMeter = waterRateText.toDoubleOrNull() ?: cycle.waterRatePerCubicMeter,
                    waterFcdaPercent = waterFcdaText.toDoubleOrNull() ?: 0.0,
                    waterInitialReading = waterInitialText.toDoubleOrNull() ?: cycle.waterInitialReading
                )
                viewModel.updateCycleSettings(updated)
            },
            colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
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
            Text("Save", fontWeight = FontWeight.SemiBold)
        }

        // 5. App Updates
        val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Updates", style = MaterialTheme.typography.titleMedium)
                    Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { viewModel.checkForUpdates(silent = false) },
                    enabled = !updaterState.isChecking,
                    border = BorderStroke(1.dp, RetemBlue),
                    shape = CircleShape
                ) {
                    if (updaterState.isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = RetemBlueLight
                        )
                    } else {
                        Icon(
                            imageVector = PhosphorIcons.Regular.DownloadSimple,
                            contentDescription = null,
                            tint = RetemWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check", color = RetemWhite)
                    }
                }
            }
        }

        // 6. Short Changelog in Settings
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = PhosphorIcons.Regular.ListBullets,
                        contentDescription = null,
                        tint = RetemWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Changelog", style = MaterialTheme.typography.titleMedium)
                }

                ChangelogEntry(
                    version = "v1.1.1",
                    items = listOf(
                        "Cleaner, simpler bottom navigation bar",
                        "Added labels under each nav icon",
                        "Bigger, brighter white icons across the app"
                    )
                )
                ChangelogEntry(
                    version = "v1.1.0",
                    items = listOf(
                        "Cleaner minimal layout with Google Sans and Phosphor icons",
                        "Dot-vignette dark background and floating rounded nav bar",
                        "Owner-set billing start date and duration",
                        "Learn rates directly from water and electric billing receipts"
                    )
                )
                ChangelogEntry(
                    version = "v1.0.0",
                    items = listOf(
                        "Weekly water & electric meter photo scanner",
                        "Official Meralco, Maynilad & Manila Water bill estimator",
                        "Built-in GitHub in-app updater"
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(84.dp))
    }
}

@Composable
private fun ChangelogEntry(
    version: String,
    items: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = version,
            style = MaterialTheme.typography.labelMedium,
            color = RetemBlueLight
        )
        items.forEach { bullet ->
            Text(
                text = "• $bullet",
                style = MaterialTheme.typography.bodyMedium,
                color = RetemTextSecondary
            )
        }
    }
}

@Composable
private fun ReceiptLearnDialog(
    result: LearnedReceiptResult,
    onApply: (Double?, Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var rateText by remember {
        mutableStateOf(result.learnedRatePerUnit?.let { "%.4f".format(it).trimEnd('0').trimEnd('.') } ?: "")
    }
    var daysText by remember {
        mutableStateOf(result.billingDays?.toString() ?: "")
    }
    val unit = result.utilityType.unit

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCardSolid),
            border = BorderStroke(1.dp, RetemBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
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
                            Text("${"%.1f".format(it)} $unit", style = MaterialTheme.typography.bodyMedium, color = RetemBlueLight)
                        }
                    }
                }

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Rate (₱/$unit)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = retemTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter(Char::isDigit) },
                    label = { Text("Billing Days") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = retemTextFieldColors(),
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
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = RetemWhite)
                    }
                    Button(
                        onClick = {
                            onApply(rateText.toDoubleOrNull(), daysText.toIntOrNull())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                        shape = CircleShape,
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}
