package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.PhotoSlot
import com.example.domain.model.PhotoboothTemplate
import com.example.ui.components.TemplatePreviewBox

@Composable
fun TemplateManagerScreen(
    templates: List<PhotoboothTemplate>,
    activeTemplateId: String?,
    onSelectActive: (String) -> Unit,
    onEditTemplate: (PhotoboothTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onImportTemplate: (uri: Uri, name: String, desc: String, slots: List<PhotoSlot>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var importName by remember { mutableStateOf("") }
    var importDesc by remember { mutableStateOf("") }
    var importSlotCount by remember { mutableIntStateOf(3) }
    var deleteCandidate by remember { mutableStateOf<PhotoboothTemplate?>(null) }

    // Zero-permission OpenDocument keeps alpha transparency intact for PNG frame overlays
    val pngPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pendingUri = uri
            importName = "Custom Frame"
            importDesc = ""
            importSlotCount = 3
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Vibe Frame",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Upload PNG transparan & custom slot sesukamu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { pngPicker.launch(arrayOf("image/png", "image/*")) },
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("upload_template_button"),
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(templates, key = { it.id }) { tpl ->
                val isActive = tpl.id == activeTemplateId
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = MaterialTheme.shapes.large,
                        )
                        .testTag("template_item_${tpl.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(116.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TemplatePreviewBox(
                                template = tpl,
                                showSlotGuides = true,
                                modifier = Modifier.height(110.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = tpl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = "AKTIF",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = tpl.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${tpl.slots.size} slot • ${tpl.canvasWidth}×${tpl.canvasHeight}px" +
                                    if (tpl.isBuiltIn) " • Built-in" else " • Kustom",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!isActive) {
                                    OutlinedButton(
                                        onClick = { onSelectActive(tpl.id) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("activate_template_${tpl.id}"),
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pakai", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onEditTemplate(tpl) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("edit_template_${tpl.id}"),
                                ) {
                                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Slot", style = MaterialTheme.typography.labelMedium)
                                }
                                if (templates.size > 1) {
                                    IconButton(
                                        onClick = { deleteCandidate = tpl },
                                        modifier = Modifier.testTag("delete_template_${tpl.id}"),
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Hapus template",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Import metadata dialog
    pendingUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingUri = null },
            title = { Text("Impor Template PNG") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Template akan disalin ke internal storage. Anda bisa menyempurnakan posisi x, y, lebar, tinggi, & rotasi lewat Editor Slot/JSON setelah impor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = importName,
                        onValueChange = { importName = it },
                        label = { Text("Nama Template") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = importDesc,
                        onValueChange = { importDesc = it },
                        label = { Text("Deskripsi (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Jumlah slot foto awal:",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 4).forEach { count ->
                            val selected = importSlotCount == count
                            Surface(
                                onClick = { importSlotCount = count },
                                shape = RoundedCornerShape(50),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = "$count Slot",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val generatedSlots = generateDefaultSlots(importSlotCount)
                        onImportTemplate(uri, importName, importDesc, generatedSlots)
                        pendingUri = null
                    },
                    enabled = importName.isNotBlank(),
                ) {
                    Text("Simpan Template")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUri = null }) {
                    Text("Batal")
                }
            },
        )
    }

    deleteCandidate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus Template?") },
            text = { Text("Template '${tpl.name}' beserta file bingkai internal akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTemplate(tpl.id)
                        deleteCandidate = null
                    }
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Batal")
                }
            },
        )
    }
}

private fun generateDefaultSlots(count: Int): List<PhotoSlot> {
    if (count == 4) {
        return listOf(
            PhotoSlot("slot_1", 0.06f, 0.08f, 0.42f, 0.34f, 0f, "3:4", 1),
            PhotoSlot("slot_2", 0.52f, 0.08f, 0.42f, 0.34f, 0f, "3:4", 2),
            PhotoSlot("slot_3", 0.06f, 0.45f, 0.42f, 0.34f, 0f, "3:4", 3),
            PhotoSlot("slot_4", 0.52f, 0.45f, 0.42f, 0.34f, 0f, "3:4", 4),
        )
    }
    val gap = 0.03f
    val topMargin = 0.06f
    val usableHeight = 0.78f
    val slotHeight = ((usableHeight - gap * (count - 1)) / count).coerceAtLeast(0.15f)
    return (0 until count).map { idx ->
        PhotoSlot(
            id = "slot_${idx + 1}",
            x = 0.08f,
            y = topMargin + idx * (slotHeight + gap),
            width = 0.84f,
            height = slotHeight,
            rotation = 0f,
            aspectRatio = "4:3",
            captureOrder = idx + 1,
        )
    }
}
