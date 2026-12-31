package com.retem.app

import com.retem.app.ui.formatDecimal
import com.retem.app.ui.formatReadingInput
import com.retem.app.ui.localDateMillisToUtcPickerMillis
import com.retem.app.ui.utcPickerMillisToLocalStartOfDayMillis
import com.retem.app.updater.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

class UpdaterAndDateUtilsTest {

    @Test
    fun versionComparisonHandlesSemanticVersions() {
        assertTrue(AppUpdater.isNewerVersion("1.4.0", "1.2.0"))
        assertTrue(AppUpdater.isNewerVersion("1.10.0", "1.9.9"))
        assertTrue(AppUpdater.isNewerVersion("2.0.0", "1.99.99"))
        assertFalse(AppUpdater.isNewerVersion("1.2.0", "1.2.0"))
        assertFalse(AppUpdater.isNewerVersion("1.1.9", "1.2.0"))
    }

    @Test
    fun datePickerUtcConversionPreservesExactDateInManilaTimezone() {
        val manila = ZoneId.of("Asia/Manila")
        val targetDate = LocalDate.of(2026, 12, 31)
        val localMillis = targetDate.atStartOfDay(manila).toInstant().toEpochMilli()

        val utcMillis = localDateMillisToUtcPickerMillis(localMillis, manila)
        val utcDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
        assertEquals(targetDate, utcDate)

        val roundTrippedLocal = utcPickerMillisToLocalStartOfDayMillis(utcMillis, manila)
        assertEquals(localMillis, roundTrippedLocal)
    }

    @Test
    fun datePickerUtcConversionPreservesExactDateInNegativeOffsetTimezone() {
        val newYork = ZoneId.of("America/New_York")
        val targetDate = LocalDate.of(2026, 7, 15)
        val localMillis = targetDate.atStartOfDay(newYork).toInstant().toEpochMilli()

        val utcMillis = localDateMillisToUtcPickerMillis(localMillis, newYork)
        val utcDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
        assertEquals(targetDate, utcDate)

        val roundTrippedLocal = utcPickerMillisToLocalStartOfDayMillis(utcMillis, newYork)
        assertEquals(localMillis, roundTrippedLocal)
    }

    @Test
    fun decimalFormattingAlwaysUsesDotSeparatorAcrossLocales() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("123.45", formatReadingInput(123.45))
            assertEquals("4500", formatReadingInput(4500.0))
            assertEquals("15.59", formatDecimal(15.5903, 2))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
