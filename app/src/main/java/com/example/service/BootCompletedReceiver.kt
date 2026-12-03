package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Restarts BlockerForegroundService automatically after device reboot or app update
 * so app limits, schedules, and Focus Mode remain enforced.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
                action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            BlockerForegroundService.start(context.applicationContext)
        }
    }
}
