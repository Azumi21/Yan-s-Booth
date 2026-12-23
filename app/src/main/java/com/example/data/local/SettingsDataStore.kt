package com.example.data.local

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lensabooth_prefs")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val EVENT_NAME = stringPreferencesKey("event_name")
        val ACTIVE_TEMPLATE_ID = stringPreferencesKey("active_template_id")
        val COUNTDOWN_SECONDS = intPreferencesKey("countdown_seconds")
        val MAX_RETAKES = intPreferencesKey("max_retakes")
        val AUTO_UPLOAD_DRIVE = booleanPreferencesKey("auto_upload_drive")
        val KIOSK_MODE = booleanPreferencesKey("kiosk_mode")
        val MIRROR_FRONT = booleanPreferencesKey("mirror_front")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DRIVE_EMAIL = stringPreferencesKey("drive_email")
        val DRIVE_NAME = stringPreferencesKey("drive_name")
        val DRIVE_ROOT_FOLDER_ID = stringPreferencesKey("drive_root_folder_id")
        val DRIVE_EVENT_FOLDER_ID = stringPreferencesKey("drive_event_folder_id")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val ADMIN_PIN_SALT = stringPreferencesKey("admin_pin_salt")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            eventName = prefs[Keys.EVENT_NAME] ?: "Gala_Night_2026",
            activeTemplateId = prefs[Keys.ACTIVE_TEMPLATE_ID],
            countdownSeconds = prefs[Keys.COUNTDOWN_SECONDS] ?: 3,
            maxRetakesPerSlot = prefs[Keys.MAX_RETAKES] ?: 2,
            autoUploadDrive = prefs[Keys.AUTO_UPLOAD_DRIVE] ?: true,
            kioskModeEnabled = prefs[Keys.KIOSK_MODE] ?: false,
            mirrorFrontCamera = prefs[Keys.MIRROR_FRONT] ?: true,
            useDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            driveAccountEmail = prefs[Keys.DRIVE_EMAIL],
            driveAccountName = prefs[Keys.DRIVE_NAME],
            driveRootFolderId = prefs[Keys.DRIVE_ROOT_FOLDER_ID],
            driveEventFolderId = prefs[Keys.DRIVE_EVENT_FOLDER_ID],
            hasAdminPin = !prefs[Keys.ADMIN_PIN_HASH].isNullOrBlank(),
        )
    }

    suspend fun updateEventName(name: String) {
        val sanitized = name.trim().replace(Regex("[^a-zA-Z0-9_\\- ]"), "").ifBlank { "Event_2026" }
        context.dataStore.edit { prefs ->
            val oldName = prefs[Keys.EVENT_NAME]
            prefs[Keys.EVENT_NAME] = sanitized
            if (oldName != sanitized) {
                prefs.remove(Keys.DRIVE_EVENT_FOLDER_ID)
            }
        }
    }

    suspend fun setActiveTemplateId(id: String) {
        context.dataStore.edit { it[Keys.ACTIVE_TEMPLATE_ID] = id }
    }

    suspend fun setCountdownSeconds(seconds: Int) {
        val clamped = when {
            seconds <= 3 -> 3
            seconds <= 5 -> 5
            else -> 10
        }
        context.dataStore.edit { it[Keys.COUNTDOWN_SECONDS] = clamped }
    }

    suspend fun setMaxRetakesPerSlot(maxRetakes: Int) {
        context.dataStore.edit { it[Keys.MAX_RETAKES] = maxRetakes.coerceIn(0, 10) }
    }

    suspend fun setAutoUploadDrive(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_UPLOAD_DRIVE] = enabled }
    }

    suspend fun setKioskModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KIOSK_MODE] = enabled }
    }

    suspend fun setMirrorFrontCamera(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MIRROR_FRONT] = enabled }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun saveDriveAccount(email: String?, name: String?) {
        context.dataStore.edit { prefs ->
            if (email.isNullOrBlank()) {
                prefs.remove(Keys.DRIVE_EMAIL)
                prefs.remove(Keys.DRIVE_NAME)
                prefs.remove(Keys.DRIVE_ROOT_FOLDER_ID)
                prefs.remove(Keys.DRIVE_EVENT_FOLDER_ID)
            } else {
                prefs[Keys.DRIVE_EMAIL] = email
                if (!name.isNullOrBlank()) prefs[Keys.DRIVE_NAME] = name else prefs.remove(Keys.DRIVE_NAME)
            }
        }
    }

    suspend fun saveDriveFolders(rootFolderId: String?, eventFolderId: String?) {
        context.dataStore.edit { prefs ->
            if (rootFolderId.isNullOrBlank()) prefs.remove(Keys.DRIVE_ROOT_FOLDER_ID)
            else prefs[Keys.DRIVE_ROOT_FOLDER_ID] = rootFolderId
            if (eventFolderId.isNullOrBlank()) prefs.remove(Keys.DRIVE_EVENT_FOLDER_ID)
            else prefs[Keys.DRIVE_EVENT_FOLDER_ID] = eventFolderId
        }
    }

    suspend fun setAdminPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashB64 = hashPin(pin, saltBytes)
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN_SALT] = saltB64
            prefs[Keys.ADMIN_PIN_HASH] = hashB64
        }
    }

    suspend fun verifyAdminPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val saltB64 = prefs[Keys.ADMIN_PIN_SALT] ?: return false
        val savedHash = prefs[Keys.ADMIN_PIN_HASH] ?: return false
        val saltBytes = Base64.decode(saltB64, Base64.NO_WRAP)
        val candidateHash = hashPin(pin, saltBytes)
        return MessageDigest.isEqual(
            savedHash.toByteArray(Charsets.UTF_8),
            candidateHash.toByteArray(Charsets.UTF_8),
        )
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        // Multiple rounds for lightweight key stretching without blocking UI
        var result = digest.digest(pin.toByteArray(Charsets.UTF_8))
        repeat(1000) {
            digest.reset()
            digest.update(salt)
            result = digest.digest(result)
        }
        return Base64.encodeToString(result, Base64.NO_WRAP)
    }
}
