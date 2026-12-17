package com.example.tracking

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.runtime.Immutable
import com.example.domain.SleepCalculator
import java.util.Calendar
import java.util.Locale

enum class AppUsageWindow(val label: String, val days: Int) {
    TODAY("Today", 1),
    SEVEN_DAYS("7 Days", 7)
}

data class RawAppUsageEvent(
    val packageName: String,
    val eventType: Int,
    val timeStampMs: Long,
    val className: String = ""
)

@Immutable
data class MostUsedAppEntry(
    val packageName: String,
    val appName: String,
    val totalForegroundMs: Long,
    val launchCount: Long,
    val sharePercent: Float,
    val lastUsedMs: Long,
    val nightForegroundMs: Long = 0L
) {
    val isNighttimeHeavy: Boolean
        get() = nightForegroundMs >= 20L * 60_000L ||
            (totalForegroundMs > 0L && nightForegroundMs.toFloat() / totalForegroundMs.toFloat() >= 0.35f && nightForegroundMs >= 10L * 60_000L)
}

@Immutable
data class ActiveForegroundSession(
    val packageName: String,
    val appName: String,
    val startedAtMs: Long,
    val continuousForegroundMs: Long,
    val totalTodayForegroundMs: Long
)

@Immutable
data class AppUsageReport(
    val hasPermission: Boolean = false,
    val window: AppUsageWindow = AppUsageWindow.TODAY,
    val totalScreenTimeMs: Long = 0L,
    val nightScreenTimeMs: Long = 0L,
    val mostUsedApp: MostUsedAppEntry? = null,
    val topApps: List<MostUsedAppEntry> = emptyList(),
    val currentForegroundApp: ActiveForegroundSession? = null,
    val generatedAtMs: Long = 0L
) {
    fun mostUsedAppExcluding(excludedPackage: String): MostUsedAppEntry? =
        topApps.firstOrNull { it.packageName != excludedPackage }

    fun currentForegroundAppExcluding(excludedPackage: String): ActiveForegroundSession? =
        currentForegroundApp?.takeIf { it.packageName != excludedPackage }
}

class AppUsageAnalyzer(private val context: Context) {

    private val usageTracker = UsageInactivityTracker(context)

    fun analyze(
        window: AppUsageWindow = AppUsageWindow.TODAY,
        nowMs: Long = System.currentTimeMillis(),
        nightStartMinutes: Long = UsageInactivityTracker.DEFAULT_NIGHT_START_MINUTES,
        nightEndMinutes: Long = UsageInactivityTracker.DEFAULT_NIGHT_END_MINUTES
    ): AppUsageReport {
        if (!usageTracker.hasUsageAccessPermission()) {
            return AppUsageReport(
                hasPermission = false,
                window = window,
                generatedAtMs = nowMs
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return AppUsageReport(hasPermission = false, window = window, generatedAtMs = nowMs)

        val startMs = computeWindowStartMs(window, nowMs)
        val queryStartMs = (startMs - LOOKBACK_WINDOW_MS).coerceAtLeast(0L)
        val excluded = buildExcludedPackages()

        val rawEvents = mutableListOf<RawAppUsageEvent>()
        val events = usm.queryEvents(queryStartMs, nowMs)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            rawEvents.add(
                RawAppUsageEvent(
                    packageName = event.packageName ?: "",
                    eventType = event.eventType,
                    timeStampMs = event.timeStamp,
                    className = event.className ?: ""
                )
            )
        }

        val labelCache = mutableMapOf<String, String>()
        val resolveLabel: (String) -> String = { pkg ->
            labelCache.getOrPut(pkg) { resolveAppDisplayName(pkg) }
        }

        val eventReport = aggregateUsageEvents(
            events = rawEvents,
            window = window,
            startMs = startMs,
            endMs = nowMs,
            nightStartMinutes = nightStartMinutes,
            nightEndMinutes = nightEndMinutes,
            appLabelResolver = resolveLabel,
            excludedPackages = excluded
        )

        if (eventReport.topApps.isNotEmpty() || eventReport.currentForegroundApp != null) {
            return eventReport
        }

        // Fallback to aggregated UsageStats if OEM returned no discrete UsageEvents
        val aggregated = usm.queryAndAggregateUsageStats(startMs, nowMs)
        val fallbackEntries = aggregated.values
            .filter { stats ->
                stats.packageName.isNotBlank() &&
                    stats.packageName !in excluded &&
                    stats.totalTimeInForeground >= 30_000L
            }
            .map { stats ->
                MostUsedAppEntry(
                    packageName = stats.packageName,
                    appName = resolveLabel(stats.packageName),
                    totalForegroundMs = stats.totalTimeInForeground,
                    launchCount = 1L,
                    sharePercent = 0f,
                    lastUsedMs = stats.lastTimeUsed,
                    nightForegroundMs = 0L
                )
            }
            .sortedByDescending { it.totalForegroundMs }
            .take(MAX_REPORT_APPS)

        val totalMs = fallbackEntries.sumOf { it.totalForegroundMs }.coerceAtLeast(1L)
        val withShares = fallbackEntries.map { entry ->
            entry.copy(sharePercent = ((entry.totalForegroundMs.toFloat() / totalMs.toFloat()) * 100f).coerceIn(0f, 100f))
        }

        return AppUsageReport(
            hasPermission = true,
            window = window,
            totalScreenTimeMs = fallbackEntries.sumOf { it.totalForegroundMs },
            nightScreenTimeMs = 0L,
            mostUsedApp = withShares.firstOrNull(),
            topApps = withShares,
            generatedAtMs = nowMs
        )
    }

    private fun buildExcludedPackages(): Set<String> {
        val excluded = DEFAULT_EXCLUDED_PACKAGES.toMutableSet()
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        runCatching {
            context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()?.activityInfo?.packageName?.takeIf { it.isNotBlank() }?.let {
            excluded.add(it)
        }
        runCatching {
            context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull().orEmpty().forEach { info ->
            info.activityInfo?.packageName?.takeIf { it.isNotBlank() }?.let {
                excluded.add(it)
            }
        }
        return excluded
    }

    private fun resolveAppDisplayName(packageName: String): String {
        val pm = context.packageManager
        val fromAppInfo = runCatching {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString().trim()
        }.getOrNull()
        if (!fromAppInfo.isNullOrBlank()) {
            return fromAppInfo
        }
        return formatPackageNameFallback(packageName)
    }

    companion object {
        private const val MAX_REPORT_APPS = 15
        private const val MIN_VISIBLE_FOREGROUND_MS = 10_000L
        private const val LOOKBACK_WINDOW_MS = 4L * 3600_000L

        const val EVENT_ACTIVITY_RESUMED = 1 // UsageEvents.Event.ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
        const val EVENT_ACTIVITY_PAUSED = 2  // UsageEvents.Event.ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
        const val EVENT_SCREEN_NON_INTERACTIVE = 16 // UsageEvents.Event.SCREEN_NON_INTERACTIVE
        const val EVENT_KEYGUARD_SHOWN = 17 // UsageEvents.Event.KEYGUARD_SHOWN
        const val EVENT_DEVICE_SHUTDOWN = 26 // UsageEvents.Event.DEVICE_SHUTDOWN
        const val EVENT_ACTIVITY_STOPPED = 23 // UsageEvents.Event.ACTIVITY_STOPPED

        val DEFAULT_EXCLUDED_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller"
        )

        fun computeWindowStartMs(window: AppUsageWindow, nowMs: Long): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (window == AppUsageWindow.SEVEN_DAYS) {
                    add(Calendar.DAY_OF_YEAR, -6)
                }
            }
            return cal.timeInMillis
        }

        fun formatPackageNameFallback(packageName: String): String {
            val known = when (packageName) {
                "com.google.android.youtube" -> "YouTube"
                "com.whatsapp" -> "WhatsApp"
                "com.whatsapp.w4b" -> "WhatsApp Business"
                "com.instagram.android" -> "Instagram"
                "com.android.chrome" -> "Chrome"
                "com.google.android.gm" -> "Gmail"
                "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> "TikTok"
                "com.spotify.music" -> "Spotify"
                "com.netflix.mediaclient" -> "Netflix"
                "com.twitter.android", "com.x.android" -> "X"
                "com.facebook.katana" -> "Facebook"
                "com.snapchat.android" -> "Snapchat"
                "org.telegram.messenger" -> "Telegram"
                "com.reddit.frontpage" -> "Reddit"
                else -> null
            }
            if (known != null) return known
            val cleaned = packageName.split('.').lastOrNull {
                it.isNotBlank() && it != "android" && it != "app" && it != "mobile"
            } ?: packageName
            return cleaned.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
            }
        }

        fun formatUsageDuration(durationMs: Long): String {
            val totalMinutes = (durationMs / 60_000L).coerceAtLeast(0L)
            return if (totalMinutes == 0L) {
                val secs = (durationMs / 1000L).coerceAtLeast(1L)
                "${secs}s"
            } else {
                SleepCalculator.formatDuration(totalMinutes)
            }
        }

        fun aggregateUsageEvents(
            events: List<RawAppUsageEvent>,
            window: AppUsageWindow,
            startMs: Long,
            endMs: Long,
            nightStartMinutes: Long,
            nightEndMinutes: Long,
            appLabelResolver: (String) -> String = ::formatPackageNameFallback,
            excludedPackages: Set<String> = DEFAULT_EXCLUDED_PACKAGES
        ): AppUsageReport {
            if (endMs <= startMs || events.isEmpty()) {
                return AppUsageReport(
                    hasPermission = true,
                    window = window,
                    generatedAtMs = endMs
                )
            }

            val sorted = events
                .filter { it.timeStampMs in 0L..endMs }
                .sortedBy { it.timeStampMs }

            val activeSinceByPkg = mutableMapOf<String, Long>()
            val activeClassesByPkg = mutableMapOf<String, MutableSet<String>>()
            val totalMsByPkg = mutableMapOf<String, Long>()
            val nightMsByPkg = mutableMapOf<String, Long>()
            val launchCountByPkg = mutableMapOf<String, Long>()
            val lastUsedByPkg = mutableMapOf<String, Long>()

            fun closeSession(pkg: String, closeAtMs: Long) {
                val startedAt = activeSinceByPkg.remove(pkg) ?: return
                activeClassesByPkg.remove(pkg)
                val effectiveStart = maxOf(startedAt, startMs)
                val effectiveEnd = minOf(closeAtMs, endMs)
                val clampedDelta = (effectiveEnd - effectiveStart).coerceIn(0L, 12L * 3600_000L)
                if (clampedDelta <= 0L) return
                totalMsByPkg[pkg] = (totalMsByPkg[pkg] ?: 0L) + clampedDelta
                if ((launchCountByPkg[pkg] ?: 0L) == 0L) {
                    launchCountByPkg[pkg] = 1L
                }
                lastUsedByPkg[pkg] = maxOf(lastUsedByPkg[pkg] ?: 0L, effectiveEnd)

                val nightPart = computeNightWindowOverlapMs(
                    intervalStartMs = effectiveStart,
                    intervalEndMs = effectiveStart + clampedDelta,
                    nightStartMinutes = nightStartMinutes,
                    nightEndMinutes = nightEndMinutes
                )
                if (nightPart > 0L) {
                    nightMsByPkg[pkg] = (nightMsByPkg[pkg] ?: 0L) + nightPart
                }
            }

            for (ev in sorted) {
                when (ev.eventType) {
                    EVENT_ACTIVITY_RESUMED -> {
                        val pkg = ev.packageName
                        if (pkg.isBlank()) continue
                        if (pkg in excludedPackages) {
                            // Returning to Home Launcher or Settings ends the previous app's active foreground state
                            if (pkg != "com.android.systemui") {
                                activeSinceByPkg.keys.toList().forEach { openPkg ->
                                    closeSession(openPkg, ev.timeStampMs)
                                }
                            }
                            continue
                        }
                        // Close any other package currently marked active before opening this one
                        activeSinceByPkg.keys.toList().forEach { openPkg ->
                            if (openPkg != pkg) {
                                closeSession(openPkg, ev.timeStampMs)
                            }
                        }
                        if (ev.className.isNotBlank()) {
                            activeClassesByPkg.getOrPut(pkg) { mutableSetOf() }.add(ev.className)
                        }
                        if (!activeSinceByPkg.containsKey(pkg)) {
                            activeSinceByPkg[pkg] = ev.timeStampMs
                            if (ev.timeStampMs >= startMs) {
                                launchCountByPkg[pkg] = (launchCountByPkg[pkg] ?: 0L) + 1L
                            }
                        }
                        if (ev.timeStampMs >= startMs) {
                            lastUsedByPkg[pkg] = maxOf(lastUsedByPkg[pkg] ?: 0L, ev.timeStampMs)
                        }
                    }
                    EVENT_ACTIVITY_PAUSED, EVENT_ACTIVITY_STOPPED -> {
                        val pkg = ev.packageName
                        if (pkg.isNotBlank()) {
                            val activeClasses = activeClassesByPkg[pkg]
                            if (ev.className.isNotBlank() && !activeClasses.isNullOrEmpty()) {
                                activeClasses.remove(ev.className)
                                if (activeClasses.isEmpty()) {
                                    closeSession(pkg, ev.timeStampMs)
                                } else if (ev.timeStampMs >= startMs) {
                                    lastUsedByPkg[pkg] = maxOf(lastUsedByPkg[pkg] ?: 0L, ev.timeStampMs)
                                }
                            } else {
                                closeSession(pkg, ev.timeStampMs)
                            }
                        }
                    }
                    EVENT_SCREEN_NON_INTERACTIVE, EVENT_KEYGUARD_SHOWN, EVENT_DEVICE_SHUTDOWN -> {
                        activeSinceByPkg.keys.toList().forEach { openPkg ->
                            closeSession(openPkg, ev.timeStampMs)
                        }
                    }
                }
            }

            // Capture whichever app is actively on-screen right now before closing at endMs
            val activeSessionSnapshot = activeSinceByPkg.entries
                .maxByOrNull { (pkg, startedAt) -> lastUsedByPkg[pkg] ?: startedAt }
                ?.let { it.key to it.value }

            // Close any app still open right now at endMs (capped to 2h for safety if PAUSED was missed)
            activeSinceByPkg.keys.toList().forEach { openPkg ->
                val startedAt = activeSinceByPkg[openPkg] ?: endMs
                val cappedEnd = minOf(endMs, startedAt + 2L * 3600_000L)
                closeSession(openPkg, cappedEnd)
            }

            val currentForegroundApp = activeSessionSnapshot?.let { (pkg, startedAt) ->
                val cappedEnd = minOf(endMs, startedAt + 2L * 3600_000L)
                val continuousMs = (cappedEnd - startedAt).coerceIn(0L, 12L * 3600_000L)
                val totalTodayMs = totalMsByPkg[pkg] ?: 0L
                ActiveForegroundSession(
                    packageName = pkg,
                    appName = appLabelResolver(pkg),
                    startedAtMs = startedAt,
                    continuousForegroundMs = continuousMs,
                    totalTodayForegroundMs = totalTodayMs
                )
            }

            val totalAllMs = totalMsByPkg.values.sum()
            val nightAllMs = nightMsByPkg.values.sum()

            val entries = totalMsByPkg.entries
                .filter { it.value >= MIN_VISIBLE_FOREGROUND_MS }
                .sortedByDescending { it.value }
                .take(MAX_REPORT_APPS)
                .map { (pkg, fgMs) ->
                    val share = if (totalAllMs > 0L) {
                        ((fgMs.toFloat() / totalAllMs.toFloat()) * 100f).coerceIn(0f, 100f)
                    } else 0f
                    MostUsedAppEntry(
                        packageName = pkg,
                        appName = appLabelResolver(pkg),
                        totalForegroundMs = fgMs,
                        launchCount = launchCountByPkg[pkg] ?: 1L,
                        sharePercent = share,
                        lastUsedMs = lastUsedByPkg[pkg] ?: endMs,
                        nightForegroundMs = nightMsByPkg[pkg] ?: 0L
                    )
                }

            return AppUsageReport(
                hasPermission = true,
                window = window,
                totalScreenTimeMs = totalAllMs,
                nightScreenTimeMs = nightAllMs,
                mostUsedApp = entries.firstOrNull(),
                topApps = entries,
                currentForegroundApp = currentForegroundApp,
                generatedAtMs = endMs
            )
        }

        private fun computeNightWindowOverlapMs(
            intervalStartMs: Long,
            intervalEndMs: Long,
            nightStartMinutes: Long,
            nightEndMinutes: Long
        ): Long {
            if (intervalEndMs <= intervalStartMs) return 0L
            // Fast path for short sessions (< 2m)
            if (intervalEndMs - intervalStartMs <= 120_000L) {
                val midMin = SleepCalculator.minutesFromMidnight((intervalStartMs + intervalEndMs) / 2L)
                return if (UsageInactivityTracker.isMinuteInNightWindow(midMin, nightStartMinutes, nightEndMinutes)) {
                    intervalEndMs - intervalStartMs
                } else 0L
            }
            var overlap = 0L
            var cursor = intervalStartMs
            while (cursor < intervalEndMs) {
                val stepEnd = minOf(cursor + 60_000L, intervalEndMs)
                val midMin = SleepCalculator.minutesFromMidnight((cursor + stepEnd) / 2L)
                if (UsageInactivityTracker.isMinuteInNightWindow(midMin, nightStartMinutes, nightEndMinutes)) {
                    overlap += (stepEnd - cursor)
                }
                cursor = stepEnd
            }
            return overlap
        }
    }
}
