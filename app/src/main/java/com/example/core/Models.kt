package com.example.core

/**
 * Primary state machine for Maya AI companion animations, voice, and UI feedback.
 */
enum class MayaState(val label: String, val bnLabel: String) {
    IDLE("Ready", "প্রস্তুত"),
    LISTENING("Listening...", "শুনছে"),
    THINKING("Thinking...", "ভাবছে"),
    SPEAKING("Speaking", "বলছে"),
    INTERRUPTED("Interrupted", "থেমেছে"),
    ERROR("Attention needed", "সমস্যা")
}

/**
 * Expressive facial emotion states supported by Maya's real-time avatar rig.
 */
enum class MayaEmotion(val label: String, val tag: String) {
    NEUTRAL("Neutral", "neutral"),
    HAPPY("Happy", "happy"),
    CURIOUS("Curious", "curious"),
    SURPRISED("Surprised", "surprised"),
    SAD("Sad", "sad"),
    CONFUSED("Confused", "confused"),
    APOLOGETIC("Apologetic", "apologetic"),
    EXCITED("Excited", "excited");

    companion object {
        fun fromTag(raw: String?): MayaEmotion {
            val cleaned = raw?.trim()?.lowercase() ?: return NEUTRAL
            return entries.firstOrNull { it.tag == cleaned } ?: NEUTRAL
        }
    }
}

/**
 * Phoneme-mapped mouth shapes (visemes) for synchronized lip animation.
 */
enum class Viseme {
    REST, MBP, AA, EE, OH, OO, FV, SZ, LNTD
}

data class LipSyncFrame(
    val viseme: Viseme = Viseme.REST,
    val openness: Float = 0f,
    val width: Float = 0.5f,
    val roundness: Float = 0f,
    val activeSpeech: Boolean = false
)

enum class AvatarRenderMode(val label: String) {
    ROOM_COMPANION("Room Companion"),
    LIVE_RIG("Live Lip-Sync Rig"),
    HOLO_PORTRAIT("Holo Portrait")
}

enum class VoiceProvider(val label: String) {
    GEMINI_TTS("Gemini API Voice (Natural)"),
    ELEVENLABS("ElevenLabs (Optional API)"),
    ANDROID_TTS("Phone Default TTS (Backup)")
}

enum class LanguageMode(val label: String, val bcp47: String) {
    AUTO("Auto (বাংলা / English)", "en-US"),
    BENGALI("বাংলা (Bengali)", "bn-BD"),
    ENGLISH("English (US)", "en-US")
}

enum class MayaScreen(val title: String, val subtitle: String) {
    HOME("Maya", "আপনার কণ্ঠ, আমার জগৎ"),
    VOICE_CONVERSATION("Voice Studio", "Two-way live voice & waveform"),
    CHAT("Chat", "Bilingual text conversation"),
    CAMERA_VISION("Camera Vision", "Multimodal lens & document analysis"),
    VOICE_ENGINE("Voice Engine", "Gemini API voice, language & speed"),
    VOICE_PACK("Voice Pack", "Gemini & ElevenLabs voices"),
    AI_MODEL("AI Model Manager", "Live Gemini model discovery"),
    API_KEY("API & Keys", "Google AI Studio Gemini API Key"),
    CONVERSATION_HISTORY("Conversations", "Past bilingual dialogue logs"),
    MEMORY_CENTER("Memory Center", "Notes, preferences & export"),
    AUTOMATION("Automation", "AI agent planner & routines"),
    TASK_HISTORY("Task History", "Verified execution logs"),
    CONNECTED_TOOLS("Connected Tools", "Android device integrations"),
    PERMISSIONS("Permissions", "Microphone, camera & privacy"),
    PROFILE("Profile", "User & companion identity"),
    PREFERENCES("Preferences", "Motion, battery & avatar style"),
    ASSISTANT_SETTINGS("Assistant Settings", "Background mode & defaults"),
    SCREEN_SHARE("Screen Analysis", "Share screenshots for analysis")
}

data class UserPreferences(
    val userName: String = "Friend",
    val languageMode: LanguageMode = LanguageMode.AUTO,
    val voiceProvider: VoiceProvider = VoiceProvider.GEMINI_TTS,
    val selectedModelId: String = "gemini-2.5-flash",
    val codeModelId: String = "gemini-2.5-flash",
    val geminiTtsModelId: String = "gemini-2.5-flash-preview-tts",
    val geminiVoiceName: String = "Aoede",
    val autoFailover: Boolean = true,
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val elevenLabsVoiceId: String = "21m00Tcm4TlvDq8ikWAM",
    val androidVoiceName: String = "",
    val autoSpeakResponses: Boolean = true,
    val continuousConversation: Boolean = false,
    val avatarRenderMode: AvatarRenderMode = AvatarRenderMode.ROOM_COMPANION,
    val reducedMotion: Boolean = false,
    val batterySaver: Boolean = false,
    val backgroundAssistantEnabled: Boolean = false,
    val isMuted: Boolean = false
)

data class PendingAgentAction(
    val id: String = java.util.UUID.randomUUID().toString(),
    val toolName: String,
    val displayTitle: String,
    val description: String,
    val parameters: Map<String, String>,
    val requiresConfirmation: Boolean
)

data class ElevenLabsVoice(
    val voiceId: String,
    val name: String,
    val category: String,
    val description: String = ""
)

data class WeatherSnapshot(
    val tempCelsius: String = "--°C",
    val condition: String = "Ready",
    val locationLabel: String = "Maya Room"
)

sealed interface ConnectionTestState {
    data object Idle : ConnectionTestState
    data object Testing : ConnectionTestState
    data class Success(val message: String, val latencyMs: Long) : ConnectionTestState
    data class Failed(val error: String) : ConnectionTestState
}
