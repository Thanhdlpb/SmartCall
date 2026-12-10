package com.example.core.telephony

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.common.LocaleHelper
import com.example.core.common.LocalizedLabels
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.ScreeningAction
import com.example.core.domain.model.ScreeningDecision

object NotificationHelper {
    private const val CHANNEL_BLOCKED = "sscm_blocked_calls"
    private const val CHANNEL_WARNINGS = "sscm_spam_alerts"

    fun ensureChannels(context: Context) {
        val localized = LocaleHelper.wrapContext(context)
        val manager = localized.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val blockedChannel = NotificationChannel(
            CHANNEL_BLOCKED,
            localized.getString(R.string.channel_blocked_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = localized.getString(R.string.channel_blocked_desc)
        }
        val warnChannel = NotificationChannel(
            CHANNEL_WARNINGS,
            localized.getString(R.string.channel_warn_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localized.getString(R.string.channel_warn_desc)
        }
        manager.createNotificationChannel(blockedChannel)
        manager.createNotificationChannel(warnChannel)
    }

    fun categoryLabelRes(category: CallerCategory): Int = when (category) {
        CallerCategory.SAFE -> R.string.cat_safe
        CallerCategory.UNKNOWN -> R.string.cat_unknown
        CallerCategory.SUSPECTED_SPAM -> R.string.cat_suspected_spam
        CallerCategory.TELEMARKETING -> R.string.cat_telemarketing
        CallerCategory.SCAM -> R.string.cat_scam
        CallerCategory.CONFIRMED_SPAM -> R.string.cat_confirmed_spam
        CallerCategory.USER_BLOCKED -> R.string.cat_user_blocked
    }

    fun postScreeningNotification(
        context: Context,
        rawNumber: String?,
        decision: ScreeningDecision
    ) {
        if (!decision.shouldNotify) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val localized = LocaleHelper.wrapContext(context)
        ensureChannels(localized)
        val isBlocked = decision.action == ScreeningAction.BLOCKED_REJECTED ||
            decision.action == ScreeningAction.BLOCKED_SILENT
        val channelId = if (isBlocked) CHANNEL_BLOCKED else CHANNEL_WARNINGS

        val displayNum = rawNumber?.takeIf { it.isNotBlank() }
            ?: LocalizedLabels.formatPhoneDisplay(localized, decision.classification.normalizedNumber)
        val title = if (isBlocked) {
            localized.getString(R.string.notif_blocked_title, displayNum)
        } else {
            localized.getString(R.string.notif_warn_title, displayNum)
        }
        val catLabel = localized.getString(categoryLabelRes(decision.classification.category))
        val body = localized.getString(
            R.string.notif_body_format,
            catLabel,
            (decision.classification.confidenceScore * 100).toInt(),
            LocalizedLabels.formatDataSource(localized, decision.classification.dataSource)
        )

        val intent = Intent(localized, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            localized,
            displayNum.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(localized, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (isBlocked) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(localized)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        }
    }
}
