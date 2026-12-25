package com.example.voice

import com.example.core.ElevenLabsVoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Modular ElevenLabs REST integration using user-supplied API key stored via Android Keystore.
 * Uses eleven_multilingual_v2 for high-quality natural Bengali and English synthesis.
 */
class ElevenLabsClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnectionAndFetchVoices(apiKey: String): Result<List<ElevenLabsVoice>> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter an ElevenLabs API key first."))
            }
            try {
                val request = Request.Builder()
                    .url("https://api.elevenlabs.io/v1/voices")
                    .header("xi-api-key", apiKey.trim())
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val errMsg = parseErrorMessage(body, response.code)
                        return@withContext Result.failure(IllegalStateException(errMsg))
                    }
                    val root = JSONObject(body)
                    val arr = root.optJSONArray("voices")
                    val voices = buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val v = arr.getJSONObject(i)
                                add(
                                    ElevenLabsVoice(
                                        voiceId = v.optString("voice_id"),
                                        name = v.optString("name", "Voice"),
                                        category = v.optString("category", "premade"),
                                        description = v.optString("description", "")
                                    )
                                )
                            }
                        }
                    }
                    Result.success(voices)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun synthesizeToFile(
        apiKey: String,
        voiceId: String,
        text: String,
        speed: Float,
        outputFile: File
    ): Result<File> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("ElevenLabs API key is not configured."))
        }
        try {
            val payload = JSONObject().apply {
                put("text", text)
                put("model_id", "eleven_multilingual_v2")
                put("voice_settings", JSONObject().apply {
                    put("stability", 0.45)
                    put("similarity_boost", 0.78)
                    put("speed", speed.coerceIn(0.7f, 1.2f))
                })
            }

            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/${voiceId.ifBlank { "21m00Tcm4TlvDq8ikWAM" }}")
                .header("xi-api-key", apiKey.trim())
                .header("Accept", "audio/mpeg")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException(parseErrorMessage(body, response.code)))
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty audio stream from ElevenLabs."))
                outputFile.parentFile?.mkdirs()
                outputFile.writeBytes(bytes)
                Result.success(outputFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseErrorMessage(body: String, code: Int): String {
        return try {
            val obj = JSONObject(body)
            val detail = obj.optJSONObject("detail")?.optString("message")
                ?: obj.optString("detail")
            if (!detail.isNullOrBlank()) "ElevenLabs HTTP $code: $detail"
            else "ElevenLabs returned HTTP $code"
        } catch (_: Exception) {
            "ElevenLabs returned HTTP $code"
        }
    }
}
