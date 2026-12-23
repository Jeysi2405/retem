package com.retem.app.data

import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
        val label = "${today.format(DateTimeFormatter.ofPattern("MMM d"))} – ${endDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))}"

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
    ): Long {
        val now = Instant.now().toEpochMilli()
        val daysSinceStart = ((now - cycle.startDateMillis) / (1000L * 60 * 60 * 24)).coerceAtLeast(0L)
        val weekNumber = (daysSinceStart / 7L).toInt() + 1

        // If initial reading was still 0 and there are no prior readings for this utility,
        // automatically set the first scanned reading as the initial baseline if user hasn't set one.
        val existingReadings = dao.getReadingsForCycle(cycle.id)
            .filter { it.utilityType == utilityType.name }

        if (existingReadings.isEmpty()) {
            val currentInitial = when (utilityType) {
                UtilityType.ELECTRICITY -> cycle.electricityInitialReading
                UtilityType.WATER -> cycle.waterInitialReading
            }
            if (currentInitial == 0.0 && readingValue > 0.0) {
                val updated = when (utilityType) {
                    UtilityType.ELECTRICITY -> cycle.copy(electricityInitialReading = readingValue)
                    UtilityType.WATER -> cycle.copy(waterInitialReading = readingValue)
                }
                dao.updateCycle(updated)
            }
        }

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
        return dao.insertReading(entity)
    }

    suspend fun deleteReading(reading: MeterReadingEntity) {
        dao.deleteReading(reading)
    }
}
