package com.example.core.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.synchronization.SpamSyncWorker

/**
 * Re-schedules periodic local database maintenance after device reboot.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            SpamSyncWorker.schedulePeriodic(context.applicationContext)
        }
    }
}
