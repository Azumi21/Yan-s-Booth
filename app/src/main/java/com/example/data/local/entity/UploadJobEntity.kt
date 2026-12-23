package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "upload_jobs")
data class UploadJobEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val localFilePath: String,
    val templateName: String,
    val eventFolderName: String,
    val status: String,
    val mediaStoreUri: String?,
    val driveFileId: String?,
    val driveShareUrl: String?,
    val errorMessage: String?,
    val attempts: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
