package com.retem.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.retem.app.RetemApp
import com.retem.app.data.BillingCycleEntity
import com.retem.app.data.MeterReadingEntity
import com.retem.app.data.OfficialTariffEngine
import com.retem.app.data.UtilityEstimate
import com.retem.app.data.UtilityProvider
import com.retem.app.data.UtilityType
import com.retem.app.ocr.LearnedReceiptResult
import com.retem.app.ocr.MeterOcrAnalyzer
import com.retem.app.updater.AppUpdateInfo
import com.retem.app.updater.AppUpdater
import com.retem.app.updater.UpdateCheckResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

data class UpdaterUiState(
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApkFile: File? = null,
    val needsInstallPermission: Boolean = false,
    val autoCheckEnabled: Boolean = true,
    val lastStatusText: String? = null
)

data class WeeklyPoint(
    val weekNumber: Int,
    val delta: Double,
    val readingValue: Double
)

data class RetemUiState(
    val isLoading: Boolean = true,
    val showQuickSetup: Boolean = false,
    val activeCycle: BillingCycleEntity? = null,
    val readings: List<MeterReadingEntity> = emptyList(),
    val allCycles: List<BillingCycleEntity> = emptyList(),
    val allReadings: List<MeterReadingEntity> = emptyList(),
    val daysElapsed: Int = 1,
    val totalDays: Int = 30,
    val daysRemaining: Int = 29,
    val isCycleExpired: Boolean = false,
    val progressFraction: Float = 0f,
    val electricityEstimate: UtilityEstimate? = null,
    val waterEstimate: UtilityEstimate? = null,
    val electricityHasBaselineOnly: Boolean = false,
    val waterHasBaselineOnly: Boolean = false,
    val electricityWeeklyPoints: List<WeeklyPoint> = emptyList(),
    val waterWeeklyPoints: List<WeeklyPoint> = emptyList(),
    val combinedCurrentBill: Double = 0.0,
    val combinedProjectedBill: Double = 0.0,
    val combinedDailyAverageCost: Double = 0.0,
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RetemViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as RetemApp).repository
    private val prefs = application.getSharedPreferences("retem_prefs", Context.MODE_PRIVATE)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _setupCompleted = MutableStateFlow(prefs.getBoolean(KEY_SETUP_COMPLETED, false))
    private val _updaterState = MutableStateFlow(
        UpdaterUiState(autoCheckEnabled = prefs.getBoolean("auto_check_updates", true))
    )
    val updaterState: StateFlow<UpdaterUiState> = _updaterState.asStateFlow()

    init {
        viewModelScope.launch {
            MeterOcrAnalyzer.cleanupStalePendingPhotos(application)
            repository.ensureActiveCycleExists()
        }
        if (_updaterState.value.autoCheckEnabled) {
            checkForUpdates(silent = true)
        }
    }

    private val activeCycleFlow = repository.observeActiveCycle()
    private val activeReadingsFlow = activeCycleFlow.flatMapLatest { cycle ->
        if (cycle == null) flowOf(emptyList()) else repository.observeReadingsForCycle(cycle.id)
    }

    private val baseDataFlow = combine(
        activeCycleFlow,
        activeReadingsFlow,
        repository.observeAllCycles(),
        repository.observeAllReadings()
    ) { cycle, readings, allCycles, allReadings ->
        BaseData(cycle, readings, allCycles, allReadings)
    }

    val uiState: StateFlow<RetemUiState> = combine(
        baseDataFlow,
        _statusMessage,
        _setupCompleted
    ) { base, message, setupCompleted ->
        val cycle = base.cycle
        if (cycle == null) {
            RetemUiState(isLoading = true)
        } else {
            val hasExistingData = base.allReadings.isNotEmpty() ||
                cycle.electricityInitialReading > 0.0 ||
                cycle.waterInitialReading > 0.0
            if (hasExistingData && !setupCompleted) {
                prefs.edit().putBoolean(KEY_SETUP_COMPLETED, true).apply()
                _setupCompleted.value = true
            }
            val shouldShowSetup = !setupCompleted && !hasExistingData
            buildUiState(
                cycle = cycle,
                readings = base.readings,
                allCycles = base.allCycles,
                allReadings = base.allReadings,
                message = message,
                showQuickSetup = shouldShowSetup
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RetemUiState(isLoading = true)
    )

    private data class BaseData(
        val cycle: BillingCycleEntity?,
        val readings: List<MeterReadingEntity>,
        val allCycles: List<BillingCycleEntity>,
        val allReadings: List<MeterReadingEntity>
    )

    private fun buildUiState(
        cycle: BillingCycleEntity,
        readings: List<MeterReadingEntity>,
        allCycles: List<BillingCycleEntity>,
        allReadings: List<MeterReadingEntity>,
        message: String?,
        showQuickSetup: Boolean
    ): RetemUiState {
        val nowMillis = System.currentTimeMillis()
        val dayMs = 1000.0 * 60.0 * 60.0 * 24.0
        val totalDays = max(1, ((cycle.endDateMillis - cycle.startDateMillis) / dayMs).toInt())
        val rawElapsed = ((nowMillis - cycle.startDateMillis) / dayMs)
        val clampedElapsedDays = rawElapsed.coerceIn(1.0, totalDays.toDouble())
        val daysElapsedInt = clampedElapsedDays.toInt().coerceIn(1, totalDays)
        val daysRemaining = (totalDays - daysElapsedInt).coerceAtLeast(0)
        val isExpired = nowMillis >= cycle.endDateMillis
        val progress = (clampedElapsedDays / totalDays.toDouble()).toFloat().coerceIn(0f, 1f)

        val elecProvider = UtilityProvider.fromName(cycle.electricityProvider, UtilityProvider.MERALCO)
        val waterProvider = UtilityProvider.fromName(cycle.waterProvider, UtilityProvider.MAYNILAD)

        val elecReadings = readings.filter { it.utilityType == UtilityType.ELECTRICITY.name }
        val waterReadings = readings.filter { it.utilityType == UtilityType.WATER.name }

        val elecEstimate = computeEstimate(
            utilityType = UtilityType.ELECTRICITY,
            provider = elecProvider,
            initialReading = cycle.electricityInitialReading,
            readings = elecReadings,
            daysElapsed = clampedElapsedDays,
            totalDays = totalDays.toDouble(),
            customRate = cycle.electricityRatePerKwh,
            fixedCharge = cycle.electricityFixedCharge,
            fcdaPercent = 0.0
        )

        val waterEstimate = computeEstimate(
            utilityType = UtilityType.WATER,
            provider = waterProvider,
            initialReading = cycle.waterInitialReading,
            readings = waterReadings,
            daysElapsed = clampedElapsedDays,
            totalDays = totalDays.toDouble(),
            customRate = cycle.waterRatePerCubicMeter,
            fixedCharge = cycle.waterFixedCharge,
            fcdaPercent = cycle.waterFcdaPercent,
            waterReceiptEffectiveRate = cycle.waterReceiptEffectiveRate
        )

        val elecWeekly = buildWeeklyPoints(cycle.electricityInitialReading, elecReadings)
        val waterWeekly = buildWeeklyPoints(cycle.waterInitialReading, waterReadings)

        val combinedCurrent = elecEstimate.currentBill.totalBill + waterEstimate.currentBill.totalBill
        val combinedProjected = elecEstimate.projectedBill.totalBill + waterEstimate.projectedBill.totalBill
        val dailyAvgCost = if (combinedProjected > 0.0) combinedProjected / totalDays.toDouble() else 0.0

        val elecBaselineOnly = cycle.electricityInitialReading > 0.0 && elecEstimate.consumedSoFar <= 0.0
        val waterBaselineOnly = cycle.waterInitialReading > 0.0 && waterEstimate.consumedSoFar <= 0.0

        return RetemUiState(
            isLoading = false,
            showQuickSetup = showQuickSetup,
            activeCycle = cycle,
            readings = readings,
            allCycles = allCycles,
            allReadings = allReadings,
            daysElapsed = daysElapsedInt,
            totalDays = totalDays,
            daysRemaining = daysRemaining,
            isCycleExpired = isExpired,
            progressFraction = progress,
            electricityEstimate = elecEstimate,
            waterEstimate = waterEstimate,
            electricityHasBaselineOnly = elecBaselineOnly,
            waterHasBaselineOnly = waterBaselineOnly,
            electricityWeeklyPoints = elecWeekly,
            waterWeeklyPoints = waterWeekly,
            combinedCurrentBill = combinedCurrent,
            combinedProjectedBill = combinedProjected,
            combinedDailyAverageCost = dailyAvgCost,
            statusMessage = message
        )
    }

    private fun computeEstimate(
        utilityType: UtilityType,
        provider: UtilityProvider,
        initialReading: Double,
        readings: List<MeterReadingEntity>,
        daysElapsed: Double,
        totalDays: Double,
        customRate: Double,
        fixedCharge: Double,
        fcdaPercent: Double,
        waterReceiptEffectiveRate: Double? = null
    ): UtilityEstimate {
        val latestReading = readings.lastOrNull()?.readingValue ?: initialReading
        val consumedSoFar = max(0.0, latestReading - initialReading)
        val avgDaily = if (daysElapsed > 0.0) consumedSoFar / daysElapsed else 0.0
        val projectedTotal = if (consumedSoFar > 0.0) avgDaily * totalDays else 0.0

        val currentBill = when (utilityType) {
            UtilityType.ELECTRICITY -> OfficialTariffEngine.calculateElectricityBill(
                provider = provider,
                kwh = consumedSoFar,
                ratePerKwh = customRate,
                fixedCharge = fixedCharge
            )
            UtilityType.WATER -> OfficialTariffEngine.calculateWaterBill(
                provider = provider,
                cubicMeters = consumedSoFar,
                customRatePerCubicMeter = customRate,
                fixedCharge = fixedCharge,
                fcdaPercent = fcdaPercent,
                receiptEffectiveRate = waterReceiptEffectiveRate
            )
        }

        val projectedBill = when (utilityType) {
            UtilityType.ELECTRICITY -> OfficialTariffEngine.calculateElectricityBill(
                provider = provider,
                kwh = projectedTotal,
                ratePerKwh = customRate,
                fixedCharge = fixedCharge
            )
            UtilityType.WATER -> OfficialTariffEngine.calculateWaterBill(
                provider = provider,
                cubicMeters = projectedTotal,
                customRatePerCubicMeter = customRate,
                fixedCharge = fixedCharge,
                fcdaPercent = fcdaPercent,
                receiptEffectiveRate = waterReceiptEffectiveRate
            )
        }

        return UtilityEstimate(
            utilityType = utilityType,
            provider = provider,
            initialReading = initialReading,
            latestReading = latestReading,
            consumedSoFar = consumedSoFar,
            averageDailyUsage = avgDaily,
            projectedTotalConsumption = projectedTotal,
            currentBill = currentBill,
            projectedBill = projectedBill,
            readingCount = readings.count { it.weekNumber > 0 }
        )
    }

    private fun buildWeeklyPoints(
        initialReading: Double,
        readings: List<MeterReadingEntity>
    ): List<WeeklyPoint> {
        val nonBaseline = readings.filter { it.weekNumber > 0 }
        if (nonBaseline.isEmpty()) return emptyList()
        var previous = initialReading
        return nonBaseline.map { entry ->
            val delta = max(0.0, entry.readingValue - previous)
            previous = entry.readingValue
            WeeklyPoint(
                weekNumber = entry.weekNumber,
                delta = delta,
                readingValue = entry.readingValue
            )
        }
    }

    fun getLastReadingFor(state: RetemUiState, utilityType: UtilityType): Double? {
        val readings = state.readings.filter { it.utilityType == utilityType.name }
        val last = readings.lastOrNull()?.readingValue
        if (last != null) return last
        val initial = when (utilityType) {
            UtilityType.ELECTRICITY -> state.activeCycle?.electricityInitialReading
            UtilityType.WATER -> state.activeCycle?.waterInitialReading
        }
        return initial?.takeIf { it > 0.0 }
    }

    fun completeQuickSetup(
        elecProvider: UtilityProvider,
        elecInitialReading: Double,
        waterProvider: UtilityProvider,
        waterInitialReading: Double,
        durationDays: Long
    ) {
        val cycle = uiState.value.activeCycle
        val safeDays = durationDays.coerceIn(1L, 730L)
        viewModelScope.launch {
            if (cycle != null) {
                val zone = ZoneId.systemDefault()
                val startDate = LocalDate.now(zone)
                val endDate = startDate.plusDays(safeDays)
                val label = "${startDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))} - ${endDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))}"
                repository.updateCycle(
                    cycle.copy(
                        label = label,
                        startDateMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                        endDateMillis = endDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                        electricityProvider = elecProvider.name,
                        electricityInitialReading = elecInitialReading.coerceAtLeast(0.0),
                        waterProvider = waterProvider.name,
                        waterInitialReading = waterInitialReading.coerceAtLeast(0.0)
                    )
                )
            }
            prefs.edit().putBoolean(KEY_SETUP_COMPLETED, true).apply()
            _setupCompleted.value = true
            _statusMessage.value = "Setup complete"
        }
    }

    fun skipQuickSetup() {
        prefs.edit().putBoolean(KEY_SETUP_COMPLETED, true).apply()
        _setupCompleted.value = true
    }

    fun saveScannedReading(
        utilityType: UtilityType,
        readingValue: Double,
        pendingPhotoPath: String?,
        note: String,
        ocrRawText: String?
    ) {
        val cycle = uiState.value.activeCycle ?: return
        viewModelScope.launch {
            val committedPhotoPath = MeterOcrAnalyzer.commitPendingPhoto(getApplication(), pendingPhotoPath)
            val result = repository.addReading(
                cycle = cycle,
                utilityType = utilityType,
                readingValue = readingValue,
                photoPath = committedPhotoPath,
                note = note.trim(),
                ocrRawText = ocrRawText
            )
            _statusMessage.value = if (result.isBaseline) {
                "${utilityType.displayName} baseline set: ${formatReadingInput(readingValue)} ${utilityType.unit}"
            } else {
                "Saved ${utilityType.displayName}: ${formatReadingInput(readingValue)} ${utilityType.unit}"
            }
        }
    }

    fun updateReading(reading: MeterReadingEntity, newValue: Double, newNote: String) {
        viewModelScope.launch {
            repository.updateReading(
                reading.copy(
                    readingValue = newValue,
                    note = newNote.trim()
                )
            )
            _statusMessage.value = "Reading updated"
        }
    }

    fun updateCycleSettings(updated: BillingCycleEntity) {
        val current = uiState.value.activeCycle
        val waterSettingsChanged = current != null && (
            current.waterProvider != updated.waterProvider ||
                current.waterRatePerCubicMeter != updated.waterRatePerCubicMeter ||
                current.waterFcdaPercent != updated.waterFcdaPercent
            )
        val sanitized = if (waterSettingsChanged && updated.waterReceiptEffectiveRate != null) {
            updated.copy(
                waterReceiptEffectiveRate = null,
                receiptLearnedNote = if (updated.receiptLearnedNote.contains("/m³")) "" else updated.receiptLearnedNote
            )
        } else {
            updated
        }
        viewModelScope.launch {
            repository.updateCycle(sanitized)
            _statusMessage.value = "Settings saved"
        }
    }

    fun clearLearnedReceiptRate() {
        val cycle = uiState.value.activeCycle ?: return
        viewModelScope.launch {
            repository.updateCycle(
                cycle.copy(
                    waterReceiptEffectiveRate = null,
                    receiptLearnedNote = ""
                )
            )
            _statusMessage.value = "Receipt rate cleared"
        }
    }

    fun startNewCustomCycle(startDateMillis: Long, durationDays: Long) {
        val current = uiState.value.activeCycle
        val safeDays = durationDays.coerceIn(1L, 730L)
        viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val startDate = Instant.ofEpochMilli(startDateMillis).atZone(zone).toLocalDate()
            val endDate = startDate.plusDays(safeDays)
            val label = "${startDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))} - ${endDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))}"
            repository.startNewCycle(
                label = label,
                startDateMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                endDateMillis = endDate.atStartOfDay(zone).toInstant().toEpochMilli(),
                carryOverFromCurrent = current
            )
            _statusMessage.value = "New cycle started ($safeDays days)"
        }
    }

    fun applyLearnedReceipt(
        result: LearnedReceiptResult,
        confirmedRate: Double?,
        confirmedDays: Int?
    ) {
        val cycle = uiState.value.activeCycle ?: return
        viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val startDate = Instant.ofEpochMilli(cycle.startDateMillis).atZone(zone).toLocalDate()
            val newEndMillis = if (confirmedDays != null && confirmedDays in 7..366) {
                startDate.plusDays(confirmedDays.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
            } else {
                cycle.endDateMillis
            }
            val newLabel = if (confirmedDays != null && confirmedDays in 7..366) {
                val endDate = startDate.plusDays(confirmedDays.toLong())
                "${startDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))} - ${endDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))}"
            } else {
                cycle.label
            }

            val updated = when (result.utilityType) {
                UtilityType.ELECTRICITY -> cycle.copy(
                    label = newLabel,
                    endDateMillis = newEndMillis,
                    electricityProvider = result.provider.name,
                    electricityRatePerKwh = confirmedRate ?: cycle.electricityRatePerKwh,
                    receiptLearnedNote = "Learned ${result.provider.shortName}: ₱${formatDecimal(confirmedRate ?: cycle.electricityRatePerKwh)}/kWh"
                )
                UtilityType.WATER -> cycle.copy(
                    label = newLabel,
                    endDateMillis = newEndMillis,
                    waterProvider = result.provider.name,
                    waterRatePerCubicMeter = confirmedRate ?: cycle.waterRatePerCubicMeter,
                    waterFcdaPercent = result.fcdaPercent ?: cycle.waterFcdaPercent,
                    waterReceiptEffectiveRate = confirmedRate,
                    receiptLearnedNote = "Learned ${result.provider.shortName}: ₱${formatDecimal(confirmedRate ?: cycle.waterRatePerCubicMeter)}/m³"
                )
            }
            repository.updateCycle(updated)
            _statusMessage.value = updated.receiptLearnedNote
        }
    }

    fun deleteReading(reading: MeterReadingEntity) {
        viewModelScope.launch {
            repository.deleteReading(reading)
            _statusMessage.value = "Reading deleted"
        }
    }

    fun buildBillSummaryText(): String {
        val state = uiState.value
        val cycle = state.activeCycle
        val elec = state.electricityEstimate
        val water = state.waterEstimate
        return buildString {
            appendLine("Retem Utility Estimate")
            if (!cycle?.label.isNullOrBlank()) {
                appendLine("Cycle: ${cycle?.label} (Day ${state.daysElapsed}/${state.totalDays})")
            }
            appendLine("Estimated Total: ${formatPeso(state.combinedProjectedBill)}")
            appendLine("Used So Far: ${formatPeso(state.combinedCurrentBill)}")
            if (state.combinedDailyAverageCost > 0.0) {
                appendLine("Daily Avg: ${formatPeso(state.combinedDailyAverageCost)}/day")
            }
            if (elec != null) {
                appendLine()
                appendLine("Kuryente (${elec.provider.shortName}):")
                appendLine("  Projected: ${formatPeso(elec.projectedBill.totalBill)} (~${formatDecimal(elec.projectedTotalConsumption, 1)} kWh)")
                appendLine("  Used so far: ${formatDecimal(elec.consumedSoFar, 2)} kWh (${formatPeso(elec.currentBill.totalBill)})")
            }
            if (water != null) {
                appendLine()
                appendLine("Tubig (${water.provider.shortName}):")
                appendLine("  Projected: ${formatPeso(water.projectedBill.totalBill)} (~${formatDecimal(water.projectedTotalConsumption, 1)} m³)")
                appendLine("  Used so far: ${formatDecimal(water.consumedSoFar, 2)} m³ (${formatPeso(water.currentBill.totalBill)})")
            }
        }.trim()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        prefs.edit().putBoolean("auto_check_updates", enabled).apply()
        _updaterState.value = _updaterState.value.copy(autoCheckEnabled = enabled)
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_updaterState.value.isChecking || _updaterState.value.isDownloading) return
        viewModelScope.launch {
            _updaterState.value = _updaterState.value.copy(isChecking = true)
            when (val result = AppUpdater.checkForUpdate()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updaterState.value = _updaterState.value.copy(
                        isChecking = false,
                        availableUpdate = result.info,
                        needsInstallPermission = false,
                        lastStatusText = "Update available: v${result.info.latestVersion}"
                    )
                }
                is UpdateCheckResult.UpToDate -> {
                    _updaterState.value = _updaterState.value.copy(
                        isChecking = false,
                        lastStatusText = "Up to date"
                    )
                    if (!silent) {
                        _statusMessage.value = "Retem is up to date (v${result.currentVersion})"
                    }
                }
                is UpdateCheckResult.Error -> {
                    _updaterState.value = _updaterState.value.copy(
                        isChecking = false,
                        lastStatusText = result.message
                    )
                    if (!silent) {
                        _statusMessage.value = result.message
                    }
                }
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context) {
        val info = _updaterState.value.availableUpdate ?: return
        if (_updaterState.value.isDownloading) return

        val existingApk = _updaterState.value.downloadedApkFile
        if (existingApk != null && existingApk.exists()) {
            if (AppUpdater.canInstallApks(context)) {
                _updaterState.value = _updaterState.value.copy(needsInstallPermission = false)
                AppUpdater.installDownloadedApk(context, existingApk)
            } else {
                _updaterState.value = _updaterState.value.copy(needsInstallPermission = true)
            }
            return
        }

        viewModelScope.launch {
            _updaterState.value = _updaterState.value.copy(
                isDownloading = true,
                downloadProgress = 0f,
                needsInstallPermission = false
            )
            val result = AppUpdater.downloadApk(context, info) { progress ->
                _updaterState.value = _updaterState.value.copy(downloadProgress = progress)
            }
            result.onSuccess { apkFile ->
                if (AppUpdater.canInstallApks(context)) {
                    _updaterState.value = _updaterState.value.copy(
                        isDownloading = false,
                        downloadedApkFile = apkFile,
                        needsInstallPermission = false
                    )
                    AppUpdater.installDownloadedApk(context, apkFile)
                } else {
                    _updaterState.value = _updaterState.value.copy(
                        isDownloading = false,
                        downloadedApkFile = apkFile,
                        needsInstallPermission = true
                    )
                }
            }.onFailure { err ->
                _updaterState.value = _updaterState.value.copy(isDownloading = false)
                _statusMessage.value = "Update download failed: ${err.message ?: "Error"}"
            }
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        AppUpdater.openInstallPermissionSettings(context)
        _updaterState.value = _updaterState.value.copy(needsInstallPermission = false)
    }

    fun dismissUpdateDialog() {
        _updaterState.value = _updaterState.value.copy(
            availableUpdate = null,
            needsInstallPermission = false
        )
    }

    companion object {
        private const val KEY_SETUP_COMPLETED = "setup_completed"
    }
}

fun formatMillisDate(millis: Long): String {
    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
}

fun formatPeso(amount: Double): String = String.format(Locale.US, "₱%,.2f", amount)

fun formatDecimal(value: Double, decimals: Int = 2): String =
    String.format(Locale.US, "%.${decimals}f", value)

fun formatReadingInput(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}

/**
 * Converts a local-timezone epoch millis to UTC midnight millis expected by Material3 DatePicker.
 */
fun localDateMillisToUtcPickerMillis(
    localMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Long {
    val localDate = Instant.ofEpochMilli(localMillis).atZone(zone).toLocalDate()
    return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

/**
 * Converts a Material3 DatePicker UTC midnight millis back to local-timezone start-of-day millis.
 */
fun utcPickerMillisToLocalStartOfDayMillis(
    utcMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Long {
    val localDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    return localDate.atStartOfDay(zone).toInstant().toEpochMilli()
}
