package com.example.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.sqrt

private const val TAG = "GeminiTtsClient"
private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
private const val SAMPLE_RATE = 24000

/**
 * Real Google AI Studio Gemini API Text-to-Speech client.
 *
 * Calls generateContent with responseModalities=["AUDIO"] and prebuiltVoiceConfig.voiceName.
 * Plays returned raw 16-bit mono 24kHz PCM directly through AudioTrack while emitting
 * real-time RMS audio amplitude for exact synchronized waveform & avatar lip-sync!
 */
class GeminiTtsClient {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    @Volatile
    private var stopRequested = false

    @Volatile
    private var paused = false

    suspend fun synthesizePcm(
        apiKey: String,
        preferredModelId: String,
        voiceName: String,
        text: String
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter your Google AI Studio Gemini API Key in API & Keys to enable Gemini Voice.")
            )
        }

        val candidates = listOf(
            preferredModelId.trim().ifBlank { "gemini-2.5-flash-preview-tts" },
            "gemini-2.5-flash-preview-tts",
            "gemini-3.1-flash-tts-preview"
        ).distinct()

        var lastError: String = "Gemini TTS failed."

        for (modelId in candidates) {
            try {
                val payload = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", text)))
                    }))
                    put("generationConfig", JSONObject().apply {
                        put("responseModalities", JSONArray().put("AUDIO"))
                        put("speechConfig", JSONObject().apply {
                            put("voiceConfig", JSONObject().apply {
                                put("prebuiltVoiceConfig", JSONObject().apply {
                                    put("voiceName", voiceName.ifBlank { "Aoede" })
                                })
                            })
                        })
                    })
                }

                val request = Request.Builder()
                    .url("$GEMINI_BASE_URL/models/$modelId:generateContent?key=${apiKey.trim()}")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val err = extractError(body, response.code)
                        lastError = err
                        // Only try alternate TTS model if 404/not found
                        if (response.code == 404) {
                            Log.w(TAG, "TTS model $modelId unavailable, trying next candidate")
                            return@use
                        } else {
                            return@withContext Result.failure(IllegalStateException(err))
                        }
                    }

                    val audioBase64 = extractAudioBase64(body)
                    if (audioBase64.isNullOrBlank()) {
                        lastError = "Gemini TTS ($modelId) returned no audio bytes."
                        return@use
                    }

                    val pcmBytes = Base64.decode(audioBase64, Base64.DEFAULT)
                    if (pcmBytes.isNotEmpty()) {
                        return@withContext Result.success(pcmBytes)
                    }
                }
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "Gemini TTS network error."
                Log.e(TAG, "Gemini TTS attempt failed for $modelId", e)
            }
        }

        Result.failure(IllegalStateException(lastError))
    }

    /**
     * Plays raw 24kHz 16-bit signed little-endian mono PCM via AudioTrack
     * and invokes [onAmplitude] with live RMS energy (0..1) every ~40ms for exact lip-sync.
     */
    suspend fun playPcmWithAmplitude(
        pcmBytes: ByteArray,
        onAmplitude: (normalizedRms: Float, spectrumBars: List<Float>) -> Unit
    ) = withContext(Dispatchers.IO) {
        stopRequested = false
        paused = false

        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeAudioTrack = track
        try {
            track.play()
            val chunkSize = 1920 // ~40ms at 24kHz * 2 bytes/sample
            var offset = 0
            while (offset < pcmBytes.size && !stopRequested) {
                currentCoroutineContext().ensureActive()
                while (paused && !stopRequested) {
                    onAmplitude(0f, List(24) { 0.06f })
                    Thread.sleep(40)
                }
                if (stopRequested) break

                val len = minOf(chunkSize, pcmBytes.size - offset)
                val written = track.write(pcmBytes, offset, len)
                if (written <= 0) break

                // Compute real-time RMS energy & 24 sculpted waveform bars straight from played PCM!
                val sampleCount = len / 2
                var sumSq = 0.0
                val bars = ArrayList<Float>(24)
                val bucket = (sampleCount / 24).coerceAtLeast(1)

                for (s in 0 until sampleCount) {
                    val idx = offset + s * 2
                    val low = pcmBytes[idx].toInt() and 0xFF
                    val high = pcmBytes[idx + 1].toInt()
                    val sample = (high shl 8) or low
                    val norm = sample / 32768.0
                    sumSq += norm * norm
                }

                val rms = sqrt(sumSq / sampleCount.coerceAtLeast(1)).toFloat()
                val boostedRms = (rms * 3.4f).coerceIn(0f, 1f)

                for (b in 0 until 24) {
                    val startS = b * bucket
                    var peak = 0f
                    for (k in 0 until bucket) {
                        val sIdx = startS + k
                        if (sIdx >= sampleCount) break
                        val byteIdx = offset + sIdx * 2
                        val low = pcmBytes[byteIdx].toInt() and 0xFF
                        val high = pcmBytes[byteIdx + 1].toInt()
                        val v = abs(((high shl 8) or low) / 32768f)
                        if (v > peak) peak = v
                    }
                    bars.add((peak * 2.2f).coerceIn(0.06f, 1f))
                }

                onAmplitude(boostedRms, bars)
                offset += len
            }
            onAmplitude(0f, List(24) { 0.06f })
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
            if (activeAudioTrack === track) activeAudioTrack = null
        }
    }

    fun setPaused(pause: Boolean) {
        paused = pause
        runCatching {
            if (pause) activeAudioTrack?.pause()
            else activeAudioTrack?.play()
        }
    }

    fun stop() {
        stopRequested = true
        paused = false
        runCatching {
            activeAudioTrack?.pause()
            activeAudioTrack?.flush()
            activeAudioTrack?.stop()
        }
    }

    private fun extractAudioBase64(body: String): String? {
        val root = JSONObject(body)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) {
            val inline = parts.getJSONObject(i).optJSONObject("inlineData")
            if (inline != null && inline.optString("mimeType").startsWith("audio")) {
                return inline.optString("data")
            }
        }
        return null
    }

    private fun extractError(body: String, code: Int): String {
        return try {
            val msg = JSONObject(body).optJSONObject("error")?.optString("message")
            if (!msg.isNullOrBlank()) "Gemini TTS HTTP $code: $msg"
            else "Gemini TTS HTTP $code"
        } catch (_: Exception) {
            "Gemini TTS HTTP $code"
        }
    }
}
