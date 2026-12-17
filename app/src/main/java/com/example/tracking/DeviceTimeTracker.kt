package com.example.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.example.data.model.UserProfile
import com.example.domain.SleepCalculator
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Immutable
data class DeviceClockSnapshot(
    val nowMs: Long = System.currentTimeMillis(),
    val formattedClock: String = "",
    val formattedDate: String = "",
    val timeZoneDisplay: String = "",
    val currentMinuteOfDay: Long = 0L,
    val isPm: Boolean = false,
    val meridiemLabel: String = "AM",
    val isInNightWindow: Boolean = false,
    val isInMorningWakeWindow: Boolean = false,
    val greeting: String = "Good Evening",
    val phaseTitle: String = "Daytime Active Phase",
    val countdownText: String = "",
    val timeChangedReason: String? = null
)

class DeviceTimeTracker(private val context: Context) {

    private val appContext = context.applicationContext

    fun observeSystemTimeTicks(): Flow<Pair<Long, String?>> = callbackFlow {
        trySend(System.currentTimeMillis() to null)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val reason = when (intent?.action) {
                    Intent.ACTION_TIME_CHANGED -> "Mobile clock adjusted"
                    Intent.ACTION_TIMEZONE_CHANGED -> "Mobile timezone updated"
                    else -> null
                }
                trySend(System.currentTimeMillis() to reason)
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }

        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        awaitClose {
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }.distinctUntilChanged()

    fun currentSnapshot(
        nowMs: Long = System.currentTimeMillis(),
        profile: UserProfile? = null,
        reason: String? = null
    ): DeviceClockSnapshot {
        // Always include explicit AM / PM so morning (AM) vs afternoon/night (PM) is unambiguous
        val formattedClock = SimpleDateFormat("h:mm a", Locale.US).format(Date(nowMs))
        val formattedDate = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
        val tz = TimeZone.getDefault()
        val shortTz = tz.getDisplayName(tz.inDaylightTime(Date(nowMs)), TimeZone.SHORT, Locale.getDefault())

        return buildClockSnapshot(
            nowMs = nowMs,
            formattedClock = formattedClock,
            formattedDate = formattedDate,
            timeZoneDisplay = shortTz,
            profile = profile,
            reason = reason
        )
    }

    companion object {
        fun buildClockSnapshot(
            nowMs: Long,
            formattedClock: String,
            formattedDate: String,
            timeZoneDisplay: String,
            profile: UserProfile?,
            reason: String? = null
        ): DeviceClockSnapshot {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val minute = cal.get(Calendar.MINUTE)
            val currentMin = hour * 60L + minute
            val isPm = hour >= 12
            val meridiemLabel = if (isPm) "PM" else "AM"

            val nightStart = profile?.nightWindowStartMinutes ?: (22L * 60L)
            val nightEnd = profile?.nightWindowEndMinutes ?: (11L * 60L)
            val bedtime = profile?.preferredBedtimeMinutes ?: (22L * 60L + 45L)
            val wakeTime = profile?.preferredWakeMinutes ?: (6L * 60L + 45L)

            val inNightWindow = if (nightStart > nightEnd) {
                currentMin >= nightStart || currentMin <= nightEnd
            } else {
                currentMin in nightStart..nightEnd
            }

            // Morning wake check spans from target wake - 90m up to nightEnd
            val wakeWindowStart = ((wakeTime - 90L) % 1440L + 1440L) % 1440L
            val inMorningWindow = if (wakeWindowStart <= nightEnd) {
                currentMin in wakeWindowStart..nightEnd
            } else {
                currentMin >= wakeWindowStart || currentMin <= nightEnd
            }

            val greeting = when {
                hour in 5..11 -> "Good Morning"
                hour in 12..16 -> "Good Afternoon"
                else -> "Good Evening"
            }

            val minsUntilBedtime = ((bedtime - currentMin) % 1440L + 1440L) % 1440L
            val minsUntilNightStart = ((nightStart - currentMin) % 1440L + 1440L) % 1440L
            val minsUntilNightEnd = ((nightEnd - currentMin) % 1440L + 1440L) % 1440L

            val (phaseTitle, countdownText) = when {
                inNightWindow && inMorningWindow -> {
                    "Morning Wake Window" to "Night monitoring ends in ${SleepCalculator.formatDuration(minsUntilNightEnd)}"
                }
                inNightWindow -> {
                    "Night Rest Window Active" to if (minsUntilBedtime in 1L..180L) {
                        "Target bedtime in ${SleepCalculator.formatDuration(minsUntilBedtime)}"
                    } else {
                        "Auto rest tracking active until ${SleepCalculator.formatMinutesOfDay(nightEnd)}"
                    }
                }
                minsUntilNightStart in 1L..90L -> {
                    "Pre-Sleep Wind-Down" to "Night window starts in ${SleepCalculator.formatDuration(minsUntilNightStart)}"
                }
                else -> {
                    "Daytime Active Hours" to "Bedtime in ${SleepCalculator.formatDuration(minsUntilBedtime)}"
                }
            }

            return DeviceClockSnapshot(
                nowMs = nowMs,
                formattedClock = formattedClock,
                formattedDate = formattedDate,
                timeZoneDisplay = timeZoneDisplay,
                currentMinuteOfDay = currentMin,
                isPm = isPm,
                meridiemLabel = meridiemLabel,
                isInNightWindow = inNightWindow,
                isInMorningWakeWindow = inMorningWindow,
                greeting = greeting,
                phaseTitle = phaseTitle,
                countdownText = countdownText,
                timeChangedReason = reason
            )
        }
    }
}
