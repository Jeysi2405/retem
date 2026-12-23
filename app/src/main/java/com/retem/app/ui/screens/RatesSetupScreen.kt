package com.retem.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.retem.app.BuildConfig
import com.retem.app.data.OfficialTariffEngine
import com.retem.app.data.UtilityProvider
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

@Composable
fun RatesSetupScreen(
    uiState: RetemUiState,
    viewModel: RetemViewModel
) {
    val context = LocalContext.current
    val cycle = uiState.activeCycle ?: return

    var elecProvider by remember(cycle.id) {
        mutableStateOf(UtilityProvider.fromName(cycle.electricityProvider, UtilityProvider.MERALCO))
    }
    var elecRateText by remember(cycle.id) { mutableStateOf(cycle.electricityRatePerKwh.toString()) }
    var elecFixedText by remember(cycle.id) { mutableStateOf(cycle.electricityFixedCharge.toString()) }
    var elecInitialText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.electricityInitialReading)) }

    var waterProvider by remember(cycle.id) {
        mutableStateOf(UtilityProvider.fromName(cycle.waterProvider, UtilityProvider.MAYNILAD))
    }
    var waterRateText by remember(cycle.id) { mutableStateOf(cycle.waterRatePerCubicMeter.toString()) }
    var waterFixedText by remember(cycle.id) { mutableStateOf(cycle.waterFixedCharge.toString()) }
    var waterFcdaText by remember(cycle.id) { mutableStateOf(cycle.waterFcdaPercent.toString()) }
    var waterInitialText by remember(cycle.id) { mutableStateOf(formatReadingInput(cycle.waterInitialReading)) }

    LaunchedEffect(cycle) {
        elecInitialText = formatReadingInput(cycle.electricityInitialReading)
        waterInitialText = formatReadingInput(cycle.waterInitialReading)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RetemBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Official Rates & Billing Cycle",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Naka-base sa official Metro Manila utility tariff schedules (Meralco, Maynilad, Manila Water) o puwedeng custom submeter rate.",
            style = MaterialTheme.typography.bodyMedium
        )

        // Billing Cycle Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = RetemBlueLight, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Active Billing Cycle", style = MaterialTheme.typography.titleMedium)
                }

                Text(
                    text = "${formatMillisDate(cycle.startDateMillis)}  →  ${formatMillisDate(cycle.endDateMillis)} (${uiState.totalDays} days)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = RetemWhite
                )

                Text("Magsimula ng bagong cycle (dadalhin ang huling meter readings):", style = MaterialTheme.typography.labelMedium)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.startNewMonthlyCycle(30L) },
                        border = BorderStroke(1.dp, RetemBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = RetemBlueLight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New 30-Day", color = RetemWhite)
                    }
                    OutlinedButton(
                        onClick = { viewModel.startNewMonthlyCycle(60L) },
                        border = BorderStroke(1.dp, RetemCardBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("60-Day", color = RetemWhite)
                    }
                    OutlinedButton(
                        onClick = { viewModel.startNewMonthlyCycle(90L) },
                        border = BorderStroke(1.dp, RetemCardBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("90-Day", color = RetemWhite)
                    }
                }
            }
        }

        // Electricity Provider Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = RetemWhite, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kuryente (Electricity Provider)", style = MaterialTheme.typography.titleLarge)
                }

                UtilityProvider.electricityProviders().forEach { provider ->
                    ProviderOptionRow(
                        provider = provider,
                        selected = elecProvider == provider,
                        onSelect = {
                            elecProvider = provider
                            if (provider == UtilityProvider.MERALCO) {
                                elecRateText = OfficialTariffEngine.DEFAULT_MERALCO_RATE_PER_KWH.toString()
                            }
                        },
                        onOpenSource = { url ->
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    )
                }

                OutlinedTextField(
                    value = elecRateText,
                    onValueChange = { elecRateText = it },
                    label = { Text(if (elecProvider == UtilityProvider.MERALCO) "Meralco Official Rate (₱ / kWh)" else "Custom Rate (₱ / kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = retemTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = elecInitialText,
                        onValueChange = { elecInitialText = it },
                        label = { Text("Initial Reading (kWh)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = elecFixedText,
                        onValueChange = { elecFixedText = it },
                        label = { Text("Fixed Charge (₱)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Water Provider Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = RetemCard),
            border = BorderStroke(1.dp, RetemCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = RetemBlueLight, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tubig (Water Provider)", style = MaterialTheme.typography.titleLarge)
                }

                UtilityProvider.waterProviders().forEach { provider ->
                    ProviderOptionRow(
                        provider = provider,
                        selected = waterProvider == provider,
                        onSelect = { waterProvider = provider },
                        onOpenSource = { url ->
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    )
                }

                if (waterProvider.isTieredOfficial) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RetemBlueSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (waterProvider == UtilityProvider.MAYNILAD) {
                                "Maynilad 2026 Tiered Rates: 0–10 m³ (₱247.24 min) • 11–20 (₱39.32/m³) • 21–30 (₱55.91/m³) • +25% Env Charge + ₱1.50 MSC + 12% VAT."
                            } else {
                                "Manila Water 2026 Tiered Rates: 0–10 m³ (₱210.43 min) • 11–20 (₱29.85/m³) • 21–30 (₱54.60/m³) • +30% Env Charge + ₱1.50 MSC + 12% VAT."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = RetemBlueLight,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = waterInitialText,
                            onValueChange = { waterInitialText = it },
                            label = { Text("Initial Reading (m³)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = retemTextFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterFcdaText,
                            onValueChange = { waterFcdaText = it },
                            label = { Text("Quarterly FCDA (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = retemTextFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = waterRateText,
                        onValueChange = { waterRateText = it },
                        label = { Text("Custom Rate (₱ / m³)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = retemTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = waterInitialText,
                            onValueChange = { waterInitialText = it },
                            label = { Text("Initial Reading (m³)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = retemTextFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterFixedText,
                            onValueChange = { waterFixedText = it },
                            label = { Text("Fixed Charge (₱)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = retemTextFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                val updated = cycle.copy(
                    electricityProvider = elecProvider.name,
                    electricityRatePerKwh = elecRateText.toDoubleOrNull() ?: cycle.electricityRatePerKwh,
                    electricityFixedCharge = elecFixedText.toDoubleOrNull() ?: 0.0,
                    electricityInitialReading = elecInitialText.toDoubleOrNull() ?: cycle.electricityInitialReading,
                    waterProvider = waterProvider.name,
                    waterRatePerCubicMeter = waterRateText.toDoubleOrNull() ?: cycle.waterRatePerCubicMeter,
                    waterFixedCharge = waterFixedText.toDoubleOrNull() ?: 0.0,
                    waterFcdaPercent = waterFcdaText.toDoubleOrNull() ?: 0.0,
                    waterInitialReading = waterInitialText.toDoubleOrNull() ?: cycle.waterInitialReading
                )
                viewModel.updateCycleSettings(updated)
            },
            colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Official Rates & Settings", fontWeight = FontWeight.SemiBold)
        }

        // In-App Updater Card
        val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()
        Card(
            shape = RoundedCornerShape(18.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Retem App Updates",
                        style = MaterialTheme.typography.titleMedium,
                        color = RetemWhite
                    )
                    Text(
                        text = "Current version: v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                OutlinedButton(
                    onClick = { viewModel.checkForUpdates(silent = false) },
                    enabled = !updaterState.isChecking,
                    border = BorderStroke(1.dp, RetemBlue),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (updaterState.isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = RetemBlueLight
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = RetemBlueLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check Update", color = RetemWhite)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ProviderOptionRow(
    provider: UtilityProvider,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpenSource: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) RetemBlueSubtle else RetemBlack,
        border = BorderStroke(1.dp, if (selected) RetemBlue else RetemCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = provider.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = RetemWhite
                )
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = RetemBlueLight, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = provider.rateAsOf,
                style = MaterialTheme.typography.labelMedium,
                color = RetemBlueLight
            )
            Text(
                text = provider.description,
                style = MaterialTheme.typography.bodyMedium,
                color = RetemTextSecondary
            )
            if (provider.officialSourceUrl.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable { onOpenSource(provider.officialSourceUrl) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = provider.officialSourceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemBlueLight
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open official site",
                        tint = RetemBlueLight,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
