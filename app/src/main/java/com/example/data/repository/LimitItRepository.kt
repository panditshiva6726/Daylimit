package com.example.data.repository

import com.example.data.local.AppBlockCount
import com.example.data.local.BlockEventEntity
import com.example.data.local.BlockReason
import com.example.data.local.LimitItDao
import com.example.data.local.LimitedAppEntity
import com.example.data.local.ScheduleEntity
import com.example.data.preferences.LimitItPreferences
import com.example.data.preferences.SettingsDataStore
import com.example.data.usage.InstalledAppInfo
import com.example.data.usage.UsageTracker
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow

data class BlockDecision(
    val packageName: String,
    val appName: String,
    val reason: BlockReason,
    val detailText: String,
)

/**
 * Single source of truth coordinating Room persistence, DataStore preferences,
 * and UsageStatsManager real-time evaluations.
 */
class LimitItRepository(
    private val dao: LimitItDao,
    private val settings: SettingsDataStore,
    private val usageTracker: UsageTracker,
) {
    private val lastLoggedBlockByPkg = ConcurrentHashMap<String, Long>()

    val preferencesFlow: Flow<LimitItPreferences> = settings.preferencesFlow
    val limitedAppsFlow: Flow<List<LimitedAppEntity>> = dao.observeLimitedApps()
    val schedulesFlow: Flow<List<ScheduleEntity>> = dao.observeSchedules()

    fun todayDateKey(): String = LocalDate.now().toString()

    fun observeTodayTotalBlocks(): Flow<Int> = dao.observeTotalBlockCount(todayDateKey())

    fun observeTodayBlocksByApp(): Flow<List<AppBlockCount>> =
        dao.observeBlockCountsByApp(todayDateKey())

    fun observeRecentBlockEvents(): Flow<List<BlockEventEntity>> =
        dao.observeRecentBlockEvents(todayDateKey())

    suspend fun getLaunchableApps(): List<InstalledAppInfo> = usageTracker.getLaunchableApps()

    fun getTodayUsageMapMillis(): Map<String, Long> = usageTracker.getTodayUsageMapMillis()

    suspend fun setAppLimited(
        packageName: String,
        appName: String,
        enabled: Boolean,
        dailyLimitMinutes: Int = 30,
    ) {
        val existing = dao.getLimitedApp(packageName)
        dao.upsertLimitedApp(
            LimitedAppEntity(
                packageName = packageName,
                appName = appName,
                dailyLimitMinutes = existing?.dailyLimitMinutes ?: dailyLimitMinutes,
                isEnabled = enabled,
            )
        )
    }

    suspend fun updateAppDailyLimit(packageName: String, appName: String, minutes: Int) {
        val existing = dao.getLimitedApp(packageName)
        dao.upsertLimitedApp(
            LimitedAppEntity(
                packageName = packageName,
                appName = appName,
                dailyLimitMinutes = minutes.coerceIn(0, 600),
                isEnabled = existing?.isEnabled ?: true,
            )
        )
    }

    suspend fun saveSchedule(schedule: ScheduleEntity) {
        if (schedule.id == 0) {
            dao.insertSchedule(schedule)
        } else {
            dao.updateSchedule(schedule)
        }
    }

    suspend fun toggleSchedule(schedule: ScheduleEntity, enabled: Boolean) {
        dao.updateSchedule(schedule.copy(isEnabled = enabled))
    }

    suspend fun deleteSchedule(id: Int) {
        dao.deleteScheduleById(id)
    }

    suspend fun setBlockingEnabled(enabled: Boolean) = settings.setBlockingEnabled(enabled)

    suspend fun startFocusSession(durationMinutes: Int) =
        settings.startFocusSession(durationMinutes)

    suspend fun clearExpiredFocusSession() = settings.clearExpiredFocusSession()

    suspend fun setStrictMode(enabled: Boolean, pin: String? = null) =
        settings.setStrictMode(enabled, pin)

    suspend fun updatePin(newPin: String) = settings.updatePin(newPin)

    suspend fun verifyPin(pin: String): Boolean = settings.verifyPin(pin)

    suspend fun setOnboardingDismissed(dismissed: Boolean) =
        settings.setOnboardingDismissed(dismissed)

    /**
     * Evaluates whether [packageName] should be blocked right now according to:
     * 1. Active Focus Mode (blocks all selected apps until countdown reaches 0)
     * 2. Active Schedule window
     * 3. Daily Usage Limit reached via UsageStatsManager
     */
    suspend fun evaluateBlockDecision(packageName: String): BlockDecision? {
        val prefs = settings.getSnapshot()
        val nowMs = System.currentTimeMillis()
        val isFocusActive = prefs.focusEndTimestampMs > nowMs

        if (!prefs.blockingEnabled && !isFocusActive) return null

        val limitedApp = dao.getLimitedApp(packageName)
        if (limitedApp == null || !limitedApp.isEnabled) return null

        if (isFocusActive) {
            val remainingMin = ((prefs.focusEndTimestampMs - nowMs) / 60_000L).toInt() + 1
            return BlockDecision(
                packageName = packageName,
                appName = limitedApp.appName,
                reason = BlockReason.FOCUS_MODE,
                detailText = "Focus Mode active (${remainingMin}m left)",
            )
        }

        val now = LocalDateTime.now()
        val schedules = dao.getEnabledSchedules()
        val matchingSchedule = schedules.firstOrNull { it.isActiveAt(now.dayOfWeek, now.toLocalTime()) }
        if (matchingSchedule != null) {
            return BlockDecision(
                packageName = packageName,
                appName = limitedApp.appName,
                reason = BlockReason.SCHEDULE,
                detailText = "Blocked by \"${matchingSchedule.name}\"",
            )
        }

        val usedMinutes = usageTracker.getTodayUsageMinutes(packageName)
        if (limitedApp.dailyLimitMinutes == 0 || usedMinutes >= limitedApp.dailyLimitMinutes) {
            val detail =
                if (limitedApp.dailyLimitMinutes == 0) {
                    "Always blocked (0m daily limit)"
                } else {
                    "Used ${usedMinutes}m of ${limitedApp.dailyLimitMinutes}m daily limit"
                }
            return BlockDecision(
                packageName = packageName,
                appName = limitedApp.appName,
                reason = BlockReason.LIMIT_REACHED,
                detailText = detail,
            )
        }

        return null
    }

    /**
     * Records a block trigger event to Room, throttled per package (10 seconds)
     * so repeated window events don't inflate today's stats.
     */
    suspend fun recordBlockEventIfNeeded(decision: BlockDecision) {
        val now = System.currentTimeMillis()
        val prev = lastLoggedBlockByPkg[decision.packageName] ?: 0L
        if (now - prev < 10_000L) return
        lastLoggedBlockByPkg[decision.packageName] = now

        dao.insertBlockEvent(
            BlockEventEntity(
                packageName = decision.packageName,
                appName = decision.appName,
                reason = decision.reason.name,
                dateKey = todayDateKey(),
                timestamp = now,
            )
        )
    }
}
