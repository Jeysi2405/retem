package com.retem.app

import com.retem.app.data.UtilityProvider
import com.retem.app.data.UtilityType
import com.retem.app.ocr.MeterOcrAnalyzer
import com.retem.app.ocr.ReceiptOcrLearner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrParsingTest {

    @Test
    fun extractsMeterNumbersWithCommonOcrLetterConfusions() {
        val candidates = MeterOcrAnalyzer.extractMeterCandidates("0451O kWh\n123I.5")
        assertTrue(candidates.contains(4510.0))
        assertTrue(candidates.contains(1231.5))
    }

    @Test
    fun extractsSpacedMechanicalDrumDigits() {
        val candidates = MeterOcrAnalyzer.extractMeterCandidates("0 1 2 4 5")
        assertTrue(candidates.contains(1245.0))
    }

    @Test
    fun filtersSpecLinesAndLongSerialNumbers() {
        val raw = """
            230V 60Hz 1 Phase
            SN 1234567890
            04825 kWh
        """.trimIndent()
        val candidates = MeterOcrAnalyzer.extractMeterCandidates(raw)
        assertTrue(candidates.contains(4825.0))
        assertFalse(candidates.contains(230.0))
        assertFalse(candidates.contains(60.0))
        assertFalse(candidates.contains(1234567890.0))
    }

    @Test
    fun pickBestCandidateChoosesClosestReadingAbovePrevious() {
        val best = MeterOcrAnalyzer.pickBestCandidate(
            candidates = listOf(12.0, 4490.0, 4532.5, 4899.0),
            previousReading = 4500.0
        )
        assertEquals(4532.5, best ?: -1.0, 0.001)
    }

    @Test
    fun parsesMeralcoReceiptCorrectly() {
        val receipt = """
            MERALCO
            Billing Period: 11/01/2026 - 12/01/2026
            Actual Consumption: 210 kWh
            Total Amount Due: PHP 3,273.96
        """.trimIndent()

        val result = ReceiptOcrLearner.parseReceiptText(receipt)
        assertEquals(UtilityProvider.MERALCO, result.provider)
        assertEquals(UtilityType.ELECTRICITY, result.utilityType)
        assertEquals(210.0, result.consumption ?: -1.0, 0.01)
        assertEquals(3273.96, result.totalAmount ?: -1.0, 0.01)
        assertEquals(30, result.billingDays)
        assertNotNull(result.learnedRatePerUnit)
        assertEquals(15.59, result.learnedRatePerUnit!!, 0.02)
    }

    @Test
    fun parsesMayniladReceiptWithFcda() {
        val receipt = """
            Maynilad Water Services
            Billed Volume: 18 cu.m
            FCDA: 1.5%
            Total Amount Due: ₱1,120.50
            31 days
        """.trimIndent()

        val result = ReceiptOcrLearner.parseReceiptText(receipt)
        assertEquals(UtilityProvider.MAYNILAD, result.provider)
        assertEquals(UtilityType.WATER, result.utilityType)
        assertEquals(18.0, result.consumption ?: -1.0, 0.01)
        assertEquals(1.5, result.fcdaPercent ?: -99.0, 0.01)
        assertEquals(1120.50, result.totalAmount ?: -1.0, 0.01)
        assertEquals(31, result.billingDays)
    }
}
