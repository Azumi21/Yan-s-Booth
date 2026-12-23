package com.example.data.remote

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.LensaBoothApp
import com.example.domain.model.UploadStatus
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager worker that uploads finalized photobooth composites to
 * Google Drive folder `Photobooth_Results/<Event_Name>` with retry backoff and
 * clear quota/network/auth error reporting.
 */
class DriveUploaderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val jobId = inputData.getString(KEY_JOB_ID) ?: return Result.failure()
        val app = applicationContext as LensaBoothApp
        val queueRepo = app.container.uploadQueueRepository
        val settingsRepo = app.container.settingsRepository
        val authManager = app.container.driveAuthManager
        val driveApi = app.container.driveApiService

        val job = queueRepo.getJobById(jobId) ?: return Result.failure()
        val localFile = File(job.localFilePath)
        if (!localFile.exists()) {
            queueRepo.updateStatus(
                id = jobId,
                status = UploadStatus.FAILED,
                errorMessage = "File lokal tidak ditemukan.",
                incrementAttempt = true,
            )
            return Result.failure()
        }

        queueRepo.updateStatus(
            id = jobId,
            status = UploadStatus.UPLOADING,
            errorMessage = null,
            incrementAttempt = true,
        )

        val token = authManager.getCachedAccessToken() ?: when (val auth = authManager.authorizeDriveFileScope()) {
            is DriveAuthOutcome.Authorized -> auth.accessToken
            is DriveAuthOutcome.NeedsResolution -> {
                queueRepo.updateStatus(
                    id = jobId,
                    status = UploadStatus.FAILED,
                    errorMessage = "Izin OAuth Google Drive diperlukan. Buka Admin → Hubungkan Drive.",
                )
                return Result.failure()
            }
            is DriveAuthOutcome.Failed -> {
                queueRepo.updateStatus(
                    id = jobId,
                    status = UploadStatus.FAILED,
                    errorMessage = auth.message,
                )
                return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
            }
        }

        val bearer = "Bearer $token"

        return try {
            val settings = settingsRepo.settings.first()
            val rootFolderId = ensureFolder(
                driveApi = driveApi,
                bearer = bearer,
                name = DriveAuthManager.ROOT_FOLDER_NAME,
                parentId = null,
                cachedId = settings.driveRootFolderId,
            )
            val eventFolderId = ensureFolder(
                driveApi = driveApi,
                bearer = bearer,
                name = job.eventFolderName.ifBlank { settings.eventName },
                parentId = rootFolderId,
                cachedId = if (job.eventFolderName == settings.eventName) settings.driveEventFolderId else null,
            )
            settingsRepo.saveDriveFolders(rootFolderId, eventFolderId)

            val metadataJson = JSONObject().apply {
                put("name", job.fileName)
                put("parents", org.json.JSONArray().put(eventFolderId))
            }.toString()

            val metadataPart = metadataJson.toRequestBody("application/json; charset=UTF-8".toMediaType())
            val mediaPart = MultipartBody.Part.createFormData(
                name = "file",
                filename = job.fileName,
                body = localFile.asRequestBody("image/jpeg".toMediaType()),
            )

            val response = driveApi.uploadMultipart(bearer, metadataPart, mediaPart)
            if (!response.isSuccessful) {
                return handleHttpFailure(response.code(), jobId)
            }

            val uploaded = response.body() ?: run {
                queueRepo.updateStatus(jobId, UploadStatus.FAILED, "Respons Drive kosong.")
                return Result.retry()
            }

            // Best-effort public read permission so guests scanning QR code can view/download
            runCatching { driveApi.createPermission(bearer, uploaded.id) }

            val shareUrl = uploaded.webViewLink
                ?: uploaded.webContentLink
                ?: "https://drive.google.com/file/d/${uploaded.id}/view"

            queueRepo.updateStatus(
                id = jobId,
                status = UploadStatus.DONE,
                errorMessage = null,
                driveFileId = uploaded.id,
                driveShareUrl = shareUrl,
            )
            Result.success()
        } catch (io: IOException) {
            val isFinal = runAttemptCount >= MAX_RETRIES
            queueRepo.updateStatus(
                id = jobId,
                status = if (isFinal) UploadStatus.FAILED else UploadStatus.PENDING,
                errorMessage = "Gangguan jaringan. ${if (isFinal) "Coba ulang manual." else "Menjadwalkan retry otomatis."}",
            )
            if (isFinal) Result.failure() else Result.retry()
        } catch (e: Exception) {
            queueRepo.updateStatus(
                id = jobId,
                status = UploadStatus.FAILED,
                errorMessage = e.localizedMessage ?: "Gagal upload ke Google Drive.",
            )
            Result.failure()
        }
    }

    private suspend fun ensureFolder(
        driveApi: DriveApiService,
        bearer: String,
        name: String,
        parentId: String?,
        cachedId: String?,
    ): String {
        if (!cachedId.isNullOrBlank()) return cachedId

        val escapedName = name.replace("'", "\\'")
        val query = buildString {
            append("mimeType = 'application/vnd.google-apps.folder' and trashed = false and name = '$escapedName'")
            if (!parentId.isNullOrBlank()) append(" and '$parentId' in parents")
        }

        val searchResp = driveApi.searchFiles(bearer, query)
        if (searchResp.isSuccessful) {
            val found = searchResp.body()?.files?.firstOrNull()
            if (found != null) return found.id
        }

        val createResp = driveApi.createFolder(
            bearerToken = bearer,
            body = CreateFolderRequest(
                name = name,
                parents = parentId?.let { listOf(it) },
            ),
        )
        if (!createResp.isSuccessful) {
            error("Gagal membuat folder Drive '$name' (HTTP ${createResp.code()}).")
        }
        return createResp.body()?.id ?: error("ID folder Drive tidak tersedia.")
    }

    private suspend fun handleHttpFailure(code: Int, jobId: String): Result {
        val queueRepo = (applicationContext as LensaBoothApp).container.uploadQueueRepository
        val authManager = (applicationContext as LensaBoothApp).container.driveAuthManager
        return when (code) {
            401 -> {
                authManager.clearSession()
                queueRepo.updateStatus(
                    jobId,
                    UploadStatus.FAILED,
                    "Sesi OAuth kedaluwarsa (401). Hubungkan ulang Google Drive di Admin.",
                )
                Result.failure()
            }
            403 -> {
                queueRepo.updateStatus(
                    jobId,
                    UploadStatus.FAILED,
                    "Akses/Kuota Drive ditolak (403). Periksa penyimpanan Drive & scope drive.file.",
                )
                Result.failure()
            }
            429, in 500..599 -> {
                val retry = runAttemptCount < MAX_RETRIES
                queueRepo.updateStatus(
                    jobId,
                    if (retry) UploadStatus.PENDING else UploadStatus.FAILED,
                    if (code == 429) "Rate limit Drive (429). Retry otomatis..." else "Server Drive sibuk ($code).",
                )
                if (retry) Result.retry() else Result.failure()
            }
            else -> {
                queueRepo.updateStatus(jobId, UploadStatus.FAILED, "Upload gagal (HTTP $code).")
                Result.failure()
            }
        }
    }

    companion object {
        const val KEY_JOB_ID = "job_id"
        private const val MAX_RETRIES = 3

        fun enqueue(context: Context, jobId: String) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<DriveUploaderWorker>()
                .setInputData(workDataOf(KEY_JOB_ID to jobId))
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "drive_upload_$jobId",
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
