package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.ai.warmUpAppCheckToken
import com.example.domain.OveruseVoicePersona
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

data class SynthesizedVoiceClip(
    val file: File,
    val mimeType: String,
    val fromCache: Boolean
)

/**
 * Generates fluent, natural human-sounding Malayalam voice clips via Firebase AI Logic
 * (Gemini Flash TTS with Gemini Live Native Audio fallback) and caches them locally as WAV
 * files for zero-latency notification & popup playback.
 */
@OptIn(PublicPreviewAPI::class)
object GeminiMalayalamVoiceSynthesizer {

    private const val TAG = "GeminiMalayalamVoice"
    private const val CACHE_DIR_NAME = "orvi_malayalam_voices"
    private const val CACHE_VERSION = "v2"
    private const val MAX_CACHED_CLIPS = 24
    private const val SYNTHESIS_TIMEOUT_MS = 22_000L
    private const val LIVE_SYNTHESIS_TIMEOUT_MS = 16_000L
    private const val DEFAULT_PCM_SAMPLE_RATE_HZ = 24_000

    private val PRIMARY_TTS_MODELS = listOf(
        "gemini-3.8-flash-tts",
        "gemini-3.1-flash-tts-preview",
        "gemini-3.8-flash-lite-tts"
    )

    private val LIVE_AUDIO_MODELS = listOf(
        "gemini-3.1-flash-live-preview",
        "gemini-2.5-flash-native-audio-preview-12-2025"
    )

    private val aiBackend by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
    }

    @Volatile
    private var cachedWorkingTtsModel: String? = null

    private val synthesisMutex = Mutex()

    suspend fun synthesizeOrGetCachedAudio(
        context: Context,
        spokenMalayalamScript: String,
        persona: OveruseVoicePersona
    ): SynthesizedVoiceClip? {
        if (persona == OveruseVoicePersona.SILENT || persona.geminiVoiceName.isBlank()) {
            return null
        }
        val cleanText = spokenMalayalamScript.trim()
        if (cleanText.isEmpty()) return null

        val appContext = context.applicationContext
        return withContext(Dispatchers.IO) {
            val cacheDir = resolveSafeCacheDir(appContext) ?: return@withContext null
            val cacheKey = buildCacheKey(persona, cleanText)

            findExistingCachedClip(cacheDir, cacheKey)?.let { existing ->
                existing.setLastModified(System.currentTimeMillis())
                return@withContext SynthesizedVoiceClip(
                    file = existing,
                    mimeType = mimeTypeForFile(existing),
                    fromCache = true
                )
            }

            synthesisMutex.withLock {
                // Double-check after acquiring lock in case another coroutine just cached it
                findExistingCachedClip(cacheDir, cacheKey)?.let { existing ->
                    existing.setLastModified(System.currentTimeMillis())
                    return@withLock SynthesizedVoiceClip(
                        file = existing,
                        mimeType = mimeTypeForFile(existing),
                        fromCache = true
                    )
                }

                warmUpAppCheckToken()

                val generated = tryFlashTtsSynthesis(cleanText, persona)
                    ?: tryLiveNativeAudioSynthesis(cleanText, persona)
                    ?: return@withLock null

                val writtenFile = writeClipToCache(
                    cacheDir = cacheDir,
                    cacheKey = cacheKey,
                    bytes = generated.first,
                    mimeType = generated.second
                ) ?: return@withLock null

                SynthesizedVoiceClip(
                    file = writtenFile,
                    mimeType = generated.second,
                    fromCache = false
                )
            }
        }
    }

    fun clearCache(context: Context) {
        val dir = resolveSafeCacheDir(context.applicationContext) ?: return
        runCatching {
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    private suspend fun tryFlashTtsSynthesis(
        spokenMalayalam: String,
        persona: OveruseVoicePersona
    ): Pair<ByteArray, String>? {
        val orderedModels = buildList {
            cachedWorkingTtsModel?.let { add(it) }
            PRIMARY_TTS_MODELS.forEach { if (it != cachedWorkingTtsModel) add(it) }
        }

        for (modelName in orderedModels) {
            val withLocale = invokeFlashTtsModel(
                modelName = modelName,
                spokenMalayalam = spokenMalayalam,
                voiceName = persona.geminiVoiceName,
                includeLanguageCode = true
            )
            if (withLocale.audio != null) {
                cachedWorkingTtsModel = modelName
                return withLocale.audio
            }
            if (withLocale.hardAbort) {
                return null
            }

            if (withLocale.retryWithoutLanguageCode) {
                val withoutLocale = invokeFlashTtsModel(
                    modelName = modelName,
                    spokenMalayalam = spokenMalayalam,
                    voiceName = persona.geminiVoiceName,
                    includeLanguageCode = false
                )
                if (withoutLocale.audio != null) {
                    cachedWorkingTtsModel = modelName
                    return withoutLocale.audio
                }
                if (withoutLocale.hardAbort) {
                    return null
                }
            }
        }
        return null
    }

    private data class TtsAttemptResult(
        val audio: Pair<ByteArray, String>? = null,
        val retryWithoutLanguageCode: Boolean = false,
        val hardAbort: Boolean = false
    )

    private suspend fun invokeFlashTtsModel(
        modelName: String,
        spokenMalayalam: String,
        voiceName: String,
        includeLanguageCode: Boolean
    ): TtsAttemptResult {
        return try {
            val speechCfg = if (includeLanguageCode) {
                SpeechConfig(voice = Voice(voiceName), languageCode = "ml-IN")
            } else {
                SpeechConfig(voice = Voice(voiceName))
            }
            val model = aiBackend.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = speechCfg
                }
            )
            // Send only the pure Malayalam dialogue so modern TTS models never read meta cues aloud.
            val response = withTimeout(SYNTHESIS_TIMEOUT_MS) {
                model.generateContent(spokenMalayalam)
            }
            val inlineParts = response.inlineDataParts.ifEmpty {
                response.candidates.firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    .orEmpty()
            }
            val audioBytesAndMime = assembleInlineAudioParts(inlineParts)
            if (audioBytesAndMime != null) {
                TtsAttemptResult(audio = audioBytesAndMime)
            } else {
                Log.w(TAG, "TTS model $modelName returned empty audio payload")
                TtsAttemptResult()
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Log.w(TAG, "TTS model $modelName timed out", e)
                TtsAttemptResult()
            } else {
                throw e
            }
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty().lowercase(Locale.US)
            val isHardAbort = e is java.net.UnknownHostException ||
                msg.contains("403") ||
                msg.contains("app check") ||
                msg.contains("attestation") ||
                msg.contains("unable to resolve host")
            val langUnsupported = includeLanguageCode && (
                msg.contains("language") ||
                    msg.contains("ml-in") ||
                    msg.contains("speech") ||
                    msg.contains("invalid")
                )
            Log.w(TAG, "TTS attempt failed for $modelName (lang=$includeLanguageCode): ${e.javaClass.simpleName}")
            TtsAttemptResult(
                retryWithoutLanguageCode = langUnsupported,
                hardAbort = isHardAbort
            )
        }
    }

    private suspend fun tryLiveNativeAudioSynthesis(
        spokenMalayalam: String,
        persona: OveruseVoicePersona
    ): Pair<ByteArray, String>? {
        val styleNote = when (persona) {
            OveruseVoicePersona.MASS_HERO_STYLE ->
                "Speak with warm, confident, charismatic Kerala cinema hero delivery and gentle humor."
            OveruseVoicePersona.KOCHI_COMEDIAN_STYLE ->
                "Speak like a witty, expressive Kochi friend delivering funny playful banter."
            OveruseVoicePersona.NAADAN_UNCLE_STYLE ->
                "Speak like an affectionate, dramatic Kerala uncle with warm conversational cadence."
            OveruseVoicePersona.VILLAIN_DRAMATIC_STYLE ->
                "Speak with dramatic theatrical intensity that sounds humorous and human."
            OveruseVoicePersona.CHILL_FRIEND_STYLE ->
                "Speak like a relaxed, friendly young Keralite chatting naturally with a close friend."
            OveruseVoicePersona.MEGASTAR_SWAG_STYLE ->
                "Speak with the deep, calm, charismatic baritone of a legendary Malayalam cinema megastar with subtle Thrissur/Kochi swag."
            OveruseVoicePersona.DASHAMOOLAM_COMEDY_STYLE ->
                "Speak with the hilarious, animated, panicked comic timing of a beloved Malayalam slapstick movie comedian."
            OveruseVoicePersona.CID_DETECTIVE_STYLE ->
                "Speak with fast, quirky, mischievous Malayalam comedy hero energy like a playful movie detective."
            OveruseVoicePersona.CLASSIC_ACTRESS_STYLE ->
                "Speak with the warm, expressive, witty charm of a classic Malayalam cinema heroine."
            OveruseVoicePersona.SILENT -> return null
        }

        for (liveModelName in LIVE_AUDIO_MODELS) {
            var session: com.google.firebase.ai.type.LiveSession? = null
            val pcmBuffer = ByteArrayOutputStream()
            var detectedMime = "audio/pcm;rate=$DEFAULT_PCM_SAMPLE_RATE_HZ"
            try {
                val liveModel = aiBackend.liveModel(
                    modelName = liveModelName,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        speechConfig = SpeechConfig(voice = Voice(persona.geminiVoiceName))
                    },
                    systemInstruction = content {
                        text(
                            "You are a native Malayalam voice actor from Kerala. " +
                                "$styleNote " +
                                "Speak ONLY the user's exact Malayalam line word-for-word with natural human breathing, " +
                                "authentic Kerala pronunciation, and zero robotic stiffness. Never add greetings, translations, or extra commentary."
                        )
                    }
                )
                try {
                    withTimeout(LIVE_SYNTHESIS_TIMEOUT_MS) {
                        val active = liveModel.connect()
                        session = active
                        active.send(spokenMalayalam, turnComplete = true)
                        active.receive().collect { message ->
                            if (message is LiveServerContent) {
                                message.content?.parts
                                    ?.filterIsInstance<InlineDataPart>()
                                    ?.forEach { part ->
                                        if (part.mimeType.startsWith("audio/", ignoreCase = true) &&
                                            part.inlineData.isNotEmpty()
                                        ) {
                                            detectedMime = part.mimeType
                                            pcmBuffer.write(part.inlineData)
                                        }
                                    }
                                if (message.turnComplete || message.generationComplete) {
                                    throw LiveTurnFinishedSignal()
                                }
                            }
                        }
                    }
                } catch (_: LiveTurnFinishedSignal) {
                    // Expected turn-completion early exit from receive() flow
                }
                val collected = pcmBuffer.toByteArray()
                if (collected.isNotEmpty()) {
                    return convertToPlayableBytes(collected, detectedMime)
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    val partial = pcmBuffer.toByteArray()
                    if (partial.size > 4_000) {
                        return convertToPlayableBytes(partial, detectedMime)
                    }
                    Log.w(TAG, "Live native audio synthesis timed out on $liveModelName", e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                val msg = e.localizedMessage.orEmpty().lowercase(Locale.US)
                if (e is java.net.UnknownHostException ||
                    msg.contains("403") ||
                    msg.contains("app check") ||
                    msg.contains("attestation") ||
                    msg.contains("unable to resolve host")
                ) {
                    return null
                }
                Log.w(TAG, "Live native audio synthesis failed on $liveModelName: ${e.javaClass.simpleName}")
            } finally {
                runCatching { session?.close() }
            }
        }
        return null
    }

    private class LiveTurnFinishedSignal : RuntimeException()

    private fun assembleInlineAudioParts(parts: List<InlineDataPart>): Pair<ByteArray, String>? {
        val audioParts = parts.filter {
            it.inlineData.isNotEmpty() &&
                (it.mimeType.startsWith("audio/", ignoreCase = true) || isWavHeader(it.inlineData))
        }
        if (audioParts.isEmpty()) return null

        if (audioParts.size == 1) {
            val single = audioParts.first()
            return convertToPlayableBytes(single.inlineData, single.mimeType)
        }

        val firstMime = audioParts.first().mimeType
        if (isRawPcmMime(firstMime) && !isWavHeader(audioParts.first().inlineData)) {
            val merged = ByteArrayOutputStream()
            audioParts.forEach { merged.write(it.inlineData) }
            return convertToPlayableBytes(merged.toByteArray(), firstMime)
        }

        val first = audioParts.first()
        return convertToPlayableBytes(first.inlineData, first.mimeType)
    }

    private fun convertToPlayableBytes(rawBytes: ByteArray, mimeType: String): Pair<ByteArray, String>? {
        if (rawBytes.isEmpty()) return null
        if (isWavHeader(rawBytes) || mimeType.contains("wav", ignoreCase = true)) {
            return rawBytes to "audio/wav"
        }
        if (isRawPcmMime(mimeType)) {
            val sampleRate = parseSampleRateHz(mimeType)
            return pcm16ToWavBytes(rawBytes, sampleRate) to "audio/wav"
        }
        // Encoded formats like audio/mp3, audio/mpeg, audio/ogg, audio/mp4
        return rawBytes to mimeType
    }

    private fun resolveSafeCacheDir(context: Context): File? {
        return runCatching {
            val dir = File(context.cacheDir, CACHE_DIR_NAME)
            if (!dir.exists()) {
                dir.mkdirs()
            }
            dir.takeIf { it.exists() && it.isDirectory }
        }.getOrNull()
    }

    private fun findExistingCachedClip(cacheDir: File, cacheKey: String): File? {
        val candidates = listOf("wav", "mp3", "ogg", "m4a").map { ext ->
            File(cacheDir, "$cacheKey.$ext")
        }
        val rootCanonical = cacheDir.canonicalPath
        return candidates.firstOrNull { file ->
            file.exists() &&
                file.isFile &&
                file.length() > 44L &&
                file.canonicalPath.startsWith(rootCanonical)
        }
    }

    private fun writeClipToCache(
        cacheDir: File,
        cacheKey: String,
        bytes: ByteArray,
        mimeType: String
    ): File? {
        if (bytes.size <= 44) return null
        val ext = extensionForMimeType(mimeType)
        val rootCanonical = cacheDir.canonicalPath
        val targetFile = File(cacheDir, "$cacheKey.$ext")
        val tempFile = File(cacheDir, "$cacheKey.$ext.tmp")
        return runCatching {
            if (!targetFile.canonicalPath.startsWith(rootCanonical) ||
                !tempFile.canonicalPath.startsWith(rootCanonical)
            ) {
                return null
            }
            FileOutputStream(tempFile).use { out ->
                out.write(bytes)
                out.flush()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            trimCacheLru(cacheDir)
            targetFile.takeIf { it.exists() && it.length() > 44L }
        }.getOrElse {
            runCatching { tempFile.delete() }
            null
        }
    }

    private fun trimCacheLru(cacheDir: File) {
        val files = cacheDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        if (files.size <= MAX_CACHED_CLIPS) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_CACHED_CLIPS)
            .forEach { runCatching { it.delete() } }
    }

    private fun extensionForMimeType(mimeType: String): String {
        val lower = mimeType.lowercase(Locale.US)
        return when {
            lower.contains("mp3") || lower.contains("mpeg") -> "mp3"
            lower.contains("ogg") || lower.contains("opus") -> "ogg"
            lower.contains("mp4") || lower.contains("aac") || lower.contains("m4a") -> "m4a"
            else -> "wav"
        }
    }

    private fun mimeTypeForFile(file: File): String = when (file.extension.lowercase(Locale.US)) {
        "mp3" -> "audio/mpeg"
        "ogg" -> "audio/ogg"
        "m4a" -> "audio/mp4"
        else -> "audio/wav"
    }

    internal fun buildCacheKey(persona: OveruseVoicePersona, spokenText: String): String {
        val safePersona = persona.name.lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "_")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$CACHE_VERSION|${persona.name}|${persona.geminiVoiceName}|$spokenText".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
        return "voice_${safePersona}_$hex"
    }

    internal fun isRawPcmMime(mimeType: String): Boolean {
        val lower = mimeType.lowercase(Locale.US)
        return lower.contains("pcm") || lower.contains("l16")
    }

    internal fun parseSampleRateHz(mimeType: String): Int {
        val match = Regex("rate\\s*=\\s*(\\d{4,6})", RegexOption.IGNORE_CASE).find(mimeType)
        val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        return if (parsed != null && parsed in 8_000..96_000) parsed else DEFAULT_PCM_SAMPLE_RATE_HZ
    }

    internal fun isWavHeader(bytes: ByteArray): Boolean {
        return bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
    }

    /**
     * Wraps 16-bit mono signed little-endian PCM bytes in a standard 44-byte RIFF/WAVE header.
     */
    internal fun pcm16ToWavBytes(
        pcmData: ByteArray,
        sampleRateHz: Int = DEFAULT_PCM_SAMPLE_RATE_HZ,
        channels: Int = 1,
        bitsPerSample: Int = 16
    ): ByteArray {
        val safeSampleRate = sampleRateHz.coerceIn(8_000, 96_000)
        val safeChannels = channels.coerceIn(1, 2)
        val byteRate = safeSampleRate * safeChannels * (bitsPerSample / 8)
        val blockAlign = safeChannels * (bitsPerSample / 8)
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val out = ByteArray(44 + dataSize)
        // "RIFF"
        out[0] = 'R'.code.toByte()
        out[1] = 'I'.code.toByte()
        out[2] = 'F'.code.toByte()
        out[3] = 'F'.code.toByte()
        writeIntLe(out, 4, chunkSize)
        // "WAVE"
        out[8] = 'W'.code.toByte()
        out[9] = 'A'.code.toByte()
        out[10] = 'V'.code.toByte()
        out[11] = 'E'.code.toByte()
        // "fmt "
        out[12] = 'f'.code.toByte()
        out[13] = 'm'.code.toByte()
        out[14] = 't'.code.toByte()
        out[15] = ' '.code.toByte()
        writeIntLe(out, 16, 16) // PCM subchunk1Size
        writeShortLe(out, 20, 1) // AudioFormat = 1 (PCM)
        writeShortLe(out, 22, safeChannels)
        writeIntLe(out, 24, safeSampleRate)
        writeIntLe(out, 28, byteRate)
        writeShortLe(out, 32, blockAlign)
        writeShortLe(out, 34, bitsPerSample)
        // "data"
        out[36] = 'd'.code.toByte()
        out[37] = 'a'.code.toByte()
        out[38] = 't'.code.toByte()
        out[39] = 'a'.code.toByte()
        writeIntLe(out, 40, dataSize)
        System.arraycopy(pcmData, 0, out, 44, dataSize)
        return out
    }

    private fun writeIntLe(buffer: ByteArray, offset: Int, value: Int) {
        buffer[offset] = (value and 0xFF).toByte()
        buffer[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        buffer[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        buffer[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLe(buffer: ByteArray, offset: Int, value: Int) {
        buffer[offset] = (value and 0xFF).toByte()
        buffer[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }
}
