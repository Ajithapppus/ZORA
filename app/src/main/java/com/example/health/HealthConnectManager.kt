package com.example.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectSleepSummary(
    val recordId: String,
    val startMs: Long,
    val endMs: Long,
    val totalSleepMinutes: Long,
    val deepMinutes: Long?,
    val remMinutes: Long?,
    val lightMinutes: Long?,
    val awakeMinutes: Long?,
    val efficiencyPercent: Long?,
    val sourceAppLabel: String = "Health Connect"
)

data class HealthConnectBiometricsSummary(
    val sleepSummary: HealthConnectSleepSummary?,
    val restingHeartRateBpm: Double?,
    val hrvRmssdMs: Double?,
    val respiratoryRateBrpm: Double?,
    val stepsCount: Long?,
    val sourceDeviceName: String
)

data class HeartRatePoint(
    val timestampMs: Long,
    val beatsPerMinute: Long
)

data class HourlyStepsPoint(
    val hourOfDay: Int,
    val steps: Long
)

data class HrvSample(
    val timestampMs: Long,
    val rmssdMillis: Double,
    val sourcePackageName: String = ""
)

data class RestingHrSample(
    val timestampMs: Long,
    val beatsPerMinute: Double,
    val sourcePackageName: String = ""
)

data class RespiratoryRateSample(
    val timestampMs: Long,
    val breathsPerMinute: Double,
    val sourcePackageName: String = ""
)

data class HistoricalBiometricsBatch(
    val hrvSamples: List<HrvSample> = emptyList(),
    val restingHrSamples: List<RestingHrSample> = emptyList(),
    val respiratoryRateSamples: List<RespiratoryRateSample> = emptyList(),
    val hasHrvPermission: Boolean = false,
    val hasRestingHrPermission: Boolean = false,
    val hasRespiratoryRatePermission: Boolean = false
)

data class HealthConnectVitalsSummary(
    val todaySteps: Long?,
    val last24hSteps: Long?,
    val todayDistanceMeters: Double?,
    val hourlySteps: List<HourlyStepsPoint>,
    val restingHeartRateBpm: Double?,
    val latestHeartRateBpm: Long?,
    val latestHeartRateTimeMs: Long?,
    val minHeartRateBpm: Long?,
    val maxHeartRateBpm: Long?,
    val avgHeartRateBpm: Double?,
    val heartRateSamples: List<HeartRatePoint>,
    val hasStepsPermission: Boolean,
    val hasHeartRatePermission: Boolean,
    val hasDistancePermission: Boolean,
    val detectedWatchApps: List<String> = emptyList()
)

class HealthConnectManager(
    private val context: Context,
    val sleepRepository: HealthConnectSleepRepository = HealthConnectSleepRepository(context)
) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
        HealthPermission.getReadPermission(RespiratoryRateRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class)
    )

    fun getAvailability(): HealthConnectAvailability = sleepRepository.getAvailability()

    fun getClientOrNull(): HealthConnectClient? = sleepRepository.getClientOrNull()

    suspend fun readSleepSessions(lookbackDays: Long = 7L): HealthConnectSleepReadResult =
        sleepRepository.readSleepSessions(lookbackDays)

    suspend fun hasAllPermissions(): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun hasAnySleepOrBiometricPermission(): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.any { it in requiredPermissions }
        } catch (_: Exception) {
            false
        }
    }

    fun buildInstallOrUpdateIntent(): Intent {
        val uriString = "market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildHealthConnectSettingsIntent(): Intent {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            "android.health.connect.action.HEALTH_HOME_SETTINGS"
        } else {
            "androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"
        }
        return Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    }

    suspend fun readRecentBiometrics(lookbackHours: Long = 36L): HealthConnectBiometricsSummary? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val client = getClientOrNull() ?: return null
        val granted = try {
            client.permissionController.getGrantedPermissions()
        } catch (_: Exception) {
            return null
        }

        val now = Instant.now()
        val start = now.minusSeconds(lookbackHours * 3600L)
        val filter = TimeRangeFilter.between(start, now)

        var sleepSummary: HealthConnectSleepSummary? = null
        var restingHr: Double? = null
        var hrv: Double? = null
        var respRate: Double? = null
        var steps: Long? = null
        var sourceLabel = "Health Connect"

        if (sleepRepository.sleepReadPermission in granted) {
            val latestSession = when (
                val sleepResult = sleepRepository.readSleepSessionsForHours(lookbackHours)
            ) {
                is HealthConnectSleepReadResult.Success -> sleepResult.sessions.firstOrNull()
                else -> null
            }
            if (latestSession != null) {
                sleepSummary = latestSession.summary
                if (latestSession.sourceAppLabel.isNotBlank()) {
                    sourceLabel = latestSession.sourceAppLabel
                }
            }
        }

        if (HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted) {
            try {
                val rhrResp = client.readRecords(
                    ReadRecordsRequest(RestingHeartRateRecord::class, timeRangeFilter = filter)
                )
                restingHr = rhrResp.records.maxByOrNull { it.time }?.beatsPerMinute?.toDouble()
            } catch (_: Exception) {
            }
        }

        if (restingHr == null && HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
            try {
                val hrResp = client.readRecords(
                    ReadRecordsRequest(HeartRateRecord::class, timeRangeFilter = filter)
                )
                val samples = hrResp.records.flatMap { it.samples }.map { it.beatsPerMinute }
                if (samples.isNotEmpty()) {
                    restingHr = samples.sorted().take(maxOf(1, samples.size / 10)).average()
                }
            } catch (_: Exception) {
            }
        }

        if (HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class) in granted) {
            try {
                val hrvResp = client.readRecords(
                    ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, timeRangeFilter = filter)
                )
                val vals = hrvResp.records.map { it.heartRateVariabilityMillis }
                if (vals.isNotEmpty()) {
                    hrv = vals.average()
                }
            } catch (_: Exception) {
            }
        }

        if (HealthPermission.getReadPermission(RespiratoryRateRecord::class) in granted) {
            try {
                val resp = client.readRecords(
                    ReadRecordsRequest(RespiratoryRateRecord::class, timeRangeFilter = filter)
                )
                respRate = resp.records.maxByOrNull { it.time }?.rate
            } catch (_: Exception) {
            }
        }

        if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
            try {
                val zone = ZoneId.systemDefault()
                val midnight = LocalDate.now(zone).atStartOfDay(zone).toInstant()
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(midnight, now)
                    )
                )
                steps = agg[StepsRecord.COUNT_TOTAL]
            } catch (_: Exception) {
            }
        }

        return HealthConnectBiometricsSummary(
            sleepSummary = sleepSummary,
            restingHeartRateBpm = restingHr,
            hrvRmssdMs = hrv,
            respiratoryRateBrpm = respRate,
            stepsCount = steps,
            sourceDeviceName = sourceLabel
        )
    }

    suspend fun readTodayVitals(): HealthConnectVitalsSummary? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val client = getClientOrNull() ?: return null
        val granted = try {
            client.permissionController.getGrantedPermissions()
        } catch (_: Exception) {
            return null
        }

        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val midnight = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val last24hStart = now.minusSeconds(24L * 3600L)
        val todayFilter = TimeRangeFilter.between(midnight, now)
        val hrFilter = TimeRangeFilter.between(last24hStart, now)

        val hasStepsPerm = HealthPermission.getReadPermission(StepsRecord::class) in granted
        val hasHrPerm = HealthPermission.getReadPermission(HeartRateRecord::class) in granted
        val hasRestingHrPerm = HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted
        val hasDistPerm = HealthPermission.getReadPermission(DistanceRecord::class) in granted
        val hasSleepPerm = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted

        val originPackages = linkedSetOf<String>()

        var todaySteps: Long? = null
        var last24hSteps: Long? = null
        val hourlyBuckets = LongArray(24) { 0L }
        var hasHourlySteps = false

        if (hasStepsPerm) {
            try {
                todaySteps = client.aggregate(
                    AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), todayFilter)
                )[StepsRecord.COUNT_TOTAL]
                last24hSteps = client.aggregate(
                    AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), hrFilter)
                )[StepsRecord.COUNT_TOTAL]

                val recordsResp = client.readRecords(
                    ReadRecordsRequest(StepsRecord::class, timeRangeFilter = todayFilter)
                )
                for (rec in recordsResp.records) {
                    rec.metadata.dataOrigin.packageName.takeIf { it.isNotBlank() }?.let(originPackages::add)
                    val hour = rec.startTime.atZone(zone).hour.coerceIn(0, 23)
                    hourlyBuckets[hour] += rec.count
                    hasHourlySteps = true
                }
            } catch (_: Exception) {
            }
        }

        if (hasSleepPerm) {
            val sleepResult = sleepRepository.readSleepSessionsForHours(lookbackHours = 24L)
            if (sleepResult is HealthConnectSleepReadResult.Success) {
                sleepResult.sessions.forEach { rec ->
                    rec.sourcePackageName.takeIf { it.isNotBlank() }?.let(originPackages::add)
                }
            }
        }

        var todayDistanceMeters: Double? = null
        if (hasDistPerm) {
            try {
                val distAgg = client.aggregate(
                    AggregateRequest(setOf(DistanceRecord.DISTANCE_TOTAL), todayFilter)
                )
                todayDistanceMeters = distAgg[DistanceRecord.DISTANCE_TOTAL]?.inMeters
            } catch (_: Exception) {
            }
        }

        var restingHr: Double? = null
        if (hasRestingHrPerm) {
            try {
                val rhrResp = client.readRecords(
                    ReadRecordsRequest(RestingHeartRateRecord::class, timeRangeFilter = hrFilter)
                )
                rhrResp.records.forEach { rec ->
                    rec.metadata.dataOrigin.packageName.takeIf { it.isNotBlank() }?.let(originPackages::add)
                }
                restingHr = rhrResp.records.maxByOrNull { it.time }?.beatsPerMinute?.toDouble()
            } catch (_: Exception) {
            }
        }

        var latestHr: Long? = null
        var latestHrTimeMs: Long? = null
        var minHr: Long? = null
        var maxHr: Long? = null
        var avgHr: Double? = null
        var hrPoints: List<HeartRatePoint> = emptyList()

        if (hasHrPerm) {
            try {
                val hrResp = client.readRecords(
                    ReadRecordsRequest(HeartRateRecord::class, timeRangeFilter = hrFilter)
                )
                hrResp.records.forEach { rec ->
                    rec.metadata.dataOrigin.packageName.takeIf { it.isNotBlank() }?.let(originPackages::add)
                }
                val allSamples = hrResp.records
                    .flatMap { it.samples }
                    .sortedBy { it.time }
                    .map { HeartRatePoint(it.time.toEpochMilli(), it.beatsPerMinute) }

                if (allSamples.isNotEmpty()) {
                    latestHr = allSamples.last().beatsPerMinute
                    latestHrTimeMs = allSamples.last().timestampMs
                    minHr = allSamples.minOf { it.beatsPerMinute }
                    maxHr = allSamples.maxOf { it.beatsPerMinute }
                    avgHr = allSamples.map { it.beatsPerMinute }.average()
                    if (restingHr == null) {
                        restingHr = allSamples
                            .map { it.beatsPerMinute }
                            .sorted()
                            .take(maxOf(1, allSamples.size / 10))
                            .average()
                    }
                    hrPoints = downsampleHeartRate(allSamples, maxPoints = 48)
                }
            } catch (_: Exception) {
            }
        }

        val hourlyList = if (hasHourlySteps) {
            (0..23).map { h -> HourlyStepsPoint(h, hourlyBuckets[h]) }
        } else {
            emptyList()
        }

        val detectedWatchApps = originPackages
            .filterNot { it == context.packageName }
            .map { friendlyWatchAppLabel(it) }
            .distinct()

        return HealthConnectVitalsSummary(
            todaySteps = todaySteps,
            last24hSteps = last24hSteps,
            todayDistanceMeters = todayDistanceMeters,
            hourlySteps = hourlyList,
            restingHeartRateBpm = restingHr,
            latestHeartRateBpm = latestHr,
            latestHeartRateTimeMs = latestHrTimeMs,
            minHeartRateBpm = minHr,
            maxHeartRateBpm = maxHr,
            avgHeartRateBpm = avgHr,
            heartRateSamples = hrPoints,
            hasStepsPermission = hasStepsPerm,
            hasHeartRatePermission = hasHrPerm || hasRestingHrPerm,
            hasDistancePermission = hasDistPerm,
            detectedWatchApps = detectedWatchApps
        )
    }

    suspend fun readHeartRateInWindow(
        startTimeMs: Long,
        endTimeMs: Long,
        maxPoints: Int = 64
    ): List<HeartRatePoint> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return emptyList()
        if (endTimeMs <= startTimeMs) return emptyList()
        val client = getClientOrNull() ?: return emptyList()
        val granted = try {
            client.permissionController.getGrantedPermissions()
        } catch (_: Exception) {
            return emptyList()
        }
        if (HealthPermission.getReadPermission(HeartRateRecord::class) !in granted) {
            return emptyList()
        }
        return try {
            val filter = TimeRangeFilter.between(
                Instant.ofEpochMilli(startTimeMs),
                Instant.ofEpochMilli(endTimeMs)
            )
            val collected = mutableListOf<HeartRatePoint>()
            var pageToken: String? = null
            do {
                val hrResp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateRecord::class,
                        timeRangeFilter = filter,
                        pageSize = 200,
                        pageToken = pageToken
                    )
                )
                hrResp.records.forEach { rec ->
                    rec.samples.forEach { sample ->
                        val t = sample.time.toEpochMilli()
                        if (t in startTimeMs..endTimeMs && sample.beatsPerMinute in 25L..240L) {
                            collected.add(HeartRatePoint(t, sample.beatsPerMinute))
                        }
                    }
                }
                pageToken = hrResp.pageToken
            } while (!pageToken.isNullOrEmpty())

            val sorted = collected.sortedBy { it.timestampMs }
            downsampleHeartRate(sorted, maxPoints = maxPoints)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun readHistoricalHrvRecords(
        startTimeMs: Long,
        endTimeMs: Long
    ): List<HrvSample> {
        return readHistoricalBiometricsBatch(startTimeMs, endTimeMs, includeRhrAndResp = false).hrvSamples
    }

    suspend fun readHistoricalBiometricsBatch(
        startTimeMs: Long,
        endTimeMs: Long,
        includeRhrAndResp: Boolean = true
    ): HistoricalBiometricsBatch {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || endTimeMs <= startTimeMs) {
            return HistoricalBiometricsBatch()
        }
        val client = getClientOrNull() ?: return HistoricalBiometricsBatch()
        val granted = try {
            client.permissionController.getGrantedPermissions()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return HistoricalBiometricsBatch()
        }

        val hasHrvPerm = HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class) in granted
        val hasRhrPerm = HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted
        val hasRespPerm = HealthPermission.getReadPermission(RespiratoryRateRecord::class) in granted

        val filter = TimeRangeFilter.between(
            Instant.ofEpochMilli(startTimeMs),
            Instant.ofEpochMilli(endTimeMs)
        )

        val hrvSamples = if (hasHrvPerm) {
            try {
                val collected = mutableListOf<HrvSample>()
                var pageToken: String? = null
                do {
                    val resp = client.readRecords(
                        ReadRecordsRequest(
                            recordType = HeartRateVariabilityRmssdRecord::class,
                            timeRangeFilter = filter,
                            pageSize = DEFAULT_HISTORY_PAGE_SIZE,
                            pageToken = pageToken
                        )
                    )
                    resp.records.forEach { rec ->
                        val rmssd = rec.heartRateVariabilityMillis
                        val ts = rec.time.toEpochMilli()
                        if (ts in startTimeMs..endTimeMs && rmssd in 5.0..300.0) {
                            collected.add(
                                HrvSample(
                                    timestampMs = ts,
                                    rmssdMillis = rmssd,
                                    sourcePackageName = rec.metadata.dataOrigin.packageName
                                )
                            )
                        }
                    }
                    pageToken = resp.pageToken
                } while (!pageToken.isNullOrEmpty())
                collected.sortedBy { it.timestampMs }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        val restingHrSamples = if (includeRhrAndResp && hasRhrPerm) {
            try {
                val collected = mutableListOf<RestingHrSample>()
                var pageToken: String? = null
                do {
                    val resp = client.readRecords(
                        ReadRecordsRequest(
                            recordType = RestingHeartRateRecord::class,
                            timeRangeFilter = filter,
                            pageSize = DEFAULT_HISTORY_PAGE_SIZE,
                            pageToken = pageToken
                        )
                    )
                    resp.records.forEach { rec ->
                        val bpm = rec.beatsPerMinute.toDouble()
                        val ts = rec.time.toEpochMilli()
                        if (ts in startTimeMs..endTimeMs && bpm in 30.0..180.0) {
                            collected.add(
                                RestingHrSample(
                                    timestampMs = ts,
                                    beatsPerMinute = bpm,
                                    sourcePackageName = rec.metadata.dataOrigin.packageName
                                )
                            )
                        }
                    }
                    pageToken = resp.pageToken
                } while (!pageToken.isNullOrEmpty())
                collected.sortedBy { it.timestampMs }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        val respRateSamples = if (includeRhrAndResp && hasRespPerm) {
            try {
                val collected = mutableListOf<RespiratoryRateSample>()
                var pageToken: String? = null
                do {
                    val resp = client.readRecords(
                        ReadRecordsRequest(
                            recordType = RespiratoryRateRecord::class,
                            timeRangeFilter = filter,
                            pageSize = DEFAULT_HISTORY_PAGE_SIZE,
                            pageToken = pageToken
                        )
                    )
                    resp.records.forEach { rec ->
                        val rate = rec.rate
                        val ts = rec.time.toEpochMilli()
                        if (ts in startTimeMs..endTimeMs && rate in 5.0..60.0) {
                            collected.add(
                                RespiratoryRateSample(
                                    timestampMs = ts,
                                    breathsPerMinute = rate,
                                    sourcePackageName = rec.metadata.dataOrigin.packageName
                                )
                            )
                        }
                    }
                    pageToken = resp.pageToken
                } while (!pageToken.isNullOrEmpty())
                collected.sortedBy { it.timestampMs }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        return HistoricalBiometricsBatch(
            hrvSamples = hrvSamples,
            restingHrSamples = restingHrSamples,
            respiratoryRateSamples = respRateSamples,
            hasHrvPermission = hasHrvPerm,
            hasRestingHrPermission = hasRhrPerm,
            hasRespiratoryRatePermission = hasRespPerm
        )
    }

    private fun friendlyWatchAppLabel(packageName: String): String =
        HealthConnectSleepRepository.friendlySourceLabel(packageName)

    private fun downsampleHeartRate(
        sortedPoints: List<HeartRatePoint>,
        maxPoints: Int
    ): List<HeartRatePoint> {
        if (sortedPoints.size <= maxPoints || maxPoints < 4) return sortedPoints
        val step = (sortedPoints.size - 1).toDouble() / (maxPoints - 1).toDouble()
        return (0 until maxPoints).map { idx ->
            val targetIdx = kotlin.math.round(idx * step).toInt().coerceIn(0, sortedPoints.lastIndex)
            sortedPoints[targetIdx]
        }.distinctBy { it.timestampMs }
    }

    companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
        private const val DEFAULT_HISTORY_PAGE_SIZE = 100

        fun createPermissionRequestContract() =
            PermissionController.createRequestPermissionResultContract()
    }
}
