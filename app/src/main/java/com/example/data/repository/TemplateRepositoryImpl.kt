package com.example.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.local.StarterTemplateGenerator
import com.example.data.local.dao.TemplateDao
import com.example.data.local.entity.TemplateEntity
import com.example.domain.model.PhotoSlot
import com.example.domain.model.PhotoboothTemplate
import com.example.domain.repository.TemplateRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class TemplateRepositoryImpl(
    private val context: Context,
    private val templateDao: TemplateDao,
    private val moshi: Moshi,
) : TemplateRepository {

    private val slotListType = Types.newParameterizedType(List::class.java, PhotoSlot::class.java)
    private val slotAdapter = moshi.adapter<List<PhotoSlot>>(slotListType).indent("  ")

    private val templatesDir: File
        get() = File(context.filesDir, "templates").apply { mkdirs() }

    override val templates: Flow<List<PhotoboothTemplate>> =
        templateDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun ensureStarterTemplates() = withContext(Dispatchers.IO) {
        if (templateDao.count() > 0) return@withContext
        val seeds = StarterTemplateGenerator.generateAll(context)
        val now = System.currentTimeMillis()
        seeds.forEachIndexed { index, seed ->
            templateDao.upsert(
                TemplateEntity(
                    id = seed.id,
                    name = seed.name,
                    description = seed.description,
                    imagePath = seed.file.absolutePath,
                    canvasWidth = seed.width,
                    canvasHeight = seed.height,
                    slotsJson = slotsToJson(seed.slots),
                    isBuiltIn = true,
                    createdAt = now - index * 1000L,
                )
            )
        }
    }

    override suspend fun getTemplateById(id: String): PhotoboothTemplate? = withContext(Dispatchers.IO) {
        templateDao.getById(id)?.toDomain()
    }

    override suspend fun importTemplateFromUri(
        uri: Uri,
        name: String,
        description: String,
        slots: List<PhotoSlot>,
    ): Result<PhotoboothTemplate> = withContext(Dispatchers.IO) {
        runCatching {
            require(name.isNotBlank()) { "Nama template tidak boleh kosong." }
            require(slots.isNotEmpty()) { "Minimal harus ada 1 slot foto." }

            val id = "tpl_${UUID.randomUUID().toString().take(8)}"
            val targetFile = File(templatesDir, "$id.png")
            // Ensure resolved path stays strictly inside templatesDir
            val canonicalDir = templatesDir.canonicalFile
            val canonicalTarget = targetFile.canonicalFile
            require(canonicalTarget.path.startsWith(canonicalDir.path + File.separator)) {
                "Lokasi file template tidak valid."
            }

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(canonicalTarget).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Tidak dapat membaca file template yang dipilih.")

            // Decode bounds only first to validate PNG/image dimensions safely
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(canonicalTarget.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                canonicalTarget.delete()
                error("File bukan gambar PNG/bitmap yang valid.")
            }

            val entity = TemplateEntity(
                id = id,
                name = name.trim(),
                description = description.trim().ifBlank { "Template kustom (${bounds.outWidth}×${bounds.outHeight} px)" },
                imagePath = canonicalTarget.absolutePath,
                canvasWidth = bounds.outWidth,
                canvasHeight = bounds.outHeight,
                slotsJson = slotsToJson(slots.sortedBy { it.captureOrder }),
                isBuiltIn = false,
                createdAt = System.currentTimeMillis(),
            )
            templateDao.upsert(entity)
            entity.toDomain()
        }
    }

    override suspend fun updateTemplate(template: PhotoboothTemplate): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(template.name.isNotBlank()) { "Nama template wajib diisi." }
            require(template.slots.isNotEmpty()) { "Minimal 1 slot foto wajib dikonfigurasi." }
            templateDao.upsert(
                TemplateEntity(
                    id = template.id,
                    name = template.name.trim(),
                    description = template.description.trim(),
                    imagePath = template.imagePath,
                    canvasWidth = template.canvasWidth,
                    canvasHeight = template.canvasHeight,
                    slotsJson = slotsToJson(template.slots.sortedBy { it.captureOrder }),
                    isBuiltIn = template.isBuiltIn,
                    createdAt = template.createdAt,
                )
            )
        }
    }

    override suspend fun deleteTemplate(templateId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = templateDao.getById(templateId) ?: return@runCatching
            templateDao.deleteById(templateId)
            val file = File(existing.imagePath)
            val canonicalDir = templatesDir.canonicalFile
            if (file.exists() && file.canonicalFile.path.startsWith(canonicalDir.path + File.separator)) {
                file.delete()
            }
        }
    }

    override fun slotsToJson(slots: List<PhotoSlot>): String = slotAdapter.toJson(slots)

    override fun parseSlotsFromJson(json: String): Result<List<PhotoSlot>> = runCatching {
        val parsed = slotAdapter.fromJson(json) ?: error("Format JSON slot tidak valid.")
        require(parsed.isNotEmpty()) { "Daftar slot tidak boleh kosong." }
        parsed.forEachIndexed { idx, slot ->
            require(slot.width > 0f && slot.height > 0f) {
                "Slot #${idx + 1} harus memiliki lebar & tinggi > 0."
            }
            require(slot.captureOrder >= 1) {
                "Slot #${idx + 1} captureOrder minimal 1."
            }
        }
        parsed.sortedBy { it.captureOrder }
    }

    private fun TemplateEntity.toDomain(): PhotoboothTemplate {
        val parsedSlots = runCatching { slotAdapter.fromJson(slotsJson).orEmpty() }.getOrDefault(emptyList())
        return PhotoboothTemplate(
            id = id,
            name = name,
            description = description,
            imagePath = imagePath,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            slots = parsedSlots,
            isBuiltIn = isBuiltIn,
            createdAt = createdAt,
        )
    }
}
