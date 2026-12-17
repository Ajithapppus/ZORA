package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.SystemClock
import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object UiClickSoundPlayer {
    const val SAMPLE_RATE_HZ = 24_000
    const val DURATION_MS = 24
    private const val MIN_DEBOUNCE_MS = 25L
    private const val WAV_FILE_NAME = "orvi_ui_click_tap_v1.wav"

    private val enabledFlag = AtomicBoolean(true)
    private val initStarted = AtomicBoolean(false)
    private val lastPlayedAtMs = AtomicLong(0L)
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "orvi-ui-click-sound").apply { isDaemon = true }
    }

    @Volatile
    private var soundPool: SoundPool? = null
    @Volatile
    private var soundId: Int = 0
    @Volatile
    private var soundLoaded: Boolean = false
    @Volatile
    private var fallbackPcmSamples: ShortArray? = null

    fun setEnabled(enabled: Boolean) {
        enabledFlag.set(enabled)
    }

    fun isEnabled(): Boolean = enabledFlag.get()

    fun warmUp(context: Context) {
        if (!initStarted.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        executor.execute {
            runCatching {
                val samples = generateClickPcmSamples()
                fallbackPcmSamples = samples
                val wavBytes = encodePcm16MonoWav(samples, SAMPLE_RATE_HZ)
                val cacheFile = File(appContext.cacheDir, WAV_FILE_NAME)
                if (!cacheFile.exists() || cacheFile.length() != wavBytes.size.toLong()) {
                    FileOutputStream(cacheFile).use { it.write(wavBytes) }
                }
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build()
                pool.setOnLoadCompleteListener { _, loadedId, status ->
                    if (status == 0 && loadedId == soundId) {
                        soundLoaded = true
                    }
                }
                soundPool = pool
                soundId = pool.load(cacheFile.absolutePath, 1)
            }.onFailure {
                initStarted.set(false)
            }
        }
    }

    fun playClick(context: Context) {
        if (!enabledFlag.get()) return
        val nowMs = SystemClock.uptimeMillis()
        val prevMs = lastPlayedAtMs.get()
        if (nowMs - prevMs < MIN_DEBOUNCE_MS) return
        if (!lastPlayedAtMs.compareAndSet(prevMs, nowMs)) return

        warmUp(context)
        val pool = soundPool
        val id = soundId
        if (pool != null && soundLoaded && id != 0) {
            pool.play(id, 0.45f, 0.45f, 1, 0, 1.0f)
            return
        }

        // Immediate static AudioTrack fallback for the first tap before SoundPool finishes loading
        executor.execute {
            runCatching {
                val samples = fallbackPcmSamples ?: generateClickPcmSamples().also { fallbackPcmSamples = it }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE_HZ)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                try {
                    track.write(samples, 0, samples.size)
                    track.setVolume(0.45f)
                    track.play()
                    Thread.sleep((DURATION_MS + 12).toLong())
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    internal fun generateClickPcmSamples(
        sampleRateHz: Int = SAMPLE_RATE_HZ,
        durationMs: Int = DURATION_MS
    ): ShortArray {
        val totalSamples = ((sampleRateHz * durationMs) / 1000).coerceAtLeast(1)
        val samples = ShortArray(totalSamples)
        var phase = 0.0
        var overtonePhase = 0.0
        val fadeInSamples = (sampleRateHz * 0.002).coerceAtLeast(1.0)
        for (i in 0 until totalSamples) {
            val tSec = i.toDouble() / sampleRateHz
            val progress = i.toDouble() / totalSamples.toDouble()
            // Tactile downward pop sweep (1150 Hz -> 520 Hz) for a soft, warm UI click
            val freq = 1150.0 - (630.0 * progress)
            phase += 2.0 * PI * freq / sampleRateHz
            overtonePhase += 2.0 * PI * (freq * 1.9) / sampleRateHz
            val attack = (i / fadeInSamples).coerceAtMost(1.0)
            val decay = exp(-tSec * 145.0)
            val wave = (0.82 * sin(phase) + 0.18 * sin(overtonePhase)) * attack * decay
            val scaled = (wave * 14500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = scaled.toShort()
        }
        return samples
    }

    internal fun buildClickWavBytes(): ByteArray {
        return encodePcm16MonoWav(generateClickPcmSamples(), SAMPLE_RATE_HZ)
    }

    private fun encodePcm16MonoWav(samples: ShortArray, sampleRateHz: Int): ByteArray {
        val dataBytes = samples.size * 2
        val totalBytes = 44 + dataBytes
        val buffer = ByteBuffer.allocate(totalBytes).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataBytes)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16) // PCM fmt chunk size
        buffer.putShort(1) // PCM format
        buffer.putShort(1) // Mono
        buffer.putInt(sampleRateHz)
        buffer.putInt(sampleRateHz * 2) // Byte rate
        buffer.putShort(2) // Block align
        buffer.putShort(16) // Bits per sample
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataBytes)
        for (s in samples) {
            buffer.putShort(s)
        }
        return buffer.array()
    }
}

private class LayoutCoordsRef {
    var value: LayoutCoordinates? = null
}

fun Modifier.optionClickSoundObserver(enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this
    val context = LocalContext.current
    val view = LocalView.current
    val coordsRef = remember { LayoutCoordsRef() }

    LaunchedEffect(context) {
        UiClickSoundPlayer.warmUp(context)
    }

    this
        .onGloballyPositioned { coordsRef.value = it }
        .pointerInput(view) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val downPos = down.position
                val downTimeMs = SystemClock.uptimeMillis()
                var movedTooFar = false
                var upPosition = downPos

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val tracked = event.changes.firstOrNull { it.id == down.id } ?: break
                    if ((tracked.position - downPos).getDistance() > touchSlop) {
                        movedTooFar = true
                    }
                    if (tracked.changedToUpIgnoreConsumed() || !tracked.pressed) {
                        upPosition = tracked.position
                        break
                    }
                }

                val elapsedMs = SystemClock.uptimeMillis() - downTimeMs
                if (!movedTooFar && elapsedMs in 0L..850L) {
                    val rootPos = coordsRef.value?.takeIf { it.isAttached }?.localToRoot(upPosition)
                        ?: upPosition
                    if (hasInteractiveSemanticsAt(view, rootPos)) {
                        UiClickSoundPlayer.playClick(context)
                    }
                }
            }
        }
}

private fun hasInteractiveSemanticsAt(view: View, rootPosition: Offset): Boolean {
    val rootForTest = view as? RootForTest ?: return false
    val rootNode = runCatching {
        rootForTest.semanticsOwner.unmergedRootSemanticsNode
    }.getOrNull() ?: return false

    val queue = ArrayDeque<SemanticsNode>(16)
    queue.add(rootNode)
    while (queue.isNotEmpty()) {
        val node = queue.removeFirst()
        val bounds = node.boundsInRoot
        if (node !== rootNode && !bounds.isEmpty && !bounds.contains(rootPosition)) {
            continue
        }
        if (isInteractiveOptionNode(node, rootPosition)) {
            return true
        }
        val children = node.children
        for (i in children.indices) {
            queue.add(children[i])
        }
    }
    return false
}

private fun isInteractiveOptionNode(node: SemanticsNode, rootPosition: Offset): Boolean {
    val config = node.config
    if (config.contains(SemanticsProperties.Disabled)) return false
    val bounds = node.boundsInRoot
    if (bounds.isEmpty || !bounds.contains(rootPosition)) return false

    if (config.contains(SemanticsActions.OnClick)) return true
    if (config.contains(SemanticsProperties.ToggleableState)) return true
    if (config.contains(SemanticsProperties.Selected)) return true

    val role = config.getOrNull(SemanticsProperties.Role)
    return role == Role.Button ||
        role == Role.Tab ||
        role == Role.Switch ||
        role == Role.Checkbox ||
        role == Role.RadioButton ||
        role == Role.DropdownList
}
