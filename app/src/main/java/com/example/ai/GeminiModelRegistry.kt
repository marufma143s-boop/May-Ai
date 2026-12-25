package com.example.ai

/**
 * Model metadata returned directly by Google AI Studio's /v1beta/models endpoint.
 */
data class GeminiModelSpec(
    val id: String,
    val displayName: String,
    val description: String,
    val isTtsCapable: Boolean = false,
    val supportsGenerate: Boolean = true
)

data class GeminiVoiceOption(
    val voiceName: String,
    val style: String,
    val tone: String
)

/**
 * Holds standard Gemini TTS prebuilt voices and fallback defaults.
 * Real available models are discovered dynamically via Google AI Studio /v1beta/models using the user's API key.
 */
object GeminiModelRegistry {

    const val DEFAULT_LIVE_MODEL = "gemini-2.5-flash"
    const val DEFAULT_TTS_MODEL = "gemini-2.5-flash-preview-tts"

    val defaultSuggestedModels: List<GeminiModelSpec> = listOf(
        GeminiModelSpec(
            id = "gemini-2.5-flash",
            displayName = "Gemini 2.5 Flash",
            description = "Fast multimodal model for voice chat, vision & agent planning.",
            isTtsCapable = false
        ),
        GeminiModelSpec(
            id = "gemini-2.5-pro",
            displayName = "Gemini 2.5 Pro",
            description = "High-reasoning model ideal for coding and complex instructions.",
            isTtsCapable = false
        ),
        GeminiModelSpec(
            id = "gemini-2.5-flash-preview-tts",
            displayName = "Gemini 2.5 Flash TTS",
            description = "Natural expressive Gemini API speech synthesis (Bengali & English).",
            isTtsCapable = true
        ),
        GeminiModelSpec(
            id = "gemini-3.1-flash-tts-preview",
            displayName = "Gemini 3.1 Flash TTS",
            description = "Low-latency Gemini API voice model (if available on your API key).",
            isTtsCapable = true
        )
    )

    val prebuiltVoices: List<GeminiVoiceOption> = listOf(
        GeminiVoiceOption("Aoede", "Warm & Breezy", "Female • Natural companion"),
        GeminiVoiceOption("Kore", "Firm & Clear", "Female • Crisp assistant"),
        GeminiVoiceOption("Leda", "Youthful & Bright", "Female • Friendly anime vibe"),
        GeminiVoiceOption("Zephyr", "Soft & Expressive", "Female • Gentle calm"),
        GeminiVoiceOption("Sulafat", "Warm & Rich", "Female • Storytelling"),
        GeminiVoiceOption("Autonoe", "Cheerful", "Female • Upbeat"),
        GeminiVoiceOption("Puck", "Upbeat", "Male • Energetic"),
        GeminiVoiceOption("Charon", "Informative", "Male • Deep steady")
    )
}
