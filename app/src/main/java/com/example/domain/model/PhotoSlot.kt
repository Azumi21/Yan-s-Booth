package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PhotoSlot(
    val id: String,
    /** Horizontal position relative to template canvas width (0f..1f) or pixel when > 1f */
    val x: Float,
    /** Vertical position relative to template canvas height (0f..1f) or pixel when > 1f */
    val y: Float,
    /** Width relative to template canvas width (0f..1f) or pixel when > 1f */
    val width: Float,
    /** Height relative to template canvas height (0f..1f) or pixel when > 1f */
    val height: Float,
    /** Clockwise rotation in degrees around slot center */
    val rotation: Float = 0f,
    /** Desired capture aspect ratio string, e.g. "4:3", "3:4", "1:1" */
    val aspectRatio: String = "4:3",
    /** 1-based capture sequence order */
    val captureOrder: Int = 1,
) {
    fun resolveBounds(canvasWidth: Int, canvasHeight: Int): ResolvedSlotBounds {
        val isNormalized = x <= 1.0f && y <= 1.0f && width <= 1.0f && height <= 1.0f
        val left = if (isNormalized) x * canvasWidth else x
        val top = if (isNormalized) y * canvasHeight else y
        val w = if (isNormalized) width * canvasWidth else width
        val h = if (isNormalized) height * canvasHeight else height
        return ResolvedSlotBounds(left, top, w, h)
    }
}

data class ResolvedSlotBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val centerX: Float get() = left + width / 2f
    val centerY: Float get() = top + height / 2f
}
