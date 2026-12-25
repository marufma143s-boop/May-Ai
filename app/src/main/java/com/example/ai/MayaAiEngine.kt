package com.example.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.core.LanguageMode
import com.example.core.MayaEmotion
import com.example.data.ChatMessageEntity
import com.example.data.MemoryEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

private const val TAG = "MayaAiEngine"
private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
private val EMOTION_PREFIX_REGEX = Regex("^\\s*\\[EMOTION:([a-zA-Z]+)\\]\\s*")

data class ParsedAiReply(
    val displayText: String,
    val emotion: MayaEmotion,
    val modelUsed: String
)

/**
 * Pure direct Google AI Studio Gemini REST API engine (no Firebase).
 * Uses user-supplied API key stored locally in Android Keystore.
 */
class MayaAiEngine {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun parseEmotionAndText(raw: String): Pair<MayaEmotion, String> {
        val match = EMOTION_PREFIX_REGEX.find(raw)
        return if (match != null) {
            val emotion = MayaEmotion.fromTag(match.groupValues[1])
            val cleaned = raw.removeRange(match.range).trimStart()
            emotion to cleaned
        } else {
            MayaEmotion.NEUTRAL to raw.trim()
        }
    }

    private fun buildSystemPrompt(
        userName: String,
        languageMode: LanguageMode,
        memories: List<MemoryEntity>
    ): String {
        val langInstruction = when (languageMode) {
            LanguageMode.AUTO -> "Always reply in the exact same language the user speaks or writes (warm natural Bengali when user uses Bengali, warm natural English when user uses English). Avoid robotic phrasing."
            LanguageMode.BENGALI -> "Always reply in warm, natural, conversational Bengali (বাংলা) unless the user asks for another language."
            LanguageMode.ENGLISH -> "Always reply in warm, natural, conversational English unless the user asks for another language."
        }
        val memoryBlock = if (memories.isNotEmpty()) {
            val top = memories.take(8).joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
            "\n\nApproved user memories you may reference naturally:\n$top"
        } else ""

        return """
            You are Maya, a warm, intelligent, expressive female AI companion.
            Your user's name is $userName.
            $langInstruction
            Keep spoken replies concise and conversational (1-3 sentences unless detailed help is asked).
            At the VERY start of your reply, include exactly one emotion tag:
            [EMOTION:neutral], [EMOTION:happy], [EMOTION:curious], [EMOTION:surprised], [EMOTION:sad], [EMOTION:confused], [EMOTION:apologetic], or [EMOTION:excited].
            Never claim you executed a device action unless confirmed.$memoryBlock
        """.trimIndent()
    }

    suspend fun discoverModels(apiKey: String): Result<List<GeminiModelSpec>> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter your Google AI Studio Gemini API Key first."))
            }
            try {
                val request = Request.Builder()
                    .url("$GEMINI_BASE_URL/models?key=${apiKey.trim()}&pageSize=100")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException(extractApiError(body, response.code)))
                    }
                    val root = JSONObject(body)
                    val arr = root.optJSONArray("models") ?: JSONArray()
                    val specs = mutableListOf<GeminiModelSpec>()
                    for (i in 0 until arr.length()) {
                        val m = arr.getJSONObject(i)
                        val rawName = m.optString("name") // e.g. models/gemini-2.5-flash
                        val id = rawName.removePrefix("models/").trim()
                        if (!id.startsWith("gemini")) continue
                        val methodsArr = m.optJSONArray("supportedGenerationMethods")
                        val supportsGen = buildList {
                            if (methodsArr != null) {
                                for (j in 0 until methodsArr.length()) add(methodsArr.getString(j))
                            }
                        }.contains("generateContent")
                        if (!supportsGen) continue
                        val isTts = id.contains("tts", ignoreCase = true)
                        specs.add(
                            GeminiModelSpec(
                                id = id,
                                displayName = m.optString("displayName", id),
                                description = m.optString("description", "").take(140),
                                isTtsCapable = isTts,
                                supportsGenerate = true
                            )
                        )
                    }
                    Result.success(specs.sortedWith(compareBy({ !it.isTtsCapable }, { it.id })))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Model discovery failed", e)
                Result.failure(e)
            }
        }

    suspend fun testConnection(apiKey: String, modelId: String): Result<Pair<String, Long>> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Please enter and save your Google AI Studio Gemini API Key first."))
            }
            val start = System.currentTimeMillis()
            try {
                val payload = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", "Reply with exactly: OK")))
                    }))
                }
                val request = Request.Builder()
                    .url("$GEMINI_BASE_URL/models/${modelId.trim()}:generateContent?key=${apiKey.trim()}")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException(extractApiError(body, response.code)))
                    }
                    val elapsed = System.currentTimeMillis() - start
                    val text = extractFirstText(body)
                    if (text.isNotBlank()) {
                        Result.success("Connected to $modelId (${elapsed}ms)" to elapsed)
                    } else {
                        Result.failure(IllegalStateException("Model returned empty response."))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Connection test failed", e)
                Result.failure(e)
            }
        }

    suspend fun streamChatReply(
        apiKey: String,
        userMessage: String,
        history: List<ChatMessageEntity>,
        userName: String,
        languageMode: LanguageMode,
        memories: List<MemoryEntity>,
        modelId: String,
        onPartial: (textSoFar: String, emotion: MayaEmotion) -> Unit
    ): ParsedAiReply = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw IllegalStateException("Gemini API Key missing. Open API & Keys and add your Google AI Studio key.")
        }

        val systemPrompt = buildSystemPrompt(userName, languageMode, memories)
        val contents = JSONArray()
        history
            .filter { (it.role == "user" || it.role == "model") && it.content.isNotBlank() }
            .takeLast(14)
            .forEach { msg ->
                contents.put(JSONObject().apply {
                    put("role", msg.role)
                    put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
                })
            }
        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
        })

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            })
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.75)
                put("maxOutputTokens", 1024)
            })
        }

        val url = "$GEMINI_BASE_URL/models/${modelId.trim()}:streamGenerateContent?alt=sse&key=${apiKey.trim()}"
        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw IllegalStateException(extractApiError(errBody, response.code))
            }

            val stream = response.body?.byteStream()
                ?: throw IllegalStateException("Empty response stream.")
            val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
            val rawBuffer = StringBuilder()

            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val current = line ?: continue
                if (!current.startsWith("data:")) continue
                val data = current.removePrefix("data:").trim()
                if (data.isEmpty() || data == "[DONE]") continue
                val chunkText = runCatching { extractFirstText(data) }.getOrDefault("")
                if (chunkText.isNotEmpty()) {
                    rawBuffer.append(chunkText)
                    val (emo, clean) = parseEmotionAndText(rawBuffer.toString())
                    if (clean.isNotEmpty()) onPartial(clean, emo)
                }
            }

            val finalRaw = rawBuffer.toString()
            if (finalRaw.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response.")
            }
            val (finalEmotion, finalText) = parseEmotionAndText(finalRaw)
            ParsedAiReply(finalText.ifBlank { finalRaw }, finalEmotion, modelId)
        }
    }

    suspend fun analyzeImageStream(
        apiKey: String,
        bitmap: Bitmap,
        prompt: String,
        userName: String,
        languageMode: LanguageMode,
        modelId: String,
        onPartial: (textSoFar: String, emotion: MayaEmotion) -> Unit
    ): ParsedAiReply = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw IllegalStateException("Gemini API Key missing. Add your Google AI Studio key in API & Keys.")
        }
        val b64 = encodeBitmapJpegBase64(bitmap, maxDim = 1024)
        val systemPrompt = buildSystemPrompt(userName, languageMode, emptyList())
        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            })
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("inlineData", JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", b64)
                        })
                    })
                    put(JSONObject().put("text", prompt.ifBlank { "Describe what you see clearly and concisely." }))
                })
            }))
        }

        val request = Request.Builder()
            .url("$GEMINI_BASE_URL/models/${modelId.trim()}:generateContent?key=${apiKey.trim()}")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException(extractApiError(body, response.code))
            val raw = extractFirstText(body)
            if (raw.isBlank()) throw IllegalStateException("Vision model returned empty output.")
            val (emo, clean) = parseEmotionAndText(raw)
            onPartial(clean, emo)
            ParsedAiReply(clean.ifBlank { raw }, emo, modelId)
        }
    }

    suspend fun summarizeDocumentStream(
        apiKey: String,
        documentName: String,
        extractedText: String,
        userQuestion: String,
        userName: String,
        languageMode: LanguageMode,
        modelId: String,
        onPartial: (textSoFar: String, emotion: MayaEmotion) -> Unit
    ): ParsedAiReply {
        val prompt = """
            Document: $documentName
            User question: ${userQuestion.ifBlank { "Summarize the key points concisely." }}

            Content:
            ${extractedText.take(24_000)}
        """.trimIndent()
        return streamChatReply(
            apiKey = apiKey,
            userMessage = prompt,
            history = emptyList(),
            userName = userName,
            languageMode = languageMode,
            memories = emptyList(),
            modelId = modelId,
            onPartial = onPartial
        )
    }

    private fun extractFirstText(jsonStr: String): String {
        val root = JSONObject(jsonStr)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val content = candidates.getJSONObject(0).optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val t = parts.getJSONObject(i).optString("text", "")
            if (t.isNotEmpty()) sb.append(t)
        }
        return sb.toString()
    }

    private fun extractApiError(body: String, httpCode: Int): String {
        return try {
            val msg = JSONObject(body).optJSONObject("error")?.optString("message")
            if (!msg.isNullOrBlank()) "Gemini API HTTP $httpCode: $msg"
            else "Gemini API returned HTTP $httpCode"
        } catch (_: Exception) {
            "Gemini API returned HTTP $httpCode"
        }
    }

    private fun encodeBitmapJpegBase64(source: Bitmap, maxDim: Int): String {
        val w = source.width
        val h = source.height
        val largest = maxOf(w, h)
        val resized = if (largest > maxDim) {
            val scale = maxDim.toFloat() / largest.toFloat()
            Bitmap.createScaledBitmap(source, (w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), true)
        } else source
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 80, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
