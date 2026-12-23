package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.PinKeypadDialog
import com.example.ui.theme.EmeraldSync
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.launch

@Composable
fun AdminSettingsScreen(
    uiState: MainUiState,
    onSetupPin: (String) -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onUpdateEventName: (String) -> Unit,
    onSetCountdown: (Int) -> Unit,
    onSetMaxRetakes: (Int) -> Unit,
    onSetAutoUpload: (Boolean) -> Unit,
    onSetMirrorFront: (Boolean) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetKioskMode: (Boolean) -> Unit,
    onConnectDrive: () -> Unit,
    onDisconnectDrive: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var showPinDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    var eventNameDraft by remember(uiState.settings.eventName) {
        mutableStateOf(uiState.settings.eventName)
    }

    // First-run PIN setup or PIN gate
    if (!uiState.isAdminUnlocked) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Text(
                    text = if (uiState.settings.hasAdminPin) "Admin Terkunci" else "Siapkan PIN Admin",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (uiState.settings.hasAdminPin) {
                        "Masukkan PIN untuk mengelola Google Drive, template, folder event, dan batas retake."
                    } else {
                        "Buat PIN 4–6 digit pertama kali untuk mengamankan pengaturan event dan keluar dari Mode Kiosk."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        pinError = null
                        showPinDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("open_admin_pin_button"),
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (uiState.settings.hasAdminPin) "Masukkan PIN" else "Buat PIN Admin")
                }
            }
        }

        if (showPinDialog) {
            PinKeypadDialog(
                title = if (uiState.settings.hasAdminPin) "PIN Admin" else "Buat PIN Baru",
                subtitle = if (uiState.settings.hasAdminPin) "Masukkan PIN 4–6 digit Anda" else "Simpan 4–6 digit PIN untuk mengamankan kiosk",
                confirmLabel = if (uiState.settings.hasAdminPin) "Buka" else "Simpan PIN",
                errorText = pinError,
                onSubmit = { pin ->
                    if (!uiState.settings.hasAdminPin) {
                        onSetupPin(pin)
                        showPinDialog = false
                    } else {
                        scope.launch {
                            if (onVerifyPin(pin)) {
                                showPinDialog = false
                                pinError = null
                            } else {
                                pinError = "PIN tidak sesuai. Coba lagi."
                            }
                        }
                    }
                },
                onDismiss = { showPinDialog = false },
            )
        }
        return
    }

    val driveConnected = !uiState.settings.driveAccountEmail.isNullOrBlank()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Admin Settings", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Konfigurasi event, Drive OAuth, & keamanan kiosk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onLockAdmin,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("lock_admin_button"),
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kunci")
                }
            }
        }

        // Google Drive OAuth Card
        item {
            SettingsCard(title = "Google Drive OAuth 2.0 (drive.file)") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (driveConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = if (driveConnected) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (driveConnected) uiState.settings.driveAccountEmail.orEmpty() else "Belum terhubung",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Folder: Photobooth_Results/${uiState.settings.eventName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                if (!uiState.driveStatusMessage.isNullOrBlank()) {
                    Text(
                        text = uiState.driveStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onConnectDrive,
                        enabled = !uiState.isDriveAuthorizing,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("connect_drive_button"),
                    ) {
                        if (uiState.isDriveAuthorizing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(if (driveConnected) "Perbarui Token" else "Hubungkan Drive")
                        }
                    }
                    if (driveConnected) {
                        OutlinedButton(onClick = onDisconnectDrive) {
                            Text("Putus")
                        }
                    }
                }
                ToggleRow(
                    label = "Upload otomatis ke Drive setelah simpan",
                    checked = uiState.settings.autoUploadDrive,
                    onCheckedChange = onSetAutoUpload,
                )
            }
        }

        // Event & Folder Name
        item {
            SettingsCard(title = "Folder Event & Template") {
                OutlinedTextField(
                    value = eventNameDraft,
                    onValueChange = { eventNameDraft = it },
                    label = { Text("Nama Event (Folder Drive)") },
                    leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onUpdateEventName(eventNameDraft) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Simpan Nama Event")
                    }
                    OutlinedButton(onClick = onOpenTemplates) {
                        Text("Template")
                    }
                }
            }
        }

        // Camera & Retake Limits
        item {
            SettingsCard(title = "Kamera, Timer & Batas Retake") {
                Text("Countdown Default per Slot", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 10).forEach { sec ->
                        val active = uiState.settings.countdownSeconds == sec
                        Surface(
                            onClick = { onSetCountdown(sec) },
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "$sec Detik",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Batas Retake per Slot", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Tamu dapat mengulang maks. ${uiState.settings.maxRetakesPerSlot}×",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSetMaxRetakes(uiState.settings.maxRetakesPerSlot - 1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Kurangi batas retake")
                        }
                        Text(
                            text = uiState.settings.maxRetakesPerSlot.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        IconButton(onClick = { onSetMaxRetakes(uiState.settings.maxRetakesPerSlot + 1) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Tambah batas retake")
                        }
                    }
                }

                ToggleRow(
                    label = "Cerminkan kamera depan (mirror)",
                    checked = uiState.settings.mirrorFrontCamera,
                    onCheckedChange = onSetMirrorFront,
                )
            }
        }

        // Kiosk & Appearance
        item {
            SettingsCard(title = "Mode Kiosk & Tampilan") {
                ToggleRow(
                    label = "Aktifkan Mode Kiosk layar penuh",
                    checked = uiState.settings.kioskModeEnabled,
                    onCheckedChange = onSetKioskMode,
                    icon = Icons.Filled.Fullscreen,
                )
                ToggleRow(
                    label = "Tema Sage Dark (Nonaktif: Timberwolf Light)",
                    checked = uiState.settings.useDarkTheme,
                    onCheckedChange = onSetDarkTheme,
                    icon = Icons.Filled.DarkMode,
                )
                OutlinedButton(
                    onClick = { showChangePinDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ubah PIN Admin")
                }
            }
        }

        // Google Cloud Console Setup Notes
        item {
            SettingsCard(title = "Catatan Google Cloud Console") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "1. Aktifkan Google Drive API di Google Cloud Console.\n" +
                            "2. Buat OAuth 2.0 Client ID (Android) dengan package:\n" +
                            "   com.aistudio.lensabooth.krvpmx\n" +
                            "3. Daftarkan SHA-1 keystore debug/release.\n" +
                            "4. Tambahkan scope: drive.file pada OAuth Consent Screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showChangePinDialog) {
        PinKeypadDialog(
            title = "Ubah PIN Admin",
            subtitle = "Pilih 4–6 digit PIN baru",
            confirmLabel = "Perbarui",
            onSubmit = { pin ->
                onSetupPin(pin)
                showChangePinDialog = false
            },
            onDismiss = { showChangePinDialog = false },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
