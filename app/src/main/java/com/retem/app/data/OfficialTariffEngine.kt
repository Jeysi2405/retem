package com.retem.app.data

import kotlin.math.max

data class BillLineItem(
    val label: String,
    val amount: Double
)

data class BillBreakdown(
    val consumption: Double,
    val totalBill: Double,
    val effectiveRatePerUnit: Double,
    val lineItems: List<BillLineItem>
)

data class UtilityEstimate(
    val utilityType: UtilityType,
    val provider: UtilityProvider,
    val initialReading: Double,
    val latestReading: Double,
    val consumedSoFar: Double,
    val averageDailyUsage: Double,
    val projectedTotalConsumption: Double,
    val currentBill: BillBreakdown,
    val projectedBill: BillBreakdown,
    val readingCount: Int
)

object OfficialTariffEngine {

    const val DEFAULT_MERALCO_RATE_PER_KWH = 15.5903
    const val DEFAULT_CUSTOM_WATER_RATE = 67.61
    const val STANDARD_HALF_INCH_MSC = 1.50
    const val VAT_RATE = 0.12

    fun calculateElectricityBill(
        provider: UtilityProvider,
        kwh: Double,
        ratePerKwh: Double,
        fixedCharge: Double = 0.0
    ): BillBreakdown {
        val safeKwh = max(0.0, kwh)
        if (safeKwh <= 0.0 && fixedCharge <= 0.0) {
            return BillBreakdown(0.0, 0.0, 0.0, emptyList())
        }

        val energyTotal = safeKwh * ratePerKwh
        val total = energyTotal + fixedCharge
        val effectiveRate = if (safeKwh > 0.0) total / safeKwh else 0.0

        val lineItems = if (provider == UtilityProvider.MERALCO) {
            val generation = energyTotal * 0.56
            val transmission = energyTotal * 0.08
            val systemLoss = energyTotal * 0.05
            val distribution = energyTotal * 0.18
            val universalAndFit = energyTotal * 0.03
            val taxesAndVat = energyTotal - (generation + transmission + systemLoss + distribution + universalAndFit)
            buildList {
                add(BillLineItem("Generation", generation))
                add(BillLineItem("Distribution", distribution))
                add(BillLineItem("Transmission", transmission))
                add(BillLineItem("System Loss", systemLoss))
                add(BillLineItem("Universal / FIT", universalAndFit))
                add(BillLineItem("Taxes & VAT", taxesAndVat))
                if (fixedCharge > 0.0) add(BillLineItem("Fixed", fixedCharge))
            }
        } else {
            buildList {
                add(BillLineItem("Energy", energyTotal))
                if (fixedCharge > 0.0) add(BillLineItem("Fixed", fixedCharge))
            }
        }

        return BillBreakdown(
            consumption = safeKwh,
            totalBill = total,
            effectiveRatePerUnit = effectiveRate,
            lineItems = lineItems
        )
    }

    fun calculateWaterBill(
        provider: UtilityProvider,
        cubicMeters: Double,
        customRatePerCubicMeter: Double = DEFAULT_CUSTOM_WATER_RATE,
        fixedCharge: Double = 0.0,
        fcdaPercent: Double = 0.0,
        receiptEffectiveRate: Double? = null
    ): BillBreakdown {
        val safeCuM = max(0.0, cubicMeters)
        if (safeCuM <= 0.0 && fixedCharge <= 0.0) {
            return BillBreakdown(0.0, 0.0, 0.0, emptyList())
        }

        // If calibrated from a scanned company water bill receipt, apply learned effective rate with itemized structure
        if (receiptEffectiveRate != null && receiptEffectiveRate > 0.0 && provider.isTieredOfficial) {
            val total = safeCuM * receiptEffectiveRate + fixedCharge
            val envPct = if (provider == UtilityProvider.MANILA_WATER) 0.30 else 0.25
            val preVat = total / (1.0 + VAT_RATE)
            val vat = total - preVat
            val msc = minOf(STANDARD_HALF_INCH_MSC, preVat)
            val basicPlusEnv = max(0.0, preVat - msc)
            val basic = basicPlusEnv / (1.0 + envPct)
            val envCharge = basicPlusEnv - basic
            return BillBreakdown(
                consumption = safeCuM,
                totalBill = total,
                effectiveRatePerUnit = receiptEffectiveRate,
                lineItems = listOf(
                    BillLineItem("Basic (Receipt Rate)", basic),
                    BillLineItem("Environmental (${(envPct * 100).toInt()}%)", envCharge),
                    BillLineItem("Maintenance", msc),
                    BillLineItem("VAT (12%)", vat)
                )
            )
        }

        return when (provider) {
            UtilityProvider.MAYNILAD -> calculateMayniladTiered(safeCuM, fcdaPercent)
            UtilityProvider.MANILA_WATER -> calculateManilaWaterTiered(safeCuM, fcdaPercent)
            else -> {
                val waterCost = safeCuM * customRatePerCubicMeter
                val total = waterCost + fixedCharge
                val effective = if (safeCuM > 0.0) total / safeCuM else 0.0
                val items = buildList {
                    add(BillLineItem("Water", waterCost))
                    if (fixedCharge > 0.0) add(BillLineItem("Fixed", fixedCharge))
                }
                BillBreakdown(safeCuM, total, effective, items)
            }
        }
    }

    private fun calculateMayniladTiered(cuM: Double, fcdaPercent: Double): BillBreakdown {
        var basic = 247.24
        if (cuM > 10.0) basic += minOf(cuM - 10.0, 10.0) * 39.32
        if (cuM > 20.0) basic += minOf(cuM - 20.0, 10.0) * 55.91
        if (cuM > 30.0) basic += minOf(cuM - 30.0, 10.0) * 66.00
        if (cuM > 40.0) basic += (cuM - 40.0) * 78.46

        val fcda = basic * (fcdaPercent / 100.0)
        val envCharge = (basic + fcda) * 0.25
        val msc = STANDARD_HALF_INCH_MSC
        val subtotal = basic + fcda + envCharge + msc
        val vat = subtotal * VAT_RATE
        val total = subtotal + vat
        val effective = if (cuM > 0.0) total / cuM else total

        val items = buildList {
            add(BillLineItem("Basic", basic))
            if (fcdaPercent != 0.0) add(BillLineItem("FCDA", fcda))
            add(BillLineItem("Environmental (25%)", envCharge))
            add(BillLineItem("Maintenance", msc))
            add(BillLineItem("VAT (12%)", vat))
        }
        return BillBreakdown(cuM, total, effective, items)
    }

    private fun calculateManilaWaterTiered(cuM: Double, fcdaPercent: Double): BillBreakdown {
        var basic = 210.43
        if (cuM > 10.0) basic += minOf(cuM - 10.0, 10.0) * 29.85
        if (cuM > 20.0) basic += minOf(cuM - 20.0, 10.0) * 54.60
        if (cuM > 30.0) basic += minOf(cuM - 30.0, 10.0) * 67.98
        if (cuM > 40.0) basic += (cuM - 40.0) * 85.06

        val fcda = basic * (fcdaPercent / 100.0)
        val envCharge = (basic + fcda) * 0.30
        val msc = STANDARD_HALF_INCH_MSC
        val subtotal = basic + fcda + envCharge + msc
        val vat = subtotal * VAT_RATE
        val total = subtotal + vat
        val effective = if (cuM > 0.0) total / cuM else total

        val items = buildList {
            add(BillLineItem("Basic", basic))
            if (fcdaPercent != 0.0) add(BillLineItem("FCDA", fcda))
            add(BillLineItem("Environmental (30%)", envCharge))
            add(BillLineItem("Maintenance", msc))
            add(BillLineItem("VAT (12%)", vat))
        }
        return BillBreakdown(cuM, total, effective, items)
    }
}
