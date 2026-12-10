package com.example.core.telephony

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.example.R
import com.example.core.common.LocaleHelper

data class SamsungCompatibilityStatus(
    val isSamsungDevice: Boolean,
    val manufacturer: String,
    val model: String,
    val androidVersion: Int,
    val oneUiHint: String,
    val isCallScreeningRoleAvailable: Boolean,
    val isCallScreeningRoleHeld: Boolean,
    val isIgnoringBatteryOptimizations: Boolean
)

/**
 * Uses official Android APIs to inspect Samsung Galaxy / One UI compatibility,
 * Call Screening role acquisition (RoleManager.ROLE_CALL_SCREENING), and
 * battery optimization / settings deep links.
 */
object SamsungDeviceCompatibilityHelper {

    fun inspectStatus(context: Context): SamsungCompatibilityStatus {
        val localized = LocaleHelper.wrapContext(context)
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val isSamsung = manufacturer.equals("samsung", ignoreCase = true)
        val roleManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java)
        } else null

        val roleAvailable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && roleManager != null) {
            roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)
        } else false

        val roleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && roleManager != null) {
            roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        } else false

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true

        val oneUiHint = when {
            !isSamsung -> localized.getString(R.string.one_ui_standard_android, Build.VERSION.RELEASE ?: "")
            Build.VERSION.SDK_INT >= 36 -> "One UI 8.x / Android 16"
            Build.VERSION.SDK_INT == 35 -> "One UI 7.x / Android 15"
            Build.VERSION.SDK_INT == 34 -> "One UI 6.x / Android 14"
            Build.VERSION.SDK_INT >= 31 -> "One UI 4.x–5.x"
            else -> "One UI"
        }

        return SamsungCompatibilityStatus(
            isSamsungDevice = isSamsung,
            manufacturer = manufacturer.ifBlank { "Android" },
            model = Build.MODEL.orEmpty(),
            androidVersion = Build.VERSION.SDK_INT,
            oneUiHint = oneUiHint,
            isCallScreeningRoleAvailable = roleAvailable,
            isCallScreeningRoleHeld = roleHeld,
            isIgnoringBatteryOptimizations = ignoringBattery
        )
    }

    fun createCallScreeningRoleIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            }
        }
        return Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
    }

    fun createAppDetailsSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createBatteryOptimizationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createDefaultAppsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
