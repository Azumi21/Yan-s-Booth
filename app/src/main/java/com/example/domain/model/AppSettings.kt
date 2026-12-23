package com.example.domain.model

data class AppSettings(
    val eventName: String = "Gala_Night_2026",
    val activeTemplateId: String? = null,
    val countdownSeconds: Int = 3,
    val maxRetakesPerSlot: Int = 2,
    val autoUploadDrive: Boolean = true,
    val kioskModeEnabled: Boolean = false,
    val driveAccountEmail: String? = null,
    val driveAccountName: String? = null,
    val driveRootFolderId: String? = null,
    val driveEventFolderId: String? = null,
    val hasAdminPin: Boolean = false,
    val useDarkTheme: Boolean = true,
    val mirrorFrontCamera: Boolean = true,
)
