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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Camera as CameraFill
import com.adamglin.phosphoricons.fill.CheckCircle as CheckCircleFill
import com.adamglin.phosphoricons.fill.Drop as DropFill
import com.adamglin.phosphoricons.fill.Flashlight as FlashlightFill
import com.adamglin.phosphoricons.fill.Lightning as LightningFill
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.Drop
import com.adamglin.phosphoricons.regular.Flashlight
import com.adamglin.phosphoricons.regular.Image
import com.adamglin.phosphoricons.regular.Keyboard
import com.adamglin.phosphoricons.regular.Lightning
import com.retem.app.data.UtilityType
import com.retem.app.ocr.MeterOcrAnalyzer
import com.retem.app.ocr.MeterScanResult
import com.retem.app.ui.RetemViewModel
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemIconButton
import com.retem.app.ui.components.RetemPillChip
import com.retem.app.ui.components.RetemScreenHeader
import com.retem.app.ui.components.retemInputColors
import com.retem.app.ui.theme.RetemBlack
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemCard
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemDanger
import com.retem.app.ui.theme.RetemFloatingNavClearance
import com.retem.app.ui.theme.RetemInputRadius
import com.retem.app.ui.theme.RetemScreenPadding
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
    launchNonce: Int = 0,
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

    LaunchedEffect(initialUtility, launchNonce) {
        selectedUtility = initialUtility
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

    DisposableEffect(Unit) {
        onDispose {
            cameraRef?.cameraControl?.enableTorch(false)
        }
    }

    // Confirm / Manual Entry View
    if (scanResult != null || manualMode) {
        val resetToScanner = {
            scanResult = null
            manualMode = false
            errorText = null
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = RetemScreenPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RetemScreenHeader(
                title = if (manualMode) "Log Reading" else "Confirm Reading",
                onBack = resetToScanner
            )

            UtilityToggleRow(
                selected = selectedUtility,
                onSelect = {
                    selectedUtility = it
                    errorText = null
                }
            )

            scanResult?.savedPhotoPath?.takeIf { it.isNotBlank() }?.let { path ->
                RetemCardSurface {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Meter photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp)
                    )
                }
            }

            if (scanResult != null && scanResult!!.candidateValues.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    scanResult!!.candidateValues.take(6).forEach { candidate ->
                        val isChosen = readingInput.toDoubleOrNull() == candidate
                        RetemPillChip(
                            label = formatReadingInput(candidate),
                            selected = isChosen,
                            onClick = {
                                readingInput = formatReadingInput(candidate)
                                errorText = null
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = readingInput,
                onValueChange = {
                    readingInput = it
                    errorText = null
                },
                label = { Text("Reading (${selectedUtility.unit})") },
                singleLine = true,
                shape = RoundedCornerShape(RetemInputRadius),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = retemInputColors(),
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = RetemWhite),
                modifier = Modifier.fillMaxWidth()
            )

            val parsedVal = readingInput.toDoubleOrNull()
            if (previousReading != null) {
                val delta = if (parsedVal != null) parsedVal - previousReading else null
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RetemCard,
                    border = BorderStroke(1.dp, RetemCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Previous: ${formatReadingInput(previousReading)} ${selectedUtility.unit}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetemTextSecondary
                        )
                        if (delta != null) {
                            Text(
                                text = if (delta >= 0) {
                                    "+${"%.2f".format(delta)} ${selectedUtility.unit}"
                                } else {
                                    "Below previous"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (delta >= 0) RetemSuccess else RetemDanger
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text("Note") },
                singleLine = true,
                shape = RoundedCornerShape(RetemInputRadius),
                colors = retemInputColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    color = RetemDanger,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = resetToScanner,
                    border = BorderStroke(1.dp, RetemCardBorder),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = if (manualMode) "Camera" else "Retake",
                        color = RetemWhite
                    )
                }

                Button(
                    onClick = {
                        val value = readingInput.toDoubleOrNull()
                        if (value == null || value < 0.0) {
                            errorText = "Enter a valid meter reading"
                            return@Button
                        }
                        if (previousReading != null && value < previousReading) {
                            errorText = "Lower than previous (${formatReadingInput(previousReading)})"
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
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = PhosphorIcons.Fill.CheckCircleFill,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(RetemFloatingNavClearance)
            )
        }
        return
    }

    // Clean Permission-Denied State (no overlapping camera controls)
    if (!hasCameraPermission) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = RetemScreenPadding, vertical = 14.dp)
        ) {
            RetemScreenHeader(title = "Scan")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = RetemFloatingNavClearance),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = PhosphorIcons.Regular.Camera,
                    contentDescription = null,
                    tint = RetemBlueLight,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Camera Access",
                    style = MaterialTheme.typography.titleLarge,
                    color = RetemWhite
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = RetemBlue),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(48.dp)
                ) {
                    Text("Allow Camera", fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { manualMode = true },
                    border = BorderStroke(1.dp, RetemCardBorder),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(48.dp)
                ) {
                    Text("Enter Manually", color = RetemWhite)
                }
            }
        }
        return
    }

    // Full-Bleed CameraX Scanner
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RetemBlack)
    ) {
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

        // Dimmed viewfinder overlay with crisp cutout and blue focus frame
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val boxWidth = size.width * 0.84f
            val boxHeight = 108.dp.toPx()
            val left = (size.width - boxWidth) / 2f
            val top = (size.height - boxHeight) / 2f
            val corner = 20.dp.toPx()

            drawRect(color = Color(0x6B000000))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(boxWidth, boxHeight),
                cornerRadius = CornerRadius(corner, corner),
                blendMode = BlendMode.Clear
            )
            drawRoundRect(
                color = RetemBlue,
                topLeft = Offset(left, top),
                size = Size(boxWidth, boxHeight),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Top gradient scrim for clear white text/icon contrast on bright backgrounds
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(190.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xCC000000), Color(0x66000000), Color.Transparent)
                    )
                )
        )

        // Bottom gradient scrim for shutter controls + floating nav legibility
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(230.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xB3000000), Color(0xE6000000))
                    )
                )
        )

        // Top controls (header + bare flashlight toggle + utility pills)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = RetemScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Scan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RetemWhite
                )
                RetemIconButton(
                    icon = if (torchEnabled) PhosphorIcons.Fill.FlashlightFill else PhosphorIcons.Regular.Flashlight,
                    contentDescription = "Flashlight",
                    onClick = { torchEnabled = !torchEnabled },
                    tint = if (torchEnabled) RetemBlueLight else RetemWhite,
                    iconSize = 23.dp
                )
            }
            UtilityToggleRow(
                selected = selectedUtility,
                onSelect = { selectedUtility = it }
            )
        }

        // Bottom Camera Controls cleanly above the floating nav bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 104.dp, start = 36.dp, end = 36.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScannerActionItem(
                icon = PhosphorIcons.Regular.Image,
                label = "Gallery",
                onClick = { galleryLauncher.launch("image/*") }
            )

            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(RetemWhite)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(RetemBlue)
                    .clickable(enabled = !isProcessingOcr, role = Role.Button) {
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
                    imageVector = PhosphorIcons.Fill.CameraFill,
                    contentDescription = "Capture",
                    tint = RetemWhite,
                    modifier = Modifier.size(28.dp)
                )
            }

            ScannerActionItem(
                icon = PhosphorIcons.Regular.Keyboard,
                label = "Manual",
                onClick = { manualMode = true }
            )
        }

        if (isProcessingOcr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = RetemBlue)
            }
        }
    }
}

@Composable
private fun ScannerActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = RetemWhite,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = Color(0xE6FFFFFF)
        )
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
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) RetemBlue else RetemCard.copy(alpha = 0.92f),
                animationSpec = tween(160),
                label = "utility_bg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) RetemBlue else RetemCardBorder,
                animationSpec = tween(160),
                label = "utility_border"
            )
            Surface(
                shape = CircleShape,
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable(role = Role.Tab) { onSelect(type) }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val icon = when {
                        type == UtilityType.ELECTRICITY && isSelected -> PhosphorIcons.Fill.LightningFill
                        type == UtilityType.ELECTRICITY -> PhosphorIcons.Regular.Lightning
                        isSelected -> PhosphorIcons.Fill.DropFill
                        else -> PhosphorIcons.Regular.Drop
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = RetemWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = type.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = RetemWhite
                    )
                }
            }
        }
    }
}

fun formatReadingInput(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        "%.2f".format(value)
    }
}
