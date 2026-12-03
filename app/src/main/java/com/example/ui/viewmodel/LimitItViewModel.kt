package com.example.ui.viewmodel

import android.app.Application
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LimitItApplication
import com.example.data.local.AppBlockCount
import com.example.data.local.BlockEventEntity
import com.example.data.local.ScheduleEntity
import com.example.data.preferences.LimitItPreferences
import com.example.data.usage.InstalledAppInfo
import com.example.util.PermissionHelper
import com.example.util.PermissionStatus
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InstalledAppUi(
    val packageName: String,
    val appName: String,
    val isSocialSuggested: Boolean,
    val icon: Drawable?,
    val isLimited: Boolean,
    val dailyLimitMinutes: Int,
    val todayUsedMinutes: Int,
)

data class TodayAppStatUi(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val todayMinutes: Int,
    val dailyLimitMinutes: Int?,
    val blockCount: Int,
)

enum class AppFilter(val label: String) {
    ALL("All"),
    LIMITED("Limited"),
    SOCIAL("Social"),
}

sealed interface PendingProtectedAction {
    data object TurnOffBlocking : PendingProtectedAction

    data class UnlimitApp(val packageName: String, val appName: String) : PendingProtectedAction

    data class UpdateLimit(val packageName: String, val appName: String, val minutes: Int) :
        PendingProtectedAction

    data class ToggleSchedule(val schedule: ScheduleEntity, val enabled: Boolean) :
        PendingProtectedAction

    data class DeleteSchedule(val scheduleId: Int) : PendingProtectedAction

    data object DisableStrictMode : PendingProtectedAction
}

data class LimitItUiState(
    val preferences: LimitItPreferences = LimitItPreferences(),
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val installedApps: List<InstalledAppUi> = emptyList(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val appFilter: AppFilter = AppFilter.ALL,
    val schedules: List<ScheduleEntity> = emptyList(),
    val isAnyScheduleActiveNow: Boolean = false,
    val todayTotalBlocks: Int = 0,
    val todayBlocksByApp: List<AppBlockCount> = emptyList(),
    val recentBlockEvents: List<BlockEventEntity> = emptyList(),
    val topUsedAppsToday: List<TodayAppStatUi> = emptyList(),
    val totalTrackedMinutesToday: Int = 0,
    val focusRemainingSeconds: Long = 0L,
    val focusTotalSeconds: Long = 1L,
    val selectedFocusPresetMinutes: Int = 25,
    val showPinSetupDialog: Boolean = false,
    val pendingProtectedAction: PendingProtectedAction? = null,
    val pinError: String? = null,
) {
    val isFocusActive: Boolean
        get() = focusRemainingSeconds > 0L

    val limitedAppsCount: Int
        get() = installedApps.count { it.isLimited }
}

class LimitItViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LimitItApplication
    private val repo = app.repository
    private val usageTracker = app.usageTracker

    private val installedAppsRaw = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val isLoadingApps = MutableStateFlow(true)
    private val usageMapMillis = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val searchQuery = MutableStateFlow("")
    private val appFilter = MutableStateFlow(AppFilter.ALL)
    private val permissionStatus = MutableStateFlow(PermissionHelper.getStatus(app))
    private val focusPresetMinutes = MutableStateFlow(25)
    private val showPinSetupDialog = MutableStateFlow(false)
    private val pendingProtectedAction = MutableStateFlow<PendingProtectedAction?>(null)
    private val pinError = MutableStateFlow<String?>(null)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    private data class CoreFlowsSnapshot(
        val prefs: LimitItPreferences,
        val limitedApps: List<com.example.data.local.LimitedAppEntity>,
        val schedules: List<ScheduleEntity>,
        val totalBlocks: Int,
        val blocksByApp: List<AppBlockCount>,
        val recentBlocks: List<BlockEventEntity>,
    )

    private data class LocalUiSnapshot(
        val rawApps: List<InstalledAppInfo>,
        val loading: Boolean,
        val usageMap: Map<String, Long>,
        val query: String,
        val filter: AppFilter,
        val perms: PermissionStatus,
        val presetMin: Int,
        val showSetupPin: Boolean,
        val pendingAction: PendingProtectedAction?,
        val pinErr: String?,
    )

    private val coreFlow =
        combine(
            repo.preferencesFlow,
            repo.limitedAppsFlow,
            repo.schedulesFlow,
            repo.observeTodayTotalBlocks(),
            repo.observeTodayBlocksByApp(),
        ) { prefs, limitedApps, schedules, totalBlocks, blocksByApp ->
            CoreFlowsSnapshot(
                prefs = prefs,
                limitedApps = limitedApps,
                schedules = schedules,
                totalBlocks = totalBlocks,
                blocksByApp = blocksByApp,
                recentBlocks = emptyList(),
            )
        }.combine(repo.observeRecentBlockEvents()) { snapshot, recent ->
            snapshot.copy(recentBlocks = recent)
        }

    private val localUiFlow =
        combine(
            installedAppsRaw,
            isLoadingApps,
            usageMapMillis,
            searchQuery,
            appFilter,
        ) { raw, loading, usage, query, filter ->
            LocalUiSnapshot(
                rawApps = raw,
                loading = loading,
                usageMap = usage,
                query = query,
                filter = filter,
                perms = PermissionStatus(),
                presetMin = 25,
                showSetupPin = false,
                pendingAction = null,
                pinErr = null,
            )
        }.combine(
            combine(
                permissionStatus,
                focusPresetMinutes,
                showPinSetupDialog,
                pendingProtectedAction,
                pinError,
            ) { perms, preset, showSetup, pending, err ->
                listOf(perms, preset, showSetup, pending, err)
            }
        ) { snapshot, extras ->
            snapshot.copy(
                perms = extras[0] as PermissionStatus,
                presetMin = extras[1] as Int,
                showSetupPin = extras[2] as Boolean,
                pendingAction = extras[3] as PendingProtectedAction?,
                pinErr = extras[4] as String?,
            )
        }

    val uiState: StateFlow<LimitItUiState> =
        combine(coreFlow, localUiFlow, tickerFlow) { core, local, nowMs ->
                val limitedMap = core.limitedApps.associateBy { it.packageName }
                val blockCountMap = core.blocksByApp.associateBy { it.packageName }

                val appsUi =
                    local.rawApps.map { info ->
                        val limited = limitedMap[info.packageName]
                        val usedMin = ((local.usageMap[info.packageName] ?: 0L) / 60_000L).toInt()
                        InstalledAppUi(
                            packageName = info.packageName,
                            appName = info.appName,
                            isSocialSuggested = info.isSocialSuggested,
                            icon = info.icon,
                            isLimited = limited?.isEnabled == true,
                            dailyLimitMinutes = limited?.dailyLimitMinutes ?: 30,
                            todayUsedMinutes = usedMin,
                        )
                    }

                // Compute top apps for Today's Stats chart (prioritize limited apps + top used apps)
                val statCandidates =
                    appsUi
                        .filter { it.todayUsedMinutes > 0 || it.isLimited || blockCountMap.containsKey(it.packageName) }
                        .sortedWith(
                            compareByDescending<InstalledAppUi> { it.todayUsedMinutes }
                                .thenByDescending { it.isLimited }
                        )
                        .take(7)
                        .map { item ->
                            TodayAppStatUi(
                                packageName = item.packageName,
                                appName = item.appName,
                                icon = item.icon,
                                todayMinutes = item.todayUsedMinutes,
                                dailyLimitMinutes = if (item.isLimited) item.dailyLimitMinutes else null,
                                blockCount = blockCountMap[item.packageName]?.count ?: 0,
                            )
                        }

                val trackedMinutes =
                    appsUi.filter { it.isLimited }.sumOf { it.todayUsedMinutes }.let { limitedSum ->
                        if (limitedSum > 0) limitedSum else statCandidates.sumOf { it.todayMinutes }
                    }

                val nowDateTime = LocalDateTime.now()
                val scheduleActive =
                    core.schedules.any { it.isActiveAt(nowDateTime.dayOfWeek, nowDateTime.toLocalTime()) }

                val remainingSec =
                    ((core.prefs.focusEndTimestampMs - nowMs).coerceAtLeast(0L)) / 1000L
                val totalSec = (core.prefs.focusDurationMinutes * 60L).coerceAtLeast(1L)

                LimitItUiState(
                    preferences = core.prefs,
                    permissionStatus = local.perms,
                    installedApps = appsUi,
                    isLoadingApps = local.loading,
                    searchQuery = local.query,
                    appFilter = local.filter,
                    schedules = core.schedules,
                    isAnyScheduleActiveNow = scheduleActive,
                    todayTotalBlocks = core.totalBlocks,
                    todayBlocksByApp = core.blocksByApp,
                    recentBlockEvents = core.recentBlocks,
                    topUsedAppsToday = statCandidates,
                    totalTrackedMinutesToday = trackedMinutes,
                    focusRemainingSeconds = remainingSec,
                    focusTotalSeconds = totalSec,
                    selectedFocusPresetMinutes = local.presetMin,
                    showPinSetupDialog = local.showSetupPin,
                    pendingProtectedAction = local.pendingAction,
                    pinError = local.pinErr,
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = LimitItUiState(),
            )

    init {
        loadInstalledApps()
        refreshStatsAndPermissions()
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            isLoadingApps.value = true
            val apps = repo.getLaunchableApps()
            installedAppsRaw.value = apps
            isLoadingApps.value = false
        }
    }

    fun refreshStatsAndPermissions() {
        permissionStatus.value = PermissionHelper.getStatus(app)
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearExpiredFocusSession()
            usageMapMillis.value = repo.getTodayUsageMapMillis()
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onAppFilterChanged(filter: AppFilter) {
        appFilter.value = filter
    }

    fun selectFocusPreset(minutes: Int) {
        focusPresetMinutes.value = minutes
    }

    fun startFocusMode() {
        val minutes = focusPresetMinutes.value
        viewModelScope.launch { repo.startFocusSession(minutes) }
    }

    fun toggleMasterBlocking(enabled: Boolean) {
        val state = uiState.value
        if (!enabled && state.preferences.strictModeEnabled && state.preferences.hasPinConfigured) {
            pendingProtectedAction.value = PendingProtectedAction.TurnOffBlocking
        } else {
            viewModelScope.launch { repo.setBlockingEnabled(enabled) }
        }
    }

    fun toggleAppLimited(appItem: InstalledAppUi, enable: Boolean) {
        val state = uiState.value
        if (!enable && state.preferences.strictModeEnabled && state.preferences.hasPinConfigured) {
            pendingProtectedAction.value =
                PendingProtectedAction.UnlimitApp(appItem.packageName, appItem.appName)
        } else {
            viewModelScope.launch {
                repo.setAppLimited(
                    packageName = appItem.packageName,
                    appName = appItem.appName,
                    enabled = enable,
                    dailyLimitMinutes = appItem.dailyLimitMinutes,
                )
            }
        }
    }

    fun updateAppLimit(appItem: InstalledAppUi, minutes: Int) {
        val state = uiState.value
        val isRelaxing = minutes > appItem.dailyLimitMinutes
        if (isRelaxing && state.preferences.strictModeEnabled && state.preferences.hasPinConfigured) {
            pendingProtectedAction.value =
                PendingProtectedAction.UpdateLimit(appItem.packageName, appItem.appName, minutes)
        } else {
            viewModelScope.launch {
                repo.updateAppDailyLimit(appItem.packageName, appItem.appName, minutes)
            }
        }
    }

    fun saveSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch { repo.saveSchedule(schedule) }
    }

    fun toggleSchedule(schedule: ScheduleEntity, enabled: Boolean) {
        val state = uiState.value
        if (!enabled && state.preferences.strictModeEnabled && state.preferences.hasPinConfigured) {
            pendingProtectedAction.value = PendingProtectedAction.ToggleSchedule(schedule, false)
        } else {
            viewModelScope.launch { repo.toggleSchedule(schedule, enabled) }
        }
    }

    fun deleteSchedule(scheduleId: Int) {
        val state = uiState.value
        if (state.preferences.strictModeEnabled && state.preferences.hasPinConfigured) {
            pendingProtectedAction.value = PendingProtectedAction.DeleteSchedule(scheduleId)
        } else {
            viewModelScope.launch { repo.deleteSchedule(scheduleId) }
        }
    }

    fun requestStrictModeToggle(enable: Boolean) {
        if (enable) {
            showPinSetupDialog.value = true
        } else {
            if (uiState.value.preferences.hasPinConfigured) {
                pendingProtectedAction.value = PendingProtectedAction.DisableStrictMode
            } else {
                viewModelScope.launch { repo.setStrictMode(false) }
            }
        }
    }

    fun openChangePinDialog() {
        showPinSetupDialog.value = true
    }

    fun dismissPinSetupDialog() {
        showPinSetupDialog.value = false
    }

    fun saveStrictModePin(pin: String) {
        if (pin.length < 4) return
        viewModelScope.launch {
            repo.setStrictMode(enabled = true, pin = pin)
            showPinSetupDialog.value = false
        }
    }

    fun submitPinVerification(pin: String) {
        val action = pendingProtectedAction.value ?: return
        viewModelScope.launch {
            if (repo.verifyPin(pin)) {
                pinError.value = null
                pendingProtectedAction.value = null
                executeProtectedAction(action)
            } else {
                pinError.value = "Incorrect PIN. Try again."
            }
        }
    }

    fun dismissPinVerification() {
        pendingProtectedAction.value = null
        pinError.value = null
    }

    fun dismissOnboarding() {
        viewModelScope.launch { repo.setOnboardingDismissed(true) }
    }

    private suspend fun executeProtectedAction(action: PendingProtectedAction) {
        when (action) {
            is PendingProtectedAction.TurnOffBlocking -> repo.setBlockingEnabled(false)
            is PendingProtectedAction.UnlimitApp ->
                repo.setAppLimited(action.packageName, action.appName, enabled = false)
            is PendingProtectedAction.UpdateLimit ->
                repo.updateAppDailyLimit(action.packageName, action.appName, action.minutes)
            is PendingProtectedAction.ToggleSchedule ->
                repo.toggleSchedule(action.schedule, action.enabled)
            is PendingProtectedAction.DeleteSchedule -> repo.deleteSchedule(action.scheduleId)
            is PendingProtectedAction.DisableStrictMode -> repo.setStrictMode(enabled = false)
        }
    }
}
