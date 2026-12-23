package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.UploadJobEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UploadJobDao {
    @Query("SELECT * FROM upload_jobs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<UploadJobEntity>>

    @Query("SELECT * FROM upload_jobs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UploadJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UploadJobEntity)

    @Query(
        """
        UPDATE upload_jobs
        SET status = :status,
            errorMessage = :errorMessage,
            driveFileId = COALESCE(:driveFileId, driveFileId),
            driveShareUrl = COALESCE(:driveShareUrl, driveShareUrl),
            attempts = attempts + :attemptDelta,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateStatus(
        id: String,
        status: String,
        errorMessage: String?,
        driveFileId: String?,
        driveShareUrl: String?,
        attemptDelta: Int,
        updatedAt: Long,
    )

    @Query("DELETE FROM upload_jobs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM upload_jobs WHERE status = 'DONE'")
    suspend fun deleteCompleted()
}
