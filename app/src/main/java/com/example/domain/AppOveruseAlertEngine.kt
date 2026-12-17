package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.tracking.AppUsageAnalyzer
import com.example.tracking.AppUsageReport

enum class OveruseRoastTone(val displayName: String, val subtitle: String) {
    FUNNY_ROAST("Funny Malayalam", "Classic eye & phone roast"),
    NIGHT_OWL_ROAST("Night Owl", "Late-night sleep warning"),
    CARING_MALAYALAM("Caring Nudge", "Gentle funny reminder");

    companion object {
        fun fromRaw(raw: String?): OveruseRoastTone =
            entries.firstOrNull { it.name == raw } ?: FUNNY_ROAST
    }
}

enum class OveruseVoicePersona(
    val displayName: String,
    val malayalamTag: String,
    val subtitle: String,
    val pitch: Float,
    val speechRate: Float,
    val geminiVoiceName: String,
    val introMalayalam: String,
    val introManglish: String
) {
    MASS_HERO_STYLE(
        displayName = "Mass Hero Style",
        malayalamTag = "മോനേ ദിനേശാ സ്റ്റൈൽ",
        subtitle = "Warm deep hero voice • Natural Malayalam",
        pitch = 0.94f,
        speechRate = 0.96f,
        geminiVoiceName = "Charon",
        introMalayalam = "എടാ മോനേ... സവാരി ഗിരി ഗിരി!",
        introManglish = "Eda mone! Savaari giri giri!"
    ),
    KOCHI_COMEDIAN_STYLE(
        displayName = "Kochi Comedy Style",
        malayalamTag = "അളിയാ ഫുൾ സീൻ!",
        subtitle = "Lively comedic punch • Natural Malayalam",
        pitch = 1.04f,
        speechRate = 1.03f,
        geminiVoiceName = "Puck",
        introMalayalam = "അയ്യോ അളിയാ... സീൻ ആകെ കോൺട്രാ ആയല്ലോ!",
        introManglish = "Ayyo aliya, scene contra aayallo!"
    ),
    NAADAN_UNCLE_STYLE(
        displayName = "Naadan Comedy Uncle",
        malayalamTag = "അയ്യോ പൊന്നേ മോനേ!",
        subtitle = "Warm dramatic family tone • Natural Malayalam",
        pitch = 1.02f,
        speechRate = 0.97f,
        geminiVoiceName = "Orus",
        introMalayalam = "അയ്യോ എന്റെ പൊന്നുമോനേ... എന്തൊരു കഷ്ടമാണിത്!",
        introManglish = "Ayyo ente ponne! Enthu kashtamaanu ithu!"
    ),
    VILLAIN_DRAMATIC_STYLE(
        displayName = "Dramatic Villain Roast",
        malayalamTag = "ശശി ആകുമോ?",
        subtitle = "Heavy theatrical thriller • Natural Malayalam",
        pitch = 0.92f,
        speechRate = 0.95f,
        geminiVoiceName = "Fenrir",
        introMalayalam = "നിർത്തടാ! ഇത് എവിടേക്കാണ് നിന്റെ പോക്ക്!",
        introManglish = "Nirthada! Ithu evidekkaanu ninte pokku!"
    ),
    CHILL_FRIEND_STYLE(
        displayName = "Chill Buddy",
        malayalamTag = "മച്ചാനേ ബ്രേക്ക് എടുക്ക്",
        subtitle = "Friendly everyday Malayalam voice",
        pitch = 1.0f,
        speechRate = 1.0f,
        geminiVoiceName = "Zephyr",
        introMalayalam = "ഡാ മച്ചാനേ... ഒരു ചെറിയ കാര്യം പറയട്ടെ!",
        introManglish = "Daa machaane, oru cheriya kaaryam!"
    ),
    MEGASTAR_SWAG_STYLE(
        displayName = "Megastar Don Style",
        malayalamTag = "ബിലാൽ & രാജമാണിക്യം സ്റ്റൈൽ",
        subtitle = "Deep baritone cinema icon • Thrissur/Kochi swag",
        pitch = 0.91f,
        speechRate = 0.94f,
        geminiVoiceName = "Algenib",
        introMalayalam = "എന്താ മോനേ... കൊച്ചി പഴയ കൊച്ചിയല്ല കേട്ടോ!",
        introManglish = "Entha mone... Kochi pazhaya Kochiyalla ketto!"
    ),
    DASHAMOOLAM_COMEDY_STYLE(
        displayName = "Dashamoolam Slapstick",
        malayalamTag = "ദശമൂലം ദാമു & രമണൻ സ്റ്റൈൽ",
        subtitle = "Classic slapstick movie comedian • Hilarious panic",
        pitch = 1.05f,
        speechRate = 1.04f,
        geminiVoiceName = "Sadachbia",
        introMalayalam = "പണി പാളി മോനേ... ഇപ്പൊ എല്ലാം ശശി ആകും!",
        introManglish = "Pani paali mone... ippo ellaam shashi aakum!"
    ),
    CID_DETECTIVE_STYLE(
        displayName = "CID Detective Comedy",
        malayalamTag = "സി.ഐ.ഡി. മൂസ & കല്യാണരാമൻ സ്റ്റൈൽ",
        subtitle = "Quirky movie comedy hero • Fast witty punch",
        pitch = 1.03f,
        speechRate = 1.05f,
        geminiVoiceName = "Iapetus",
        introMalayalam = "അയ്യോ കള്ളാ! നീ ഇവിടെ ഒളിഞ്ഞിരുന്ന് ഫോൺ നോക്കുവാണോ?",
        introManglish = "Ayyo kallaa! Nee ivide olinjirunnu phone nokkuvaano?"
    ),
    CLASSIC_ACTRESS_STYLE(
        displayName = "Malayalam Movie Heroine",
        malayalamTag = "നാടോടിക്കാറ്റ് & മണിച്ചിത്രത്താഴ് നായിക",
        subtitle = "Expressive Malayalam cinema actress • Sweet witty roast",
        pitch = 1.05f,
        speechRate = 0.99f,
        geminiVoiceName = "Kore",
        introMalayalam = "ഹലോ മിസ്റ്റർ... ഇപ്പോഴും ഫോണിൽ തന്നെ നോക്കിയിരിക്കുവാണോ?",
        introManglish = "Hello mister... ippozhum phonil thanne nokki irikkuvaano?"
    ),
    SILENT(
        displayName = "Silent (Text Only)",
        malayalamTag = "വോയ്‌സ് വേണ്ട",
        subtitle = "Show popup without spoken voice",
        pitch = 1.0f,
        speechRate = 1.0f,
        geminiVoiceName = "",
        introMalayalam = "",
        introManglish = ""
    );

    companion object {
        fun fromRaw(raw: String?): OveruseVoicePersona =
            entries.firstOrNull { it.name == raw } ?: MASS_HERO_STYLE
    }
}

@Immutable
data class OveruseAlertConfig(
    val enabled: Boolean = false,
    val thresholdMinutes: Long = AppOveruseAlertEngine.DEFAULT_THRESHOLD_MINUTES,
    val cooldownMinutes: Long = AppOveruseAlertEngine.DEFAULT_COOLDOWN_MINUTES,
    val monitorAllApps: Boolean = true,
    val selectedPackages: Set<String> = AppOveruseAlertEngine.DEFAULT_WATCHED_PACKAGES,
    val tone: OveruseRoastTone = OveruseRoastTone.FUNNY_ROAST,
    val customMessageTemplate: String = "",
    val voicePersona: OveruseVoicePersona = OveruseVoicePersona.MASS_HERO_STYLE,
    val speakOnNotification: Boolean = true
) {
    val shouldSpeakOnNotification: Boolean
        get() = speakOnNotification && voicePersona != OveruseVoicePersona.SILENT
}

@Immutable
data class OveruseDetectionAlert(
    val packageName: String,
    val appName: String,
    val foregroundMs: Long,
    val durationLabel: String,
    val thresholdMinutes: Long,
    val headlineMalayalam: String,
    val funnyMessageMalayalam: String,
    val subtextEnglish: String,
    val detectedAtMs: Long,
    val isPreview: Boolean = false,
    val voicePersona: OveruseVoicePersona = OveruseVoicePersona.MASS_HERO_STYLE,
    val spokenMalayalamScript: String = funnyMessageMalayalam,
    val spokenManglishFallback: String = subtextEnglish,
    val isActiveForegroundApp: Boolean = false,
    val isMostUsedAppToday: Boolean = false,
    val mostUsedAppName: String? = null,
    val mostUsedAppDurationLabel: String? = null,
    val activeSessionDurationLabel: String? = null
)

/**
 * Evaluates foreground app usage against the user's customizable time limits and generates
 * funny Malayalam overuse popup alerts and actor-style spoken voice scripts.
 */
object AppOveruseAlertEngine {

    const val DEFAULT_THRESHOLD_MINUTES: Long = 30L
    const val MIN_THRESHOLD_MINUTES: Long = 5L
    const val MAX_THRESHOLD_MINUTES: Long = 180L
    const val DEFAULT_COOLDOWN_MINUTES: Long = 30L
    const val MAX_CUSTOM_MESSAGE_LENGTH: Int = 220

    val PRESET_THRESHOLD_MINUTES = listOf(5L, 10L, 15L, 30L, 45L, 60L, 90L, 120L)
    val PRESET_COOLDOWN_MINUTES = listOf(15L, 30L, 60L)

    val DEFAULT_WATCHED_PACKAGES = setOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.facebook.katana",
        "com.whatsapp",
        "com.snapchat.android",
        "com.twitter.android",
        "com.x.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill"
    )

    val KNOWN_MONITORABLE_APPS: List<Pair<String, String>> = listOf(
        "com.instagram.android" to "Instagram",
        "com.google.android.youtube" to "YouTube",
        "com.whatsapp" to "WhatsApp",
        "com.facebook.katana" to "Facebook",
        "com.snapchat.android" to "Snapchat",
        "com.twitter.android" to "X",
        "com.android.chrome" to "Chrome",
        "org.telegram.messenger" to "Telegram",
        "com.reddit.frontpage" to "Reddit"
    )

    fun sanitizeThresholdMinutes(minutes: Long): Long =
        minutes.coerceIn(MIN_THRESHOLD_MINUTES, MAX_THRESHOLD_MINUTES)

    fun sanitizeCooldownMinutes(minutes: Long): Long =
        minutes.coerceIn(15L, 180L)

    fun sanitizeCustomMessage(raw: String): String =
        raw.filterNot { it.isISOControl() && it != ' ' }
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(MAX_CUSTOM_MESSAGE_LENGTH)

    fun serializeSelectedPackages(packages: Set<String>): String =
        packages.map { it.trim() }
            .filter { it.isNotEmpty() && !it.contains('|') }
            .sorted()
            .joinToString("|")

    fun parseSelectedPackages(raw: String?): Set<String> {
        if (raw == null) return DEFAULT_WATCHED_PACKAGES
        if (raw.isBlank()) return emptySet()
        return raw.split('|')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun evaluateOveruse(
        report: AppUsageReport,
        config: OveruseAlertConfig,
        selfPackageName: String,
        lastNotifiedByPkgMs: Map<String, Long> = emptyMap(),
        nowMs: Long = System.currentTimeMillis(),
        requireActiveForegroundApp: Boolean = false
    ): OveruseDetectionAlert? {
        if (!config.enabled || !report.hasPermission) return null
        val thresholdMs = sanitizeThresholdMinutes(config.thresholdMinutes) * 60_000L
        val cooldownMs = sanitizeCooldownMinutes(config.cooldownMinutes) * 60_000L

        val mostUsedEntry = report.topApps
            .firstOrNull { entry ->
                entry.packageName.isNotBlank() &&
                    entry.packageName != selfPackageName &&
                    entry.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES
            }

        val activeApp = report.currentForegroundApp?.takeIf { active ->
            active.packageName.isNotBlank() &&
                active.packageName != selfPackageName &&
                active.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES
        }

        // 1) Look at whichever app the user is actively using right now first
        if (activeApp != null) {
            val isWatched = config.monitorAllApps || activeApp.packageName in config.selectedPackages
            val effectiveTodayMs = maxOf(
                activeApp.totalTodayForegroundMs,
                report.topApps.firstOrNull { it.packageName == activeApp.packageName }?.totalForegroundMs ?: 0L
            )
            val lastNotified = lastNotifiedByPkgMs[activeApp.packageName] ?: 0L
            if (!isWatched || effectiveTodayMs < thresholdMs || (nowMs - lastNotified) < cooldownMs) {
                return null
            }
            return buildAlertForApp(
                packageName = activeApp.packageName,
                appName = activeApp.appName,
                foregroundMs = effectiveTodayMs,
                config = config,
                nowMs = nowMs,
                isPreview = false,
                isActiveForegroundApp = true,
                activeSessionMs = activeApp.continuousForegroundMs,
                mostUsedAppName = mostUsedEntry?.appName ?: activeApp.appName,
                mostUsedAppForegroundMs = mostUsedEntry?.totalForegroundMs ?: effectiveTodayMs,
                isMostUsedAppToday = mostUsedEntry == null || mostUsedEntry.packageName == activeApp.packageName
            )
        }

        // When strict active-app mode is enabled (live notifications), never alert when on Home screen,
        // inside ORVI, or with screen off.
        if (requireActiveForegroundApp) {
            return null
        }

        // 2) Historical fallback when explicitly requested without strict active-app constraint
        val candidate = report.topApps
            .asSequence()
            .filter { entry ->
                entry.packageName.isNotBlank() &&
                    entry.packageName != selfPackageName &&
                    entry.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES &&
                    entry.totalForegroundMs >= thresholdMs &&
                    (config.monitorAllApps || entry.packageName in config.selectedPackages)
            }
            .sortedByDescending { it.totalForegroundMs }
            .firstOrNull { entry ->
                val lastNotified = lastNotifiedByPkgMs[entry.packageName] ?: 0L
                (nowMs - lastNotified) >= cooldownMs
            } ?: return null

        return buildAlertForApp(
            packageName = candidate.packageName,
            appName = candidate.appName,
            foregroundMs = candidate.totalForegroundMs,
            config = config,
            nowMs = nowMs,
            isPreview = false,
            isActiveForegroundApp = false,
            mostUsedAppName = mostUsedEntry?.appName ?: candidate.appName,
            mostUsedAppForegroundMs = mostUsedEntry?.totalForegroundMs ?: candidate.totalForegroundMs,
            isMostUsedAppToday = mostUsedEntry == null || mostUsedEntry.packageName == candidate.packageName
        )
    }

    /**
     * Finds the active (or highest-usage) watched app that has reached at least 80% of the limit
     * so we can pre-synthesize and cache its natural Malayalam voice clip ahead of the trigger.
     */
    fun findApproachingAlert(
        report: AppUsageReport,
        config: OveruseAlertConfig,
        selfPackageName: String,
        lastNotifiedByPkgMs: Map<String, Long> = emptyMap(),
        nowMs: Long = System.currentTimeMillis(),
        requireActiveForegroundApp: Boolean = false
    ): OveruseDetectionAlert? {
        if (!config.enabled || !report.hasPermission || !config.shouldSpeakOnNotification) return null
        val thresholdMinutes = sanitizeThresholdMinutes(config.thresholdMinutes)
        val thresholdMs = thresholdMinutes * 60_000L
        val prewarmFloorMs = ((thresholdMs * 4L) / 5L).coerceAtLeast(60_000L)
        val cooldownMs = sanitizeCooldownMinutes(config.cooldownMinutes) * 60_000L

        val mostUsedEntry = report.topApps
            .firstOrNull { entry ->
                entry.packageName.isNotBlank() &&
                    entry.packageName != selfPackageName &&
                    entry.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES
            }

        val activeApp = report.currentForegroundApp?.takeIf { active ->
            active.packageName.isNotBlank() &&
                active.packageName != selfPackageName &&
                active.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES
        }

        if (activeApp != null) {
            val isWatched = config.monitorAllApps || activeApp.packageName in config.selectedPackages
            val effectiveTodayMs = maxOf(
                activeApp.totalTodayForegroundMs,
                report.topApps.firstOrNull { it.packageName == activeApp.packageName }?.totalForegroundMs ?: 0L
            )
            val lastNotified = lastNotifiedByPkgMs[activeApp.packageName] ?: 0L
            if (!isWatched || effectiveTodayMs < prewarmFloorMs || (nowMs - lastNotified) < cooldownMs) {
                return null
            }
            return buildAlertForApp(
                packageName = activeApp.packageName,
                appName = activeApp.appName,
                foregroundMs = maxOf(effectiveTodayMs, thresholdMs),
                config = config,
                nowMs = nowMs,
                isPreview = false,
                isActiveForegroundApp = true,
                activeSessionMs = activeApp.continuousForegroundMs,
                mostUsedAppName = mostUsedEntry?.appName ?: activeApp.appName,
                mostUsedAppForegroundMs = mostUsedEntry?.totalForegroundMs ?: effectiveTodayMs,
                isMostUsedAppToday = mostUsedEntry == null || mostUsedEntry.packageName == activeApp.packageName
            )
        }

        if (requireActiveForegroundApp) {
            return null
        }

        val candidate = report.topApps
            .asSequence()
            .filter { entry ->
                entry.packageName.isNotBlank() &&
                    entry.packageName != selfPackageName &&
                    entry.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES &&
                    entry.totalForegroundMs >= prewarmFloorMs &&
                    (config.monitorAllApps || entry.packageName in config.selectedPackages)
            }
            .sortedByDescending { it.totalForegroundMs }
            .firstOrNull { entry ->
                val lastNotified = lastNotifiedByPkgMs[entry.packageName] ?: 0L
                (nowMs - lastNotified) >= cooldownMs
            } ?: return null

        return buildAlertForApp(
            packageName = candidate.packageName,
            appName = candidate.appName,
            foregroundMs = maxOf(candidate.totalForegroundMs, thresholdMs),
            config = config,
            nowMs = nowMs,
            isPreview = false,
            isActiveForegroundApp = false,
            mostUsedAppName = mostUsedEntry?.appName ?: candidate.appName,
            mostUsedAppForegroundMs = mostUsedEntry?.totalForegroundMs ?: candidate.totalForegroundMs,
            isMostUsedAppToday = mostUsedEntry == null || mostUsedEntry.packageName == candidate.packageName
        )
    }

    fun buildAlertForApp(
        packageName: String,
        appName: String,
        foregroundMs: Long,
        config: OveruseAlertConfig,
        nowMs: Long = System.currentTimeMillis(),
        isPreview: Boolean = false,
        isActiveForegroundApp: Boolean = false,
        activeSessionMs: Long? = null,
        mostUsedAppName: String? = null,
        mostUsedAppForegroundMs: Long? = null,
        isMostUsedAppToday: Boolean = false
    ): OveruseDetectionAlert {
        val cleanApp = appName.trim().ifBlank { "Phone" }
        val durationLabel = AppUsageAnalyzer.formatUsageDuration(foregroundMs.coerceAtLeast(60_000L))
        val activeSessionLabel = activeSessionMs?.takeIf { it >= 10_000L }?.let {
            AppUsageAnalyzer.formatUsageDuration(it)
        }
        val cleanMostUsedName = mostUsedAppName?.trim()?.takeIf { it.isNotBlank() }
        val mostUsedDurationLabel = mostUsedAppForegroundMs?.takeIf { it >= 60_000L }?.let {
            AppUsageAnalyzer.formatUsageDuration(it)
        }
        val safeThreshold = sanitizeThresholdMinutes(config.thresholdMinutes)
        val thresholdLabel = SleepCalculator.formatDuration(safeThreshold)
        val customTemplate = sanitizeCustomMessage(config.customMessageTemplate)
        val persona = config.voicePersona

        val baseFunnyBody = if (customTemplate.isNotEmpty()) {
            val resolved = customTemplate
                .replace("{app}", cleanApp, ignoreCase = true)
                .replace("{time}", durationLabel, ignoreCase = true)
            if (resolved.contains(cleanApp, ignoreCase = true)) {
                resolved
            } else {
                "$cleanApp ($durationLabel) — $resolved"
            }
        } else {
            pickFunnyMalayalamMessage(
                appName = cleanApp,
                durationLabel = durationLabel,
                tone = config.tone,
                persona = persona,
                seed = nowMs / 60_000L
            )
        }

        val funnyBody = if (customTemplate.isEmpty() && isActiveForegroundApp) {
            if (isMostUsedAppToday) {
                "$baseFunnyBody 🏆 (ഇപ്പോൾ തുറന്നിരിക്കുന്നതും ഇന്ന് #1 ഏറ്റവും കൂടുതൽ ഉപയോഗിച്ചതും $cleanApp തന്നെ!)"
            } else if (cleanMostUsedName != null && mostUsedDurationLabel != null) {
                "$baseFunnyBody 📊 (ഇപ്പോൾ $cleanApp-ൽ • ഇന്ന് #1 ഏറ്റവും കൂടുതൽ: $cleanMostUsedName $mostUsedDurationLabel)"
            } else {
                baseFunnyBody
            }
        } else if (customTemplate.isEmpty() && isMostUsedAppToday && cleanMostUsedName != null) {
            "$baseFunnyBody 🏆 (ഇന്ന് #1 ഏറ്റവും കൂടുതൽ ഉപയോഗിച്ച ആപ്പ്)"
        } else {
            baseFunnyBody
        }

        val headline = when {
            isActiveForegroundApp && persona == OveruseVoicePersona.MASS_HERO_STYLE ->
                "മോനേ! ഇപ്പോഴും $cleanApp-ൽ തന്നെയാണോ? 👀😂"
            persona == OveruseVoicePersona.MASS_HERO_STYLE -> "മോനേ ദിനേശാ! കണ്ണ് അടിച്ചു പോകും 👀😂"
            persona == OveruseVoicePersona.MEGASTAR_SWAG_STYLE -> "കൊച്ചി പഴയ കൊച്ചിയല്ല മോനേ! 😎🔥"
            persona == OveruseVoicePersona.DASHAMOOLAM_COMEDY_STYLE -> "പണി പാളി അളിയാ! ഇപ്പൊ ശശി ആകും 😂🤦"
            persona == OveruseVoicePersona.CID_DETECTIVE_STYLE -> "കള്ളാ പിടിയിലായല്ലോ! ഫോൺ താഴെ വെക്ക് 🕵️😂"
            persona == OveruseVoicePersona.CLASSIC_ACTRESS_STYLE -> "ഹലോ മിസ്റ്റർ! കണ്ണിന് കുറച്ച് റെസ്റ്റ് കൊടുക്കൂ 🌸👀"
            persona == OveruseVoicePersona.KOCHI_COMEDIAN_STYLE -> "അളിയാ സീൻ കോൺട്രാ! ഫോൺ വെക്കടാ 😜"
            persona == OveruseVoicePersona.NAADAN_UNCLE_STYLE -> "അയ്യോ പൊന്നേ! ഇത് ഇത്തിരി കൂടുന്നു 👀"
            persona == OveruseVoicePersona.VILLAIN_DRAMATIC_STYLE -> "നിർത്തടാ! ഫോൺ താഴെ വെക്കൂ 🔥😂"
            config.tone == OveruseRoastTone.NIGHT_OWL_ROAST -> "ഉറങ്ങാൻ സമയമായില്ലേ? ഫോൺ വെക്കൂ 🌙😴"
            config.tone == OveruseRoastTone.CARING_MALAYALAM -> "കണ്ണിന് ഒരു ബ്രേക്ക് കൊടുക്കൂ 💙👀"
            else -> "അളിയാ നിർത്ത്! കണ്ണ് അടിച്ചു പോകും 👀😂"
        }

        val durationMinutes = (foregroundMs.coerceAtLeast(60_000L) / 60_000L).coerceAtLeast(1L)
        val spokenDuration = formatDurationForMalayalamSpeech(durationMinutes)
        val mostUsedMinutes = ((mostUsedAppForegroundMs ?: foregroundMs).coerceAtLeast(60_000L) / 60_000L).coerceAtLeast(1L)
        val spokenMostUsedDuration = formatDurationForMalayalamSpeech(mostUsedMinutes)
        val spokenMalayalam = buildSpokenMalayalamLine(
            appName = cleanApp,
            durationLabel = durationLabel,
            funnyBody = baseFunnyBody,
            persona = persona,
            hasCustomTemplate = customTemplate.isNotEmpty(),
            tone = config.tone,
            spokenDurationLabel = spokenDuration,
            isActiveForegroundApp = isActiveForegroundApp,
            isMostUsedAppToday = isMostUsedAppToday,
            mostUsedAppName = cleanMostUsedName,
            spokenMostUsedDurationLabel = spokenMostUsedDuration
        )
        val spokenManglish = buildSpokenManglishLine(
            appName = cleanApp,
            durationLabel = durationLabel,
            tone = config.tone,
            persona = persona,
            isActiveForegroundApp = isActiveForegroundApp,
            isMostUsedAppToday = isMostUsedAppToday,
            mostUsedAppName = cleanMostUsedName
        )

        val subtext = buildString {
            if (isActiveForegroundApp) {
                append("Using $cleanApp right now ($durationLabel today")
                if (activeSessionLabel != null) {
                    append(", $activeSessionLabel current session")
                }
                append(")")
            } else {
                append("$cleanApp reached $durationLabel today")
            }
            append(" • Limit $thresholdLabel")
            if (cleanMostUsedName != null && mostUsedDurationLabel != null) {
                append(" • #1 Most Used: $cleanMostUsedName ($mostUsedDurationLabel)")
            }
        }

        return OveruseDetectionAlert(
            packageName = packageName,
            appName = cleanApp,
            foregroundMs = foregroundMs,
            durationLabel = durationLabel,
            thresholdMinutes = safeThreshold,
            headlineMalayalam = headline,
            funnyMessageMalayalam = funnyBody,
            subtextEnglish = subtext,
            detectedAtMs = nowMs,
            isPreview = isPreview,
            voicePersona = persona,
            spokenMalayalamScript = spokenMalayalam,
            spokenManglishFallback = spokenManglish,
            isActiveForegroundApp = isActiveForegroundApp,
            isMostUsedAppToday = isMostUsedAppToday,
            mostUsedAppName = cleanMostUsedName,
            mostUsedAppDurationLabel = mostUsedDurationLabel,
            activeSessionDurationLabel = activeSessionLabel
        )
    }

    fun formatDurationForMalayalamSpeech(totalMinutes: Long): String {
        val safeMinutes = totalMinutes.coerceAtLeast(1L)
        val hours = safeMinutes / 60L
        val mins = safeMinutes % 60L
        return when {
            hours == 0L -> "$mins മിനിറ്റ്"
            hours == 1L && mins == 0L -> "ഒരു മണിക്കൂർ"
            hours == 1L -> "ഒരു മണിക്കൂർ $mins മിനിറ്റ്"
            mins == 0L -> "$hours മണിക്കൂർ"
            else -> "$hours മണിക്കൂർ $mins മിനിറ്റ്"
        }
    }

    fun normalizeDurationTokensForMalayalamSpeech(rawText: String): String {
        var text = rawText
        text = Regex("\\b(\\d+)h\\s*(\\d+)m\\b", RegexOption.IGNORE_CASE).replace(text) { m ->
            val h = m.groupValues[1].toLongOrNull() ?: 0L
            val min = m.groupValues[2].toLongOrNull() ?: 0L
            formatDurationForMalayalamSpeech(h * 60L + min)
        }
        text = Regex("\\b(\\d+)h\\b", RegexOption.IGNORE_CASE).replace(text) { m ->
            val h = m.groupValues[1].toLongOrNull() ?: 1L
            formatDurationForMalayalamSpeech(h * 60L)
        }
        text = Regex("\\b(\\d+)m\\b", RegexOption.IGNORE_CASE).replace(text) { m ->
            val min = m.groupValues[1].toLongOrNull() ?: 1L
            formatDurationForMalayalamSpeech(min)
        }
        return text
            .replace("—", ", ")
            .replace(" - ", ", ")
            .replace("(", ", ")
            .replace(")", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun buildSpokenMalayalamLine(
        appName: String,
        durationLabel: String,
        funnyBody: String,
        persona: OveruseVoicePersona,
        hasCustomTemplate: Boolean = false,
        tone: OveruseRoastTone = OveruseRoastTone.FUNNY_ROAST,
        spokenDurationLabel: String = normalizeDurationTokensForMalayalamSpeech(durationLabel),
        isActiveForegroundApp: Boolean = false,
        isMostUsedAppToday: Boolean = false,
        mostUsedAppName: String? = null,
        spokenMostUsedDurationLabel: String = spokenDurationLabel
    ): String {
        val cleanText = normalizeDurationTokensForMalayalamSpeech(stripEmojiAndSymbols(funnyBody))
        if (persona == OveruseVoicePersona.SILENT) return cleanText
        val intro = persona.introMalayalam
        val mostUsedSuffix = when {
            isActiveForegroundApp && isMostUsedAppToday ->
                " ഇന്ന് ഏറ്റവും കൂടുതൽ സമയം ചെലവഴിച്ചതും ഇതേ $appName-ൽ തന്നെയാണ്!"
            isActiveForegroundApp && !isMostUsedAppToday &&
                !mostUsedAppName.isNullOrBlank() && !mostUsedAppName.equals(appName, ignoreCase = true) ->
                " ഇന്ന് ഇതുവരെ ഏറ്റവും കൂടുതൽ ഉപയോഗിച്ച ആപ്പ് $mostUsedAppName ആണ്, $spokenMostUsedDurationLabel ആയി!"
            isMostUsedAppToday ->
                " ഇന്ന് ഏറ്റവും കൂടുതൽ ഉപയോഗിച്ചത് $appName ആണ്!"
            else -> ""
        }
        return if (hasCustomTemplate) {
            if (intro.isNotBlank()) "$intro $cleanText$mostUsedSuffix" else "$cleanText$mostUsedSuffix"
        } else {
            val baseLine = when (persona) {
                OveruseVoicePersona.MASS_HERO_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro മോനേ, രാത്രിയായിട്ടും ഇപ്പോൾ $spokenDurationLabel ആയിട്ട് $appName-ൽ തന്നെയാണല്ലോ... നിന്റെ കണ്ണ് അടിച്ചു പോകും, ഫോൺ താഴെ വെച്ച് പോയി ഉറങ്ങ്!"
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro മോനേ, $spokenDurationLabel ആയി നീ $appName നോക്കിക്കൊണ്ടിരിക്കുവാ... കണ്ണിന് ഇത്തിരി റെസ്റ്റ് കൊടുത്തിട്ട് വെള്ളം കുടിക്കൂ."
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro നീയിത് ഇപ്പോഴും $appName-ൽ തന്നെയാ ഇരിക്കുന്നേ... $spokenDurationLabel കഴിഞ്ഞല്ലോ! നിന്റെ കണ്ണ് അടിച്ചു പോകും മോനേ, ഒന്ന് ഫോൺ താഴെ വെച്ചേ!"
                }
                OveruseVoicePersona.KOCHI_COMEDIAN_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro അളിയാ, പാതിരാത്രി ആയിട്ടും $spokenDurationLabel ആയി നീ $appName തോണ്ടിക്കൊണ്ടിരിക്കുവാണോ? കണ്ണ് പോയിട്ട് നാളെ പണി കിട്ടും, ഫോൺ വെച്ച് ഉറങ്ങടാ!"
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro അളിയാ, $spokenDurationLabel ആയി $appName തന്നെ നോക്കിയിരിക്കുവാണല്ലോ! കണ്ണ് തളരും, ഒന്ന് എണീറ്റ് വെള്ളം കുടിച്ച് വാടാ!"
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro നീ ഇപ്പോഴും $appName തന്നെ നോക്കുവാണോ! $spokenDurationLabel കഴിഞ്ഞു അളിയാ... ഇപ്പൊ കണ്ണ് ചുവന്ന് തക്കാളി പോലെ ആകും, വേഗം ഫോൺ മാറ്റിവെക്ക്!"
                }
                OveruseVoicePersona.NAADAN_UNCLE_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro മോനേ, രാത്രി $spokenDurationLabel ആയിട്ടും ഈ $appName വിടാറായില്ലേ? കണ്ണ് അടിച്ചു പോകും, വേഗം പോയി കിടന്നുറങ്ങ്!"
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro എന്റെ കുഞ്ഞേ, $spokenDurationLabel ആയി നീ $appName ഉപയോഗിക്കുന്നു... പോയി കുറച്ച് വെള്ളം കുടിച്ച് കണ്ണിന് റെസ്റ്റ് കൊടുക്കടാ!"
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro $spokenDurationLabel ആയിട്ടും നിനക്കീ $appName വിട്ട് പോകാൻ തോന്നുന്നില്ലേ? പോയി വെള്ളം കുടിച്ച് കണ്ണിന് ഇത്തിരി റെസ്റ്റ് കൊടുക്ക്!"
                }
                OveruseVoicePersona.VILLAIN_DRAMATIC_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro രാത്രി ഇത്രയും നേരമായി, $spokenDurationLabel ആയി നീ $appName തന്നെ നോക്കിക്കൊണ്ടിരിക്കുവാ... ഇപ്പോൾ തന്നെ ഫോൺ ലോക്ക് ചെയ്ത് ഉറങ്ങ്!"
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro $spokenDurationLabel ആയി നീ $appName ഉപയോഗിക്കുവാ... കണ്ണിന് നല്ല വിശ്രമം വേണം, ഇപ്പോൾ തന്നെ ഫോൺ മാറ്റിവെക്കൂ!"
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro കൂടുതൽ നേരം മൊബൈലിൽ $appName ഉപയോഗിച്ചാൽ കണ്ണ് അടിച്ചു പോകും! $spokenDurationLabel ആയി, ഇപ്പോൾ തന്നെ ഫോൺ താഴെ വെച്ചോ!"
                }
                OveruseVoicePersona.CHILL_FRIEND_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro രാത്രി $spokenDurationLabel ആയി $appName നോക്കുന്നുണ്ടേ... ഉറങ്ങാൻ സമയമായി അളിയാ, ഫോൺ വെച്ച് റെസ്റ്റ് എടുക്ക്."
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro $spokenDurationLabel ആയി നീ $appName ഉപയോഗിക്കുന്നുണ്ടേ. കണ്ണിന് നല്ല ക്ഷീണം വരും, ഒരു അഞ്ച് മിനിറ്റ് ബ്രേക്ക് എടുത്താലോ?"
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro $spokenDurationLabel ആയിട്ട് നീ $appName-ൽ തന്നെയാണല്ലോ... കണ്ണ് അടിച്ചു പോകുന്നതിന് മുൻപ് ഒരു ചെറിയ ബ്രേക്ക് എടുക്ക് മച്ചാനേ!"
                }
                OveruseVoicePersona.MEGASTAR_SWAG_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro രാത്രി $spokenDurationLabel ആയിട്ടും നീ $appName വിട്ടില്ലേ? സ്റ്റൈൽ ആയിട്ട് ഫോൺ ലോക്ക് ചെയ്ത് പോയി കിടന്നുറങ്ങ് മോനേ!"
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro $spokenDurationLabel ആയി നീ $appName നോക്കുന്നു... കണ്ണിന്റെ കാര്യത്തിൽ വിട്ടുവീഴ്ച വേണ്ട, ഇപ്പോൾ ഒന്ന് റെസ്റ്റ് എടുക്കൂ."
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro മോനേ, ഈ $appName കളി ഇത്തിരി കൂടുന്നുണ്ട് കേട്ടോ! $spokenDurationLabel കഴിഞ്ഞു — കണ്ണ് അടിച്ചു പോയാൽ പിന്നെ സിബിഐ വന്നാലും രക്ഷയില്ല!"
                }
                OveruseVoicePersona.DASHAMOOLAM_COMEDY_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro അയ്യോ പണി പാളിയല്ലോ! രാത്രി $spokenDurationLabel ആയിട്ടും നീ $appName തോണ്ടിക്കൊണ്ടിരിക്കുവാണോ? പോയി ഉറങ്ങടാ!"
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro മക്കളേ, $spokenDurationLabel ആയി $appName നോക്കിയാൽ നമ്മൾ രണ്ടുപേരും ക്ഷീണിക്കും... ഒന്ന് എണീറ്റ് വെള്ളം കുടിക്ക്!"
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro ചതിച്ചതാ അളിയാ! $spokenDurationLabel ആയി $appName നോക്കിയിരുന്നാൽ കണ്ണ് രണ്ടും കലങ്ങിപ്പോകും... ഇപ്പൊ തന്നെ ഫോൺ താഴെ വെക്ക്!"
                }
                OveruseVoicePersona.CID_DETECTIVE_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro രാത്രി $spokenDurationLabel ആയി ഈ $appName-ൽ എന്താ ഇത്ര വലിയ ചാരപ്പണി? എനിക്ക് തോന്നി! വേഗം ഫോൺ വെച്ച് ഉറങ്ങ്!"
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro $spokenDurationLabel ആയി $appName ഉപയോഗിച്ചു കഴിഞ്ഞു. കണ്ണിന്റെ ആരോഗ്യം പ്രധാനമാണ്, ഇപ്പോൾ ഒരു ചെറിയ ബ്രേക്ക് എടുക്കൂ!"
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro നിന്നെ പിടിച്ചു! $spokenDurationLabel ആയി $appName-ൽ തന്നെയാണല്ലേ? കണ്ണ് അടിച്ചു പോകുന്നതിന് മുൻപ് ഫോൺ മാറ്റി വെച്ചേ!"
                }
                OveruseVoicePersona.CLASSIC_ACTRESS_STYLE -> when (tone) {
                    OveruseRoastTone.NIGHT_OWL_ROAST ->
                        "$intro രാത്രി $spokenDurationLabel ആയിട്ടും $appName നിർത്താറായില്ലേ? ഉറക്കമില്ലെങ്കിൽ നാളെ കണ്ണ് ക്ഷീണിക്കും, വേഗം പോയി ഉറങ്ങൂ!"
                    OveruseRoastTone.CARING_MALAYALAM ->
                        "$intro $spokenDurationLabel ആയി $appName ഉപയോഗിക്കുന്നുണ്ട് കേട്ടോ... കണ്ണിന് ഇത്തിരി വിശ്രമം കൊടുത്തിട്ട് വെള്ളം കുടിക്കൂ."
                    OveruseRoastTone.FUNNY_ROAST ->
                        "$intro ഇത്രയും നേരം, $spokenDurationLabel ആയി $appName നോക്കിയാൽ ആ കണ്ണിന് എന്താ പാട്? വേഗം ഫോൺ താഴെ വെച്ച് ഒന്ന് ചിരിക്കൂ!"
                }
                OveruseVoicePersona.SILENT -> cleanText
            }
            stripEmojiAndSymbols(baseLine + mostUsedSuffix)
        }
    }

    fun buildSpokenManglishLine(
        appName: String,
        durationLabel: String,
        tone: OveruseRoastTone,
        persona: OveruseVoicePersona,
        isActiveForegroundApp: Boolean = false,
        isMostUsedAppToday: Boolean = false,
        mostUsedAppName: String? = null
    ): String {
        val intro = persona.introManglish
        val core = when (tone) {
            OveruseRoastTone.NIGHT_OWL_ROAST ->
                "Nee kooduthal neram raathri $appName nokki irikkunnu, $durationLabel aayi! Kannu adichu pokum, poyi urangu!"
            OveruseRoastTone.CARING_MALAYALAM ->
                "Snehathode parayukayaanu, $appName upayogam $durationLabel aayi! Kanninu oru cheriya break edukku."
            OveruseRoastTone.FUNNY_ROAST ->
                "Nee kooduthal neram $appName use cheythu, $durationLabel aayi! Ninte kannu adichu pokum, onnu phone veche!"
        }
        val mostUsedNote = when {
            isActiveForegroundApp && isMostUsedAppToday ->
                " Innu ettom kooduthal use cheythathum ithe $appName thanne!"
            isActiveForegroundApp && !mostUsedAppName.isNullOrBlank() && !mostUsedAppName.equals(appName, ignoreCase = true) ->
                " Innu #1 most used $mostUsedAppName aanu."
            else -> ""
        }
        return if (intro.isNotBlank()) "$intro $core$mostUsedNote" else "$core$mostUsedNote"
    }

    fun stripEmojiAndSymbols(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val charCount = Character.charCount(cp)
            val type = Character.getType(cp)
            val isEmojiOrSymbol = type == Character.OTHER_SYMBOL.toInt() ||
                type == Character.SURROGATE.toInt() ||
                cp == 0xFE0F || cp == 0x200D
            if (!isEmojiOrSymbol) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun pickFunnyMalayalamMessage(
        appName: String,
        durationLabel: String,
        tone: OveruseRoastTone,
        persona: OveruseVoicePersona = OveruseVoicePersona.MASS_HERO_STYLE,
        seed: Long = 0L
    ): String {
        if (persona == OveruseVoicePersona.MASS_HERO_STYLE && tone == OveruseRoastTone.FUNNY_ROAST) {
            val heroPool = listOf(
                "മോനേ ദിനേശാ! നീ കൂടുതൽ നേരം $appName ഉപയോഗിച്ചു ($durationLabel)! നിന്റെ കണ്ണ് അടിച്ചു പോകും, ഒന്ന് ഫോൺ വെച്ചേ! 😎😂",
                "സവാരി ഗിരി ഗിരി! $durationLabel ആയി $appName-ൽ തന്നെ ആണല്ലോ — കണ്ണിനും മൊബൈലിനും ഇത്തിരി റെസ്റ്റ് കൊടുക്ക്! 📱🔥",
                "നീ എത്ര നേരം $appName ഉപയോഗിച്ചു ($durationLabel)! ചാർജും തീരും കണ്ണും അടിച്ചു പോകും, വേഗം ബ്രേക്ക് എടുക്ക്! 👀😂"
            )
            val idx = ((seed % heroPool.size) + heroPool.size) % heroPool.size
            return heroPool[idx.toInt()]
        }
        if (persona == OveruseVoicePersona.KOCHI_COMEDIAN_STYLE && tone == OveruseRoastTone.FUNNY_ROAST) {
            val kochiPool = listOf(
                "അയ്യോ അളിയാ സീൻ കോൺട്രാ! $durationLabel ആയി $appName നോക്കിയിരുന്നാൽ കണ്ണ് ചുവന്ന് തക്കാളി പോലെ ആകും! 🍅😂",
                "ഇത്രയും നേരം ($durationLabel) $appName-ൽ എന്താ ഇത്ര ബിസി? നിന്റെ കണ്ണ് അടിച്ചു പോകും അളിയാ, ഫോൺ താഴെ വെക്ക്! 😜📱"
            )
            val idx = ((seed % kochiPool.size) + kochiPool.size) % kochiPool.size
            return kochiPool[idx.toInt()]
        }
        if (persona == OveruseVoicePersona.MEGASTAR_SWAG_STYLE && tone == OveruseRoastTone.FUNNY_ROAST) {
            val megastarPool = listOf(
                "കൊച്ചി പഴയ കൊച്ചിയല്ല മോനേ! $durationLabel ആയി $appName കളി ഇത്തിരി കൂടുന്നു — കണ്ണ് അടിച്ചു പോയാൽ സിബിഐ വന്നാലും രക്ഷയില്ല! 😎🔥",
                "ബിലാൽ സ്റ്റൈലിൽ പറയുകയാ — $durationLabel ആയി $appName നോക്കിയാൽ മതി, ഇനി ഫോൺ ലോക്ക് ചെയ്ത് റെസ്റ്റ് എടുക്ക്! 🎬📱"
            )
            val idx = ((seed % megastarPool.size) + megastarPool.size) % megastarPool.size
            return megastarPool[idx.toInt()]
        }
        if (persona == OveruseVoicePersona.DASHAMOOLAM_COMEDY_STYLE && tone == OveruseRoastTone.FUNNY_ROAST) {
            val damuPool = listOf(
                "ചതിച്ചതാ അളിയാ! $durationLabel ആയി $appName നോക്കിയിരുന്നാൽ പണി പാളും, കണ്ണ് രണ്ടും കലങ്ങിപ്പോകും! 😂🤦",
                "ഞാൻ ഗൾഫിൽ പോയിട്ട് വരാം, അപ്പോഴേക്കും നീ $appName ($durationLabel) ഒന്ന് നിർത്തുമോ മോനേ? കണ്ണ് അടിച്ചു പോകും! 😜🔥"
            )
            val idx = ((seed % damuPool.size) + damuPool.size) % damuPool.size
            return damuPool[idx.toInt()]
        }
        if (persona == OveruseVoicePersona.CID_DETECTIVE_STYLE && tone == OveruseRoastTone.FUNNY_ROAST) {
            val cidPool = listOf(
                "നിന്നെ പിടിച്ചു കള്ളാ! $durationLabel ആയി $appName-ൽ എന്താ ഇത്ര വലിയ ചാരപ്പണി? കണ്ണ് അടിച്ചു പോകും, ഫോൺ വെക്ക്! 🕵️😂",
                "എനിക്ക് അപ്പോഴേ തോന്നി! $durationLabel തുടർച്ചയായി $appName നോക്കിയാൽ കണ്ണാടി വെക്കേണ്ടി വരും, വേഗം ബ്രേക്ക് എടുക്ക്! 🔍📱"
            )
            val idx = ((seed % cidPool.size) + cidPool.size) % cidPool.size
            return cidPool[idx.toInt()]
        }
        if (persona == OveruseVoicePersona.CLASSIC_ACTRESS_STYLE && tone == OveruseRoastTone.FUNNY_ROAST) {
            val actressPool = listOf(
                "ഹലോ മിസ്റ്റർ! $durationLabel ആയി $appName നോക്കിയാൽ ആ കണ്ണിന് എന്താ പാട്? വേഗം ഫോൺ താഴെ വെച്ച് ഒന്ന് ചിരിക്കൂ! 🌸😂",
                "ഇത്രയും നേരം ($durationLabel) $appName-ൽ തന്നെ നോക്കിയിരിക്കുവാണോ? കണ്ണിന് ഇത്തിരി റെസ്റ്റ് കൊടുക്കൂ! 💙📱"
            )
            val idx = ((seed % actressPool.size) + actressPool.size) % actressPool.size
            return actressPool[idx.toInt()]
        }

        val lower = appName.lowercase()
        val isReelSocial = lower.contains("instagram") ||
            lower.contains("youtube") ||
            lower.contains("tiktok") ||
            lower.contains("facebook") ||
            lower.contains("snapchat")

        val pool = when (tone) {
            OveruseRoastTone.FUNNY_ROAST -> {
                if (isReelSocial) {
                    listOf(
                        "നീ എത്ര നേരം $appName ഉപയോഗിച്ചു ($durationLabel)! നിന്റെ കണ്ണ് അടിച്ചു പോകും, ഒന്ന് ഫോൺ വെച്ചേ! 👀😂",
                        "$appName-ൽ $durationLabel ആയി എന്താ ഇത്ര റീൽസ്? നിന്റെ കണ്ണ് ഇപ്പൊ ചുവന്ന് തക്കാളി പോലെ ആകും! 🍅📱",
                        "അളിയാ നിർത്ത്! $durationLabel തുടർച്ചയായി $appName നോക്കിയാൽ കണ്ണാടി വെക്കേണ്ടി വരും, വേഗം ബ്രേക്ക് എടുക്ക്! 😜",
                        "ഫോൺ ചാർജും തീരും, നിന്റെ കണ്ണും അടിച്ചു പോകും! $appName ഉപയോഗം $durationLabel ആയി — ഒന്ന് വെള്ളം കുടിച്ചിട്ട് വാ! 💧😂"
                    )
                } else {
                    listOf(
                        "നീ എത്ര നേരം $appName ഉപയോഗിച്ചു ($durationLabel)! നിന്റെ കണ്ണ് അടിച്ചു പോകും — ഒന്ന് കണ്ണു ചിമ്മി ബ്രേക്ക് എടുക്ക്! 👀😂",
                        "ഹലോ ബോസ്! $durationLabel ആയി $appName-ൽ തന്നെ ആണല്ലോ — കണ്ണിനും ഫോണിനും ഇത്തിരി റെസ്റ്റ് കൊടുക്ക്! 📱😜",
                        "$appName-ൽ $durationLabel കഴിഞ്ഞു! കണ്ണ് അടിച്ചു പോകുന്നതിന് മുൻപ് ഒരു 5 മിനിറ്റ് ഫോൺ മാറ്റി വെച്ചേ! 🔋😄"
                    )
                }
            }
            OveruseRoastTone.NIGHT_OWL_ROAST -> listOf(
                "രാത്രി ഇത്രയും നേരം ($durationLabel) $appName നോക്കിയിരുന്നാൽ നാളെ എണീക്കാൻ പറ്റുമോ? കണ്ണ് അടിച്ചു പോകും, പോയി ഉറങ്ങ്! 🌙😴",
                "ഉറക്കം നിന്നെ കാത്തിരിക്കുന്നു, നീ ഇപ്പോഴും $appName-ൽ ($durationLabel)! ഫോൺ ലോക്ക് ആക്കി കണ്ണിന് റെസ്റ്റ് കൊടുക്കൂ! 🛌✨",
                "$appName-ൽ $durationLabel രാത്രി സ്ക്രോൾ മതിയാക്കൂ! നാളെ നല്ല ഉന്മേഷത്തിന് ഇപ്പൊത്തന്നെ ഫോൺ താഴെ വെക്കാം. 🌌💤"
            )
            OveruseRoastTone.CARING_MALAYALAM -> listOf(
                "സ്നേഹത്തോടെ പറയുകയാണ് — $durationLabel ആയി $appName ഉപയോഗിക്കുന്നു! നിന്റെ കണ്ണ് ക്ഷീണിക്കും, ഒന്ന് വിശ്രമിക്കൂ. 💙👀",
                "കണ്ണിന്റെ ആരോഗ്യത്തിന് വേണ്ടി ഒരു ചെറിയ ബ്രേക്ക്! $appName ഉപയോഗം ഇന്ന് $durationLabel എത്തി. 🌿😊",
                "ഒന്ന് എണീറ്റ് നടക്കൂ, വെള്ളം കുടിക്കൂ — $appName ($durationLabel) അല്പം കഴിഞ്ഞ് തുടരാം! 💧✨"
            )
        }
        val idx = ((seed % pool.size) + pool.size) % pool.size
        return pool[idx.toInt()]
    }
}
