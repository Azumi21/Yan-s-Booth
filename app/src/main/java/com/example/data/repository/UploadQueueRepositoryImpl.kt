package com.example.data.repository

import com.example.data.local.dao.UploadJobDao
import com.example.data.local.entity.UploadJobEntity
import com.example.domain.model.UploadJob
import com.example.domain.model.UploadStatus
import com.example.domain.repository.UploadQueueRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UploadQueueRepositoryImpl(
    private val dao: UploadJobDao,
) : UploadQueueRepository {

    override val jobs: Flow<List<UploadJob>> = dao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    override suspend fun getJobById(id: String): UploadJob? = dao.getById(id)?.toDomain()

    override suspend fun enqueueJob(job: UploadJob) {
        dao.upsert(job.toEntity())
    }

    override suspend fun updateStatus(
        id: String,
        status: UploadStatus,
        errorMessage: String?,
        driveFileId: String?,
        driveShareUrl: String?,
        incrementAttempt: Boolean,
    ) {
        dao.updateStatus(
            id = id,
            status = status.name,
            errorMessage = errorMessage,
            driveFileId = driveFileId,
            driveShareUrl = driveShareUrl,
            attemptDelta = if (incrementAttempt) 1 else 0,
            updatedAt = System.currentTimeMillis(),
        )
    }

    override suspend fun retryJob(id: String) {
        dao.updateStatus(
            id = id,
            status = UploadStatus.PENDING.name,
            errorMessage = null,
            driveFileId = null,
            driveShareUrl = null,
            attemptDelta = 0,
            updatedAt = System.currentTimeMillis(),
        )
    }

    override suspend fun deleteJob(id: String) {
        dao.deleteById(id)
    }

    override suspend fun clearCompleted() {
        dao.deleteCompleted()
    }

    private fun UploadJobEntity.toDomain() = UploadJob(
        id = id,
        fileName = fileName,
        localFilePath = localFilePath,
        templateName = templateName,
        eventFolderName = eventFolderName,
        status = runCatching { UploadStatus.valueOf(status) }.getOrDefault(UploadStatus.PENDING),
        mediaStoreUri = mediaStoreUri,
        driveFileId = driveFileId,
        driveShareUrl = driveShareUrl,
        errorMessage = errorMessage,
        attempts = attempts,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun UploadJob.toEntity() = UploadJobEntity(
        id = id,
        fileName = fileName,
        localFilePath = localFilePath,
        templateName = templateName,
        eventFolderName = eventFolderName,
        status = status.name,
        mediaStoreUri = mediaStoreUri,
        driveFileId = driveFileId,
        driveShareUrl = driveShareUrl,
        errorMessage = errorMessage,
        attempts = attempts,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
