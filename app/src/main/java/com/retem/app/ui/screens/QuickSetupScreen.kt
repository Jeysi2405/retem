package com.retem.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Drop as DropFill
import com.adamglin.phosphoricons.fill.Lightning as LightningFill
import com.adamglin.phosphoricons.regular.CalendarBlank
import com.retem.app.R
import com.retem.app.data.UtilityProvider
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemPillChip
import com.retem.app.ui.components.retemInputColors
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemInputRadius
import com.retem.app.ui.theme.RetemScreenPadding
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSetupScreen(
    onComplete: (
        elecProvider: UtilityProvider,
        elecStartReading: Double,
        waterProvider: UtilityProvider,
        waterStartReading: Double,
        durationDays: Long
    ) -> Unit,
    onSkip: () -> Unit
) {
    var elecProvider by remember { mutableStateOf(UtilityProvider.MERALCO) }
    var elecStartText by remember { mutableStateOf("") }
    var waterProvider by remember { mutableStateOf(UtilityProvider.MAYNILAD) }
    var waterStartText by remember { mutableStateOf("") }
    var durationDays by remember { mutableLongStateOf(30L) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RetemScreenPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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

            TextButton(onClick = onSkip) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = RetemTextSecondary
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Quick Setup",
                style = MaterialTheme.typography.displaySmall,
                color = RetemWhite
            )
            Text(
                text = "Choose your providers and optional starting meter readings.",
                style = MaterialTheme.typography.bodyMedium,
                color = RetemTextSecondary
            )
        }

        // Kuryente Setup
        RetemCardSurface {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UtilityProvider.electricityProviders().forEach { provider ->
                        RetemPillChip(
                            label = provider.shortName,
                            selected = elecProvider == provider,
                            onClick = { elecProvider = provider }
                        )
                    }
                }

                OutlinedTextField(
                    value = elecStartText,
                    onValueChange = { elecStartText = it },
                    label = { Text("Starting kWh (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(RetemInputRadius),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = retemInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Tubig Setup
        RetemCardSurface {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UtilityProvider.waterProviders().forEach { provider ->
                        RetemPillChip(
                            label = provider.shortName,
                            selected = waterProvider == provider,
                            onClick = { waterProvider = provider }
                        )
                    }
                }

                OutlinedTextField(
                    value = waterStartText,
                    onValueChange = { waterStartText = it },
                    label = { Text("Starting m³ (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(RetemInputRadius),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = retemInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Billing Cycle Duration
        RetemCardSurface {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = PhosphorIcons.Regular.CalendarBlank,
                        contentDescription = null,
                        tint = RetemWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Billing Cycle", style = MaterialTheme.typography.titleMedium)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30L, 60L, 90L, 180L, 365L).forEach { days ->
                        RetemPillChip(
                            label = "${days}d",
                            selected = durationDays == days,
                            onClick = { durationDays = days },
                            horizontalPadding = 14.dp,
                            verticalPadding = 7.dp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = {
                onComplete(
                    elecProvider,
                    elecStartText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    waterProvider,
                    waterStartText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    durationDays
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = "Get Started",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
