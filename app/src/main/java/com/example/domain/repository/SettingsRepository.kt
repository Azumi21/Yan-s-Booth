package com.example.domain.repository

import com.example.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun updateEventName(name: String)
    suspend fun setActiveTemplateId(templateId: String)
    suspend fun setCountdownSeconds(seconds: Int)
    suspend fun setMaxRetakesPerSlot(maxRetakes: Int)
    suspend fun setAutoUploadDrive(enabled: Boolean)
    suspend fun setKioskModeEnabled(enabled: Boolean)
    suspend fun setMirrorFrontCamera(enabled: Boolean)
    suspend fun setDarkTheme(enabled: Boolean)
    suspend fun saveDriveAccount(email: String?, name: String?)
    suspend fun saveDriveFolders(rootFolderId: String?, eventFolderId: String?)
    suspend fun setAdminPin(pin: String)
    suspend fun verifyAdminPin(pin: String): Boolean
}
