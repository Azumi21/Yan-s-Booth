package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import com.example.domain.model.PhotoFilter
import com.example.domain.model.PhotoboothTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * High-resolution Canvas/Bitmap compositor that places captured slot photos
 * underneath a transparent PNG frame template without aspect-ratio distortion.
 */
object PhotoCompositor {

    data class CapturedSlotPhoto(
        val slotId: String,
        val filePath: String,
        val isMirrored: Boolean = false,
    )

    /**
     * Composes all captured slot photos + template overlay into a high-resolution ARGB_8888 Bitmap.
     * For preview screens, pass a smaller [maxDimension] (e.g. 1200) to conserve memory.
     */
    suspend fun compose(
        template: PhotoboothTemplate,
        captures: Map<String, CapturedSlotPhoto>,
        filter: PhotoFilter,
        maxDimension: Int = 2400,
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            val frameBitmap = decodeScaledBitmap(
                path = template.imagePath,
                reqWidth = maxDimension,
                reqHeight = maxDimension,
                preserveAlpha = true,
            ) ?: error("File template tidak ditemukan atau rusak: ${template.name}")

            val outW = frameBitmap.width
            val outH = frameBitmap.height
            val scaleX = outW.toFloat() / max(1, template.canvasWidth)
            val scaleY = outH.toFloat() / max(1, template.canvasHeight)

            val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            canvas.drawColor(Color.WHITE)

            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                filter.toAndroidColorMatrix()?.let { colorFilter = ColorMatrixColorFilter(it) }
            }

            template.orderedSlots.forEach { slot ->
                val rawBounds = slot.resolveBounds(template.canvasWidth, template.canvasHeight)
                val destRect = RectF(
                    rawBounds.left * scaleX,
                    rawBounds.top * scaleY,
                    (rawBounds.left + rawBounds.width) * scaleX,
                    (rawBounds.top + rawBounds.height) * scaleY,
                )

                val capture = captures[slot.id] ?: return@forEach
                val rawPhoto = decodeOrientedBitmap(
                    path = capture.filePath,
                    reqWidth = destRect.width().roundToInt().coerceAtLeast(300),
                    reqHeight = destRect.height().roundToInt().coerceAtLeast(300),
                    mirrorHorizontally = capture.isMirrored,
                ) ?: return@forEach

                try {
                    val srcRect = computeCenterCropRect(
                        srcWidth = rawPhoto.width,
                        srcHeight = rawPhoto.height,
                        targetAspect = destRect.width() / max(1f, destRect.height()),
                    )

                    canvas.save()
                    if (slot.rotation != 0f) {
                        canvas.rotate(slot.rotation, destRect.centerX(), destRect.centerY())
                    }
                    // Slight 1px bleed to prevent hairline gaps along frame cutout edges
                    val bleedRect = RectF(
                        destRect.left - 1f,
                        destRect.top - 1f,
                        destRect.right + 1f,
                        destRect.bottom + 1f,
                    )
                    canvas.drawBitmap(rawPhoto, srcRect, bleedRect, photoPaint)
                    canvas.restore()
                } finally {
                    rawPhoto.recycle()
                }
            }

            // Composite transparent PNG frame overlay strictly on top
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(frameBitmap, 0f, 0f, framePaint)
            frameBitmap.recycle()

            output
        }
    }

    suspend fun saveJpeg(
        bitmap: Bitmap,
        outputFile: File,
        quality: Int = 94,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            }
            outputFile
        }
    }

    /** Computes a center-crop source Rect matching [targetAspect] without stretching. */
    fun computeCenterCropRect(srcWidth: Int, srcHeight: Int, targetAspect: Float): Rect {
        val srcAspect = srcWidth.toFloat() / max(1, srcHeight)
        return if (srcAspect > targetAspect) {
            val cropW = (srcHeight * targetAspect).roundToInt().coerceAtMost(srcWidth)
            val left = (srcWidth - cropW) / 2
            Rect(left, 0, left + cropW, srcHeight)
        } else {
            val cropH = (srcWidth / targetAspect).roundToInt().coerceAtMost(srcHeight)
            val top = (srcHeight - cropH) / 2
            Rect(0, top, srcWidth, top + cropH)
        }
    }

    private fun decodeOrientedBitmap(
        path: String,
        reqWidth: Int,
        reqHeight: Int,
        mirrorHorizontally: Boolean,
    ): Bitmap? {
        val base = decodeScaledBitmap(path, reqWidth, reqHeight, preserveAlpha = false) ?: return null
        val rotationDegrees = runCatching {
            when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        if (rotationDegrees == 0f && !mirrorHorizontally) return base

        val matrix = Matrix().apply {
            if (rotationDegrees != 0f) postRotate(rotationDegrees)
            if (mirrorHorizontally) postScale(-1f, 1f)
        }
        val transformed = Bitmap.createBitmap(base, 0, 0, base.width, base.height, matrix, true)
        if (transformed !== base) base.recycle()
        return transformed
    }

    private fun decodeScaledBitmap(
        path: String,
        reqWidth: Int,
        reqHeight: Int,
        preserveAlpha: Boolean,
    ): Bitmap? {
        if (!File(path).exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > reqWidth * 1.6f ||
            (bounds.outHeight / sampleSize) > reqHeight * 1.6f
        ) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = if (preserveAlpha) Bitmap.Config.ARGB_8888 else Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, options)
    }
}
