package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.example.LimitItApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * AccessibilityService that detects foreground app switches via TYPE_WINDOW_STATE_CHANGED.
 * Whenever a user opens a limited app that has exceeded its daily quota, is inside a blocked
 * schedule, or is locked by Focus Mode, it logs the trigger and displays the block overlay.
 */
class BlockerAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var homePackages: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = applicationContext as? LimitItApplication ?: return
        homePackages = app.usageTracker.getHomeLauncherPackages()
        BlockerForegroundService.start(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }
        val pkgName = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        // Never block LimitIt itself, System UI, or the Home Launcher
        if (
            pkgName == packageName ||
                pkgName == "com.android.systemui" ||
                pkgName == "com.android.settings" ||
                pkgName in homePackages
        ) {
            return
        }

        val app = applicationContext as? LimitItApplication ?: return
        val repository = app.repository

        serviceScope.launch {
            val decision = repository.evaluateBlockDecision(pkgName) ?: return@launch
            repository.recordBlockEventIfNeeded(decision)
            launch(Dispatchers.Main) {
                OverlayBlockerManager.showBlockScreen(this@BlockerAccessibilityService, decision)
            }
        }
    }

    override fun onInterrupt() {
        // Required override; no state to flush.
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
