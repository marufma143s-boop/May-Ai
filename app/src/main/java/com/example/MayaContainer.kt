package com.example

import android.content.Context
import com.example.ai.MayaAgentEngine
import com.example.ai.MayaAiEngine
import com.example.core.PreferencesRepository
import com.example.core.SecureCredentialStore
import com.example.data.MayaDatabase
import com.example.data.MayaRepository
import com.example.device.DeviceControlManager
import com.example.voice.ElevenLabsClient
import com.example.voice.GeminiTtsClient
import com.example.voice.LipSyncEngine
import com.example.voice.MayaVoiceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class MayaContainer(context: Context) {
    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database: MayaDatabase by lazy { MayaDatabase.getInstance(appContext) }
    val repository: MayaRepository by lazy { MayaRepository(database) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val credentials: SecureCredentialStore by lazy { SecureCredentialStore(appContext) }
    val aiEngine: MayaAiEngine by lazy { MayaAiEngine() }
    val agentEngine: MayaAgentEngine by lazy { MayaAgentEngine() }
    val deviceControl: DeviceControlManager by lazy { DeviceControlManager(appContext) }
    val lipSync: LipSyncEngine by lazy { LipSyncEngine(appScope) }
    val geminiTts: GeminiTtsClient by lazy { GeminiTtsClient() }
    val elevenLabs: ElevenLabsClient by lazy { ElevenLabsClient() }
    val voiceEngine: MayaVoiceEngine by lazy {
        MayaVoiceEngine(
            context = appContext,
            scope = appScope,
            lipSync = lipSync,
            geminiTts = geminiTts,
            elevenLabs = elevenLabs
        )
    }
}
