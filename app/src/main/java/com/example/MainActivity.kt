package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.core.common.LocaleHelper
import com.example.core.security.configureAppCheck
import com.example.feature.navigation.SscmAppShell
import com.example.feature.viewmodel.AiChatViewModel
import com.example.feature.viewmodel.SscmViewModel

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        // STEP 2: Ensure app locale is synchronized and enable Edge-to-Edge.
        LocaleHelper.applyAppLocale(this, LocaleHelper.getPersistedLanguage(this))
        enableEdgeToEdge()

        val container = (application as SscmApplication).container
        val sscmViewModel = ViewModelProvider(
            this,
            SscmViewModel.Factory(applicationContext, container.repository, container.backupManager)
        )[SscmViewModel::class.java]
        val aiChatViewModel = ViewModelProvider(
            this,
            AiChatViewModel.Factory(applicationContext, container.aiAssistantRepository)
        )[AiChatViewModel::class.java]

        setContent {
            SscmAppShell(
                sscmViewModel = sscmViewModel,
                aiChatViewModel = aiChatViewModel
            )
        }
    }
}
