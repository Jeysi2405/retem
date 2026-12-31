package com.retem.app.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max

data class MeterScanResult(
    val detectedReading: Double?,
    val candidateValues: List<Double>,
    val rawText: String,
    val savedPhotoPath: String
)

object MeterOcrAnalyzer {

    private const val PENDING_DIR_NAME = "pending_scans"
    private const val PERMANENT_DIR_NAME = "meter_photos"
    private const val MAX_METER_IMAGE_DIMENSION = 1600

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun analyzePhotoFile(
        context: Context,
        sourceFile: File,
        previousReading: Double?,
        cropToCenterGuide: Boolean
    ): MeterScanResult = withContext(Dispatchers.IO) {
        val uprightBitmap = decodeUprightBitmap(sourceFile.absolutePath, MAX_METER_IMAGE_DIMENSION)
            ?: return@withContext MeterScanResult(null, emptyList(), "", "")

        // Save to temporary pending cache; only committed to filesDir when user taps Save
        val pendingPath = savePendingPhoto(context, uprightBitmap)
        val result = runOcrOnBitmap(uprightBitmap, previousReading, cropToCenterGuide)
        uprightBitmap.recycle()

        result.copy(savedPhotoPath = pendingPath)
    }

    suspend fun analyzeGalleryUri(
        context: Context,
        uri: Uri,
        previousReading: Double?
    ): MeterScanResult = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "gallery_import_${System.currentTimeMillis()}.jpg")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }
            analyzePhotoFile(
                context = context,
                sourceFile = tempFile,
                previousReading = previousReading,
                cropToCenterGuide = false
            )
        } finally {
            tempFile.delete()
        }
    }

    suspend fun commitPendingPhoto(context: Context, pendingPath: String?): String? =
        withContext(Dispatchers.IO) {
            if (pendingPath.isNullOrBlank()) return@withContext null
            val src = File(pendingPath)
            if (!src.exists()) return@withContext null

            val permanentDir = File(context.filesDir, PERMANENT_DIR_NAME).apply { mkdirs() }
            if (src.parentFile?.absolutePath == permanentDir.absolutePath) {
                return@withContext src.absolutePath
            }

            val dest = File(permanentDir, "meter_${System.currentTimeMillis()}.jpg")
            runCatching {
                src.copyTo(dest, overwrite = true)
                src.delete()
                dest.absolutePath
            }.getOrNull()
        }

    fun discardPendingPhoto(pendingPath: String?) {
        if (pendingPath.isNullOrBlank()) return
        runCatching {
            val file = File(pendingPath)
            if (file.exists() && file.parentFile?.name == PENDING_DIR_NAME) {
                file.delete()
            }
        }
    }

    suspend fun cleanupStalePendingPhotos(context: Context) = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, PENDING_DIR_NAME)
        if (!dir.exists()) return@withContext
        val cutoff = System.currentTimeMillis() - 12L * 60L * 60L * 1000L
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    private suspend fun runOcrOnBitmap(
        fullBitmap: Bitmap,
        previousReading: Double?,
        cropToCenterGuide: Boolean
    ): MeterScanResult {
        var rawText = ""
        var candidates: List<Double> = emptyList()

        // Step 1: Try cropped center guide box first (matches the viewfinder overlay)
        if (cropToCenterGuide) {
            val roi = cropCenterMeterRegion(fullBitmap)
            val roiText = recognizeText(roi)
            roi.recycle()
            val roiCandidates = extractMeterCandidates(roiText)
            if (roiCandidates.isNotEmpty()) {
                rawText = roiText
                candidates = roiCandidates
            }
        }

        // Step 2: Fallback to full frame if ROI didn't find numbers
        if (candidates.isEmpty()) {
            val fullText = recognizeText(fullBitmap)
            rawText = fullText
            candidates = extractMeterCandidates(fullText)
        }

        val best = pickBestCandidate(candidates, previousReading)
        return MeterScanResult(
            detectedReading = best,
            candidateValues = candidates,
            rawText = rawText.trim(),
            savedPhotoPath = ""
        )
    }

    private fun cropCenterMeterRegion(bitmap: Bitmap): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val cropW = (w * 0.84f).toInt().coerceAtLeast(1)
        val cropH = (h * 0.24f).toInt().coerceAtLeast(1)
        val left = ((w - cropW) / 2).coerceAtLeast(0)
        val top = ((h - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(
            bitmap,
            left,
            top,
            cropW.coerceAtMost(w - left),
            cropH.coerceAtMost(h - top)
        )
    }

    private suspend fun recognizeText(bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    if (cont.isActive) cont.resume(visionText.text)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume("")
                }
        }

    /**
     * Parses OCR output from electric (kWh) and water (m³) meters.
     * Fixes common LCD/drum OCR character confusions and filters out noise like 230V / 60Hz / serial numbers.
     */
    internal fun extractMeterCandidates(rawText: String): List<Double> {
        if (rawText.isBlank()) return emptyList()

        val found = LinkedHashSet<Double>()
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        for (line in lines) {
            val lower = line.lowercase()
            // Skip obvious electrical spec lines unless they also say kwh / m3
            if ((lower.contains("hz") || lower.contains("volt") || lower.contains("phase") || lower.contains("sn")) &&
                !lower.contains("kwh") && !lower.contains("m3")
            ) {
                continue
            }

            // Normalize common OCR digit confusions inside numeric-looking tokens
            val normalizedLine = line
                .replace(',', '.')
                .replace(Regex("(?<=\\d)[OoQq](?=[\\d.\\s]|$)|(?<=^|\\s)[OoQq](?=\\d)"), "0")
                .replace(Regex("(?<=\\d)[Il|](?=[\\d.\\s]|$)|(?<=^|\\s)[Il|](?=\\d)"), "1")
                .replace(Regex("(?<=\\d)[Ss](?=[\\d.])"), "5")

            // Match meter numbers (e.g. 04512, 4512.3, 12345.67) while rejecting 8+ digit serials
            val directMatches = Regex("(?<!\\d)\\d{1,7}(?:\\.\\d{1,3})?(?!\\d)").findAll(normalizedLine)
            for (m in directMatches) {
                val token = m.value
                val intPart = token.substringBefore('.')
                if (intPart.length in 1..7) {
                    token.toDoubleOrNull()?.let { value ->
                        if (value >= 0.0 && value < 10_000_000.0) {
                            found.add(value)
                        }
                    }
                }
            }

            // Handle spaced mechanical meter drums like "0 1 2 4 5" -> 1245
            val spacedMatch = Regex("(?:\\d\\s+){3,6}\\d").find(normalizedLine)
            if (spacedMatch != null) {
                val joined = spacedMatch.value.replace(Regex("\\s+"), "")
                joined.toDoubleOrNull()?.let { found.add(it) }
            }
        }

        return found.toList()
    }

    internal fun pickBestCandidate(
        candidates: List<Double>,
        previousReading: Double?
    ): Double? {
        if (candidates.isEmpty()) return null

        if (previousReading != null && previousReading > 0.0) {
            val plausibleHigher = candidates
                .filter { it >= previousReading && it <= previousReading + 5000.0 }
                .minByOrNull { it - previousReading }
            if (plausibleHigher != null) return plausibleHigher

            return candidates.minByOrNull { abs(it - previousReading) }
        }

        val meterSized = candidates.filter { it >= 10.0 && it <= 999_999.0 }
        return meterSized.maxOrNull() ?: candidates.maxOrNull()
    }

    internal fun decodeUprightBitmap(path: String, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > maxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(path, decodeOptions) ?: return null

        val exif = runCatching { ExifInterface(path) }.getOrNull()
        val orientation = exif?.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        ) ?: ExifInterface.ORIENTATION_NORMAL

        val rotation = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }

        val upright = if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            decoded.recycle()
            rotated
        } else {
            decoded
        }

        val longest = max(upright.width, upright.height)
        if (longest <= maxDimension) return upright

        val scale = maxDimension.toFloat() / longest.toFloat()
        val targetW = (upright.width * scale).toInt().coerceAtLeast(1)
        val targetH = (upright.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(upright, targetW, targetH, true)
        if (scaled !== upright) upright.recycle()
        return scaled
    }

    private fun savePendingPhoto(context: Context, bitmap: Bitmap): String {
        val dir = File(context.cacheDir, PENDING_DIR_NAME).apply { mkdirs() }
        val outFile = File(dir, "pending_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
        }
        return outFile.absolutePath
    }
}
