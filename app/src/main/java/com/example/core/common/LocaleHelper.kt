package com.example.core.common

import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

object LocaleHelper {
    private const val PREFS_NAME = "sscm_locale_prefs"
    private const val KEY_LANGUAGE_CODE = "language_code"
    const val LANG_VI = "vi"
    const val LANG_EN = "en"

    fun getPersistedLanguage(context: Context): String {
        val target = context.applicationContext ?: context
        val prefs = target.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE_CODE, LANG_VI) ?: LANG_VI
    }

    fun persistLanguage(context: Context, languageCode: String) {
        val normalized = if (languageCode == LANG_EN) LANG_EN else LANG_VI
        val target = context.applicationContext ?: context
        val prefs = target.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE_CODE, normalized).commit()
    }

    fun toLocale(languageCode: String): Locale {
        return if (languageCode == LANG_EN) {
            Locale.forLanguageTag("en-US")
        } else {
            Locale.forLanguageTag("vi-VN")
        }
    }

    fun wrapContext(context: Context, languageCode: String = getPersistedLanguage(context)): Context {
        val locale = toLocale(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        config.setLocales(LocaleList(locale))
        return context.createConfigurationContext(config)
    }

    /**
     * Wraps a UI/Activity Context so Compose LocalContext retains the base ContextWrapper chain
     * (preserving ActivityResultRegistryOwner & OnBackPressedDispatcherOwner) while resolving
     * resources in the active app language.
     */
    fun wrapUiContext(baseContext: Context, languageCode: String = getPersistedLanguage(baseContext)): Context {
        val configContext = wrapContext(baseContext, languageCode)
        return object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = configContext.resources
            override fun getAssets(): AssetManager = configContext.assets
            override fun createConfigurationContext(overrideConfiguration: Configuration): Context =
                configContext.createConfigurationContext(overrideConfiguration)
        }
    }

    @Suppress("DEPRECATION")
    fun applyAppLocale(context: Context, languageCode: String) {
        val normalized = if (languageCode == LANG_EN) LANG_EN else LANG_VI
        persistLanguage(context, normalized)
        val locale = toLocale(normalized)
        Locale.setDefault(locale)

        val res = context.resources
        val config = Configuration(res.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        config.setLocales(LocaleList(locale))
        res.updateConfiguration(config, res.displayMetrics)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val lm = context.getSystemService(LocaleManager::class.java)
                lm?.applicationLocales = LocaleList.forLanguageTags(
                    if (normalized == LANG_EN) "en" else "vi-VN"
                )
            }
        }
    }
}
