package com.example

import android.app.Application
import android.content.Context
import com.example.core.common.LocaleHelper
import com.example.core.synchronization.SpamSyncWorker
import com.example.core.telephony.NotificationHelper
import com.example.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SscmApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        LocaleHelper.applyAppLocale(this, LocaleHelper.getPersistedLanguage(this))
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        SpamSyncWorker.schedulePeriodic(this)
        appScope.launch {
            container.repository.ensureSeeded()
        }
        // NOTE: Firebase App Check is intentionally NOT initialized here.
        // It is wired in MainActivity.onCreate() with the launch Intent so debug tokens work.
    }
}
