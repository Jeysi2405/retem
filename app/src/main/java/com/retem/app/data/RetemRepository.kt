package com.retem.app.data

import kotlinx.coroutines.flow.Flow
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class SaveReadingResult(
    val readingId: Long,
    val isBaseline: Boolean
)

class RetemRepository(private val dao: RetemDao) {

    fun observeActiveCycle(): Flow<BillingCycleEntity?> = dao.observeActiveCycle()

    fun observeAllCycles(): Flow<List<BillingCycleEntity>> = dao.observeAllCycles()

    fun observeReadingsForCycle(cycleId: Long): Flow<List<MeterReadingEntity>> =
        dao.observeReadingsForCycle(cycleId)

    fun observeAllReadings(): Flow<List<MeterReadingEntity>> = dao.observeAllReadings()

    suspend fun ensureActiveCycleExists(): BillingCycleEntity {
        val existing = dao.getActiveCycle()
        if (existing != null) return existing

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val endDate = today.plusDays(30)
        val label = "${today.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))} - ${endDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))}"

        val defaultCycle = BillingCycleEntity(
            label = label,
            startDateMillis = today.atStartOfDay(zone).toInstant().toEpochMilli(),
            endDateMillis = endDate.atStartOfDay(zone).toInstant().toEpochMilli(),
            isActive = true,
            electricityProvider = UtilityProvider.MERALCO.name,
            electricityRatePerKwh = OfficialTariffEngine.DEFAULT_MERALCO_RATE_PER_KWH,
            waterProvider = UtilityProvider.MAYNILAD.name
        )
        val id = dao.insertCycle(defaultCycle)
        return defaultCycle.copy(id = id)
    }

    suspend fun updateCycle(cycle: BillingCycleEntity) {
        dao.updateCycle(cycle)
    }

    suspend fun startNewCycle(
        label: String,
        startDateMillis: Long,
        endDateMillis: Long,
        carryOverFromCurrent: BillingCycleEntity?
    ): Long {
        val currentReadings = if (carryOverFromCurrent != null) {
            dao.getReadingsForCycle(carryOverFromCurrent.id)
        } else {
            emptyList()
        }

        val lastElec = currentReadings
            .filter { it.utilityType == UtilityType.ELECTRICITY.name }
            .maxByOrNull { it.recordedAtMillis }?.readingValue
            ?: carryOverFromCurrent?.electricityInitialReading ?: 0.0

        val lastWater = currentReadings
            .filter { it.utilityType == UtilityType.WATER.name }
            .maxByOrNull { it.recordedAtMillis }?.readingValue
            ?: carryOverFromCurrent?.waterInitialReading ?: 0.0

        dao.deactivateAllCycles()
        val newCycle = BillingCycleEntity(
            label = label,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            isActive = true,
            electricityProvider = carryOverFromCurrent?.electricityProvider ?: UtilityProvider.MERALCO.name,
            electricityRatePerKwh = carryOverFromCurrent?.electricityRatePerKwh ?: OfficialTariffEngine.DEFAULT_MERALCO_RATE_PER_KWH,
            electricityFixedCharge = carryOverFromCurrent?.electricityFixedCharge ?: 0.0,
            electricityInitialReading = lastElec,
            waterProvider = carryOverFromCurrent?.waterProvider ?: UtilityProvider.MAYNILAD.name,
            waterRatePerCubicMeter = carryOverFromCurrent?.waterRatePerCubicMeter ?: OfficialTariffEngine.DEFAULT_CUSTOM_WATER_RATE,
            waterFixedCharge = carryOverFromCurrent?.waterFixedCharge ?: 0.0,
            waterFcdaPercent = carryOverFromCurrent?.waterFcdaPercent ?: 0.0,
            waterInitialReading = lastWater,
            waterReceiptEffectiveRate = carryOverFromCurrent?.waterReceiptEffectiveRate,
            receiptLearnedNote = carryOverFromCurrent?.receiptLearnedNote ?: ""
        )
        return dao.insertCycle(newCycle)
    }

    suspend fun addReading(
        cycle: BillingCycleEntity,
        utilityType: UtilityType,
        readingValue: Double,
        photoPath: String?,
        note: String,
        ocrRawText: String?
    ): SaveReadingResult {
        val now = Instant.now().toEpochMilli()
        val daysSinceStart = ((now - cycle.startDateMillis) / (1000L * 60 * 60 * 24)).coerceAtLeast(0L)

        val existingReadings = dao.getReadingsForCycle(cycle.id)
            .filter { it.utilityType == utilityType.name }

        val currentInitial = when (utilityType) {
            UtilityType.ELECTRICITY -> cycle.electricityInitialReading
            UtilityType.WATER -> cycle.waterInitialReading
        }

        val isBaseline = existingReadings.isEmpty() && currentInitial == 0.0 && readingValue > 0.0
        if (isBaseline) {
            val updated = when (utilityType) {
                UtilityType.ELECTRICITY -> cycle.copy(electricityInitialReading = readingValue)
                UtilityType.WATER -> cycle.copy(waterInitialReading = readingValue)
            }
            dao.updateCycle(updated)
        }

        val weekNumber = if (isBaseline) 0 else (daysSinceStart / 7L).toInt() + 1

        val entity = MeterReadingEntity(
            cycleId = cycle.id,
            utilityType = utilityType.name,
            readingValue = readingValue,
            recordedAtMillis = now,
            weekNumber = weekNumber,
            photoPath = photoPath,
            note = note,
            ocrRawText = ocrRawText
        )
        val id = dao.insertReading(entity)
        return SaveReadingResult(readingId = id, isBaseline = isBaseline)
    }

    suspend fun updateReading(reading: MeterReadingEntity) {
        dao.updateReading(reading)
        if (reading.weekNumber == 0) {
            val parentCycle = dao.getCycleById(reading.cycleId) ?: return
            val updatedCycle = when (reading.utilityType) {
                UtilityType.ELECTRICITY.name -> parentCycle.copy(electricityInitialReading = reading.readingValue)
                UtilityType.WATER.name -> parentCycle.copy(waterInitialReading = reading.readingValue)
                else -> parentCycle
            }
            if (updatedCycle != parentCycle) {
                dao.updateCycle(updatedCycle)
            }
        }
    }

    suspend fun deleteReading(reading: MeterReadingEntity) {
        dao.deleteReading(reading)

        // Delete persisted meter photo file from disk to prevent storage leaks
        reading.photoPath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching {
                val file = File(path)
                if (file.exists()) file.delete()
            }
        }

        // If this was the baseline or sole reading matching the cycle's initial baseline, reset initial reading cleanly
        val remaining = dao.getReadingsForCycle(reading.cycleId)
            .filter { it.utilityType == reading.utilityType }
        if (remaining.isEmpty()) {
            val parentCycle = dao.getCycleById(reading.cycleId) ?: return
            val shouldReset = when (reading.utilityType) {
                UtilityType.ELECTRICITY.name ->
                    reading.weekNumber == 0 || parentCycle.electricityInitialReading == reading.readingValue
                UtilityType.WATER.name ->
                    reading.weekNumber == 0 || parentCycle.waterInitialReading == reading.readingValue
                else -> false
            }
            if (shouldReset) {
                val resetCycle = when (reading.utilityType) {
                    UtilityType.ELECTRICITY.name -> parentCycle.copy(electricityInitialReading = 0.0)
                    UtilityType.WATER.name -> parentCycle.copy(waterInitialReading = 0.0)
                    else -> parentCycle
                }
                dao.updateCycle(resetCycle)
            }
        }
    }
}
