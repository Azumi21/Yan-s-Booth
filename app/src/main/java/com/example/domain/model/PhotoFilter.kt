package com.example.domain.model

import android.graphics.ColorMatrix

enum class PhotoFilter(
    val id: String,
    val displayName: String,
) {
    NORMAL("normal", "Normal"),
    BW("bw", "B&W"),
    WARM("warm", "Warm"),
    VIVID("vivid", "Vivid");

    fun toAndroidColorMatrix(): ColorMatrix? = when (this) {
        NORMAL -> null
        BW -> ColorMatrix().apply { setSaturation(0f) }
        WARM -> ColorMatrix(
            floatArrayOf(
                1.12f, 0.04f, 0f, 0f, 12f,
                0f, 1.02f, 0.02f, 0f, 4f,
                0f, 0f, 0.86f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        VIVID -> ColorMatrix().apply {
            setSaturation(1.38f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.08f, 0f, 0f, 0f, -8f,
                        0f, 1.08f, 0f, 0f, -8f,
                        0f, 0f, 1.08f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }
    }
}
