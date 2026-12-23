package com.example.domain.model

data class PhotoboothTemplate(
    val id: String,
    val name: String,
    val description: String,
    val imagePath: String,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val slots: List<PhotoSlot>,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val orderedSlots: List<PhotoSlot>
        get() = slots.sortedBy { it.captureOrder }

    val aspectRatio: Float
        get() = if (canvasHeight > 0) canvasWidth.toFloat() / canvasHeight.toFloat() else 0.67f
}
