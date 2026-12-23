package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.domain.model.PhotoFilter
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.BoothSessionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.Executors

@Composable
fun CameraCaptureScreen(
    session: BoothSessionState,
    mirrorFrontCamera: Boolean,
    isKioskLocked: Boolean,
    onSetCountdown: (Int) -> Unit,
    onSetFilter: (PhotoFilter) -> Unit,
    onPhotoCaptured: (slotId: String, filePath: String, isMirrored: Boolean) -> Unit,
    onSessionComplete: () -> Unit,
    onExit: () -> Unit,
) {
    BackHandler {
        if (!isKioskLocked) onExit()
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(session.allSlotsCaptured) {
        if (session.allSlotsCaptured) {
            delay(350)
            onSessionComplete()
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var flashEnabled by remember { mutableStateOf(false) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var isCountingDown by remember { mutableStateOf(false) }
    var showFlashOverlay by remember { mutableStateOf(false) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()
    }

    var boundCamera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

    fun triggerCapture() {
        val currentSlot = session.currentSlot ?: return
        if (isCountingDown) return

        scope.launch {
            isCountingDown = true
            captureError = null
            for (sec in session.countdownSeconds downTo 1) {
                countdownRemaining = sec
                delay(1000)
            }
            countdownRemaining = 0
            showFlashOverlay = true

            val capturesDir = File(context.filesDir, "captures").apply { mkdirs() }
            val outFile = File(capturesDir, "slot_${currentSlot.id}_${System.currentTimeMillis()}.jpg")
            val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()

            imageCapture.flashMode = if (flashEnabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF

            imageCapture.takePicture(
                outputOptions,
                cameraExecutor,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        scope.launch {
                            delay(140)
                            showFlashOverlay = false
                            isCountingDown = false
                            onPhotoCaptured(
                                currentSlot.id,
                                outFile.absolutePath,
                                mirrorFrontCamera && lensFacing == CameraSelector.LENS_FACING_FRONT,
                            )
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        scope.launch {
                            showFlashOverlay = false
                            isCountingDown = false
                            captureError = exception.localizedMessage ?: "Gagal mengambil foto."
                        }
                    }
                },
            )
        }
    }

    val template = session.template
    val currentSlot = session.currentSlot

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        if (!hasCameraPermission) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.camera_permission_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.camera_permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.testTag("grant_camera_permission_button"),
                ) {
                    Text(stringResource(R.string.grant_permission))
                }
                if (!isKioskLocked) {
                    Spacer(Modifier.height(12.dp))
                    Surface(onClick = onExit, color = Color.Transparent) {
                        Text(
                            text = "Kembali",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
            return@Box
        }

        // CameraX Live Preview
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            },
            update = { previewView ->
                val providerFuture = ProcessCameraProvider.getInstance(context)
                providerFuture.addListener(
                    {
                        runCatching {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val selector = CameraSelector.Builder()
                                .requireLensFacing(lensFacing)
                                .build()
                            provider.unbindAll()
                            val camera = provider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                imageCapture,
                            )
                            boundCamera = camera
                            if (camera.cameraInfo.hasFlashUnit() && lensFacing == CameraSelector.LENS_FACING_BACK) {
                                camera.cameraControl.enableTorch(flashEnabled)
                            }
                        }.onFailure { err ->
                            captureError = "Kamera tidak tersedia: ${err.localizedMessage}"
                        }
                    },
                    ContextCompat.getMainExecutor(context),
                )
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle live filter preview tint overlay
        val previewTint = when (session.selectedFilter) {
            PhotoFilter.NORMAL -> Color.Transparent
            PhotoFilter.BW -> Color(0x55121212)
            PhotoFilter.WARM -> Color(0x28FF9E44)
            PhotoFilter.VIVID -> Color(0x18FF4D8D)
        }
        if (previewTint != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(previewTint),
            )
        }

        // Active Slot Aspect-Ratio Guide Overlay
        val slotAspect = parseAspectRatio(currentSlot?.aspectRatio ?: "4:3")
        val coral = MaterialTheme.colorScheme.primary
        Canvas(modifier = Modifier.fillMaxSize()) {
            val paddingX = size.width * 0.08f
            val availW = size.width - paddingX * 2f
            val availH = size.height * 0.56f
            val (boxW, boxH) = if (availW / availH > slotAspect) {
                (availH * slotAspect) to availH
            } else {
                availW to (availW / slotAspect)
            }
            val left = (size.width - boxW) / 2f
            val top = (size.height - boxH) / 2f - size.height * 0.04f

            // Dimmed frame outside guide
            val dim = Color.Black.copy(alpha = 0.42f)
            drawRect(dim, topLeft = Offset.Zero, size = Size(size.width, top))
            drawRect(dim, topLeft = Offset(0f, top + boxH), size = Size(size.width, size.height - top - boxH))
            drawRect(dim, topLeft = Offset(0f, top), size = Size(left, boxH))
            drawRect(dim, topLeft = Offset(left + boxW, top), size = Size(size.width - left - boxW, boxH))

            // Corner viewfinder brackets
            val len = 34.dp.toPx()
            val stroke = Stroke(width = 3.dp.toPx())
            drawRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = Stroke(width = 1.dp.toPx()),
            )
            // Top-left
            drawLine(coral, Offset(left, top), Offset(left + len, top), strokeWidth = stroke.width)
            drawLine(coral, Offset(left, top), Offset(left, top + len), strokeWidth = stroke.width)
            // Top-right
            drawLine(coral, Offset(left + boxW, top), Offset(left + boxW - len, top), strokeWidth = stroke.width)
            drawLine(coral, Offset(left + boxW, top), Offset(left + boxW, top + len), strokeWidth = stroke.width)
            // Bottom-left
            drawLine(coral, Offset(left, top + boxH), Offset(left + len, top + boxH), strokeWidth = stroke.width)
            drawLine(coral, Offset(left, top + boxH), Offset(left, top + boxH - len), strokeWidth = stroke.width)
            // Bottom-right
            drawLine(coral, Offset(left + boxW, top + boxH), Offset(left + boxW - len, top + boxH), strokeWidth = stroke.width)
            drawLine(coral, Offset(left + boxW, top + boxH), Offset(left + boxW, top + boxH - len), strokeWidth = stroke.width)
        }

        // Countdown Numeral
        if (isCountingDown && countdownRemaining > 0) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = countdownRemaining,
                    transitionSpec = {
                        (scaleIn(initialScale = 1.6f, animationSpec = tween(250)) + fadeIn())
                            .togetherWith(fadeOut(animationSpec = tween(180)))
                    },
                    label = "countdown",
                ) { num ->
                    Text(
                        text = num.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 144.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Shutter Flash Overlay
        if (showFlashOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.88f)),
            )
        }

        // Top Bar Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isKioskLocked) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .testTag("camera_close_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Keluar kamera", tint = Color.White)
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.58f),
            ) {
                Text(
                    text = if (currentSlot != null) {
                        "SLOT ${currentSlot.captureOrder}/${session.orderedSlots.size} • ${currentSlot.aspectRatio}"
                    } else template?.name.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = {
                        flashEnabled = !flashEnabled
                        boundCamera?.let { cam ->
                            if (cam.cameraInfo.hasFlashUnit() && lensFacing == CameraSelector.LENS_FACING_BACK) {
                                cam.cameraControl.enableTorch(flashEnabled)
                            }
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .testTag("camera_flash_button"),
                ) {
                    Icon(
                        if (flashEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                        contentDescription = "Toggle flash",
                        tint = if (flashEnabled) MaterialTheme.colorScheme.secondary else Color.White,
                    )
                }
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                            CameraSelector.LENS_FACING_BACK
                        } else CameraSelector.LENS_FACING_FRONT
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .testTag("camera_switch_button"),
                ) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Ganti kamera", tint = Color.White)
                }
            }
        }

        // Bottom Controls Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.72f))
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!captureError.isNullOrBlank()) {
                Text(
                    text = captureError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Slot progress strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(session.orderedSlots, key = { it.id }) { slot ->
                    val captured = session.capturedPhotos[slot.id]
                    val isCurrent = currentSlot?.id == slot.id
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF232732))
                            .border(
                                width = if (isCurrent) 2.dp else 1.dp,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(10.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (captured != null) {
                            Image(
                                painter = rememberAsyncImagePainter(File(captured.filePath)),
                                contentDescription = "Foto slot ${slot.captureOrder}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = "${slot.captureOrder}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White,
                            )
                        }
                    }
                }
            }

            // Color Filters
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(PhotoFilter.entries) { filter ->
                    val selected = session.selectedFilter == filter
                    Surface(
                        onClick = { onSetFilter(filter) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else Color.White.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = filter.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Countdown + Shutter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Countdown selector chips (3/5/10s)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(3, 5, 10).forEach { sec ->
                        val active = session.countdownSeconds == sec
                        Surface(
                            onClick = { if (!isCountingDown) onSetCountdown(sec) },
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${sec}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onSecondary else Color.White,
                                )
                            }
                        }
                    }
                }

                // Shutter button
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCountingDown) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primary
                        )
                        .clickable(enabled = !isCountingDown) { triggerCapture() }
                        .testTag("camera_shutter_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.PhotoCamera,
                        contentDescription = "Ambil foto",
                        tint = ObsidianBg,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Spacer(Modifier.width(72.dp))
            }
        }
    }
}

private fun parseAspectRatio(ratio: String): Float {
    val parts = ratio.split(":")
    if (parts.size != 2) return 4f / 3f
    val w = parts[0].toFloatOrNull() ?: return 4f / 3f
    val h = parts[1].toFloatOrNull() ?: return 4f / 3f
    return if (h > 0f) (w / h).coerceIn(0.45f, 2.2f) else 4f / 3f
}
