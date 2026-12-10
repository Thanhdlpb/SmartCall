package com.example.di

import android.content.Context
import com.example.BuildConfig
import com.example.core.ai.SecurityAssistantRepository
import com.example.core.data.repository.SscmRepository
import com.example.core.database.SscmDatabase
import com.example.core.domain.engine.SmartSpamDetectionEngine
import com.example.core.network.ConfigurableRemoteProvider
import com.example.core.security.BackupManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: SscmDatabase by lazy {
        SscmDatabase.create(appContext)
    }

    val detectionEngine: SmartSpamDetectionEngine by lazy {
        SmartSpamDetectionEngine()
    }

    val remoteProvider: ConfigurableRemoteProvider by lazy {
        ConfigurableRemoteProvider(
            isOnlineAndConsented = {
                val settings = database.appSettingsDao().getSettings()
                val enabled = settings != null && settings.privacyConsentGiven && settings.onlineLookupEnabled
                enabled to (settings?.customProviderUrl.orEmpty())
            },
            isDebug = BuildConfig.DEBUG
        )
    }

    val repository: SscmRepository by lazy {
        SscmRepository(
            database = database,
            detectionEngine = detectionEngine,
            reputationProvider = remoteProvider,
            communityReportProvider = remoteProvider,
            syncProvider = remoteProvider
        )
    }

    val backupManager: BackupManager by lazy {
        BackupManager(database)
    }

    val aiAssistantRepository: SecurityAssistantRepository by lazy {
        SecurityAssistantRepository()
    }
}
