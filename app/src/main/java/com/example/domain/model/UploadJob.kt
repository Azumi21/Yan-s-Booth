package com.example.domain.model

enum class UploadStatus(val label: String) {
    PENDING("Pending"),
    UPLOADING("Uploading"),
    DONE("Done"),
    FAILED("Failed"),
}

data class UploadJob(
    val id: String,
    val fileName: String,
    val localFilePath: String,
    val templateName: String,
    val eventFolderName: String,
    val status: UploadStatus,
    val mediaStoreUri: String? = null,
    val driveFileId: String? = null,
    val driveShareUrl: String? = null,
    val errorMessage: String? = null,
    val attempts: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
