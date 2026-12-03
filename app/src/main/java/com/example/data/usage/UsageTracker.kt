package com.example.data.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val isSocialSuggested: Boolean,
    val icon: Drawable?,
)

/**
 * Queries installed launchable apps via PackageManager and accurate today's
 * foreground usage time via UsageStatsManager.
 */
class UsageTracker(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val usageStatsManager: UsageStatsManager? =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    suspend fun getLaunchableApps(): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val launcherIntent =
                Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }

            val resolveInfos =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentActivities(
                        launcherIntent,
                        PackageManager.ResolveInfoFlags.of(0L),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentActivities(launcherIntent, 0)
                }

            val ownPackage = context.packageName
            val seen = HashSet<String>()
            val apps = mutableListOf<InstalledAppInfo>()

            for (info in resolveInfos) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == ownPackage || !seen.add(pkg)) continue
                val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                if (label.isEmpty()) continue
                val icon = runCatching { info.loadIcon(packageManager) }.getOrNull()
                apps.add(
                    InstalledAppInfo(
                        packageName = pkg,
                        appName = label,
                        isSocialSuggested = isDistractingPackage(pkg),
                        icon = icon,
                    )
                )
            }

            apps.sortedWith(
                compareByDescending<InstalledAppInfo> { it.isSocialSuggested }
                    .thenBy { it.appName.lowercase() }
            )
        }

    fun getAppIcon(packageName: String): Drawable? =
        runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()

    fun getAppLabel(packageName: String): String =
        runCatching {
                val appInfo =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        packageManager.getApplicationInfo(
                            packageName,
                            PackageManager.ApplicationInfoFlags.of(0L),
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        packageManager.getApplicationInfo(packageName, 0)
                    }
                packageManager.getApplicationLabel(appInfo).toString()
            }
            .getOrElse { packageName }

    fun getHomeLauncherPackages(): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val resolves =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        return resolves.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    /**
     * Computes foreground time spent today (since local midnight) per package in milliseconds
     * by replaying UsageEvents.ACTIVITY_RESUMED / ACTIVITY_PAUSED transitions.
     */
    fun getTodayUsageMapMillis(): Map<String, Long> {
        val manager = usageStatsManager ?: return emptyMap()
        val now = System.currentTimeMillis()
        val startOfDay =
            LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val events = runCatching { manager.queryEvents(startOfDay, now) }.getOrNull()
        val activeStartByPkg = HashMap<String, Long>()
        val totalByPkg = HashMap<String, Long>()
        val event = UsageEvents.Event()

        if (events != null) {
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        if (!activeStartByPkg.containsKey(pkg)) {
                            activeStartByPkg[pkg] = event.timeStamp
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val started = activeStartByPkg.remove(pkg)
                        if (started != null && event.timeStamp >= started) {
                            totalByPkg[pkg] = (totalByPkg[pkg] ?: 0L) + (event.timeStamp - started)
                        }
                    }
                }
            }
        }

        // Include any app currently still in foreground
        for ((pkg, started) in activeStartByPkg) {
            if (now >= started) {
                totalByPkg[pkg] = (totalByPkg[pkg] ?: 0L) + (now - started)
            }
        }

        if (totalByPkg.isEmpty()) {
            val stats =
                runCatching {
                        manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
                    }
                    .getOrNull()
                    .orEmpty()
            for (stat in stats) {
                if (stat.totalTimeInForeground > 0L) {
                    totalByPkg[stat.packageName] =
                        maxOf(totalByPkg[stat.packageName] ?: 0L, stat.totalTimeInForeground)
                }
            }
        }

        return totalByPkg
    }

    fun getTodayUsageMinutes(packageName: String): Int {
        val millis = getTodayUsageMapMillis()[packageName] ?: 0L
        return (millis / 60_000L).toInt()
    }

    companion object {
        private val DISTRACTING_PACKAGES =
            setOf(
                "com.instagram.android",
                "com.instagram.barcelona",
                "com.facebook.katana",
                "com.facebook.lite",
                "com.facebook.orca",
                "com.snapchat.android",
                "com.google.android.youtube",
                "com.whatsapp",
                "com.twitter.android",
                "com.zhiliaoapp.musically",
                "com.ss.android.ugc.trill",
                "com.reddit.frontpage",
                "com.discord",
                "com.netflix.mediaclient",
                "tv.twitch.android.app",
                "org.telegram.messenger",
                "com.pinterest",
                "com.linkedin.android",
            )

        fun isDistractingPackage(packageName: String): Boolean =
            packageName in DISTRACTING_PACKAGES
    }
}
