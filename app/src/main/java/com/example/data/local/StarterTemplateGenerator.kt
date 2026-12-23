package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.domain.model.PhotoSlot
import java.io.File
import java.io.FileOutputStream

data class StarterTemplateSeed(
    val id: String,
    val name: String,
    val description: String,
    val file: File,
    val width: Int,
    val height: Int,
    val slots: List<PhotoSlot>,
)

object StarterTemplateGenerator {

    fun generateAll(context: Context): List<StarterTemplateSeed> {
        val dir = File(context.filesDir, "templates").apply { mkdirs() }
        return listOf(
            createSageStrip(dir),
            createTimberwolfGrid(dir),
            createMossDuo(dir),
        )
    }

    private fun createSageStrip(dir: File): StarterTemplateSeed {
        val w = 900
        val h = 2400
        val file = File(dir, "starter_sage_strip_v3.png")
        val slots = listOf(
            PhotoSlot("slot_1", x = 0.08f, y = 0.055f, width = 0.84f, height = 0.245f, rotation = 0f, aspectRatio = "4:3", captureOrder = 1),
            PhotoSlot("slot_2", x = 0.08f, y = 0.325f, width = 0.84f, height = 0.245f, rotation = 0f, aspectRatio = "4:3", captureOrder = 2),
            PhotoSlot("slot_3", x = 0.08f, y = 0.595f, width = 0.84f, height = 0.245f, rotation = 0f, aspectRatio = "4:3", captureOrder = 3),
        )

        if (!file.exists()) {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.parseColor("#344E41"),
                        Color.parseColor("#3A5A40"),
                        Color.parseColor("#344E41"),
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 8f
                color = Color.parseColor("#A3B18A")
            }
            canvas.drawRoundRect(RectF(28f, 28f, w - 28f, h - 28f), 40f, 40f, borderPaint)

            drawFourPointStar(canvas, 96f, 2148f, 28f, Color.parseColor("#DAD7CD"))
            drawFourPointStar(canvas, w - 96f, 2148f, 28f, Color.parseColor("#A3B18A"))

            val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
            val slotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 5f
                color = Color.parseColor("#DAD7CD")
            }
            slots.forEach { slot ->
                val b = slot.resolveBounds(w, h)
                val rect = RectF(b.left, b.top, b.left + b.width, b.top + b.height)
                canvas.drawRoundRect(rect, 28f, 28f, clearPaint)
                canvas.drawRoundRect(rect, 28f, 28f, slotStroke)
            }

            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DAD7CD") }
            canvas.drawRoundRect(RectF(175f, 2248f, w - 175f, 2318f), 36f, 36f, pillPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DAD7CD")
                textSize = 66f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
            }
            canvas.drawText("YAN'S BOOTH", w / 2f, 2178f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#344E41")
                textSize = 28f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.14f
            }
            canvas.drawText("SAGE EDITION • 03 CUTS", w / 2f, 2292f, subPaint)

            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }

        return StarterTemplateSeed(
            id = "tpl_sage_strip_3",
            name = "Sage Strip 3",
            description = "Strip vertikal 3 foto dengan nuansa Brunswick & Sage.",
            file = file,
            width = w,
            height = h,
            slots = slots,
        )
    }

    private fun createTimberwolfGrid(dir: File): StarterTemplateSeed {
        val w = 1200
        val h = 1800
        val file = File(dir, "starter_timberwolf_grid_v3.png")
        val slots = listOf(
            PhotoSlot("slot_1", x = 0.06f, y = 0.07f, width = 0.42f, height = 0.34f, rotation = 0f, aspectRatio = "3:4", captureOrder = 1),
            PhotoSlot("slot_2", x = 0.52f, y = 0.07f, width = 0.42f, height = 0.34f, rotation = 0f, aspectRatio = "3:4", captureOrder = 2),
            PhotoSlot("slot_3", x = 0.06f, y = 0.44f, width = 0.42f, height = 0.34f, rotation = 0f, aspectRatio = "3:4", captureOrder = 3),
            PhotoSlot("slot_4", x = 0.52f, y = 0.44f, width = 0.42f, height = 0.34f, rotation = 0f, aspectRatio = "3:4", captureOrder = 4),
        )

        if (!file.exists()) {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.parseColor("#DAD7CD"))

            val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
            val innerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = Color.parseColor("#3A5A40")
            }
            slots.forEach { slot ->
                val b = slot.resolveBounds(w, h)
                val rect = RectF(b.left, b.top, b.left + b.width, b.top + b.height)
                canvas.drawRoundRect(rect, 24f, 24f, clearPaint)
                canvas.drawRoundRect(rect, 24f, 24f, innerFrame)
            }

            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5C7650")
                strokeWidth = 5f
            }
            canvas.drawLine(120f, 1490f, w - 120f, 1490f, rulePaint)

            val headline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#344E41")
                textSize = 72f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Yan's Booth", w / 2f, 1605f, headline)

            val caption = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5C7650")
                textSize = 30f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.22f
            }
            canvas.drawText("TIMBERWOLF • 4-CUTS", w / 2f, 1675f, caption)

            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }

        return StarterTemplateSeed(
            id = "tpl_timberwolf_4",
            name = "Timberwolf 4-Cuts",
            description = "Grid 2×2 bernuansa kertas Timberwolf & garis Hunter Green.",
            file = file,
            width = w,
            height = h,
            slots = slots,
        )
    }

    private fun createMossDuo(dir: File): StarterTemplateSeed {
        val w = 1200
        val h = 1800
        val file = File(dir, "starter_moss_duo_v3.png")
        val slots = listOf(
            PhotoSlot("slot_1", x = 0.08f, y = 0.08f, width = 0.84f, height = 0.36f, rotation = -1.8f, aspectRatio = "16:9", captureOrder = 1),
            PhotoSlot("slot_2", x = 0.08f, y = 0.48f, width = 0.84f, height = 0.36f, rotation = 1.8f, aspectRatio = "16:9", captureOrder = 2),
        )

        if (!file.exists()) {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.parseColor("#3A5A40"))

            val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), 0f,
                    intArrayOf(
                        Color.parseColor("#A3B18A"),
                        Color.parseColor("#DAD7CD"),
                        Color.parseColor("#5C7650"),
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), 28f, bandPaint)

            val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DAD7CD")
            }

            slots.forEach { slot ->
                val b = slot.resolveBounds(w, h)
                canvas.save()
                canvas.rotate(slot.rotation, b.centerX, b.centerY)
                val outer = RectF(b.left - 18f, b.top - 18f, b.left + b.width + 18f, b.top + b.height + 18f)
                canvas.drawRoundRect(outer, 20f, 20f, framePaint)
                val hole = RectF(b.left, b.top, b.left + b.width, b.top + b.height)
                canvas.drawRoundRect(hole, 10f, 10f, clearPaint)
                canvas.restore()
            }

            drawFourPointStar(canvas, 175f, 1650f, 26f, Color.parseColor("#A3B18A"))
            drawFourPointStar(canvas, w - 175f, 1650f, 26f, Color.parseColor("#DAD7CD"))

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DAD7CD")
                textSize = 60f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.1f
            }
            canvas.drawText("CALM MOMENTS", w / 2f, 1655f, labelPaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A3B18A")
                textSize = 30f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.2f
            }
            canvas.drawText("MOSS DUO • 02 SHOTS", w / 2f, 1718f, subPaint)

            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }

        return StarterTemplateSeed(
            id = "tpl_moss_duo_2",
            name = "Moss Duo",
            description = "2 frame miring dengan aksen Timberwolf & Hunter Green.",
            file = file,
            width = w,
            height = h,
            slots = slots,
        )
    }

    private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val inner = r * 0.34f
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + r, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + r)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - r, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawPath(path, paint)
    }
}
