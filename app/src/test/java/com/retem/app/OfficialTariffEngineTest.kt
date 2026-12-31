package com.retem.app

import com.retem.app.data.OfficialTariffEngine
import com.retem.app.data.UtilityProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficialTariffEngineTest {

    @Test
    fun meralcoBreakdownSumsToTotal() {
        val result = OfficialTariffEngine.calculateElectricityBill(
            provider = UtilityProvider.MERALCO,
            kwh = 200.0,
            ratePerKwh = 15.5903
        )
        assertEquals(3118.06, result.totalBill, 0.01)
        assertEquals(15.5903, result.effectiveRatePerUnit, 0.0001)
        val itemsSum = result.lineItems.sumOf { it.amount }
        assertEquals(result.totalBill, itemsSum, 0.01)
        assertEquals(6, result.lineItems.size)
    }

    @Test
    fun customElectricityIncludesFixedCharge() {
        val result = OfficialTariffEngine.calculateElectricityBill(
            provider = UtilityProvider.CUSTOM_ELECTRICITY,
            kwh = 100.0,
            ratePerKwh = 16.0,
            fixedCharge = 150.0
        )
        assertEquals(1750.0, result.totalBill, 0.01)
        assertEquals(17.5, result.effectiveRatePerUnit, 0.01)
        assertEquals(2, result.lineItems.size)
    }

    @Test
    fun mayniladTieredBlocksAndVatCalculateAccurately() {
        val result = OfficialTariffEngine.calculateWaterBill(
            provider = UtilityProvider.MAYNILAD,
            cubicMeters = 15.0,
            fcdaPercent = 0.0
        )
        val expectedBasic = 247.24 + (5.0 * 39.32)
        val expectedEnv = expectedBasic * 0.25
        val expectedSub = expectedBasic + expectedEnv + 1.50
        val expectedTotal = expectedSub * 1.12
        assertEquals(expectedTotal, result.totalBill, 0.01)
        assertEquals(result.totalBill, result.lineItems.sumOf { it.amount }, 0.01)
    }

    @Test
    fun manilaWaterAppliesFcdaAnd30PercentEnvironmentalCharge() {
        val result = OfficialTariffEngine.calculateWaterBill(
            provider = UtilityProvider.MANILA_WATER,
            cubicMeters = 12.0,
            fcdaPercent = 2.0
        )
        val expectedBasic = 210.43 + (2.0 * 29.85)
        val expectedFcda = expectedBasic * 0.02
        val expectedEnv = (expectedBasic + expectedFcda) * 0.30
        val expectedTotal = (expectedBasic + expectedFcda + expectedEnv + 1.50) * 1.12
        assertEquals(expectedTotal, result.totalBill, 0.01)
        assertTrue(result.lineItems.any { it.label == "FCDA" })
    }

    @Test
    fun learnedWaterReceiptRateOverridesOfficialTieredFormula() {
        val result = OfficialTariffEngine.calculateWaterBill(
            provider = UtilityProvider.MAYNILAD,
            cubicMeters = 20.0,
            receiptEffectiveRate = 55.0
        )
        assertEquals(1100.0, result.totalBill, 0.01)
        assertEquals(55.0, result.effectiveRatePerUnit, 0.01)
        assertEquals(result.totalBill, result.lineItems.sumOf { it.amount }, 0.01)
    }

    @Test
    fun zeroConsumptionWithoutFixedChargeReturnsEmptyBreakdown() {
        val elec = OfficialTariffEngine.calculateElectricityBill(
            provider = UtilityProvider.MERALCO,
            kwh = 0.0,
            ratePerKwh = 15.5903
        )
        val water = OfficialTariffEngine.calculateWaterBill(
            provider = UtilityProvider.MAYNILAD,
            cubicMeters = 0.0
        )
        assertEquals(0.0, elec.totalBill, 0.001)
        assertTrue(elec.lineItems.isEmpty())
        assertEquals(0.0, water.totalBill, 0.001)
        assertTrue(water.lineItems.isEmpty())
    }
}
