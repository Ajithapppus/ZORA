package com.example.notifications

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidTtsVoice
import android.util.Log
import com.example.domain.OveruseDetectionAlert
import com.example.domain.OveruseVoicePersona
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

data class VoicePlaybackOutcome(
    val spoken: Boolean,
    val usedNativeMalayalamVoice: Boolean,
    val usedNaturalNeuralVoice: Boolean = false
)

/**
 * Speaks fluent, natural human-sounding Malayalam dialogues for overuse alerts & voice previews.
 *
 * Tier 1: Gemini Neural TTS / Live Native Audio (cached as local WAV clips for instant clarity)
 * Tier 2: Upgraded Android TextToSpeech with best neural ml-IN voice and non-distorted cadence
 */
object OveruseVoicePlayer {

    private const val TAG = "OveruseVoicePlayer"
    private const val MEDIA_PLAYBACK_TIMEOUT_MS = 28_000L
    private const val TTS_TIMEOUT_MS = 18_000L
    private val MALAYALAM_LOCALE = Locale.Builder().setLanguage("ml").setRegion("IN").build()

    @Volatile
    private var activeInteractiveTts: TextToSpeech? = null

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    fun isRingerAudible(context: Context): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        return am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    fun installMalayalamVoiceIntent(): Intent =
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun stopSpeaking() {
        val existingPlayer = activeMediaPlayer
        activeMediaPlayer = null
        runCatching {
            if (existingPlayer?.isPlaying == true) {
                existingPlayer.stop()
            }
            existingPlayer?.reset()
            existingPlayer?.release()
        }

        val existingTts = activeInteractiveTts
        activeInteractiveTts = null
        runCatching {
            existingTts?.stop()
            existingTts?.shutdown()
        }
    }

    fun clearCachedVoices(context: Context) {
        GeminiMalayalamVoiceSynthesizer.clearCache(context)
    }

    suspend fun prewarmAlertVoice(
        context: Context,
        alert: OveruseDetectionAlert
    ): Boolean {
        if (alert.voicePersona == OveruseVoicePersona.SILENT) return false
        return GeminiMalayalamVoiceSynthesizer.synthesizeOrGetCachedAudio(
            context = context.applicationContext,
            spokenMalayalamScript = alert.spokenMalayalamScript,
            persona = alert.voicePersona
        ) != null
    }

    suspend fun checkMalayalamVoiceAvailable(context: Context): Boolean = withContext(Dispatchers.Main) {
        val appContext = context.applicationContext
        var tts: TextToSpeech? = null
        try {
            withTimeoutOrNull(4_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    tts = TextToSpeech(appContext) { status ->
                        if (status == TextToSpeech.SUCCESS) {
                            val availability = tts?.isLanguageAvailable(MALAYALAM_LOCALE)
                                ?: TextToSpeech.LANG_NOT_SUPPORTED
                            val ok = availability >= TextToSpeech.LANG_AVAILABLE
                            cont.resumeSafe(ok)
                        } else {
                            cont.resumeSafe(false)
                        }
                    }
                    cont.invokeOnCancellation {
                        runCatching { tts?.shutdown() }
                    }
                }
            } ?: false
        } finally {
            runCatching { tts?.shutdown() }
        }
    }

    suspend fun speakOveruseAlert(
        context: Context,
        alert: OveruseDetectionAlert,
        respectSilentRinger: Boolean = true
    ): VoicePlaybackOutcome {
        if (alert.voicePersona == OveruseVoicePersona.SILENT) {
            return VoicePlaybackOutcome(
                spoken = false,
                usedNativeMalayalamVoice = false,
                usedNaturalNeuralVoice = false
            )
        }
        if (respectSilentRinger && !isRingerAudible(context)) {
            return VoicePlaybackOutcome(
                spoken = false,
                usedNativeMalayalamVoice = false,
                usedNaturalNeuralVoice = false
            )
        }

        val appContext = context.applicationContext
        stopSpeaking()

        // Tier 1: Natural human-like Malayalam voice synthesized via Gemini AI Logic & cached locally
        val neuralClip = try {
            GeminiMalayalamVoiceSynthesizer.synthesizeOrGetCachedAudio(
                context = appContext,
                spokenMalayalamScript = alert.spokenMalayalamScript,
                persona = alert.voicePersona
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Neural Malayalam synthesis unavailable, falling back to device TTS", e)
            null
        }

        if (neuralClip != null) {
            val playedNeural = playAudioFile(
                context = appContext,
                audioFile = neuralClip.file,
                respectSilentRinger = respectSilentRinger
            )
            if (playedNeural) {
                return VoicePlaybackOutcome(
                    spoken = true,
                    usedNativeMalayalamVoice = true,
                    usedNaturalNeuralVoice = true
                )
            }
        }

        // Tier 2: Offline Android TextToSpeech with natural pitch/rate & best neural ml-IN voice
        return speakWithAndroidTtsFallback(
            appContext = appContext,
            alert = alert,
            respectSilentRinger = respectSilentRinger
        )
    }

    private suspend fun playAudioFile(
        context: Context,
        audioFile: File,
        respectSilentRinger: Boolean
    ): Boolean = withContext(Dispatchers.Main) {
        if (!audioFile.exists() || audioFile.length() <= 44L) return@withContext false

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val attrs = AudioAttributes.Builder()
            .setUsage(
                if (respectSilentRinger) {
                    AudioAttributes.USAGE_NOTIFICATION_EVENT
                } else {
                    AudioAttributes.USAGE_MEDIA
                }
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val focusListener = AudioManager.OnAudioFocusChangeListener { }
        var focusRequest: AudioFocusRequest? = null
        if (audioManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    focusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }

        var player: MediaPlayer? = null
        try {
            withTimeoutOrNull(MEDIA_PLAYBACK_TIMEOUT_MS) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    val mp = MediaPlayer()
                    player = mp
                    activeMediaPlayer = mp
                    mp.setAudioAttributes(attrs)
                    mp.setVolume(1.0f, 1.0f)
                    mp.setOnPreparedListener { readyPlayer ->
                        if (cont.isActive) {
                            readyPlayer.start()
                        }
                    }
                    mp.setOnCompletionListener {
                        cont.resumeSafe(true)
                    }
                    mp.setOnErrorListener { _, what, extra ->
                        Log.w(TAG, "MediaPlayer error ($what / $extra) for ${audioFile.name}")
                        cont.resumeSafe(false)
                        true
                    }
                    cont.invokeOnCancellation {
                        runCatching {
                            if (mp.isPlaying) mp.stop()
                            mp.reset()
                            mp.release()
                        }
                    }
                    mp.setDataSource(audioFile.absolutePath)
                    mp.prepareAsync()
                }
            } ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to play neural Malayalam audio clip", e)
            false
        } finally {
            if (activeMediaPlayer === player) {
                activeMediaPlayer = null
            }
            runCatching {
                player?.let { mp ->
                    if (mp.isPlaying) mp.stop()
                    mp.reset()
                    mp.release()
                }
            }
            if (audioManager != null) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.abandonAudioFocus(focusListener)
                    }
                }
            }
        }
    }

    private suspend fun speakWithAndroidTtsFallback(
        appContext: Context,
        alert: OveruseDetectionAlert,
        respectSilentRinger: Boolean
    ): VoicePlaybackOutcome = withContext(Dispatchers.Main) {
        var tts: TextToSpeech? = null
        try {
            val result = withTimeoutOrNull(TTS_TIMEOUT_MS) {
                suspendCancellableCoroutine<VoicePlaybackOutcome> { cont ->
                    val utteranceId = "orvi_overuse_${System.currentTimeMillis()}"
                    lateinit var engine: TextToSpeech
                    engine = TextToSpeech(appContext) { status ->
                        if (status != TextToSpeech.SUCCESS) {
                            cont.resumeSafe(
                                VoicePlaybackOutcome(
                                    spoken = false,
                                    usedNativeMalayalamVoice = false,
                                    usedNaturalNeuralVoice = false
                                )
                            )
                            return@TextToSpeech
                        }
                        if (cont.isCompleted) return@TextToSpeech

                        val mlStatus = engine.isLanguageAvailable(MALAYALAM_LOCALE)
                        val useNativeMalayalam = mlStatus >= TextToSpeech.LANG_AVAILABLE
                        if (useNativeMalayalam) {
                            engine.language = MALAYALAM_LOCALE
                            selectBestMalayalamVoice(engine.voices)?.let { bestVoice ->
                                runCatching { engine.voice = bestVoice }
                            }
                        } else {
                            runCatching { engine.language = Locale.US }
                        }

                        // Keep pitch & cadence within natural human bounds to prevent robotic distortion
                        engine.setPitch(alert.voicePersona.pitch.coerceIn(0.92f, 1.05f))
                        engine.setSpeechRate(alert.voicePersona.speechRate.coerceIn(0.93f, 1.04f))
                        engine.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(
                                    if (respectSilentRinger) {
                                        AudioAttributes.USAGE_NOTIFICATION_EVENT
                                    } else {
                                        AudioAttributes.USAGE_MEDIA
                                    }
                                )
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )

                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(id: String?) = Unit

                            override fun onDone(id: String?) {
                                if (id == utteranceId) {
                                    cont.resumeSafe(
                                        VoicePlaybackOutcome(
                                            spoken = true,
                                            usedNativeMalayalamVoice = useNativeMalayalam,
                                            usedNaturalNeuralVoice = false
                                        )
                                    )
                                }
                            }

                            @Deprecated("Deprecated in Android API")
                            override fun onError(id: String?) {
                                if (id == utteranceId) {
                                    cont.resumeSafe(
                                        VoicePlaybackOutcome(
                                            spoken = false,
                                            usedNativeMalayalamVoice = useNativeMalayalam,
                                            usedNaturalNeuralVoice = false
                                        )
                                    )
                                }
                            }

                            override fun onError(id: String?, errorCode: Int) {
                                if (id == utteranceId) {
                                    cont.resumeSafe(
                                        VoicePlaybackOutcome(
                                            spoken = false,
                                            usedNativeMalayalamVoice = useNativeMalayalam,
                                            usedNaturalNeuralVoice = false
                                        )
                                    )
                                }
                            }
                        })

                        val lineToSpeak = if (useNativeMalayalam) {
                            alert.spokenMalayalamScript
                        } else {
                            alert.spokenManglishFallback
                        }
                        val params = Bundle().apply {
                            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                        }
                        val speakResult = engine.speak(
                            lineToSpeak,
                            TextToSpeech.QUEUE_FLUSH,
                            params,
                            utteranceId
                        )
                        if (speakResult == TextToSpeech.ERROR) {
                            cont.resumeSafe(
                                VoicePlaybackOutcome(
                                    spoken = false,
                                    usedNativeMalayalamVoice = useNativeMalayalam,
                                    usedNaturalNeuralVoice = false
                                )
                            )
                        }
                    }
                    tts = engine
                    activeInteractiveTts = engine
                    cont.invokeOnCancellation {
                        runCatching {
                            engine.stop()
                            engine.shutdown()
                        }
                    }
                }
            }
            result ?: VoicePlaybackOutcome(
                spoken = false,
                usedNativeMalayalamVoice = false,
                usedNaturalNeuralVoice = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to play Malayalam funny voice via fallback TTS", e)
            VoicePlaybackOutcome(
                spoken = false,
                usedNativeMalayalamVoice = false,
                usedNaturalNeuralVoice = false
            )
        } finally {
            if (activeInteractiveTts === tts) {
                activeInteractiveTts = null
            }
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    internal fun selectBestMalayalamVoice(voices: Set<AndroidTtsVoice>?): AndroidTtsVoice? {
        if (voices.isNullOrEmpty()) return null
        return voices
            .filter { it.locale.language.equals("ml", ignoreCase = true) }
            .maxByOrNull { voice ->
                var score = 0
                if (voice.locale.country.equals("IN", ignoreCase = true)) score += 20
                if (!voice.isNetworkConnectionRequired) score += 10
                if (voice.quality >= AndroidTtsVoice.QUALITY_VERY_HIGH) score += 30
                else if (voice.quality >= AndroidTtsVoice.QUALITY_HIGH) score += 20
                val lowerName = voice.name.lowercase(Locale.US)
                if (lowerName.contains("neural") || lowerName.contains("wavenet") || lowerName.contains("journey")) {
                    score += 25
                }
                score
            }
    }

    private fun <T> CancellableContinuation<T>.resumeSafe(value: T) {
        if (isActive) {
            resume(value)
        }
    }
}
