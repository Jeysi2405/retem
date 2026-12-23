package com.retem.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "billing_cycles")
data class BillingCycleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val label: String,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val isActive: Boolean = true,
    val electricityProvider: String = UtilityProvider.MERALCO.name,
    val electricityRatePerKwh: Double = OfficialTariffEngine.DEFAULT_MERALCO_RATE_PER_KWH,
    val electricityFixedCharge: Double = 0.0,
    val electricityInitialReading: Double = 0.0,
    val waterProvider: String = UtilityProvider.MAYNILAD.name,
    val waterRatePerCubicMeter: Double = OfficialTariffEngine.DEFAULT_CUSTOM_WATER_RATE,
    val waterFixedCharge: Double = 0.0,
    val waterFcdaPercent: Double = 0.0,
    val waterInitialReading: Double = 0.0,
    val waterReceiptEffectiveRate: Double? = null,
    val receiptLearnedNote: String = ""
)
