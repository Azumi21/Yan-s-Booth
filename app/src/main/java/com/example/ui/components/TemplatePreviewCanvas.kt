package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.domain.model.PhotoSlot
import com.example.domain.model.PhotoboothTemplate
import java.io.File

/**
 * Renders a photobooth template frame PNG with subtle checkerboard background
 * behind transparent cutouts and interactive/highlightable slot overlays.
 */
@Composable
fun TemplatePreviewBox(
    template: PhotoboothTemplate,
    modifier: Modifier = Modifier,
    showSlotGuides: Boolean = true,
    selectedSlotId: String? = null,
    overrideSlots: List<PhotoSlot>? = null,
) {
    val frameBitmap = remember(template.imagePath) {
        runCatching {
            val f = File(template.imagePath)
            if (!f.exists()) return@runCatching null
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(f.absolutePath, opts)?.asImageBitmap()
        }.getOrNull()
    }

    val slotsToDraw = overrideSlots ?: template.orderedSlots
    val coral = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(template.aspectRatio.coerceIn(0.32f, 2.2f))
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF232732)),
    ) {
        // Subtle darkroom grid under transparent cutouts
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = 12.dp.toPx()
            val cols = (size.width / cell).toInt() + 1
            val rows = (size.height / cell).toInt() + 1
            val light = Color(0xFF2D3240)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = light,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell),
                        )
                    }
                }
            }
        }

        if (frameBitmap != null) {
            Image(
                bitmap = frameBitmap,
                contentDescription = "Preview bingkai ${template.name}",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (showSlotGuides) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                slotsToDraw.forEach { slot ->
                    val b = slot.resolveBounds(template.canvasWidth, template.canvasHeight)
                    val sx = (b.left / template.canvasWidth.coerceAtLeast(1)) * w
                    val sy = (b.top / template.canvasHeight.coerceAtLeast(1)) * h
                    val sw = (b.width / template.canvasWidth.coerceAtLeast(1)) * w
                    val sh = (b.height / template.canvasHeight.coerceAtLeast(1)) * h
                    val isSelected = slot.id == selectedSlotId
                    val strokeColor = if (isSelected) coral else gold.copy(alpha = 0.85f)

                    rotate(
                        degrees = slot.rotation,
                        pivot = Offset(sx + sw / 2f, sy + sh / 2f),
                    ) {
                        drawRect(
                            color = if (isSelected) coral.copy(alpha = 0.22f) else Color.Transparent,
                            topLeft = Offset(sx, sy),
                            size = Size(sw, sh),
                        )
                        drawRect(
                            color = strokeColor,
                            topLeft = Offset(sx, sy),
                            size = Size(sw, sh),
                            style = Stroke(
                                width = if (isSelected) 3.dp.toPx() else 1.5.dp.toPx(),
                                pathEffect = if (isSelected) null else dash,
                            ),
                        )
                    }
                }
            }
        }
    }
}
