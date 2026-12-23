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

    // Official Metro Manila 2026 default rates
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
            // Indicative Meralco residential bill component split
            val generation = energyTotal * 0.56
            val transmission = energyTotal * 0.08
            val systemLoss = energyTotal * 0.05
            val distribution = energyTotal * 0.18
            val universalAndFit = energyTotal * 0.03
            val taxesAndVat = energyTotal - (generation + transmission + systemLoss + distribution + universalAndFit)
            buildList {
                add(BillLineItem("Generation Charge (~56%)", generation))
                add(BillLineItem("Distribution, Supply & Metering (~18%)", distribution))
                add(BillLineItem("Transmission Charge (~8%)", transmission))
                add(BillLineItem("System Loss Charge (~5%)", systemLoss))
                add(BillLineItem("Universal Charges & FIT-All (~3%)", universalAndFit))
                add(BillLineItem("Government Taxes & VAT (~10%)", taxesAndVat))
                if (fixedCharge > 0.0) {
                    add(BillLineItem("Fixed / Other Charge", fixedCharge))
                }
            }
        } else {
            buildList {
                add(BillLineItem("Energy Charge (${"%.2f".format(safeKwh)} kWh × ₱${"%.2f".format(ratePerKwh)})", energyTotal))
                if (fixedCharge > 0.0) {
                    add(BillLineItem("Fixed / Minimum Charge", fixedCharge))
                }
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
        fcdaPercent: Double = 0.0
    ): BillBreakdown {
        val safeCuM = max(0.0, cubicMeters)
        if (safeCuM <= 0.0 && fixedCharge <= 0.0) {
            return BillBreakdown(0.0, 0.0, 0.0, emptyList())
        }

        return when (provider) {
            UtilityProvider.MAYNILAD -> calculateMayniladTiered(safeCuM, fcdaPercent)
            UtilityProvider.MANILA_WATER -> calculateManilaWaterTiered(safeCuM, fcdaPercent)
            else -> {
                val waterCost = safeCuM * customRatePerCubicMeter
                val total = waterCost + fixedCharge
                val effective = if (safeCuM > 0.0) total / safeCuM else 0.0
                val items = buildList {
                    add(BillLineItem("Water Charge (${"%.2f".format(safeCuM)} m³ × ₱${"%.2f".format(customRatePerCubicMeter)})", waterCost))
                    if (fixedCharge > 0.0) add(BillLineItem("Fixed / Minimum Charge", fixedCharge))
                }
                BillBreakdown(safeCuM, total, effective, items)
            }
        }
    }

    /**
     * Maynilad West Zone 2026 MWSS-RO Approved Residential Block Tariff
     * - 0–10 m³: Minimum Basic Charge ₱247.24
     * - 11–20 m³: ₱39.32 / m³
     * - 21–30 m³: ₱55.91 / m³
     * - 31–40 m³: ₱66.00 / m³
     * - 41+ m³: ₱78.46 / m³
     * + FCDA (% of Basic Charge)
     * + Environmental Charge (25% of Basic + FCDA)
     * + Maintenance Service Charge (₱1.50 for 1/2" meter)
     * + 12% VAT
     */
    private fun calculateMayniladTiered(cuM: Double, fcdaPercent: Double): BillBreakdown {
        var basic = 247.24
        if (cuM > 10.0) {
            val tier2 = minOf(cuM - 10.0, 10.0)
            basic += tier2 * 39.32
        }
        if (cuM > 20.0) {
            val tier3 = minOf(cuM - 20.0, 10.0)
            basic += tier3 * 55.91
        }
        if (cuM > 30.0) {
            val tier4 = minOf(cuM - 30.0, 10.0)
            basic += tier4 * 66.00
        }
        if (cuM > 40.0) {
            basic += (cuM - 40.0) * 78.46
        }

        val fcda = basic * (fcdaPercent / 100.0)
        val envCharge = (basic + fcda) * 0.25
        val msc = STANDARD_HALF_INCH_MSC
        val subtotal = basic + fcda + envCharge + msc
        val vat = subtotal * VAT_RATE
        val total = subtotal + vat
        val effective = if (cuM > 0.0) total / cuM else total

        val items = buildList {
            add(BillLineItem("Basic Charge (Tiered)", basic))
            if (fcdaPercent != 0.0) {
                add(BillLineItem("FCDA (${"%.2f".format(fcdaPercent)}%)", fcda))
            }
            add(BillLineItem("Environmental Charge (25%)", envCharge))
            add(BillLineItem("Maintenance Service Charge", msc))
            add(BillLineItem("Government Tax (12% VAT)", vat))
        }
        return BillBreakdown(cuM, total, effective, items)
    }

    /**
     * Manila Water East Zone 2026 MWSS-RO Approved Residential Block Tariff
     * - 0–10 m³: Minimum Basic Charge ₱210.43
     * - 11–20 m³: ₱29.85 / m³
     * - 21–30 m³: ₱54.60 / m³
     * - 31–40 m³: ₱67.98 / m³
     * - 41+ m³: ₱85.06 / m³
     * + FCDA (% of Basic Charge)
     * + Environmental Charge (30% of Basic + FCDA)
     * + Maintenance Service Charge (₱1.50 for 1/2" meter)
     * + 12% VAT
     */
    private fun calculateManilaWaterTiered(cuM: Double, fcdaPercent: Double): BillBreakdown {
        var basic = 210.43
        if (cuM > 10.0) {
            val tier2 = minOf(cuM - 10.0, 10.0)
            basic += tier2 * 29.85
        }
        if (cuM > 20.0) {
            val tier3 = minOf(cuM - 20.0, 10.0)
            basic += tier3 * 54.60
        }
        if (cuM > 30.0) {
            val tier4 = minOf(cuM - 30.0, 10.0)
            basic += tier4 * 67.98
        }
        if (cuM > 40.0) {
            basic += (cuM - 40.0) * 85.06
        }

        val fcda = basic * (fcdaPercent / 100.0)
        val envCharge = (basic + fcda) * 0.30
        val msc = STANDARD_HALF_INCH_MSC
        val subtotal = basic + fcda + envCharge + msc
        val vat = subtotal * VAT_RATE
        val total = subtotal + vat
        val effective = if (cuM > 0.0) total / cuM else total

        val items = buildList {
            add(BillLineItem("Basic Charge (Tiered)", basic))
            if (fcdaPercent != 0.0) {
                add(BillLineItem("FCDA (${"%.2f".format(fcdaPercent)}%)", fcda))
            }
            add(BillLineItem("Environmental Charge (30%)", envCharge))
            add(BillLineItem("Maintenance Service Charge", msc))
            add(BillLineItem("Government Tax (12% VAT)", vat))
        }
        return BillBreakdown(cuM, total, effective, items)
    }
}
