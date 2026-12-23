package com.example.domain.repository

import android.net.Uri
import com.example.domain.model.PhotoSlot
import com.example.domain.model.PhotoboothTemplate
import kotlinx.coroutines.flow.Flow

interface TemplateRepository {
    val templates: Flow<List<PhotoboothTemplate>>
    suspend fun ensureStarterTemplates()
    suspend fun getTemplateById(id: String): PhotoboothTemplate?
    suspend fun importTemplateFromUri(
        uri: Uri,
        name: String,
        description: String,
        slots: List<PhotoSlot>,
    ): Result<PhotoboothTemplate>
    suspend fun updateTemplate(template: PhotoboothTemplate): Result<Unit>
    suspend fun deleteTemplate(templateId: String): Result<Unit>
    fun slotsToJson(slots: List<PhotoSlot>): String
    fun parseSlotsFromJson(json: String): Result<List<PhotoSlot>>
}
