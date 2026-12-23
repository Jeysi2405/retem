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
import java.time.format.DateTimeFormatter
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
    val activeCycle: BillingCycleEntity? = null,
    val readings: List<MeterReadingEntity> = emptyList(),
    val allCycles: List<BillingCycleEntity> = emptyList(),
    val allReadings: List<MeterReadingEntity> = emptyList(),
    val daysElapsed: Int = 1,
    val totalDays: Int = 30,
    val daysRemaining: Int = 29,
    val progressFraction: Float = 0f,
    val electricityEstimate: UtilityEstimate? = null,
    val waterEstimate: UtilityEstimate? = null,
    val electricityWeeklyPoints: List<WeeklyPoint> = emptyList(),
    val waterWeeklyPoints: List<WeeklyPoint> = emptyList(),
    val combinedCurrentBill: Double = 0.0,
    val combinedProjectedBill: Double = 0.0,
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RetemViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as RetemApp).repository
    private val prefs = application.getSharedPreferences("retem_prefs", Context.MODE_PRIVATE)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _updaterState = MutableStateFlow(
        UpdaterUiState(autoCheckEnabled = prefs.getBoolean("auto_check_updates", true))
    )
    val updaterState: StateFlow<UpdaterUiState> = _updaterState.asStateFlow()

    init {
        viewModelScope.launch {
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

    val uiState: StateFlow<RetemUiState> = combine(
        activeCycleFlow,
        activeReadingsFlow,
        repository.observeAllCycles(),
        repository.observeAllReadings(),
        _statusMessage
    ) { cycle, readings, allCycles, allReadings, message ->
        if (cycle == null) {
            RetemUiState(isLoading = true)
        } else {
            buildUiState(cycle, readings, allCycles, allReadings, message)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RetemUiState(isLoading = true)
    )

    private fun buildUiState(
        cycle: BillingCycleEntity,
        readings: List<MeterReadingEntity>,
        allCycles: List<BillingCycleEntity>,
        allReadings: List<MeterReadingEntity>,
        message: String?
    ): RetemUiState {
        val nowMillis = System.currentTimeMillis()
        val dayMs = 1000.0 * 60.0 * 60.0 * 24.0
        val totalDays = max(1, ((cycle.endDateMillis - cycle.startDateMillis) / dayMs).toInt())
        val rawElapsed = ((nowMillis - cycle.startDateMillis) / dayMs)
        val clampedElapsedDays = rawElapsed.coerceIn(1.0, totalDays.toDouble())
        val daysElapsedInt = clampedElapsedDays.toInt().coerceIn(1, totalDays)
        val daysRemaining = (totalDays - daysElapsedInt).coerceAtLeast(0)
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

        return RetemUiState(
            isLoading = false,
            activeCycle = cycle,
            readings = readings,
            allCycles = allCycles,
            allReadings = allReadings,
            daysElapsed = daysElapsedInt,
            totalDays = totalDays,
            daysRemaining = daysRemaining,
            progressFraction = progress,
            electricityEstimate = elecEstimate,
            waterEstimate = waterEstimate,
            electricityWeeklyPoints = elecWeekly,
            waterWeeklyPoints = waterWeekly,
            combinedCurrentBill = elecEstimate.currentBill.totalBill + waterEstimate.currentBill.totalBill,
            combinedProjectedBill = elecEstimate.projectedBill.totalBill + waterEstimate.projectedBill.totalBill,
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
            readingCount = readings.size
        )
    }

    private fun buildWeeklyPoints(
        initialReading: Double,
        readings: List<MeterReadingEntity>
    ): List<WeeklyPoint> {
        if (readings.isEmpty()) return emptyList()
        var previous = initialReading
        return readings.map { entry ->
            val delta = max(0.0, entry.readingValue - previous)
            previous = entry.readingValue
            WeeklyPoint(
                weekNumber = entry.weekNumber,
                delta = delta,
                readingValue = entry.readingValue
            )
        }
    }

    fun getLastReadingFor(utilityType: UtilityType): Double? {
        val state = uiState.value
        val readings = state.readings.filter { it.utilityType == utilityType.name }
        val last = readings.lastOrNull()?.readingValue
        if (last != null) return last
        val initial = when (utilityType) {
            UtilityType.ELECTRICITY -> state.activeCycle?.electricityInitialReading
            UtilityType.WATER -> state.activeCycle?.waterInitialReading
        }
        return initial?.takeIf { it > 0.0 }
    }

    fun saveScannedReading(
        utilityType: UtilityType,
        readingValue: Double,
        photoPath: String?,
        note: String,
        ocrRawText: String?
    ) {
        val cycle = uiState.value.activeCycle ?: return
        viewModelScope.launch {
            repository.addReading(
                cycle = cycle,
                utilityType = utilityType,
                readingValue = readingValue,
                photoPath = photoPath,
                note = note.trim(),
                ocrRawText = ocrRawText
            )
            _statusMessage.value = "Na-save ang ${utilityType.displayName} reading: ${"%.2f".format(readingValue)} ${utilityType.unit}"
        }
    }

    fun updateCycleSettings(updated: BillingCycleEntity) {
        viewModelScope.launch {
            repository.updateCycle(updated)
            _statusMessage.value = "Saved"
        }
    }

    fun startNewCustomCycle(startDateMillis: Long, durationDays: Long) {
        val current = uiState.value.activeCycle
        val safeDays = durationDays.coerceIn(1L, 730L)
        viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val startDate = Instant.ofEpochMilli(startDateMillis).atZone(zone).toLocalDate()
            val endDate = startDate.plusDays(safeDays)
            val label = "${startDate.format(DateTimeFormatter.ofPattern("MMM d"))} – ${endDate.format(DateTimeFormatter.ofPattern("MMM d"))}"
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
                "${startDate.format(DateTimeFormatter.ofPattern("MMM d"))} – ${endDate.format(DateTimeFormatter.ofPattern("MMM d"))}"
            } else {
                cycle.label
            }

            val updated = when (result.utilityType) {
                UtilityType.ELECTRICITY -> cycle.copy(
                    label = newLabel,
                    endDateMillis = newEndMillis,
                    electricityProvider = result.provider.name,
                    electricityRatePerKwh = confirmedRate ?: cycle.electricityRatePerKwh,
                    receiptLearnedNote = "Learned ${result.provider.shortName}: ₱${"%.2f".format(confirmedRate ?: cycle.electricityRatePerKwh)}/kWh"
                )
                UtilityType.WATER -> cycle.copy(
                    label = newLabel,
                    endDateMillis = newEndMillis,
                    waterProvider = result.provider.name,
                    waterRatePerCubicMeter = confirmedRate ?: cycle.waterRatePerCubicMeter,
                    waterFcdaPercent = result.fcdaPercent ?: cycle.waterFcdaPercent,
                    waterReceiptEffectiveRate = confirmedRate,
                    receiptLearnedNote = "Learned ${result.provider.shortName}: ₱${"%.2f".format(confirmedRate ?: cycle.waterRatePerCubicMeter)}/m³"
                )
            }
            repository.updateCycle(updated)
            _statusMessage.value = updated.receiptLearnedNote
        }
    }

    fun deleteReading(reading: MeterReadingEntity) {
        viewModelScope.launch {
            repository.deleteReading(reading)
            _statusMessage.value = "Tinanggal ang reading entry."
        }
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
                        _statusMessage.value = "Updated na ang Retem (v${result.currentVersion})."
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

        // If already downloaded and user just granted install permission, install right away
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
                _statusMessage.value = "Hindi ma-download ang update: ${err.message ?: "Error"}"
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
}

fun formatMillisDate(millis: Long): String {
    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
}

fun formatPeso(amount: Double): String = "₱%,.2f".format(amount)
