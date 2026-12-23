package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.PhotoSlot
import com.example.domain.model.PhotoboothTemplate
import com.example.ui.components.TemplatePreviewBox
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun TemplateEditorScreen(
    template: PhotoboothTemplate,
    slotsToJson: (List<PhotoSlot>) -> String,
    parseSlotsJson: (String) -> Result<List<PhotoSlot>>,
    onSave: (PhotoboothTemplate) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var name by remember(template.id) { mutableStateOf(template.name) }
    var slots by remember(template.id) { mutableStateOf(template.orderedSlots) }
    var selectedSlotId by remember(template.id) { mutableStateOf(template.orderedSlots.firstOrNull()?.id) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Visual, 1 = JSON
    var jsonText by remember(template.id) { mutableStateOf(slotsToJson(template.orderedSlots)) }
    var jsonError by remember { mutableStateOf<String?>(null) }

    val selectedSlot = slots.firstOrNull { it.id == selectedSlotId } ?: slots.firstOrNull()

    fun updateSlot(updated: PhotoSlot) {
        val next = slots.map { if (it.id == updated.id) updated else it }.sortedBy { it.captureOrder }
        slots = next
        jsonText = slotsToJson(next)
        jsonError = null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Editor Slot Template",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "${template.canvasWidth}×${template.canvasHeight}px • ${slots.size} slot",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = {
                    val finalSlots = if (activeTab == 1) {
                        parseSlotsJson(jsonText).getOrElse { err ->
                            jsonError = err.localizedMessage
                            return@Button
                        }
                    } else slots
                    onSave(template.copy(name = name, slots = finalSlots))
                    onBack()
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("editor_save_button"),
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Simpan")
            }
        }

        // Live Frame Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            TemplatePreviewBox(
                template = template,
                overrideSlots = slots,
                selectedSlotId = selectedSlot?.id,
                showSlotGuides = true,
                modifier = Modifier.height(200.dp),
            )
        }

        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = {
                    if (activeTab == 1) {
                        parseSlotsJson(jsonText).onSuccess {
                            slots = it
                            jsonError = null
                        }
                    }
                    activeTab = 0
                },
                text = { Text("Visual") },
                icon = { Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            Tab(
                selected = activeTab == 1,
                onClick = {
                    jsonText = slotsToJson(slots)
                    jsonError = null
                    activeTab = 1
                },
                text = { Text("JSON") },
                icon = { Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }

        if (activeTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Template") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Pilih Slot", style = MaterialTheme.typography.titleSmall)
                        OutlinedButton(
                            onClick = {
                                val nextOrder = (slots.maxOfOrNull { it.captureOrder } ?: 0) + 1
                                val newSlot = PhotoSlot(
                                    id = "slot_${System.currentTimeMillis() % 10000}",
                                    x = 0.1f,
                                    y = 0.1f,
                                    width = 0.4f,
                                    height = 0.25f,
                                    rotation = 0f,
                                    aspectRatio = "4:3",
                                    captureOrder = nextOrder,
                                )
                                val next = slots + newSlot
                                slots = next
                                selectedSlotId = newSlot.id
                                jsonText = slotsToJson(next)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah Slot")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(slots, key = { it.id }) { slot ->
                            val isSel = slot.id == selectedSlot?.id
                            Surface(
                                onClick = { selectedSlotId = slot.id },
                                shape = RoundedCornerShape(50),
                                color = if (isSel) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = "#${slot.captureOrder} (${slot.aspectRatio})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (selectedSlot != null) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Slot #${selectedSlot.captureOrder} (${selectedSlot.id})",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    if (slots.size > 1) {
                                        IconButton(onClick = {
                                            val next = slots.filterNot { it.id == selectedSlot.id }
                                            slots = next
                                            selectedSlotId = next.firstOrNull()?.id
                                            jsonText = slotsToJson(next)
                                        }) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Hapus slot",
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }

                                SlotSlider("Posisi X", selectedSlot.x, 0f..0.95f) {
                                    updateSlot(selectedSlot.copy(x = it.round3()))
                                }
                                SlotSlider("Posisi Y", selectedSlot.y, 0f..0.95f) {
                                    updateSlot(selectedSlot.copy(y = it.round3()))
                                }
                                SlotSlider("Lebar (Width)", selectedSlot.width, 0.08f..1.0f) {
                                    updateSlot(selectedSlot.copy(width = it.round3()))
                                }
                                SlotSlider("Tinggi (Height)", selectedSlot.height, 0.08f..1.0f) {
                                    updateSlot(selectedSlot.copy(height = it.round3()))
                                }
                                SlotSlider("Rotasi (°)", selectedSlot.rotation, -30f..30f, unit = "°") {
                                    updateSlot(selectedSlot.copy(rotation = (it * 2f).roundToInt() / 2f))
                                }

                                Spacer(Modifier.height(4.dp))
                                Text("Aspek Rasio", style = MaterialTheme.typography.labelMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("4:3", "3:4", "1:1", "16:9").forEach { ratio ->
                                        val isSel = selectedSlot.aspectRatio == ratio
                                        Surface(
                                            onClick = { updateSlot(selectedSlot.copy(aspectRatio = ratio)) },
                                            shape = RoundedCornerShape(50),
                                            color = if (isSel) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            Text(
                                                text = ratio,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSel) MaterialTheme.colorScheme.onSecondary
                                                else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Edit JSON slot langsung (x, y, width, height relatif 0.0–1.0 atau piksel > 1.0).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = {
                        jsonText = it
                        jsonError = null
                    },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("slot_json_input"),
                    isError = jsonError != null,
                    supportingText = jsonError?.let { msg -> { Text(msg) } },
                )
                OutlinedButton(
                    onClick = {
                        parseSlotsJson(jsonText)
                            .onSuccess { parsed ->
                                slots = parsed
                                jsonText = slotsToJson(parsed)
                                jsonError = null
                            }
                            .onFailure { err -> jsonError = err.localizedMessage }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Validasi & Terapkan ke Preview")
                }
            }
        }
    }
}

@Composable
private fun SlotSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String = "",
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (unit.isNotEmpty()) "${"%.1f".format(value)}$unit" else "${"%.3f".format(value)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

private fun Float.round3(): Float = (this * 1000f).roundToInt() / 1000f
