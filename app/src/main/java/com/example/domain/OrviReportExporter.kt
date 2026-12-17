package com.example.domain

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.ai.OrviAiCoachManager
import com.example.data.model.ActivityLevel
import com.example.data.model.ConfidenceLevel
import com.example.data.model.DetectionSource
import com.example.data.model.GymWorkoutLog
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SessionStatus
import com.example.data.model.SleepSession
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.VitalsSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class ReportShareResult(
    val launched: Boolean,
    val message: String
)

object OrviReportExporter {

    private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

    fun clearCachedReports(context: Context) {
        runCatching {
            val reportsDir = File(context.applicationContext.cacheDir, "reports")
            if (reportsDir.exists() && reportsDir.isDirectory) {
                reportsDir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        runCatching { file.delete() }
                    }
                }
            }
        }
    }

    /**
     * Builds a clean, plain-language report with zero code syntax, zero JSON braces,
     * and zero internal identifiers. Ready for reading, printing, or WhatsApp sharing.
     */
    fun buildReadableReportText(
        bundle: SomnaDashboardBundle,
        vitals: VitalsSnapshot? = null,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val dateStamp = formatFullDateTime(nowMs)
        val profile = bundle.profile
        val displayName = OrviAiCoachManager.sanitizePromptInput(
            profile?.displayName ?: "Sleeper",
            80
        ).ifBlank { "Sleeper" }

        val sb = StringBuilder()
        sb.appendLine("ZORA — Sleep & Recovery Report")
        sb.appendLine("Generated: $dateStamp")
        sb.appendLine("----------------------------------------")
        sb.appendLine()

        // Profile Summary
        sb.appendLine("PROFILE & GOALS")
        sb.appendLine("Name: $displayName")
        if (profile != null) {
            sb.appendLine("Daily Sleep Goal: ${SleepCalculator.formatDuration(profile.sleepGoalMinutes)}")
            sb.appendLine(
                "Target Schedule: Bedtime ${SleepCalculator.formatMinutesOfDay(profile.preferredBedtimeMinutes)}" +
                    "  |  Wake ${SleepCalculator.formatMinutesOfDay(profile.preferredWakeMinutes)}"
            )
            sb.appendLine("Activity Level: ${ActivityLevel.fromRaw(profile.activityLevel).label}")
            sb.appendLine("Current Streak: ${profile.streakCount} day(s)")
            if (profile.personalBestSleepMinutes > 0L) {
                sb.appendLine("Personal Best Sleep: ${SleepCalculator.formatDuration(profile.personalBestSleepMinutes)}")
            }
        }
        sb.appendLine()

        // Current Vitals
        val liveHr = vitals?.effectiveLatestHeartRateBpm
        val stepsToday = vitals?.effectiveStepsToday
        if (liveHr != null || stepsToday != null || !vitals?.liveWatchName.isNullOrBlank()) {
            sb.appendLine("CURRENT VITALS")
            vitals?.liveWatchName?.takeIf { it.isNotBlank() }?.let { watch ->
                val batteryNote = vitals.liveWatchBatteryPercent?.let { " (Battery $it%)" }.orEmpty()
                sb.appendLine("Connected Smartwatch: $watch$batteryNote")
            }
            liveHr?.let { sb.appendLine("Latest Heart Rate: $it BPM") }
            stepsToday?.let {
                val formattedSteps = NumberFormat.getIntegerInstance(Locale.getDefault()).format(it)
                sb.appendLine("Today's Steps: $formattedSteps steps")
            }
            sb.appendLine()
        }

        // Sleep Sessions
        sb.appendLine("SLEEP HISTORY (${bundle.sessions.size} recorded)")
        if (bundle.sessions.isEmpty()) {
            sb.appendLine("No sleep sessions recorded yet.")
        } else {
            bundle.sessions.take(14).forEachIndexed { idx, session ->
                appendReadableSession(sb, idx + 1, session)
                sb.appendLine()
            }
            if (bundle.sessions.size > 14) {
                sb.appendLine("(+ ${bundle.sessions.size - 14} earlier sleep sessions saved in ZORA)")
                sb.appendLine()
            }
        }

        // Recovery Summary
        sb.appendLine("RECOVERY & READINESS (${bundle.recoveryRecords.size} recorded)")
        if (bundle.recoveryRecords.isEmpty()) {
            sb.appendLine("No recovery records calculated yet.")
        } else {
            bundle.recoveryRecords.take(14).forEachIndexed { idx, rec ->
                appendReadableRecovery(sb, idx + 1, rec)
                sb.appendLine()
            }
        }

        // Gym & Workout Summary
        sb.appendLine("GYM & WORKOUT TRACKING (${bundle.gymWorkouts.size} completed)")
        bundle.gymDailySummary?.let { gymSummary ->
            val selectedLabel = gymSummary.selectedWorkoutTitles.joinToString(" + ").ifBlank { "Push Day" }
            sb.appendLine("Active Gym Focus: $selectedLabel  |  Planned Exercises Completed Today: ${gymSummary.checkedExerciseCount}/${gymSummary.totalPlannedExercises}")
            sb.appendLine(
                "Today's Water Intake: ${String.format(Locale.US, "%.1f", gymSummary.waterIntakeLiters)} L / " +
                    "${String.format(Locale.US, "%.1f", gymSummary.waterTargetLiters)} L target (Body Weight ${gymSummary.bodyWeightKg} kg)"
            )
        }
        if (bundle.gymWorkouts.isEmpty()) {
            sb.appendLine("No gym workouts logged yet.")
            sb.appendLine()
        } else {
            val totalMinutes = bundle.gymWorkouts.sumOf { it.durationMinutes }
            sb.appendLine("Total Workouts Completed: ${bundle.gymWorkouts.size}  |  Total Training Time: ${totalMinutes} min")
            sb.appendLine()
            bundle.gymWorkouts.take(14).forEachIndexed { idx, workout ->
                appendReadableGymWorkout(sb, idx + 1, workout)
                sb.appendLine()
            }
            if (bundle.gymWorkouts.size > 14) {
                sb.appendLine("(+ ${bundle.gymWorkouts.size - 14} earlier gym workouts saved in ZORA)")
                sb.appendLine()
            }
        }

        sb.appendLine("----------------------------------------")
        sb.appendLine("Note: Phone activity estimates rest windows; connect Health Connect or a smartwatch for verified sleep stages and heart metrics.")
        return sb.toString().trim()
    }

    private fun appendReadableSession(sb: StringBuilder, index: Int, s: SleepSession) {
        val dateLabel = SleepCalculator.formatShortDate(s.sessionDateKey)
        val bedTime = SleepCalculator.formatTimeOfDay(s.effectiveStartMs)
        val wakeTime = s.effectiveWakeMs?.let { SleepCalculator.formatTimeOfDay(it) } ?: "In Progress"
        val duration = SleepCalculator.formatDuration(s.actualSleepMinutes ?: s.totalRestMinutes)
        val statusLabel = SessionStatus.fromRaw(s.sessionStatus).label
        val sourceLabel = DetectionSource.fromRaw(s.detectionSource).label
        val confidenceLabel = ConfidenceLevel.fromRaw(s.confidenceLevel).label

        sb.appendLine("$index. $dateLabel — $statusLabel")
        sb.appendLine("   Time: $bedTime to $wakeTime  |  Duration: $duration")
        sb.appendLine("   Sleep Score: ${s.sleepScore}/100  |  Consistency: ${s.sleepConsistencyScore}%")
        if (s.hasVerifiedSleepDuration) {
            val eff = s.sleepEfficiencyPercent?.let { "  |  Efficiency: $it%" }.orEmpty()
            sb.appendLine("   Verified Sleep: ${SleepCalculator.formatDuration(s.actualSleepMinutes ?: 0L)}$eff")
        }
        if (s.hasMeasuredSleepStages) {
            sb.appendLine(
                "   Stages: Deep ${s.deepMinutes ?: 0L}m, REM ${s.remMinutes ?: 0L}m, Light ${s.lightMinutes ?: 0L}m"
            )
        }
        sb.appendLine("   Source: $sourceLabel ($confidenceLabel)")
        s.notes?.takeIf { it.isNotBlank() }?.let { note ->
            sb.appendLine("   Note: ${OrviAiCoachManager.sanitizePromptInput(note, 300)}")
        }
    }

    private fun appendReadableRecovery(sb: StringBuilder, index: Int, r: RecoveryRecord) {
        val dateLabel = SleepCalculator.formatShortDate(r.measurementDateKey)
        val statusLabel = RecoveryStatus.fromRaw(r.recoveryStatus).label
        val scoreText = r.recoveryScore?.let { "$it/100" } ?: "Pending"
        sb.appendLine("$index. $dateLabel — Recovery $scoreText ($statusLabel)")

        val vitalsParts = buildList {
            r.restingHeartRateBpm?.let { add("Resting HR ${it.roundToInt()} BPM") }
            r.hrvRmssdMs?.let { add("HRV ${it.roundToInt()} ms") }
            r.respiratoryRateBrpm?.let { add("Breathing ${String.format(Locale.US, "%.1f", it)} /min") }
            r.stepsCount?.let {
                val formatted = NumberFormat.getIntegerInstance(Locale.getDefault()).format(it)
                add("$formatted steps")
            }
        }
        if (vitalsParts.isNotEmpty()) {
            sb.appendLine("   Metrics: ${vitalsParts.joinToString("  |  ")}")
        }
        if (r.recommendationText.isNotBlank()) {
            sb.appendLine("   Guidance: ${OrviAiCoachManager.sanitizePromptInput(r.recommendationText, 300)}")
        }
    }

    private fun appendReadableGymWorkout(sb: StringBuilder, index: Int, w: GymWorkoutLog) {
        val dateLabel = SleepCalculator.formatShortDate(w.workoutDateKey)
        val workoutTitle = w.workoutNames.joinToString(" + ").ifBlank { "Gym Workout" }
        sb.appendLine("$index. $dateLabel — $workoutTitle (${w.durationMinutes} min)")
        sb.appendLine(
            "   Water Intake: ${String.format(Locale.US, "%.1f", w.waterIntakeLiters)} L / " +
                "${String.format(Locale.US, "%.1f", w.waterTargetLiters)} L target  |  Recovery Steps Done: ${w.recoveryChecklistDone}"
        )
        val doneList = if (w.exercisesCompleted.isNotEmpty()) {
            w.exercisesCompleted.joinToString(", ") { OrviAiCoachManager.sanitizePromptInput(it, 100) }
        } else {
            "Session completed"
        }
        sb.appendLine("   Exercises Done (${w.exercisesCompleted.size}/${w.totalExercisesPlanned}): $doneList")
        if (w.motivationMessage.isNotBlank()) {
            sb.appendLine("   Motivation: ${OrviAiCoachManager.sanitizePromptInput(w.motivationMessage, 300)}")
        }
    }

    /**
     * Generates a clean, multi-page A4 PDF report stored in app cache/reports/.
     */
    suspend fun generateReportPdfFile(
        context: Context,
        bundle: SomnaDashboardBundle,
        vitals: VitalsSnapshot? = null,
        nowMs: Long = System.currentTimeMillis()
    ): File = withContext(Dispatchers.IO) {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        // Keep cache tidy by removing older generated PDFs
        reportsDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".pdf")) {
                runCatching { old.delete() }
            }
        }

        val fileDate = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(nowMs))
        val outFile = File(reportsDir, "ZORA_Sleep_Recovery_Report_$fileDate.pdf")

        val reportText = buildReadableReportText(bundle, vitals, nowMs)
        val document = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842
        val marginX = 42f
        val contentWidth = pageWidth - (marginX * 2f)
        val bottomLimit = pageHeight - 52f

        val bgPaint = Paint().apply { color = Color.WHITE }
        val headerBgPaint = Paint().apply { color = Color.rgb(20, 20, 24) }
        val accentPaint = Paint().apply { color = Color.rgb(255, 107, 107) } // Light Red brand accent
        val rulePaint = Paint().apply {
            color = Color.rgb(230, 232, 238)
            strokeWidth = 1f
        }
        val sectionCardPaint = Paint().apply { color = Color.rgb(250, 246, 246) }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 19f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 178, 178)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(198, 40, 40)
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val itemBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 24, 28)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 58, 66)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(125, 130, 142)
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val lines = reportText.lines()
        val renderedPages = mutableListOf<PdfDocument.Page>()
        var pageNumber = 1

        fun startNewPage(isFirstPage: Boolean): Pair<PdfDocument.Page, Float> {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

            val nextY = if (isFirstPage) {
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 86f, headerBgPaint)
                canvas.drawRect(0f, 82f, pageWidth.toFloat(), 86f, accentPaint)
                canvas.drawText("ZORA — Sleep & Recovery Report", marginX, 40f, titlePaint)
                canvas.drawText(
                    "Generated ${formatFullDateTime(nowMs)}  •  Personal Health Summary",
                    marginX,
                    62f,
                    subtitlePaint
                )
                112f
            } else {
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 4f, accentPaint)
                canvas.drawText("ZORA — Sleep & Recovery Report (Continued)", marginX, 32f, sectionPaint)
                canvas.drawLine(marginX, 42f, pageWidth - marginX, 42f, rulePaint)
                62f
            }
            pageNumber++
            return page to nextY
        }

        var (currentPage, y) = startNewPage(isFirstPage = true)

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > bottomLimit) {
                renderedPages.add(currentPage)
                document.finishPage(currentPage)
                val next = startNewPage(isFirstPage = false)
                currentPage = next.first
                y = next.second
            }
        }

        val sectionHeaders = setOf(
            "PROFILE & GOALS",
            "CURRENT VITALS"
        )

        lines.drop(3).forEach { rawLine ->
            val trimmed = rawLine.trim()
            when {
                trimmed.isEmpty() -> {
                    y += 7f
                }
                trimmed.startsWith("----") -> {
                    ensureSpace(14f)
                    currentPage.canvas.drawLine(marginX, y, pageWidth - marginX, y, rulePaint)
                    y += 12f
                }
                trimmed in sectionHeaders ||
                    trimmed.startsWith("SLEEP HISTORY") ||
                    trimmed.startsWith("RECOVERY & READINESS") ||
                    trimmed.startsWith("GYM & WORKOUT") -> {
                    ensureSpace(28f)
                    val rect = RectF(marginX - 4f, y - 13f, pageWidth - marginX + 4f, y + 7f)
                    currentPage.canvas.drawRoundRect(rect, 5f, 5f, sectionCardPaint)
                    currentPage.canvas.drawText(trimmed, marginX + 4f, y, sectionPaint)
                    y += 20f
                }
                trimmed.firstOrNull()?.isDigit() == true && trimmed.contains(". ") -> {
                    val wrapped = wrapTextToWidth(trimmed, itemBoldPaint, contentWidth)
                    ensureSpace(wrapped.size * 15f + 4f)
                    wrapped.forEach { w ->
                        currentPage.canvas.drawText(w, marginX, y, itemBoldPaint)
                        y += 15f
                    }
                }
                else -> {
                    val isIndented = rawLine.startsWith("   ")
                    val xOffset = if (isIndented) marginX + 12f else marginX
                    val availW = if (isIndented) contentWidth - 12f else contentWidth
                    val wrapped = wrapTextToWidth(trimmed, bodyPaint, availW)
                    ensureSpace(wrapped.size * 14f)
                    wrapped.forEach { w ->
                        currentPage.canvas.drawText(w, xOffset, y, bodyPaint)
                        y += 14f
                    }
                }
            }
        }

        // Draw footer on last page
        currentPage.canvas.drawLine(marginX, pageHeight - 36f, pageWidth - marginX, pageHeight - 36f, rulePaint)
        currentPage.canvas.drawText(
            "ZORA Wellness Report • Page ${pageNumber - 1}",
            marginX,
            pageHeight - 20f,
            footerPaint
        )
        document.finishPage(currentPage)

        FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
        }
        document.close()
        outFile
    }

    suspend fun exportAndSharePdf(
        context: Context,
        bundle: SomnaDashboardBundle,
        vitals: VitalsSnapshot? = null,
        preferWhatsApp: Boolean
    ): ReportShareResult {
        return try {
            val pdfFile = generateReportPdfFile(context, bundle, vitals)
            val authority = "${context.packageName}.fileprovider"
            val pdfUri = FileProvider.getUriForFile(context, authority, pdfFile)
            val summaryCaption = buildShortShareCaption(bundle, vitals)

            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pdfUri)
                putExtra(Intent.EXTRA_SUBJECT, "ZORA Sleep & Recovery Report")
                putExtra(Intent.EXTRA_TEXT, summaryCaption)
                clipData = ClipData.newRawUri("ZORA Sleep & Recovery Report PDF", pdfUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (preferWhatsApp) {
                val waPackage = findInstalledWhatsAppPackage(context)
                if (waPackage != null) {
                    val waIntent = Intent(baseIntent).apply {
                        setPackage(waPackage)
                    }
                    val started = runCatching { context.startActivity(waIntent) }.isSuccess
                    if (started) {
                        return ReportShareResult(true, "Opening WhatsApp with your PDF report...")
                    }
                }
                context.startActivity(
                    Intent.createChooser(baseIntent, context.getString(R.string.export_pdf_chooser))
                )
                ReportShareResult(
                    true,
                    "WhatsApp not detected — opened share sheet so you can send or save the PDF."
                )
            } else {
                context.startActivity(
                    Intent.createChooser(baseIntent, context.getString(R.string.export_pdf_chooser))
                )
                ReportShareResult(true, "PDF report ready to save or share.")
            }
        } catch (_: Exception) {
            ReportShareResult(false, "Unable to generate PDF report.")
        }
    }

    suspend fun exportAndOpenPdf(
        context: Context,
        bundle: SomnaDashboardBundle,
        vitals: VitalsSnapshot? = null
    ): ReportShareResult {
        return try {
            val pdfFile = generateReportPdfFile(context, bundle, vitals)
            val authority = "${context.packageName}.fileprovider"
            val pdfUri = FileProvider.getUriForFile(context, authority, pdfFile)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(pdfUri, "application/pdf")
                clipData = ClipData.newRawUri("ZORA Sleep & Recovery Report PDF", pdfUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(viewIntent, context.getString(R.string.open_pdf_chooser))
            val opened = runCatching { context.startActivity(chooser) }.isSuccess
            if (opened) {
                ReportShareResult(true, "Opening PDF report...")
            } else {
                exportAndSharePdf(context, bundle, vitals, preferWhatsApp = false)
            }
        } catch (_: Exception) {
            ReportShareResult(false, "Unable to open PDF report.")
        }
    }

    fun shareTextReport(
        context: Context,
        bundle: SomnaDashboardBundle,
        vitals: VitalsSnapshot? = null,
        preferWhatsApp: Boolean
    ): ReportShareResult {
        val textReport = buildReadableReportText(bundle, vitals)
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "ZORA Sleep & Recovery Report")
            putExtra(Intent.EXTRA_TEXT, textReport)
        }
        return if (preferWhatsApp) {
            val waPackage = findInstalledWhatsAppPackage(context)
            if (waPackage != null) {
                val waIntent = Intent(baseIntent).apply { setPackage(waPackage) }
                if (runCatching { context.startActivity(waIntent) }.isSuccess) {
                    return ReportShareResult(true, "Opening WhatsApp with your report details...")
                }
            }
            val started = runCatching {
                context.startActivity(
                    Intent.createChooser(baseIntent, context.getString(R.string.export_data_chooser))
                )
            }.isSuccess
            ReportShareResult(
                started,
                if (started) "WhatsApp not detected — opened system share menu." else "No share app available."
            )
        } else {
            val started = runCatching {
                context.startActivity(
                    Intent.createChooser(baseIntent, context.getString(R.string.export_data_chooser))
                )
            }.isSuccess
            ReportShareResult(started, if (started) "Sharing report details..." else "No share app available.")
        }
    }

    private fun findInstalledWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        for (pkg in WHATSAPP_PACKAGES) {
            val installed = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
            if (installed) return pkg
        }
        return null
    }

    private fun buildShortShareCaption(
        bundle: SomnaDashboardBundle,
        vitals: VitalsSnapshot?
    ): String {
        val latest = bundle.sessions.firstOrNull()
        val latestRec = bundle.recoveryRecords.firstOrNull()
        return buildString {
            append("ZORA Sleep & Recovery Report")
            latest?.let {
                append(" • Latest Sleep: ${SleepCalculator.formatDuration(it.actualSleepMinutes ?: it.totalRestMinutes)} (Score ${it.sleepScore}/100)")
            }
            latestRec?.recoveryScore?.let {
                append(" • Recovery: $it/100")
            }
            vitals?.effectiveStepsToday?.let {
                append(" • Steps: $it")
            }
            if (bundle.gymWorkouts.isNotEmpty()) {
                append(" • Gym: ${bundle.gymWorkouts.size} workout(s)")
            }
        }
    }

    private fun wrapTextToWidth(text: String, paint: TextPaint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    current = StringBuilder(word)
                } else {
                    lines.add(word)
                }
            }
        }
        if (current.isNotEmpty()) {
            lines.add(current.toString())
        }
        return lines
    }

    private fun formatFullDateTime(epochMs: Long): String {
        return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US).format(Date(epochMs))
    }
}
