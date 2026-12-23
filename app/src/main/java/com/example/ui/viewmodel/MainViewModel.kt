package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.content.IntentSender
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LensaBoothApp
import com.example.data.remote.DriveAuthOutcome
import com.example.data.remote.DriveUploaderWorker
import com.example.domain.model.AppSettings
import com.example.domain.model.PhotoFilter
import com.example.domain.model.PhotoSlot
import com.example.domain.model.PhotoboothTemplate
import com.example.domain.model.UploadJob
import com.example.domain.model.UploadStatus
import com.example.util.MediaExportHelper
import com.example.util.PhotoCompositor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class SessionExportState {
    data object Idle : SessionExportState()
    data object Compositing : SessionExportState()
    data class Ready(
        val previewBitmap: Bitmap,
        val exportedFile: File?,
        val mediaStoreUri: Uri?,
        val queuedJobId: String?,
    ) : SessionExportState()
    data class Error(val message: String) : SessionExportState()
}

data class BoothSessionState(
    val template: PhotoboothTemplate? = null,
    val capturedPhotos: Map<String, PhotoCompositor.CapturedSlotPhoto> = emptyMap(),
    val retakeCounts: Map<String, Int> = emptyMap(),
    val activeSlotIndex: Int = 0,
    val selectedFilter: PhotoFilter = PhotoFilter.NORMAL,
    val countdownSeconds: Int = 3,
    val isCapturing: Boolean = false,
    val isExporting: Boolean = false,
    val lastSavedFile: File? = null,
    val lastQueuedJobId: String? = null,
    val previewBitmap: Bitmap? = null,
    val error: String? = null,
) {
    val orderedSlots: List<PhotoSlot>
        get() = template?.orderedSlots.orEmpty()

    val currentSlot: PhotoSlot?
        get() = orderedSlots.getOrNull(activeSlotIndex)

    val allSlotsCaptured: Boolean
        get() = orderedSlots.isNotEmpty() && orderedSlots.all { capturedPhotos.containsKey(it.id) }
}

sealed interface MainUiEvent {
    data class ShowMessage(val message: String) : MainUiEvent
    data class LaunchDriveResolution(val intentSender: IntentSender) : MainUiEvent
}

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val templates: List<PhotoboothTemplate> = emptyList(),
    val activeTemplate: PhotoboothTemplate? = null,
    val uploadJobs: List<UploadJob> = emptyList(),
    val pendingCount: Int = 0,
    val doneCount: Int = 0,
    val failedCount: Int = 0,
    val isAdminUnlocked: Boolean = false,
    val isDriveAuthorizing: Boolean = false,
    val driveStatusMessage: String? = null,
    val isLoading: Boolean = true,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LensaBoothApp
    private val templateRepo = app.container.templateRepository
    private val queueRepo = app.container.uploadQueueRepository
    private val settingsRepo = app.container.settingsRepository
    private val driveAuthManager = app.container.driveAuthManager

    private val _isAdminUnlocked = MutableStateFlow(false)
    private val _isDriveAuthorizing = MutableStateFlow(false)
    private val _driveStatusMessage = MutableStateFlow<String?>(null)
    private val _session = MutableStateFlow(BoothSessionState())
    val session: StateFlow<BoothSessionState> = _session.asStateFlow()

    private val _events = MutableSharedFlow<MainUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<MainUiEvent> = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        settingsRepo.settings,
        templateRepo.templates,
        queueRepo.jobs,
        _isAdminUnlocked,
        _isDriveAuthorizing,
    ) { settings, templates, jobs, adminUnlocked, driveBusy ->
        val active = templates.firstOrNull { it.id == settings.activeTemplateId } ?: templates.firstOrNull()
        MainUiState(
            settings = settings,
            templates = templates,
            activeTemplate = active,
            uploadJobs = jobs,
            pendingCount = jobs.count { it.status == UploadStatus.PENDING || it.status == UploadStatus.UPLOADING },
            doneCount = jobs.count { it.status == UploadStatus.DONE },
            failedCount = jobs.count { it.status == UploadStatus.FAILED },
            isAdminUnlocked = adminUnlocked,
            isDriveAuthorizing = driveBusy,
            driveStatusMessage = _driveStatusMessage.value,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(),
    )

    init {
        viewModelScope.launch {
            templateRepo.ensureStarterTemplates()
            val settings = settingsRepo.settings.first()
            if (settings.activeTemplateId == null) {
                templateRepo.templates.first().firstOrNull()?.let {
                    settingsRepo.setActiveTemplateId(it.id)
                }
            }
        }
    }

    // ---- Session & Capture ----

    fun startSession(template: PhotoboothTemplate? = uiState.value.activeTemplate) {
        val target = template ?: return emitMessage("Pilih atau upload template terlebih dahulu.")
        val settings = uiState.value.settings
        _session.value.previewBitmap?.takeIf { !it.isRecycled }?.recycle()
        _session.value = BoothSessionState(
            template = target,
            countdownSeconds = settings.countdownSeconds,
            activeSlotIndex = 0,
            selectedFilter = PhotoFilter.NORMAL,
        )
    }

    fun selectTemplateAsActive(templateId: String) {
        viewModelScope.launch {
            settingsRepo.setActiveTemplateId(templateId)
            emitMessage("Template aktif diperbarui.")
        }
    }

    fun setSessionFilter(filter: PhotoFilter) {
        _session.update { it.copy(selectedFilter = filter) }
        if (_session.value.allSlotsCaptured) {
            renderPreviewBitmap()
        }
    }

    fun setSessionCountdown(seconds: Int) {
        _session.update { it.copy(countdownSeconds = seconds) }
    }

    fun onPhotoCaptured(slotId: String, filePath: String, isMirrored: Boolean) {
        _session.update { current ->
            val updatedCaptures = current.capturedPhotos.toMutableMap().apply {
                put(slotId, PhotoCompositor.CapturedSlotPhoto(slotId, filePath, isMirrored))
            }
            val nextIndex = current.orderedSlots.indexOfFirst { !updatedCaptures.containsKey(it.id) }
            current.copy(
                capturedPhotos = updatedCaptures,
                activeSlotIndex = if (nextIndex >= 0) nextIndex else current.orderedSlots.lastIndex.coerceAtLeast(0),
                isCapturing = false,
                lastSavedFile = null,
                lastQueuedJobId = null,
            )
        }
        if (_session.value.allSlotsCaptured) {
            renderPreviewBitmap()
        }
    }

    fun requestRetakeForSlot(slotId: String): Boolean {
        val maxRetakes = uiState.value.settings.maxRetakesPerSlot
        val currentCount = _session.value.retakeCounts[slotId] ?: 0
        if (currentCount >= maxRetakes) {
            emitMessage("Batas ulangi foto tercapai (maks. $maxRetakes×).")
            return false
        }
        val slotIdx = _session.value.orderedSlots.indexOfFirst { it.id == slotId }.coerceAtLeast(0)
        _session.update { s ->
            val nextCounts = s.retakeCounts.toMutableMap().apply { put(slotId, currentCount + 1) }
            val nextPhotos = s.capturedPhotos.toMutableMap().apply { remove(slotId) }
            s.copy(
                capturedPhotos = nextPhotos,
                retakeCounts = nextCounts,
                activeSlotIndex = slotIdx,
                lastSavedFile = null,
                lastQueuedJobId = null,
            )
        }
        return true
    }

    fun renderPreviewBitmap() {
        val snap = _session.value
        val template = snap.template ?: return
        if (snap.capturedPhotos.isEmpty()) return

        viewModelScope.launch {
            val result = PhotoCompositor.compose(
                template = template,
                captures = snap.capturedPhotos,
                filter = snap.selectedFilter,
                maxDimension = 1280,
            )
            result.onSuccess { bmp ->
                _session.update { old ->
                    old.previewBitmap?.takeIf { !it.isRecycled && it !== bmp }?.recycle()
                    old.copy(previewBitmap = bmp, error = null)
                }
            }.onFailure { err ->
                _session.update { it.copy(error = err.localizedMessage) }
                emitMessage("Gagal membuat preview: ${err.localizedMessage}")
            }
        }
    }

    fun finalizeAndExportSession(enqueueDrive: Boolean = uiState.value.settings.autoUploadDrive) {
        val snap = _session.value
        val template = snap.template ?: return
        if (snap.isExporting) return

        viewModelScope.launch {
            _session.update { it.copy(isExporting = true, error = null) }
            val highRes = PhotoCompositor.compose(
                template = template,
                captures = snap.capturedPhotos,
                filter = snap.selectedFilter,
                maxDimension = 2600,
            )
            val bitmap = highRes.getOrElse { err ->
                _session.update { it.copy(isExporting = false, error = err.localizedMessage) }
                emitMessage("Gagal merender hasil akhir: ${err.localizedMessage}")
                return@launch
            }

            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val eventFolder = uiState.value.settings.eventName.ifBlank { "Event" }
            val safeEvent = eventFolder.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val fileName = "LB_${safeEvent}_$stamp.jpg"
            val exportDir = File(app.filesDir, "exports").apply { mkdirs() }
            val exportFile = File(exportDir, fileName)

            val savedFileResult = PhotoCompositor.saveJpeg(bitmap, exportFile, quality = 94)
            bitmap.recycle()

            val finalFile = savedFileResult.getOrElse { err ->
                _session.update { it.copy(isExporting = false, error = err.localizedMessage) }
                emitMessage("Gagal menyimpan file: ${err.localizedMessage}")
                return@launch
            }

            val galleryUri = MediaExportHelper.saveToGallery(app, finalFile, fileName).getOrNull()
            val jobId = UUID.randomUUID().toString()
            val job = UploadJob(
                id = jobId,
                fileName = fileName,
                localFilePath = finalFile.absolutePath,
                templateName = template.name,
                eventFolderName = eventFolder,
                status = UploadStatus.PENDING,
                mediaStoreUri = galleryUri?.toString(),
            )
            queueRepo.enqueueJob(job)

            if (enqueueDrive) {
                DriveUploaderWorker.enqueue(app, jobId)
            }

            _session.update {
                it.copy(
                    isExporting = false,
                    lastSavedFile = finalFile,
                    lastQueuedJobId = jobId,
                )
            }
            emitMessage(
                if (enqueueDrive) "Foto disimpan ke Galeri & dijadwalkan upload ke Google Drive."
                else "Foto disimpan ke Galeri & masuk antrean lokal."
            )
        }
    }

    fun printCurrentResult() {
        val file = _session.value.lastSavedFile ?: return emitMessage("Simpan hasil terlebih dahulu sebelum mencetak.")
        MediaExportHelper.printPhoto(app, file, "YansBooth_${file.nameWithoutExtension}")
            .onFailure { emitMessage("Gagal mencetak: ${it.localizedMessage}") }
    }

    fun shareCurrentResult() {
        val file = _session.value.lastSavedFile ?: return emitMessage("Simpan hasil terlebih dahulu sebelum membagikan.")
        MediaExportHelper.sharePhoto(app, file, uiState.value.settings.eventName)
    }

    // ---- Template Manager ----

    fun importTemplate(
        uri: Uri,
        name: String,
        description: String,
        slots: List<PhotoSlot>,
    ) {
        viewModelScope.launch {
            templateRepo.importTemplateFromUri(uri, name, description, slots)
                .onSuccess { tpl ->
                    settingsRepo.setActiveTemplateId(tpl.id)
                    emitMessage("Template '${tpl.name}' berhasil ditambahkan!")
                }
                .onFailure { err ->
                    emitMessage("Gagal impor template: ${err.localizedMessage}")
                }
        }
    }

    fun updateTemplate(template: PhotoboothTemplate) {
        viewModelScope.launch {
            templateRepo.updateTemplate(template)
                .onSuccess { emitMessage("Konfigurasi slot '${template.name}' disimpan.") }
                .onFailure { emitMessage("Gagal menyimpan template: ${it.localizedMessage}") }
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch {
            templateRepo.deleteTemplate(templateId)
                .onSuccess { emitMessage("Template dihapus.") }
                .onFailure { emitMessage("Gagal menghapus template: ${it.localizedMessage}") }
        }
    }

    fun slotsToJson(slots: List<PhotoSlot>): String = templateRepo.slotsToJson(slots)

    fun parseSlotsJson(json: String): Result<List<PhotoSlot>> = templateRepo.parseSlotsFromJson(json)

    // ---- Queue ----

    fun retryUploadJob(jobId: String) {
        viewModelScope.launch {
            queueRepo.retryJob(jobId)
            DriveUploaderWorker.enqueue(app, jobId)
            emitMessage("Upload dijadwalkan ulang.")
        }
    }

    fun deleteUploadJob(jobId: String) {
        viewModelScope.launch {
            queueRepo.deleteJob(jobId)
        }
    }

    fun clearCompletedJobs() {
        viewModelScope.launch {
            queueRepo.clearCompleted()
            emitMessage("Riwayat upload selesai dibersihkan.")
        }
    }

    // ---- Google Drive OAuth ----

    fun connectGoogleDrive() {
        viewModelScope.launch {
            _isDriveAuthorizing.value = true
            _driveStatusMessage.value = null
            when (val outcome = driveAuthManager.authorizeDriveFileScope()) {
                is DriveAuthOutcome.Authorized -> {
                    val accountLabel = outcome.accountHint ?: "Akun Google Terhubung"
                    settingsRepo.saveDriveAccount(accountLabel, accountLabel.substringBefore("@"))
                    _driveStatusMessage.value = "Terhubung: $accountLabel"
                    emitMessage("Google Drive berhasil terhubung!")
                }
                is DriveAuthOutcome.NeedsResolution -> {
                    _events.tryEmit(MainUiEvent.LaunchDriveResolution(outcome.intentSender))
                }
                is DriveAuthOutcome.Failed -> {
                    _driveStatusMessage.value = outcome.message
                    emitMessage(outcome.message)
                }
            }
            _isDriveAuthorizing.value = false
        }
    }

    fun handleDriveResolutionResult(activity: android.app.Activity, data: Intent?) {
        viewModelScope.launch {
            when (val outcome = driveAuthManager.handleAuthorizationResultIntent(activity, data)) {
                is DriveAuthOutcome.Authorized -> {
                    val accountLabel = outcome.accountHint ?: "Akun Google Terhubung"
                    settingsRepo.saveDriveAccount(accountLabel, accountLabel.substringBefore("@"))
                    _driveStatusMessage.value = "Terhubung: $accountLabel"
                    emitMessage("Google Drive siap sinkronisasi otomatis!")
                }
                is DriveAuthOutcome.Failed -> {
                    _driveStatusMessage.value = outcome.message
                    emitMessage(outcome.message)
                }
                is DriveAuthOutcome.NeedsResolution -> Unit
            }
        }
    }

    fun disconnectGoogleDrive() {
        viewModelScope.launch {
            driveAuthManager.clearSession()
            settingsRepo.saveDriveAccount(null, null)
            _driveStatusMessage.value = null
            emitMessage("Koneksi Google Drive diputus.")
        }
    }

    // ---- Admin Settings & PIN ----

    fun setupAdminPin(pin: String) {
        viewModelScope.launch {
            settingsRepo.setAdminPin(pin)
            _isAdminUnlocked.value = true
            emitMessage("PIN Admin berhasil disimpan.")
        }
    }

    suspend fun verifyAdminPin(pin: String): Boolean {
        val ok = settingsRepo.verifyAdminPin(pin)
        if (ok) _isAdminUnlocked.value = true
        return ok
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
    }

    fun updateEventName(name: String) = viewModelScope.launch { settingsRepo.updateEventName(name) }
    fun setCountdownSeconds(seconds: Int) = viewModelScope.launch { settingsRepo.setCountdownSeconds(seconds) }
    fun setMaxRetakesPerSlot(maxRetakes: Int) = viewModelScope.launch { settingsRepo.setMaxRetakesPerSlot(maxRetakes) }
    fun setAutoUploadDrive(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoUploadDrive(enabled) }
    fun setMirrorFrontCamera(enabled: Boolean) = viewModelScope.launch { settingsRepo.setMirrorFrontCamera(enabled) }
    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { settingsRepo.setDarkTheme(enabled) }
    fun setKioskModeEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setKioskModeEnabled(enabled)
        emitMessage(if (enabled) "Mode Kiosk aktif — navigasi terkunci." else "Mode Kiosk dinonaktifkan.")
    }

    private fun emitMessage(message: String) {
        _events.tryEmit(MainUiEvent.ShowMessage(message))
    }

    override fun onCleared() {
        _session.value.previewBitmap?.takeIf { !it.isRecycled }?.recycle()
        super.onCleared()
    }
}
