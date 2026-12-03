package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.LimitItApplication
import com.example.MainActivity
import com.example.R
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

/**
 * Persistent foreground service keeping LimitIt's protection status and
 * live Focus Mode countdown visible in the notification shade.
 */
class BlockerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val initialNotification = buildNotification("LimitIt Guard Active", "Monitoring distracting apps")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        observeStatusUpdates()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun observeStatusUpdates() {
        val app = applicationContext as? LimitItApplication ?: return
        val repo = app.repository
        val tickerFlow = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(1000L)
            }
        }

        serviceScope.launch {
            combine(repo.preferencesFlow, repo.limitedAppsFlow, tickerFlow) { prefs, apps, nowMs ->
                val enabledCount = apps.count { it.isEnabled }
                val remainingMs = (prefs.focusEndTimestampMs - nowMs).coerceAtLeast(0L)
                when {
                    remainingMs > 0L -> {
                        val totalSec = remainingMs / 1000L
                        val min = totalSec / 60L
                        val sec = totalSec % 60L
                        val formatted = String.format(Locale.US, "%02d:%02d", min, sec)
                        "Focus Mode Active • $formatted left" to
                            "Blocking $enabledCount selected apps until timer ends"
                    }
                    prefs.blockingEnabled -> {
                        "LimitIt Guard Active" to
                            if (enabledCount > 0) {
                                "Protecting you from $enabledCount selected apps"
                            } else {
                                "Select apps in LimitIt to start limiting"
                            }
                    }
                    else -> {
                        "LimitIt Paused" to "Protection is currently turned off"
                    }
                }
            }.collect { (title, body) ->
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.notify(NOTIFICATION_ID, buildNotification(title, body))
            }
        }
    }

    private fun buildNotification(title: String, content: String): Notification {
        val launchIntent =
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        val pendingIntent =
            PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
                .apply {
                    description = getString(R.string.notification_channel_desc)
                    setShowBadge(false)
                }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "limitit_guard_channel"
        private const val NOTIFICATION_ID = 1042

        fun start(context: Context) {
            val intent = Intent(context, BlockerForegroundService::class.java)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }
    }
}
