package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val imagePath: String,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val slotsJson: String,
    val isBuiltIn: Boolean,
    val createdAt: Long,
)
