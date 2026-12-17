package com.example.health

import android.content.Context
import android.os.Build
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException
import java.time.Instant

enum class SleepStageKind(val label: String) {
    DEEP("Deep"),
    REM("REM"),
    LIGHT("Light"),
    SLEEPING("Sleeping"),
    AWAKE("Awake"),
    AWAKE_IN_BED("Awake in bed"),
    OUT_OF_BED("Out of bed"),
    UNKNOWN("Unknown");

    companion object {
        fun fromHealthConnectStage(stageType: Int): SleepStageKind = when (stageType) {
            SleepSessionRecord.STAGE_TYPE_DEEP -> DEEP
            SleepSessionRecord.STAGE_TYPE_REM -> REM
            SleepSessionRecord.STAGE_TYPE_LIGHT -> LIGHT
            SleepSessionRecord.STAGE_TYPE_SLEEPING -> SLEEPING
            SleepSessionRecord.STAGE_TYPE_AWAKE -> AWAKE
            SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED -> AWAKE_IN_BED
            SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> OUT_OF_BED
            else -> UNKNOWN
        }
    }
}

data class HealthConnectSleepStage(
    val startMs: Long,
    val endMs: Long,
    val durationMinutes: Long,
    val stageKind: SleepStageKind
)

data class HealthConnectSleepSession(
    val summary: HealthConnectSleepSummary,
    val title: String? = null,
    val notes: String? = null,
    val sourcePackageName: String = "",
    val sourceAppLabel: String = "Health Connect",
    val stages: List<HealthConnectSleepStage> = emptyList()
)

sealed interface HealthConnectSleepReadResult {
    data class Success(
        val sessions: List<HealthConnectSleepSession>,
        val totalSleepDurationMinutes: Long? = null,
        val sourceApps: List<String> = emptyList()
    ) : HealthConnectSleepReadResult

    data object PermissionRequired : HealthConnectSleepReadResult

    data class Unavailable(
        val availability: HealthConnectAvailability
    ) : HealthConnectSleepReadResult

    data class Error(
        val message: String,
        val cause: Throwable? = null
    ) : HealthConnectSleepReadResult
}

/**
 * Repository wrapping Android [HealthConnectClient] to check availability/permissions
 * and read paginated [SleepSessionRecord] entries + stage breakdowns from the system.
 */
class HealthConnectSleepRepository(
    private val context: Context
) {

    val sleepReadPermission: String =
        HealthPermission.getReadPermission(SleepSessionRecord::class)

    fun getAvailability(): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return HealthConnectAvailability.UNAVAILABLE
        }
        return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun getClientOrNull(): HealthConnectClient? {
        return if (getAvailability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    suspend fun getGrantedPermissions(): Set<String> {
        val client = getClientOrNull() ?: return emptySet()
        return try {
            client.permissionController.getGrantedPermissions()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptySet()
        }
    }

    suspend fun hasSleepReadPermission(): Boolean {
        return sleepReadPermission in getGrantedPermissions()
    }

    suspend fun readSleepSessions(lookbackDays: Long = 7L): HealthConnectSleepReadResult {
        val safeDays = lookbackDays.coerceIn(1L, 30L)
        val endMs = System.currentTimeMillis()
        val startMs = endMs - safeDays * 24L * 3600_000L
        return readSleepSessionsBetween(startTimeMs = startMs, endTimeMs = endMs)
    }

    suspend fun readSleepSessionsForHours(lookbackHours: Long = 36L): HealthConnectSleepReadResult {
        val safeHours = lookbackHours.coerceIn(1L, 24L * 30L)
        val endMs = System.currentTimeMillis()
        val startMs = endMs - safeHours * 3600_000L
        return readSleepSessionsBetween(startTimeMs = startMs, endTimeMs = endMs)
    }

    suspend fun readLatestSleepSession(lookbackHours: Long = 36L): HealthConnectSleepSummary? {
        return when (val result = readSleepSessionsForHours(lookbackHours)) {
            is HealthConnectSleepReadResult.Success -> result.sessions.firstOrNull()?.summary
            else -> null
        }
    }

    fun observeSleepSessions(lookbackDays: Long = 7L): Flow<HealthConnectSleepReadResult> = flow {
        emit(readSleepSessions(lookbackDays))
    }

    suspend fun readSleepSessionsBetween(
        startTimeMs: Long,
        endTimeMs: Long
    ): HealthConnectSleepReadResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectSleepReadResult.Unavailable(HealthConnectAvailability.UNAVAILABLE)
        }

        val availability = getAvailability()
        if (availability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectSleepReadResult.Unavailable(availability)
        }

        val client = getClientOrNull()
            ?: return HealthConnectSleepReadResult.Unavailable(HealthConnectAvailability.UNAVAILABLE)

        if (!hasSleepReadPermission()) {
            return HealthConnectSleepReadResult.PermissionRequired
        }

        val safeStartMs = startTimeMs.coerceAtMost(endTimeMs - 60_000L)
        val filter = TimeRangeFilter.between(
            Instant.ofEpochMilli(safeStartMs),
            Instant.ofEpochMilli(endTimeMs)
        )

        return try {
            val collected = mutableListOf<SleepSessionRecord>()
            var pageToken: String? = null
            do {
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = filter,
                        pageSize = DEFAULT_PAGE_SIZE,
                        pageToken = pageToken
                    )
                )
                collected.addAll(response.records)
                pageToken = response.pageToken
            } while (!pageToken.isNullOrEmpty())

            val mappedSessions = collected
                .map { mapSleepRecord(it) }
                .sortedByDescending { it.summary.endMs }

            val totalSleepMinutes = runCatching {
                client.aggregate(
                    AggregateRequest(
                        metrics = setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL),
                        timeRangeFilter = filter
                    )
                )[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.toMinutes()
            }.getOrNull()

            val sourceApps = mappedSessions
                .map { it.sourceAppLabel }
                .filter { it.isNotBlank() }
                .distinct()

            HealthConnectSleepReadResult.Success(
                sessions = mappedSessions,
                totalSleepDurationMinutes = totalSleepMinutes,
                sourceApps = sourceApps
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            HealthConnectSleepReadResult.PermissionRequired
        } catch (e: IllegalStateException) {
            HealthConnectSleepReadResult.Error(
                message = "Health Connect service is temporarily unavailable or rate-limited.",
                cause = e
            )
        } catch (e: RemoteException) {
            HealthConnectSleepReadResult.Error(
                message = "Unable to communicate with Health Connect system service.",
                cause = e
            )
        } catch (e: IOException) {
            HealthConnectSleepReadResult.Error(
                message = "I/O error while reading sleep sessions from Health Connect.",
                cause = e
            )
        } catch (e: Exception) {
            HealthConnectSleepReadResult.Error(
                message = "Failed to read Health Connect sleep data.",
                cause = e
            )
        }
    }

    data class StageInput(
        val startMs: Long,
        val endMs: Long,
        val stageType: Int
    )

    companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
        private const val DEFAULT_PAGE_SIZE = 100

        fun mapSleepRecord(record: SleepSessionRecord): HealthConnectSleepSession {
            val stageInputs = record.stages.map { stage ->
                StageInput(
                    startMs = stage.startTime.toEpochMilli(),
                    endMs = stage.endTime.toEpochMilli(),
                    stageType = stage.stage
                )
            }
            return mapSleepStagesToSummary(
                recordId = record.metadata.id,
                startMs = record.startTime.toEpochMilli(),
                endMs = record.endTime.toEpochMilli(),
                stages = stageInputs,
                sourcePackageName = record.metadata.dataOrigin.packageName,
                title = record.title,
                notes = record.notes
            )
        }

        fun mapSleepStagesToSummary(
            recordId: String,
            startMs: Long,
            endMs: Long,
            stages: List<StageInput>,
            sourcePackageName: String = "",
            title: String? = null,
            notes: String? = null
        ): HealthConnectSleepSession {
            val safeEndMs = maxOf(endMs, startMs + 60_000L)
            val totalWindowMin = ((safeEndMs - startMs) / 60_000L).coerceAtLeast(1L)

            var deepMin = 0L
            var remMin = 0L
            var lightMin = 0L
            var awakeMin = 0L
            var sleepingGenericMin = 0L

            val mappedStages = stages
                .sortedBy { it.startMs }
                .mapNotNull { stage ->
                    val clampedStart = stage.startMs.coerceIn(startMs, safeEndMs)
                    val clampedEnd = stage.endMs.coerceIn(clampedStart, safeEndMs)
                    val mins = ((clampedEnd - clampedStart) / 60_000L).coerceAtLeast(0L)
                    val kind = SleepStageKind.fromHealthConnectStage(stage.stageType)
                    when (kind) {
                        SleepStageKind.DEEP -> deepMin += mins
                        SleepStageKind.REM -> remMin += mins
                        SleepStageKind.LIGHT -> lightMin += mins
                        SleepStageKind.AWAKE,
                        SleepStageKind.AWAKE_IN_BED,
                        SleepStageKind.OUT_OF_BED -> awakeMin += mins
                        SleepStageKind.SLEEPING -> sleepingGenericMin += mins
                        SleepStageKind.UNKNOWN -> Unit
                    }
                    if (clampedEnd > clampedStart) {
                        HealthConnectSleepStage(
                            startMs = clampedStart,
                            endMs = clampedEnd,
                            durationMinutes = mins,
                            stageKind = kind
                        )
                    } else {
                        null
                    }
                }

            val hasGranularStages = (deepMin + remMin + lightMin) > 0L
            val actualSleepMin = when {
                hasGranularStages -> deepMin + remMin + lightMin
                sleepingGenericMin > 0L -> sleepingGenericMin
                else -> (totalWindowMin - awakeMin).coerceAtLeast(1L)
            }.coerceIn(1L, 1440L)

            val efficiency = ((actualSleepMin.toDouble() / totalWindowMin.toDouble()) * 100.0)
                .toLong()
                .coerceIn(0L, 100L)

            val sourceLabel = friendlySourceLabel(sourcePackageName)

            val summary = HealthConnectSleepSummary(
                recordId = recordId,
                startMs = startMs,
                endMs = safeEndMs,
                totalSleepMinutes = actualSleepMin,
                deepMinutes = if (hasGranularStages) deepMin else null,
                remMinutes = if (hasGranularStages) remMin else null,
                lightMinutes = if (hasGranularStages) lightMin else null,
                awakeMinutes = if (awakeMin > 0L) awakeMin else null,
                efficiencyPercent = efficiency,
                sourceAppLabel = sourceLabel
            )

            return HealthConnectSleepSession(
                summary = summary,
                title = title?.takeIf { it.isNotBlank() },
                notes = notes?.takeIf { it.isNotBlank() },
                sourcePackageName = sourcePackageName,
                sourceAppLabel = sourceLabel,
                stages = mappedStages
            )
        }

        fun friendlySourceLabel(packageName: String): String {
            if (packageName.isBlank()) return "Health Connect"
            val lower = packageName.lowercase()
            return when {
                lower.contains("shealth") || lower.contains("samsung") -> "Samsung Health (Galaxy Watch)"
                lower.contains("fitbit") -> "Fitbit / Pixel Watch"
                lower.contains("google.android.apps.fitness") -> "Google Fit / Wear OS"
                lower.contains("garmin") -> "Garmin Connect"
                lower.contains("huami") || lower.contains("zepp") -> "Zepp / Amazfit"
                lower.contains("noise") -> "NoiseFit"
                lower.contains("boat") -> "boAt Crest"
                lower.contains("xiaomi") || lower.contains("mi.health") -> "Mi Fitness"
                lower.contains("heytap") || lower.contains("oneplus") -> "OHealth / OnePlus"
                lower.contains("huawei") -> "Huawei Health"
                lower.contains("oura") -> "Oura"
                lower.contains("whoop") -> "WHOOP"
                lower.contains("polar") -> "Polar Flow"
                else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            }
        }
    }
}
