package com.example.tracking

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.data.model.ConfidenceLevel
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.sqrt

enum class ScreenStateKind(val label: String) {
    OFF("Screen off"),
    LOCKSCREEN_PASSIVE("Lockscreen passive"),
    UNLOCKED_ACTIVE("Unlocked & active")
}

enum class SleepProbeAction {
    LOG_POTENTIAL_SLEEP_START,
    LOG_POTENTIAL_SLEEP_END,
    PAUSE_OR_RESET_MOTION,
    NO_ACTION
}

data class SensorActivitySample(
    val sampledAtMs: Long,
    val screenState: ScreenStateKind,
    val accelerometerAvailable: Boolean,
    val motionDeltaRms: Double?,
    val peakMotionDelta: Double?,
    val stepCounterAvailable: Boolean,
    val rawStepCounter: Long?,
    val stepDeltaSinceLastProbe: Long?,
    val elapsedMinutesSinceLastProbe: Long?,
    val isSensorStationary: Boolean
)

data class SleepProbeDecision(
    val action: SleepProbeAction,
    val potentialStartMs: Long? = null,
    val potentialEndMs: Long? = null,
    val confidenceLevel: ConfidenceLevel = ConfidenceLevel.MEDIUM,
    val telemetryNote: String = ""
)

class SleepSensorActivityMonitor(private val context: Context) {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun readCurrentScreenState(): ScreenStateKind {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isInteractive = pm?.isInteractive ?: true
        val isLocked = km?.isKeyguardLocked == true
        return when {
            !isInteractive -> ScreenStateKind.OFF
            isLocked -> ScreenStateKind.LOCKSCREEN_PASSIVE
            else -> ScreenStateKind.UNLOCKED_ACTIVE
        }
    }

    fun hasActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun sampleScreenAndSensors(
        previousStepCount: Long? = null,
        previousSampleMs: Long? = null,
        nowMs: Long = System.currentTimeMillis()
    ): SensorActivitySample {
        val screenState = readCurrentScreenState()
        val motionStats = sampleMotionVariance()
        val rawSteps = sampleSingleStepCounter()

        val stepDelta = if (rawSteps != null && previousStepCount != null) {
            if (rawSteps >= previousStepCount) rawSteps - previousStepCount else rawSteps
        } else {
            null
        }
        val elapsedMin = previousSampleMs?.takeIf { it in 1L..nowMs }?.let {
            ((nowMs - it) / 60_000L).coerceAtLeast(0L)
        }
        val stationary = classifyStillness(
            motionDeltaRms = motionStats.rmsDelta,
            peakMotionDelta = motionStats.peakDelta,
            stepDeltaSinceLastProbe = stepDelta
        )

        return SensorActivitySample(
            sampledAtMs = nowMs,
            screenState = screenState,
            accelerometerAvailable = motionStats.sensorAvailable,
            motionDeltaRms = motionStats.rmsDelta,
            peakMotionDelta = motionStats.peakDelta,
            stepCounterAvailable = rawSteps != null,
            rawStepCounter = rawSteps,
            stepDeltaSinceLastProbe = stepDelta,
            elapsedMinutesSinceLastProbe = elapsedMin,
            isSensorStationary = stationary
        )
    }

    private data class MotionStats(
        val sensorAvailable: Boolean,
        val rmsDelta: Double?,
        val peakDelta: Double?
    )

    private suspend fun sampleMotionVariance(): MotionStats {
        val manager = sensorManager ?: return MotionStats(false, null, null)
        val linearAccel = manager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        val rawAccel = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val sensor = linearAccel ?: rawAccel ?: return MotionStats(false, null, null)
        val isLinear = linearAccel != null

        val magnitudes = withTimeoutOrNull(1200L) {
            suspendCancellableCoroutine<List<Double>> { cont ->
                val collected = mutableListOf<Double>()
                lateinit var listener: SensorEventListener
                listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val values = event?.values ?: return
                        if (values.size < 3) return
                        val mag = sqrt(
                            (values[0] * values[0] + values[1] * values[1] + values[2] * values[2]).toDouble()
                        )
                        collected.add(mag)
                        if (collected.size >= 10 && cont.isActive) {
                            manager.unregisterListener(listener)
                            cont.resume(collected.toList())
                        }
                    }

                    override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
                }
                val registered = manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                if (!registered) {
                    if (cont.isActive) cont.resume(emptyList())
                    return@suspendCancellableCoroutine
                }
                cont.invokeOnCancellation {
                    manager.unregisterListener(listener)
                }
            }
        } ?: emptyList()

        if (magnitudes.isEmpty()) {
            return MotionStats(sensorAvailable = true, rmsDelta = null, peakDelta = null)
        }

        val deltas = if (isLinear) {
            magnitudes
        } else {
            val meanGravity = magnitudes.average()
            magnitudes.map { abs(it - meanGravity) }
        }
        val rms = sqrt(deltas.sumOf { it * it } / deltas.size)
        val peak = deltas.maxOrNull() ?: 0.0
        return MotionStats(sensorAvailable = true, rmsDelta = rms, peakDelta = peak)
    }

    private suspend fun sampleSingleStepCounter(): Long? {
        val manager = sensorManager ?: return null
        val stepSensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return null
        if (!hasActivityRecognitionPermission()) return null

        return withTimeoutOrNull(500L) {
            suspendCancellableCoroutine<Long?> { cont ->
                lateinit var listener: SensorEventListener
                listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val count = event?.values?.firstOrNull()?.toLong()
                        manager.unregisterListener(listener)
                        if (cont.isActive) cont.resume(count)
                    }

                    override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
                }
                val registered = manager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
                if (!registered) {
                    if (cont.isActive) cont.resume(null)
                    return@suspendCancellableCoroutine
                }
                cont.invokeOnCancellation {
                    manager.unregisterListener(listener)
                }
            }
        }
    }

    companion object {
        const val POTENTIAL_SLEEP_START_MIN_MINUTES = 15L
        const val MOTION_RMS_ACTIVE_THRESHOLD = 0.45
        const val MOTION_PEAK_ACTIVE_THRESHOLD = 1.25
        const val STEP_ACTIVITY_THRESHOLD = 12L
        const val WAKE_STEP_DELTA_THRESHOLD = 20L

        fun classifyStillness(
            motionDeltaRms: Double?,
            peakMotionDelta: Double?,
            stepDeltaSinceLastProbe: Long?
        ): Boolean {
            if (stepDeltaSinceLastProbe != null && stepDeltaSinceLastProbe >= STEP_ACTIVITY_THRESHOLD) {
                return false
            }
            if (motionDeltaRms != null && motionDeltaRms > MOTION_RMS_ACTIVE_THRESHOLD) {
                return false
            }
            if (peakMotionDelta != null && peakMotionDelta > MOTION_PEAK_ACTIVE_THRESHOLD) {
                return false
            }
            return true
        }

        fun formatTelemetryNote(sample: SensorActivitySample): String {
            val motionPart = sample.motionDeltaRms?.let {
                "motion %.2f m/s²".format(java.util.Locale.US, it)
            } ?: if (sample.accelerometerAvailable) "motion idle" else "no accel"
            val stepPart = sample.stepDeltaSinceLastProbe?.let { "+$it steps" }
                ?: if (sample.stepCounterAvailable) "steps synced" else "no step sensor"
            val stillnessLabel = if (sample.isSensorStationary) "Stationary" else "Active movement"
            return "WorkManager: ${sample.screenState.label} • $stillnessLabel ($motionPart, $stepPart)".take(240)
        }

        /**
         * Evaluates combined screen state + sensor activity to determine whether WorkManager should
         * log a potential sleep start (`POSSIBLE_REST`), potential sleep end (`estimatedWakeMs`),
         * or pause/discard pocket movement.
         */
        fun evaluateProbeTransition(
            sample: SensorActivitySample,
            inOrNearNightWindow: Boolean,
            monitoringEnabled: Boolean,
            observedScreenOffStartMs: Long?,
            nightStartMinutes: Long,
            nightEndMinutes: Long,
            minOffDurationMs: Long,
            consecutiveStillProbes: Long
        ): SleepProbeDecision {
            val note = formatTelemetryNote(sample)
            if (!monitoringEnabled) {
                return SleepProbeDecision(
                    action = SleepProbeAction.NO_ACTION,
                    telemetryNote = note
                )
            }

            val eval = observedScreenOffStartMs?.let { startMs ->
                UsageInactivityTracker.evaluateNightControlWindow(
                    screenOffStartMs = startMs,
                    checkNowMs = sample.sampledAtMs,
                    nightStartMinutes = nightStartMinutes,
                    nightEndMinutes = nightEndMinutes,
                    minOffDurationMs = minOffDurationMs
                )
            }
            val effectiveStart = eval?.effectiveNightStartMs ?: observedScreenOffStartMs
            val overlapMin = (eval?.nightOverlapMs ?: 0L) / 60_000L

            // 1) Check potential sleep end: unlocked active screen OR sustained morning walking after threshold
            val wakeStepsDetected = !sample.isSensorStationary &&
                (sample.stepDeltaSinceLastProbe ?: 0L) >= WAKE_STEP_DELTA_THRESHOLD
            if (eval != null && eval.reachedOffThreshold &&
                (sample.screenState == ScreenStateKind.UNLOCKED_ACTIVE || wakeStepsDetected)
            ) {
                val confidence = if (sample.accelerometerAvailable || sample.stepCounterAvailable) {
                    ConfidenceLevel.HIGH
                } else {
                    ConfidenceLevel.MEDIUM
                }
                return SleepProbeDecision(
                    action = SleepProbeAction.LOG_POTENTIAL_SLEEP_END,
                    potentialStartMs = effectiveStart,
                    potentialEndMs = sample.sampledAtMs,
                    confidenceLevel = confidence,
                    telemetryNote = note
                )
            }

            // 2) Active movement while screen is off/locked before threshold -> avoid false bedtime log
            if (!sample.isSensorStationary && eval != null && !eval.reachedOffThreshold) {
                return SleepProbeDecision(
                    action = SleepProbeAction.PAUSE_OR_RESET_MOTION,
                    telemetryNote = note
                )
            }

            // 3) Night screen-off / passive lockscreen + stationary sensors -> log potential sleep start
            val qualifiesPotentialStart = inOrNearNightWindow &&
                sample.screenState != ScreenStateKind.UNLOCKED_ACTIVE &&
                sample.isSensorStationary &&
                observedScreenOffStartMs != null &&
                (overlapMin >= POTENTIAL_SLEEP_START_MIN_MINUTES ||
                    (consecutiveStillProbes >= 2L && overlapMin >= 10L))

            if (qualifiesPotentialStart && effectiveStart != null) {
                val confidence = when {
                    eval?.reachedOffThreshold == true &&
                        (sample.accelerometerAvailable || sample.stepCounterAvailable) -> ConfidenceLevel.HIGH
                    eval?.reachedOffThreshold == true -> ConfidenceLevel.MEDIUM
                    else -> ConfidenceLevel.LOW
                }
                return SleepProbeDecision(
                    action = SleepProbeAction.LOG_POTENTIAL_SLEEP_START,
                    potentialStartMs = effectiveStart,
                    confidenceLevel = confidence,
                    telemetryNote = note
                )
            }

            return SleepProbeDecision(
                action = SleepProbeAction.NO_ACTION,
                telemetryNote = note
            )
        }
    }
}
