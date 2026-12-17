package com.example.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

enum class SleepJournalVoicePhase {
    IDLE,
    RECORDING,
    TRANSCRIBING,
    READY,
    ERROR
}

data class SleepJournalVoiceUiState(
    val phase: SleepJournalVoicePhase = SleepJournalVoicePhase.IDLE,
    val amplitude: Float = 0f,
    val elapsedSeconds: Int = 0,
    val hasRecordedAudio: Boolean = false,
    val isPlayingBack: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Records raw 16 kHz mono PCM microphone audio for quick morning sleep and dream journal notes
 * and transcribes it via Firebase AI Logic with automatic split-timeout failover.
 */
class SleepJournalVoiceRecorder(private val context: Context) {

    private val aiBackend by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
    }

    private fun createTranscriptionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        aiBackend.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a fast, exact voice-to-text transcriber for morning sleep and dream journal notes. " +
                        "Transcribe the user's spoken audio faithfully with clean punctuation in the same language spoken " +
                        "(English, Malayalam script if spoken in Malayalam, or mixed). " +
                        "Return ONLY the clean transcribed note text with no quotes, preamble, or extra commentary."
                )
            }
        )

    private val primaryModel by lazy {
        createTranscriptionModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createTranscriptionModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(SleepJournalVoiceUiState())
    val state: StateFlow<SleepJournalVoiceUiState> = _state.asStateFlow()

    @Volatile
    private var isRecordingActive = false
    private var recordingJob: Job? = null
    private var playbackJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null

    private val pcmLock = Any()
    private var lastPcmBytes: ByteArray = ByteArray(0)

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun startRecording(): Boolean {
        if (isRecordingActive) return true
        if (!hasRecordAudioPermission()) {
            _state.value = _state.value.copy(
                phase = SleepJournalVoicePhase.ERROR,
                errorMessage = "Microphone permission is required to dictate sleep & dream notes."
            )
            return false
        }
        stopPlayback()

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(SAMPLE_RATE_HZ / 2)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { recorder?.release() }
            _state.value = _state.value.copy(
                phase = SleepJournalVoicePhase.ERROR,
                errorMessage = "Unable to open device microphone right now."
            )
            return false
        }

        synchronized(pcmLock) {
            lastPcmBytes = ByteArray(0)
        }
        isRecordingActive = true
        _state.value = SleepJournalVoiceUiState(
            phase = SleepJournalVoicePhase.RECORDING,
            amplitude = 0f,
            elapsedSeconds = 0,
            hasRecordedAudio = false,
            isPlayingBack = false,
            errorMessage = null
        )

        recordingJob?.cancel()
        recordingJob = scope.launch {
            val bufferStream = ByteArrayOutputStream()
            val readBuffer = ShortArray(minBuf / 2)
            val byteChunk = ByteArray(readBuffer.size * 2)
            val startMs = System.currentTimeMillis()
            try {
                recorder.startRecording()
                while (isActive && isRecordingActive) {
                    val readCount = recorder.read(readBuffer, 0, readBuffer.size)
                    if (readCount > 0) {
                        var sumSquares = 0.0
                        for (i in 0 until readCount) {
                            val s = readBuffer[i].toInt()
                            sumSquares += s.toDouble() * s.toDouble()
                            byteChunk[i * 2] = (s and 0xFF).toByte()
                            byteChunk[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
                        }
                        if (bufferStream.size() + readCount * 2 <= MAX_PCM_BYTES) {
                            bufferStream.write(byteChunk, 0, readCount * 2)
                        } else {
                            isRecordingActive = false
                        }
                        val rms = sqrt(sumSquares / readCount) / 32768.0
                        val normalized = (rms * 4.5).toFloat().coerceIn(0f, 1f)
                        val elapsed = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                        _state.value = _state.value.copy(
                            phase = SleepJournalVoicePhase.RECORDING,
                            amplitude = normalized,
                            elapsedSeconds = elapsed
                        )
                        if (elapsed >= MAX_RECORDING_SECONDS) {
                            isRecordingActive = false
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Microphone capture failed", e)
                _state.value = _state.value.copy(
                    phase = SleepJournalVoicePhase.ERROR,
                    amplitude = 0f,
                    errorMessage = "Microphone recording interrupted."
                )
            } finally {
                isRecordingActive = false
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                val captured = bufferStream.toByteArray()
                synchronized(pcmLock) {
                    lastPcmBytes = captured
                }
                if (_state.value.phase == SleepJournalVoicePhase.RECORDING) {
                    _state.value = _state.value.copy(
                        phase = SleepJournalVoicePhase.IDLE,
                        amplitude = 0f,
                        hasRecordedAudio = captured.isNotEmpty()
                    )
                }
            }
        }
        return true
    }

    suspend fun stopAndTranscribe(noteFocusHint: String = "Morning Sleep & Dream"): Result<String> {
        isRecordingActive = false
        recordingJob?.join()
        val pcmSnapshot = synchronized(pcmLock) { lastPcmBytes }
        if (pcmSnapshot.size < MIN_VALID_PCM_BYTES) {
            _state.value = _state.value.copy(
                phase = SleepJournalVoicePhase.ERROR,
                amplitude = 0f,
                hasRecordedAudio = false,
                errorMessage = "Recording was too short. Hold/tap Record and speak a sentence."
            )
            return Result.failure(IllegalArgumentException("Recording too short"))
        }

        _state.value = _state.value.copy(
            phase = SleepJournalVoicePhase.TRANSCRIBING,
            amplitude = 0f,
            hasRecordedAudio = true,
            errorMessage = null
        )

        val wavBytes = buildWavBytes(pcmSnapshot, sampleRate = SAMPLE_RATE_HZ)
        return try {
            val transcript = runWithFallback { model ->
                val prompt = content {
                    inlineData(wavBytes, "audio/wav")
                    text(
                        "Transcribe this spoken $noteFocusHint voice memo cleanly into a concise personal journal note (max 480 characters)."
                    )
                }
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }.trim().removeSurrounding("\"").take(500)

            if (transcript.isBlank()) {
                _state.value = _state.value.copy(
                    phase = SleepJournalVoicePhase.ERROR,
                    errorMessage = "Could not detect speech in the recording. Please try speaking closer to the mic."
                )
                Result.failure(IllegalStateException("Empty transcript"))
            } else {
                _state.value = _state.value.copy(
                    phase = SleepJournalVoicePhase.READY,
                    errorMessage = null
                )
                Result.success(transcript)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice journal transcription timed out", e)
            _state.value = _state.value.copy(
                phase = SleepJournalVoicePhase.ERROR,
                errorMessage = "Transcription timed out. Please retry or replay your clip."
            )
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice journal transcription failed", e)
            val msg = e.localizedMessage?.take(120) ?: "Unable to transcribe audio right now."
            _state.value = _state.value.copy(
                phase = SleepJournalVoicePhase.ERROR,
                errorMessage = msg
            )
            Result.failure(e)
        }
    }

    fun cancelRecording() {
        isRecordingActive = false
        recordingJob?.cancel()
        recordingJob = null
        stopPlayback()
        synchronized(pcmLock) {
            lastPcmBytes = ByteArray(0)
        }
        _state.value = SleepJournalVoiceUiState()
    }

    fun playLastRecording() {
        if (isRecordingActive) return
        val pcmSnapshot = synchronized(pcmLock) { lastPcmBytes }
        if (pcmSnapshot.isEmpty()) return

        stopPlayback()
        playbackJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE_HZ)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            activeAudioTrack = track
            _state.value = _state.value.copy(isPlayingBack = true)
            try {
                track.play()
                var offset = 0
                while (isActive && offset < pcmSnapshot.size) {
                    val toWrite = minOf(minBuf, pcmSnapshot.size - offset)
                    val written = track.write(pcmSnapshot, offset, toWrite)
                    if (written <= 0) break
                    offset += written
                }
            } catch (e: Exception) {
                Log.w(TAG, "Playback interrupted", e)
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
                if (activeAudioTrack === track) {
                    activeAudioTrack = null
                }
                _state.value = _state.value.copy(isPlayingBack = false)
            }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        runCatching { activeAudioTrack?.stop() }
        runCatching { activeAudioTrack?.release() }
        activeAudioTrack = null
        if (_state.value.isPlayingBack) {
            _state.value = _state.value.copy(isPlayingBack = false)
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T = withContext(Dispatchers.IO) {
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary transcription model timed out; failing over to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary transcription hit transient error; failing over to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    companion object {
        private const val TAG = "SleepJournalVoice"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        const val SAMPLE_RATE_HZ = 16_000
        const val MAX_RECORDING_SECONDS = 90
        private const val MAX_PCM_BYTES = SAMPLE_RATE_HZ * 2 * MAX_RECORDING_SECONDS
        private const val MIN_VALID_PCM_BYTES = SAMPLE_RATE_HZ / 2 // 0.25s

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        fun buildWavBytes(
            pcmData: ByteArray,
            sampleRate: Int = SAMPLE_RATE_HZ,
            channels: Short = 1,
            bitsPerSample: Short = 16
        ): ByteArray {
            val dataSize = pcmData.size
            val chunkSize = 36 + dataSize
            val byteRate = sampleRate * channels * bitsPerSample / 8
            val blockAlign = (channels * bitsPerSample / 8).toShort()

            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(chunkSize)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16) // PCM subchunk size
                putShort(1) // PCM format
                putShort(channels)
                putInt(sampleRate)
                putInt(byteRate)
                putShort(blockAlign)
                putShort(bitsPerSample)
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(dataSize)
            }.array()

            return ByteArray(header.size + dataSize).apply {
                System.arraycopy(header, 0, this, 0, header.size)
                System.arraycopy(pcmData, 0, this, header.size, dataSize)
            }
        }
    }
}
