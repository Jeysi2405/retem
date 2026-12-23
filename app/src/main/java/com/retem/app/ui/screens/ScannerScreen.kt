package com.retem.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.retem.app.data.UtilityType
import com.retem.app.ocr.MeterOcrAnalyzer
import com.retem.app.ocr.MeterScanResult
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.theme.RetemBlack
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCard
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemDanger
import com.retem.app.ui.theme.RetemSuccess
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScannerScreen(
    viewModel: RetemViewModel,
    initialUtility: UtilityType = UtilityType.ELECTRICITY,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var selectedUtility by remember { mutableStateOf(initialUtility) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var isProcessingOcr by remember { mutableStateOf(false) }
    var scanResult by remember { mutableStateOf<MeterScanResult?>(null) }
    var readingInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var manualMode by remember { mutableStateOf(false) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()
    }

    val previousReading = viewModel.getLastReadingFor(selectedUtility)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingOcr = true
            errorText = null
            scope.launch {
                val res = MeterOcrAnalyzer.analyzeGalleryUri(
                    context = context,
                    uri = uri,
                    previousReading = previousReading
                )
                scanResult = res
                readingInput = res.detectedReading?.let { formatReadingInput(it) } ?: ""
                isProcessingOcr = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Confirm / Edit screen after a photo has been scanned (or manual mode)
    if (scanResult != null || manualMode) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(RetemBlack)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (manualMode) "Manual Meter Entry" else "Confirm Scanned Reading",
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(
                    onClick = {
                        scanResult = null
                        manualMode = false
                        errorText = null
                    }
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retake", tint = RetemBlueLight)
                }
            }

            UtilityToggleRow(
                selected = selectedUtility,
                onSelect = {
                    selectedUtility = it
                    errorText = null
                }
            )

            scanResult?.savedPhotoPath?.takeIf { it.isNotBlank() }?.let { path ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RetemCard),
                    border = BorderStroke(1.dp, RetemCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Captured meter photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                }
            }

            if (scanResult != null) {
                val detected = scanResult!!.detectedReading
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (detected != null) RetemBlueSubtle else RetemCard,
                    border = BorderStroke(1.dp, if (detected != null) RetemBlue else RetemCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (detected != null) {
                                "Auto-detected mula sa metro (puwedeng i-edit kung may mali):"
                            } else {
                                "Hindi malinaw ang digits sa litrato — i-type na lang sa ibaba o mag-retake:"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (detected != null) RetemBlueLight else RetemTextSecondary
                        )

                        if (scanResult!!.candidateValues.size > 1) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ibang numerong nakita sa metro (tap para piliin):",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                scanResult!!.candidateValues.take(6).forEach { candidate ->
                                    FilterChip(
                                        selected = readingInput.toDoubleOrNull() == candidate,
                                        onClick = {
                                            readingInput = formatReadingInput(candidate)
                                            errorText = null
                                        },
                                        label = { Text(formatReadingInput(candidate)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RetemBlue,
                                            selectedLabelColor = RetemWhite,
                                            containerColor = RetemBlack,
                                            labelColor = RetemWhite
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = readingInput,
                onValueChange = {
                    readingInput = it
                    errorText = null
                },
                label = { Text("Meter Reading (${selectedUtility.unit})") },
                placeholder = { Text("Hal. 4521.5") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = retemTextFieldColors(),
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = RetemWhite),
                modifier = Modifier.fillMaxWidth()
            )

            // Instant delta preview
            val parsedVal = readingInput.toDoubleOrNull()
            if (previousReading != null) {
                val delta = if (parsedVal != null) parsedVal - previousReading else null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Huling reading: ${formatReadingInput(previousReading)} ${selectedUtility.unit}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (delta != null) {
                        Text(
                            text = if (delta >= 0) "+${"%.2f".format(delta)} ${selectedUtility.unit}" else "Mas mababa sa huling reading!",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (delta >= 0) RetemSuccess else RetemDanger
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text("Note (Optional)") },
                placeholder = { Text("Hal. Week 2 — madalas aircon") },
                singleLine = true,
                colors = retemTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    color = RetemDanger,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scanResult = null
                        manualMode = false
                        errorText = null
                    },
                    border = BorderStroke(1.dp, RetemCardBorder),
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Retake", color = RetemWhite)
                }

                Button(
                    onClick = {
                        val value = readingInput.toDoubleOrNull()
                        if (value == null || value < 0.0) {
                            errorText = "Maglagay ng valid na meter reading."
                            return@Button
                        }
                        if (previousReading != null && value < previousReading) {
                            errorText = "Hindi puwedeng mas mababa sa huling reading (${formatReadingInput(previousReading)} ${selectedUtility.unit})."
                            return@Button
                        }
                        viewModel.saveScannedReading(
                            utilityType = selectedUtility,
                            readingValue = value,
                            photoPath = scanResult?.savedPhotoPath,
                            note = noteInput,
                            ocrRawText = scanResult?.rawText
                        )
                        scanResult = null
                        manualMode = false
                        readingInput = ""
                        noteInput = ""
                        onSaved()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                    modifier = Modifier.weight(1.5f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Reading", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        return
    }

    // Live CameraX Scanner View
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RetemBlack)
    ) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        try {
                            cameraProvider.unbindAll()
                            cameraRef = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture
                            )
                        } catch (e: Exception) {
                            Log.e("RetemScanner", "Camera bind failed", e)
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            DisposableEffect(torchEnabled) {
                cameraRef?.cameraControl?.enableTorch(torchEnabled)
                onDispose { }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = RetemBlue,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Kailangan ng Camera Permission para ma-scan ang metro",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = RetemBlue)
                ) {
                    Text("Allow Camera")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { manualMode = true },
                    border = BorderStroke(1.dp, RetemCardBorder)
                ) {
                    Text("Manual Entry Muna", color = RetemWhite)
                }
            }
        }

        // Top utility switcher + torch
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Scan ${selectedUtility.displayName} Meter",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = { torchEnabled = !torchEnabled }) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Flashlight",
                        tint = if (torchEnabled) RetemBlueLight else RetemWhite
                    )
                }
            }
            UtilityToggleRow(
                selected = selectedUtility,
                onSelect = { selectedUtility = it }
            )
        }

        // Guided center alignment box for meter digits
        if (hasCameraPermission) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(110.dp)
                        .border(
                            width = 2.dp,
                            color = RetemBlue,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .background(RetemBlue.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = "Itapat ang digits ng metro sa loob ng blue box",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetemWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Bottom controls: Gallery, Capture Shutter, Manual
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.78f))
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { galleryLauncher.launch("image/*") }
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = RetemWhite)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Gallery", style = MaterialTheme.typography.labelMedium, color = RetemWhite)
            }

            // Capture Shutter Button
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(RetemWhite)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(RetemBlue)
                    .clickable(enabled = hasCameraPermission && !isProcessingOcr) {
                        isProcessingOcr = true
                        val photoFile = File(
                            context.cacheDir,
                            "capture_${System.currentTimeMillis()}.jpg"
                        )
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                        imageCapture.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    scope.launch {
                                        val res = MeterOcrAnalyzer.analyzePhotoFile(
                                            context = context,
                                            sourceFile = photoFile,
                                            previousReading = previousReading,
                                            cropToCenterGuide = true
                                        )
                                        photoFile.delete()
                                        scanResult = res
                                        readingInput = res.detectedReading?.let { formatReadingInput(it) } ?: ""
                                        isProcessingOcr = false
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.e("RetemScanner", "Capture failed", exception)
                                    isProcessingOcr = false
                                    manualMode = true
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Capture Meter",
                    tint = RetemWhite,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { manualMode = true }
            ) {
                Text(
                    text = "123",
                    fontWeight = FontWeight.Bold,
                    color = RetemBlueLight,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text("Manual", style = MaterialTheme.typography.labelMedium, color = RetemWhite)
            }
        }

        if (isProcessingOcr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = RetemBlue)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Binabasa ang numero sa metro...",
                        style = MaterialTheme.typography.titleMedium,
                        color = RetemWhite
                    )
                }
            }
        }
    }
}

@Composable
fun UtilityToggleRow(
    selected: UtilityType,
    onSelect: (UtilityType) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        UtilityType.entries.forEach { type ->
            val isSelected = selected == type
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) RetemBlue else RetemCard,
                border = BorderStroke(1.dp, if (isSelected) RetemBlue else RetemCardBorder),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(type) }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (type == UtilityType.ELECTRICITY) Icons.Default.Bolt else Icons.Default.WaterDrop,
                        contentDescription = null,
                        tint = RetemWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${type.displayName} (${type.unit})",
                        style = MaterialTheme.typography.titleMedium,
                        color = RetemWhite
                    )
                }
            }
        }
    }
}

@Composable
fun retemTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RetemBlue,
    unfocusedBorderColor = RetemCardBorder,
    focusedLabelColor = RetemBlueLight,
    unfocusedLabelColor = RetemTextSecondary,
    cursorColor = RetemBlue,
    focusedTextColor = RetemWhite,
    unfocusedTextColor = RetemWhite,
    focusedContainerColor = RetemCard,
    unfocusedContainerColor = RetemCard
)

fun formatReadingInput(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        "%.2f".format(value)
    }
}
