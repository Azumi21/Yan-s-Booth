package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.PhotoFilter
import com.example.domain.model.UploadJob
import com.example.ui.components.QrCodeDialog
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.BoothSessionState

@Composable
fun SessionPreviewScreen(
    session: BoothSessionState,
    maxRetakesPerSlot: Int,
    queuedJob: UploadJob?,
    isKioskLocked: Boolean,
    onSetFilter: (PhotoFilter) -> Unit,
    onRetakeSlot: (String) -> Boolean,
    onExportAndUpload: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onNewSession: () -> Unit,
    onBack: () -> Unit,
    onNavigateToCapture: () -> Unit,
) {
    BackHandler {
        if (!isKioskLocked) onBack()
    }

    var showQr by remember { mutableStateOf(false) }

    LaunchedEffect(session.capturedPhotos.size, session.selectedFilter) {
        if (session.previewBitmap == null && session.capturedPhotos.isNotEmpty()) {
            // ViewModel handles initial render; this covers returning from retake
        }
    }

    val isSaved = session.lastSavedFile != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!isKioskLocked) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("preview_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Cek Hasil Kamu", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = session.template?.name.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (queuedJob != null) {
                StatusPill(status = queuedJob.status, modifier = Modifier.padding(end = 8.dp))
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        // Main Composited Result Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = session.previewBitmap
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Hasil gabungan photobooth",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.medium)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Menyusun komposisi resolusi tinggi...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Bottom Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Filter selector
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PhotoFilter.entries) { filter ->
                        val active = session.selectedFilter == filter
                        Surface(
                            onClick = { onSetFilter(filter) },
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = filter.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // Retake per slot chips (honoring Admin retake limit)
                if (!isSaved && session.orderedSlots.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(session.orderedSlots, key = { it.id }) { slot ->
                            val used = session.retakeCounts[slot.id] ?: 0
                            val remaining = (maxRetakesPerSlot - used).coerceAtLeast(0)
                            OutlinedButton(
                                onClick = {
                                    if (onRetakeSlot(slot.id)) onNavigateToCapture()
                                },
                                enabled = remaining > 0,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("retake_slot_${slot.captureOrder}"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ulangi #${slot.captureOrder} ($remaining)", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Primary Action Buttons
                if (!isSaved) {
                    Button(
                        onClick = onExportAndUpload,
                        enabled = !session.isExporting && session.previewBitmap != null,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("export_upload_button"),
                    ) {
                        if (session.isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Merender & Menyimpan...")
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Simpan ke Galeri & Upload Drive")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onPrint,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("print_button"),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cetak")
                        }
                        OutlinedButton(
                            onClick = onShare,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_button"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bagikan")
                        }
                        OutlinedButton(
                            onClick = { showQr = true },
                            enabled = !queuedJob?.driveShareUrl.isNullOrBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("show_qr_button"),
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("QR")
                        }
                    }

                    Button(
                        onClick = onNewSession,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("new_session_button"),
                    ) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sesi Baru")
                    }
                }
            }
        }
    }

    if (showQr && !queuedJob?.driveShareUrl.isNullOrBlank()) {
        QrCodeDialog(
            title = "Unduh Foto Tamu",
            subtitle = "Pindai QR code ini untuk membuka dan mengunduh foto dari Google Drive.",
            url = queuedJob.driveShareUrl.orEmpty(),
            onDismiss = { showQr = false },
        )
    }
}
