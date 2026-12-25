package com.example.ai

import android.util.Log
import com.example.core.PendingAgentAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "MayaAgentEngine"
private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"

data class AgentPlanResult(
    val intentSummary: String,
    val steps: List<String>,
    val action: PendingAgentAction?
)

/**
 * Pure REST autonomous tool planner using Google AI Studio Gemini API Key (zero Firebase).
 */
class MayaAgentEngine {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    fun mightNeedTool(input: String): Boolean {
        val lower = input.lowercase()
        val keywords = listOf(
            "open ", "launch ", "wifi", "wi-fi", "bluetooth", "location", "display",
            "sound", "volume", "notification", "accessibility", "settings",
            "call ", "dial ", "sms", "text ", "email", "mail ", "alarm", "remind",
            "note", "remember", "camera", "photo", "pdf", "document", "file",
            "খোলো", "চালু", "বন্ধ", "কল", "মেসেজ", "ইমেইল", "অ্যালার্ম", "নোট", "মনে রেখো",
            "সেটিংস", "ক্যামেরা", "পিডিএফ", "ডকুমেন্ট", "ফাইল", "ওয়াইফাই", "ব্লুটুথ"
        )
        return keywords.any { it in lower }
    }

    suspend fun planAction(
        apiKey: String,
        modelId: String,
        userInput: String
    ): AgentPlanResult? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || !mightNeedTool(userInput)) return@withContext null

        val prompt = """
            Return ONLY valid JSON with keys:
            shouldInvokeTool (boolean),
            toolName (one of: none, open_settings_wifi, open_settings_bluetooth, open_settings_location, open_settings_display, open_settings_sound, open_settings_notifications, open_settings_accessibility, open_app_settings, launch_app, prepare_call, prepare_sms, prepare_email, set_alarm, save_note, open_camera_vision, open_document_picker),
            intentSummary (string),
            steps (array of short strings),
            primaryArg (string),
            secondaryArg (string),
            requiresConfirmation (boolean).
            Set requiresConfirmation=true for prepare_call, prepare_sms, prepare_email, save_note.
            User request: "$userInput"
        """.trimIndent()

        try {
            val payload = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("temperature", 0.1)
                })
            }

            val req = Request.Builder()
                .url("$GEMINI_BASE_URL/models/${modelId.trim()}:generateContent?key=${apiKey.trim()}")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string().orEmpty()
                val text = JSONObject(body)
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                if (text.isBlank()) return@withContext null

                val obj = JSONObject(text)
                val invoke = obj.optBoolean("shouldInvokeTool", false)
                val toolName = obj.optString("toolName", "none")
                if (!invoke || toolName == "none") return@withContext null

                val summary = obj.optString("intentSummary", "Execute requested action")
                val stepsArr = obj.optJSONArray("steps")
                val steps = buildList {
                    if (stepsArr != null) {
                        for (i in 0 until stepsArr.length()) add(stepsArr.getString(i))
                    }
                }
                val primaryArg = obj.optString("primaryArg", "")
                val secondaryArg = obj.optString("secondaryArg", "")
                val confirm = obj.optBoolean(
                    "requiresConfirmation",
                    toolName in setOf("prepare_call", "prepare_sms", "prepare_email", "save_note")
                )
                val displayTitle = formatToolTitle(toolName, primaryArg)
                val params = buildMap {
                    if (primaryArg.isNotBlank()) put("primary", primaryArg)
                    if (secondaryArg.isNotBlank()) put("secondary", secondaryArg)
                }

                AgentPlanResult(
                    intentSummary = summary,
                    steps = steps.ifEmpty { listOf("Prepare $displayTitle", "Verify result") },
                    action = PendingAgentAction(
                        toolName = toolName,
                        displayTitle = displayTitle,
                        description = summary,
                        parameters = params,
                        requiresConfirmation = confirm
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Agent planning skipped", e)
            null
        }
    }

    private fun formatToolTitle(toolName: String, primaryArg: String): String = when (toolName) {
        "open_settings_wifi" -> "Open Wi-Fi Settings"
        "open_settings_bluetooth" -> "Open Bluetooth Settings"
        "open_settings_location" -> "Open Location Settings"
        "open_settings_display" -> "Open Display Settings"
        "open_settings_sound" -> "Open Sound Settings"
        "open_settings_notifications" -> "Open Notification Settings"
        "open_settings_accessibility" -> "Open Accessibility Settings"
        "open_app_settings" -> "Open Maya App Settings"
        "launch_app" -> "Launch ${primaryArg.ifBlank { "App" }}"
        "prepare_call" -> "Prepare Call (${primaryArg.ifBlank { "Dialer" }})"
        "prepare_sms" -> "Prepare SMS"
        "prepare_email" -> "Draft Email"
        "set_alarm" -> "Set Alarm $primaryArg".trim()
        "save_note" -> "Save Note to Memory"
        "open_camera_vision" -> "Open Camera Vision"
        "open_document_picker" -> "Select Document / PDF"
        else -> "Execute Tool"
    }
}
