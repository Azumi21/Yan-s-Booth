package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.DriveApiService
import com.example.data.remote.DriveAuthManager
import com.example.data.repository.SettingsRepositoryImpl
import com.example.data.repository.TemplateRepositoryImpl
import com.example.data.repository.UploadQueueRepositoryImpl
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.TemplateRepository
import com.example.domain.repository.UploadQueueRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class AppContainer(application: Application) {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val database: AppDatabase = AppDatabase.getInstance(application)
    private val settingsDataStore: SettingsDataStore = SettingsDataStore(application)

    val templateRepository: TemplateRepository = TemplateRepositoryImpl(
        context = application,
        templateDao = database.templateDao(),
        moshi = moshi,
    )

    val uploadQueueRepository: UploadQueueRepository = UploadQueueRepositoryImpl(
        dao = database.uploadJobDao(),
    )

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(
        dataStore = settingsDataStore,
    )

    val driveAuthManager: DriveAuthManager = DriveAuthManager(application)
    val driveApiService: DriveApiService = DriveApiService.create()
}

class LensaBoothApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
