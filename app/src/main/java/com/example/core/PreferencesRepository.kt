package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.mayaDataStore: DataStore<Preferences> by preferencesDataStore(name = "maya_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val VOICE_PROVIDER = stringPreferencesKey("voice_provider")
        val SELECTED_MODEL = stringPreferencesKey("selected_model")
        val CODE_MODEL = stringPreferencesKey("code_model")
        val GEMINI_TTS_MODEL = stringPreferencesKey("gemini_tts_model")
        val GEMINI_VOICE_NAME = stringPreferencesKey("gemini_voice_name")
        val AUTO_FAILOVER = booleanPreferencesKey("auto_failover")
        val TTS_SPEED = floatPreferencesKey("tts_speed")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
        val ANDROID_VOICE_NAME = stringPreferencesKey("android_voice_name")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val CONTINUOUS_CONV = booleanPreferencesKey("continuous_conv")
        val AVATAR_MODE = stringPreferencesKey("avatar_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val BACKGROUND_ENABLED = booleanPreferencesKey("background_enabled")
        val IS_MUTED = booleanPreferencesKey("is_muted")
    }

    val preferences: Flow<UserPreferences> = context.mayaDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { p ->
            UserPreferences(
                userName = p[Keys.USER_NAME] ?: "Friend",
                languageMode = p[Keys.LANGUAGE_MODE]
                    ?.let { runCatching { LanguageMode.valueOf(it) }.getOrNull() }
                    ?: LanguageMode.AUTO,
                voiceProvider = p[Keys.VOICE_PROVIDER]
                    ?.let { runCatching { VoiceProvider.valueOf(it) }.getOrNull() }
                    ?: VoiceProvider.GEMINI_TTS,
                selectedModelId = p[Keys.SELECTED_MODEL] ?: "gemini-2.5-flash",
                codeModelId = p[Keys.CODE_MODEL] ?: "gemini-2.5-flash",
                geminiTtsModelId = p[Keys.GEMINI_TTS_MODEL] ?: "gemini-2.5-flash-preview-tts",
                geminiVoiceName = p[Keys.GEMINI_VOICE_NAME] ?: "Aoede",
                autoFailover = p[Keys.AUTO_FAILOVER] ?: true,
                ttsSpeed = p[Keys.TTS_SPEED] ?: 1.0f,
                ttsPitch = p[Keys.TTS_PITCH] ?: 1.0f,
                elevenLabsVoiceId = p[Keys.ELEVENLABS_VOICE_ID] ?: "21m00Tcm4TlvDq8ikWAM",
                androidVoiceName = p[Keys.ANDROID_VOICE_NAME] ?: "",
                autoSpeakResponses = p[Keys.AUTO_SPEAK] ?: true,
                continuousConversation = p[Keys.CONTINUOUS_CONV] ?: false,
                avatarRenderMode = p[Keys.AVATAR_MODE]
                    ?.let { runCatching { AvatarRenderMode.valueOf(it) }.getOrNull() }
                    ?: AvatarRenderMode.ROOM_COMPANION,
                reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
                batterySaver = p[Keys.BATTERY_SAVER] ?: false,
                backgroundAssistantEnabled = p[Keys.BACKGROUND_ENABLED] ?: false,
                isMuted = p[Keys.IS_MUTED] ?: false
            )
        }

    suspend fun updateUserName(name: String) {
        context.mayaDataStore.edit { it[Keys.USER_NAME] = name.ifBlank { "Friend" } }
    }

    suspend fun updateLanguageMode(mode: LanguageMode) {
        context.mayaDataStore.edit { it[Keys.LANGUAGE_MODE] = mode.name }
    }

    suspend fun updateVoiceProvider(provider: VoiceProvider) {
        context.mayaDataStore.edit { it[Keys.VOICE_PROVIDER] = provider.name }
    }

    suspend fun updateSelectedModel(modelId: String) {
        context.mayaDataStore.edit { it[Keys.SELECTED_MODEL] = modelId.trim() }
    }

    suspend fun updateCodeModel(modelId: String) {
        context.mayaDataStore.edit { it[Keys.CODE_MODEL] = modelId.trim() }
    }

    suspend fun updateGeminiTtsModel(modelId: String) {
        context.mayaDataStore.edit { it[Keys.GEMINI_TTS_MODEL] = modelId.trim() }
    }

    suspend fun updateGeminiVoiceName(voiceName: String) {
        context.mayaDataStore.edit { it[Keys.GEMINI_VOICE_NAME] = voiceName.trim() }
    }

    suspend fun updateAutoFailover(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.AUTO_FAILOVER] = enabled }
    }

    suspend fun updateTtsSpeed(speed: Float) {
        context.mayaDataStore.edit { it[Keys.TTS_SPEED] = speed.coerceIn(0.6f, 1.8f) }
    }

    suspend fun updateTtsPitch(pitch: Float) {
        context.mayaDataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.6f, 1.6f) }
    }

    suspend fun updateElevenLabsVoiceId(voiceId: String) {
        context.mayaDataStore.edit { it[Keys.ELEVENLABS_VOICE_ID] = voiceId }
    }

    suspend fun updateAndroidVoiceName(voiceName: String) {
        context.mayaDataStore.edit { it[Keys.ANDROID_VOICE_NAME] = voiceName }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun updateContinuousConversation(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.CONTINUOUS_CONV] = enabled }
    }

    suspend fun updateAvatarRenderMode(mode: AvatarRenderMode) {
        context.mayaDataStore.edit { it[Keys.AVATAR_MODE] = mode.name }
    }

    suspend fun updateReducedMotion(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun updateBatterySaver(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    }

    suspend fun updateBackgroundAssistantEnabled(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.BACKGROUND_ENABLED] = enabled }
    }

    suspend fun updateMuted(muted: Boolean) {
        context.mayaDataStore.edit { it[Keys.IS_MUTED] = muted }
    }
}
