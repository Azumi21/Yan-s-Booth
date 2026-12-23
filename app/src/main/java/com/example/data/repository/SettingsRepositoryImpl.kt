package com.example.data.repository

import com.example.data.local.SettingsDataStore
import com.example.domain.model.AppSettings
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val dataStore: SettingsDataStore,
) : SettingsRepository {
    override val settings: Flow<AppSettings> = dataStore.settingsFlow
    override suspend fun updateEventName(name: String) = dataStore.updateEventName(name)
    override suspend fun setActiveTemplateId(templateId: String) = dataStore.setActiveTemplateId(templateId)
    override suspend fun setCountdownSeconds(seconds: Int) = dataStore.setCountdownSeconds(seconds)
    override suspend fun setMaxRetakesPerSlot(maxRetakes: Int) = dataStore.setMaxRetakesPerSlot(maxRetakes)
    override suspend fun setAutoUploadDrive(enabled: Boolean) = dataStore.setAutoUploadDrive(enabled)
    override suspend fun setKioskModeEnabled(enabled: Boolean) = dataStore.setKioskModeEnabled(enabled)
    override suspend fun setMirrorFrontCamera(enabled: Boolean) = dataStore.setMirrorFrontCamera(enabled)
    override suspend fun setDarkTheme(enabled: Boolean) = dataStore.setDarkTheme(enabled)
    override suspend fun saveDriveAccount(email: String?, name: String?) = dataStore.saveDriveAccount(email, name)
    override suspend fun saveDriveFolders(rootFolderId: String?, eventFolderId: String?) =
        dataStore.saveDriveFolders(rootFolderId, eventFolderId)
    override suspend fun setAdminPin(pin: String) = dataStore.setAdminPin(pin)
    override suspend fun verifyAdminPin(pin: String): Boolean = dataStore.verifyAdminPin(pin)
}
