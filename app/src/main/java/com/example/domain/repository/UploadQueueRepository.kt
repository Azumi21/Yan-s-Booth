package com.example.domain.repository

import com.example.domain.model.UploadJob
import com.example.domain.model.UploadStatus
import kotlinx.coroutines.flow.Flow

interface UploadQueueRepository {
    val jobs: Flow<List<UploadJob>>
    suspend fun getJobById(id: String): UploadJob?
    suspend fun enqueueJob(job: UploadJob)
    suspend fun updateStatus(
        id: String,
        status: UploadStatus,
        errorMessage: String? = null,
        driveFileId: String? = null,
        driveShareUrl: String? = null,
        incrementAttempt: Boolean = false,
    )
    suspend fun retryJob(id: String)
    suspend fun deleteJob(id: String)
    suspend fun clearCompleted()
}
