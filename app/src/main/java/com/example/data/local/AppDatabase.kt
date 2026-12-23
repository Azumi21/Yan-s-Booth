package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.TemplateDao
import com.example.data.local.dao.UploadJobDao
import com.example.data.local.entity.TemplateEntity
import com.example.data.local.entity.UploadJobEntity

@Database(
    entities = [TemplateEntity::class, UploadJobEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun templateDao(): TemplateDao
    abstract fun uploadJobDao(): UploadJobDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lensabooth.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
