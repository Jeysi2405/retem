package com.retem.app.ocr

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.retem.app.data.UtilityProvider
import com.retem.app.data.UtilityType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.coroutines.resume

data class LearnedReceiptResult(
    val utilityType: UtilityType,
    val provider: UtilityProvider,
    val totalAmount: Double?,
    val consumption: Double?,
    val learnedRatePerUnit: Double?,
    val fcdaPercent: Double?,
    val billingDays: Int?,
    val rawText: String
)

object ReceiptOcrLearner {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun analyzeReceiptUri(
        context: Context,
        uri: Uri,
        fallbackUtility: UtilityType = UtilityType.ELECTRICITY
    ): LearnedReceiptResult = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "receipt_import_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        }
        val result = analyzeReceiptFile(tempFile, fallbackUtility)
        tempFile.delete()
        result
    }

    suspend fun analyzeReceiptFile(
        file: File,
        fallbackUtility: UtilityType = UtilityType.ELECTRICITY
    ): LearnedReceiptResult = withContext(Dispatchers.IO) {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            ?: return@withContext LearnedReceiptResult(
                utilityType = fallbackUtility,
                provider = if (fallbackUtility == UtilityType.ELECTRICITY) UtilityProvider.MERALCO else UtilityProvider.MAYNILAD,
                totalAmount = null,
                consumption = null,
                learnedRatePerUnit = null,
                fcdaPercent = null,
                billingDays = null,
                rawText = ""
            )

        val rawText = suspendCancellableCoroutine<String> { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    if (cont.isActive) cont.resume(visionText.text)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume("")
                }
        }
        bitmap.recycle()
        parseReceiptText(rawText, fallbackUtility)
    }

    internal fun parseReceiptText(
        rawText: String,
        fallbackUtility: UtilityType = UtilityType.ELECTRICITY
    ): LearnedReceiptResult {
        val lower = rawText.lowercase(Locale.ROOT)
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        // 1. Detect provider & utility type
        val provider = when {
            lower.contains("meralco") || lower.contains("manila electric") -> UtilityProvider.MERALCO
            lower.contains("maynilad") -> UtilityProvider.MAYNILAD
            lower.contains("manila water") -> UtilityProvider.MANILA_WATER
            lower.contains("cu.m") || lower.contains("cubic meter") || lower.contains("m3") || lower.contains("water") ->
                UtilityProvider.CUSTOM_WATER
            lower.contains("kwh") || lower.contains("electric") || lower.contains("generation charge") ->
                UtilityProvider.MERALCO
            else -> if (fallbackUtility == UtilityType.ELECTRICITY) UtilityProvider.MERALCO else UtilityProvider.MAYNILAD
        }
        val utilityType = provider.utilityType

        // 2. Extract consumption (kWh or cu.m)
        val consumption = extractConsumption(lines, utilityType)

        // 3. Extract total bill amount
        val totalAmount = extractTotalAmount(lines)

        // 4. Extract explicit rate per unit if printed, otherwise compute Total / Consumption
        val explicitRate = extractExplicitRate(lines, utilityType)
        val learnedRate = when {
            explicitRate != null && explicitRate > 0.5 -> explicitRate
            totalAmount != null && consumption != null && consumption > 0.0 -> totalAmount / consumption
            else -> null
        }

        // 5. Extract FCDA % for water receipts
        val fcdaPercent = if (utilityType == UtilityType.WATER) extractFcdaPercent(lines) else null

        // 6. Extract billing period duration (days)
        val billingDays = extractBillingDays(rawText)

        return LearnedReceiptResult(
            utilityType = utilityType,
            provider = provider,
            totalAmount = totalAmount,
            consumption = consumption,
            learnedRatePerUnit = learnedRate,
            fcdaPercent = fcdaPercent,
            billingDays = billingDays,
            rawText = rawText.trim()
        )
    }

    private fun extractConsumption(lines: List<String>, utilityType: UtilityType): Double? {
        val unitRegex = if (utilityType == UtilityType.ELECTRICITY) {
            Regex("(\\d+(?:,\\d{3})*(?:\\.\\d{1,2})?)\\s*k\\s*w\\s*h", RegexOption.IGNORE_CASE)
        } else {
            Regex("(\\d+(?:,\\d{3})*(?:\\.\\d{1,2})?)\\s*(?:cu\\.?\\s*m\\.?|m3|m³|cbm)", RegexOption.IGNORE_CASE)
        }

        // First look for explicit consumption labels
        for (i in lines.indices) {
            val line = lines[i]
            val l = line.lowercase(Locale.ROOT)
            val m = unitRegex.find(line)
            if (m != null && !l.contains("/kwh") && !l.contains("per kwh") && !l.contains("per cu")) {
                val value = parseNumber(m.groupValues[1])
                if (value != null && value > 0.0 && value < 50_000.0) return value
            }
            if (l.contains("actual consumption") || l.contains("total kwh") || l.contains("consumption") || l.contains("billed volume")) {
                val combined = line + " " + lines.getOrElse(i + 1) { "" }
                val num = Regex("\\b(\\d+(?:\\.\\d{1,2})?)\\b").find(combined)?.groupValues?.get(1)?.toDoubleOrNull()
                if (num != null && num > 0.0 && num < 50_000.0) return num
            }
        }
        return null
    }

    private fun extractTotalAmount(lines: List<String>): Double? {
        val priorityKeywords = listOf(
            "total amount due",
            "please pay",
            "amount due",
            "total current charges",
            "current charges",
            "total bill",
            "total amount"
        )
        val moneyRegex = Regex("(?:₱|php|p\\s*)?(\\d{1,3}(?:,\\d{3})*\\.\\d{2}|\\d+\\.\\d{2})", RegexOption.IGNORE_CASE)

        for (keyword in priorityKeywords) {
            for (i in lines.indices) {
                val l = lines[i].lowercase(Locale.ROOT)
                if (l.contains(keyword)) {
                    val window = lines[i] + " " + lines.getOrElse(i + 1) { "" }
                    val matches = moneyRegex.findAll(window).mapNotNull { parseNumber(it.groupValues[1]) }.toList()
                    val candidate = matches.filter { it >= 20.0 && it < 500_000.0 }.maxOrNull()
                    if (candidate != null) return candidate
                }
            }
        }

        // Fallback: largest plausible 2-decimal currency amount
        val allAmounts = lines.flatMap { line ->
            moneyRegex.findAll(line).mapNotNull { parseNumber(it.groupValues[1]) }.toList()
        }.filter { it >= 50.0 && it < 500_000.0 }

        return allAmounts.maxOrNull()
    }

    private fun extractExplicitRate(lines: List<String>, utilityType: UtilityType): Double? {
        val pattern = if (utilityType == UtilityType.ELECTRICITY) {
            Regex("(?:₱|php|p)?\\s*(\\d{1,2}\\.\\d{2,4})\\s*/\\s*k\\s*w\\s*h", RegexOption.IGNORE_CASE)
        } else {
            Regex("(?:₱|php|p)?\\s*(\\d{1,3}\\.\\d{2,4})\\s*/\\s*(?:cu\\.?\\s*m|m3|m³)", RegexOption.IGNORE_CASE)
        }
        for (line in lines) {
            val m = pattern.find(line)
            if (m != null) {
                val rate = m.groupValues[1].toDoubleOrNull()
                if (rate != null && rate > 1.0 && rate < 500.0) return rate
            }
        }
        return null
    }

    private fun extractFcdaPercent(lines: List<String>): Double? {
        for (line in lines) {
            if (line.lowercase(Locale.ROOT).contains("fcda")) {
                val m = Regex("(-?\\d{1,2}(?:\\.\\d{1,2})?)\\s*%").find(line)
                if (m != null) return m.groupValues[1].toDoubleOrNull()
            }
        }
        return null
    }

    private fun extractBillingDays(rawText: String): Int? {
        // Check explicit "30 days" / "31 days"
        val explicitDays = Regex("\\b(2[5-9]|3[0-2])\\s*days\\b", RegexOption.IGNORE_CASE).find(rawText)
        if (explicitDays != null) {
            return explicitDays.groupValues[1].toIntOrNull()
        }

        // Try parsing MM/dd/yyyy - MM/dd/yyyy date ranges
        val slashDateRange = Regex("(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s*(?:to|-|–)\\s*(\\d{1,2}/\\d{1,2}/\\d{2,4})", RegexOption.IGNORE_CASE)
            .find(rawText)
        if (slashDateRange != null) {
            val start = parseFlexibleDate(slashDateRange.groupValues[1])
            val end = parseFlexibleDate(slashDateRange.groupValues[2])
            if (start != null && end != null) {
                val diff = ChronoUnit.DAYS.between(start, end).toInt()
                if (diff in 7..366) return diff
            }
        }
        return null
    }

    private fun parseFlexibleDate(text: String): LocalDate? {
        val formats = listOf("M/d/yyyy", "MM/dd/yyyy", "M/d/yy", "MM/dd/yy")
        for (fmt in formats) {
            val parsed = runCatching {
                LocalDate.parse(text.trim(), DateTimeFormatter.ofPattern(fmt, Locale.US))
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseNumber(raw: String): Double? =
        raw.replace(",", "").trim().toDoubleOrNull()
}
