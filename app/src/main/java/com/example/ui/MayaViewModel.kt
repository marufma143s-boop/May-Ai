package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.MayaContainer
import com.example.ai.GeminiModelRegistry
import com.example.ai.GeminiModelSpec
import com.example.core.AvatarRenderMode
import com.example.core.ConnectionTestState
import com.example.core.ElevenLabsVoice
import com.example.core.LanguageMode
import com.example.core.LipSyncFrame
import com.example.core.MayaEmotion
import com.example.core.MayaScreen
import com.example.core.MayaState
import com.example.core.PendingAgentAction
import com.example.core.UserPreferences
import com.example.core.VoiceProvider
import com.example.core.WeatherSnapshot
import com.example.data.ChatMessageEntity
import com.example.data.MemoryEntity
import com.example.data.RoutineEntity
import com.example.data.TaskRecordEntity
import com.example.device.InstalledAppInfo
import com.example.device.ToolExecutionResult
import com.example.service.MayaAssistantService
import com.example.service.MayaBackgroundWorker
import com.example.voice.VoicePlaybackState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val TAG = "MayaViewModel"

class MayaViewModel(
    application: Application,
    val container: MayaContainer
) : AndroidViewModel(application) {

    private val _currentScreen = MutableStateFlow(MayaScreen.HOME)
    val currentScreen: StateFlow<MayaScreen> = _currentScreen.asStateFlow()

    private val _backStack = mutableListOf<MayaScreen>()

    private val _mayaState = MutableStateFlow(MayaState.IDLE)
    val mayaState: StateFlow<MayaState> = _mayaState.asStateFlow()

    private val _emotion = MutableStateFlow(MayaEmotion.HAPPY)
    val emotion: StateFlow<MayaEmotion> = _emotion.asStateFlow()

    private val _activeSubtitle = MutableStateFlow("হ্যালো! আমি মায়া। Google AI Studio API Key বসিয়ে কথা বলুন।")
    val activeSubtitle: StateFlow<String> = _activeSubtitle.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _infoToast = MutableStateFlow<String?>(null)
    val infoToast: StateFlow<String?> = _infoToast.asStateFlow()

    private val _isOnline = MutableStateFlow(checkIsOnline(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isSleeping = MutableStateFlow(false)
    val isSleeping: StateFlow<Boolean> = _isSleeping.asStateFlow()

    private val _weather = MutableStateFlow(WeatherSnapshot(tempCelsius = "--°C", condition = "Ready", locationLabel = cityFromTimezone()))
    val weather: StateFlow<WeatherSnapshot> = _weather.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingAgentAction?>(null)
    val pendingAction: StateFlow<PendingAgentAction?> = _pendingAction.asStateFlow()

    private val _lastPlanSteps = MutableStateFlow<List<String>>(emptyList())
    val lastPlanSteps: StateFlow<List<String>> = _lastPlanSteps.asStateFlow()

    private val _activeSessionId = MutableStateFlow("default")
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    private val _memorySearchQuery = MutableStateFlow("")
    val memorySearchQuery: StateFlow<String> = _memorySearchQuery.asStateFlow()

    private val _hasGeminiKey = MutableStateFlow(container.credentials.hasGeminiKey())
    val hasGeminiKey: StateFlow<Boolean> = _hasGeminiKey.asStateFlow()

    private val _discoveredModels = MutableStateFlow(GeminiModelRegistry.defaultSuggestedModels)
    val discoveredModels: StateFlow<List<GeminiModelSpec>> = _discoveredModels.asStateFlow()

    private val _discoveringModels = MutableStateFlow(false)
    val discoveringModels: StateFlow<Boolean> = _discoveringModels.asStateFlow()

    private val _geminiTestState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val geminiTestState: StateFlow<ConnectionTestState> = _geminiTestState.asStateFlow()

    private val _elevenLabsTestState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val elevenLabsTestState: StateFlow<ConnectionTestState> = _elevenLabsTestState.asStateFlow()

    private val _elevenLabsVoices = MutableStateFlow<List<ElevenLabsVoice>>(emptyList())
    val elevenLabsVoices: StateFlow<List<ElevenLabsVoice>> = _elevenLabsVoices.asStateFlow()

    private val _hasElevenLabsKey = MutableStateFlow(container.credentials.hasElevenLabsKey())
    val hasElevenLabsKey: StateFlow<Boolean> = _hasElevenLabsKey.asStateFlow()

    private val _visionResponse = MutableStateFlow("")
    val visionResponse: StateFlow<String> = _visionResponse.asStateFlow()

    private val _visionAnalyzing = MutableStateFlow(false)
    val visionAnalyzing: StateFlow<Boolean> = _visionAnalyzing.asStateFlow()

    private val _activeModelStatus = MutableStateFlow(
        if (container.credentials.hasGeminiKey()) "Google AI Studio Key Ready" else "Add Gemini API Key in API & Keys"
    )
    val activeModelStatus: StateFlow<String> = _activeModelStatus.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    val preferences: StateFlow<UserPreferences> = container.preferences.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val lipSyncFrame: StateFlow<LipSyncFrame> = container.lipSync.frame
    val waveformBars: StateFlow<List<Float>> = container.lipSync.waveformBars
    val voiceState: StateFlow<VoicePlaybackState> = container.voiceEngine.state
    val androidVoices = container.voiceEngine.availableAndroidVoices

    val bgServiceRunning: StateFlow<Boolean> = MayaAssistantService.isRunning
    val bgServicePaused: StateFlow<Boolean> = MayaAssistantService.isPaused

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val chatMessages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .flatMapLatest { sid -> container.repository.getMessagesForSession(sid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMessages: StateFlow<List<ChatMessageEntity>> = container.repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionIds: StateFlow<List<String>> = container.repository.sessionIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val memories: StateFlow<List<MemoryEntity>> = _memorySearchQuery
        .flatMapLatest { q -> container.repository.searchMemories(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val taskHistory: StateFlow<List<TaskRecordEntity>> = container.repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routines: StateFlow<List<RoutineEntity>> = container.repository.allRoutines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var activeAiJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    init {
        registerNetworkMonitor(application)
        viewModelScope.launch {
            _installedApps.value = container.deviceControl.getLaunchableApps()
            fetchRealWeather()
        }
        viewModelScope.launch {
            voiceState.collect { vs ->
                when {
                    vs.isListening -> _mayaState.value = MayaState.LISTENING
                    vs.isSpeaking && !vs.isPaused -> _mayaState.value = MayaState.SPEAKING
                    _mayaState.value == MayaState.SPEAKING && !vs.isSpeaking -> _mayaState.value = MayaState.IDLE
                    _mayaState.value == MayaState.LISTENING && !vs.isListening && activeAiJob?.isActive != true -> {
                        if (_mayaState.value != MayaState.THINKING) _mayaState.value = MayaState.IDLE
                    }
                }
            }
        }
    }

    // Navigation
    fun navigateTo(screen: MayaScreen) {
        if (screen == _currentScreen.value) return
        if (screen == MayaScreen.HOME) _backStack.clear() else _backStack.add(_currentScreen.value)
        _currentScreen.value = screen
    }

    fun navigateBack(): Boolean {
        return if (_backStack.isNotEmpty()) {
            _currentScreen.value = _backStack.removeAt(_backStack.lastIndex)
            true
        } else if (_currentScreen.value != MayaScreen.HOME) {
            _currentScreen.value = MayaScreen.HOME
            true
        } else false
    }

    fun clearError() {
        _errorBanner.value = null
        if (_mayaState.value == MayaState.ERROR) _mayaState.value = MayaState.IDLE
    }

    fun clearToast() { _infoToast.value = null }
    fun showToast(msg: String) { _infoToast.value = msg }

    // Screenshot quick controls
    fun toggleMute() {
        val next = !preferences.value.isMuted
        if (next) container.voiceEngine.stopSpeaking()
        viewModelScope.launch { container.preferences.updateMuted(next) }
        _infoToast.value = if (next) "Voice muted." else "Voice unmuted."
    }

    fun toggleSleep() {
        val next = !_isSleeping.value
        _isSleeping.value = next
        if (next) {
            interruptAssistant()
            _activeSubtitle.value = "ঘুমাচ্ছি... ট্যাপ করে জাগিয়ে দিন।"
        } else {
            _activeSubtitle.value = "প্রস্তুত! বলুন কী সাহায্য করতে পারি।"
        }
    }

    fun cycleAvatarMode() {
        val next = when (preferences.value.avatarRenderMode) {
            AvatarRenderMode.ROOM_COMPANION -> AvatarRenderMode.LIVE_RIG
            AvatarRenderMode.LIVE_RIG -> AvatarRenderMode.HOLO_PORTRAIT
            AvatarRenderMode.HOLO_PORTRAIT -> AvatarRenderMode.ROOM_COMPANION
        }
        updateAvatarMode(next)
        _infoToast.value = "Avatar: ${next.label}"
    }

    // Voice controls
    fun startListening() {
        if (_isSleeping.value) _isSleeping.value = false
        clearError()
        val lang = preferences.value.languageMode
        _mayaState.value = MayaState.LISTENING
        _activeSubtitle.value = "শুনছে..."

        container.voiceEngine.startListening(
            languageMode = lang,
            onResult = { recognized ->
                _activeSubtitle.value = recognized
                sendMessage(recognized, triggeredByVoice = true)
            },
            onError = { err ->
                _mayaState.value = MayaState.IDLE
                _activeSubtitle.value = err
            }
        )
    }

    fun stopListening() {
        container.voiceEngine.stopListening()
        if (_mayaState.value == MayaState.LISTENING) _mayaState.value = MayaState.IDLE
    }

    fun interruptAssistant() {
        activeAiJob?.cancel()
        activeAiJob = null
        container.voiceEngine.stopSpeaking()
        container.voiceEngine.stopListening()
        _mayaState.value = MayaState.INTERRUPTED
        _activeSubtitle.value = "থেমেছে।"
        viewModelScope.launch {
            kotlinx.coroutines.delay(700L)
            if (_mayaState.value == MayaState.INTERRUPTED) _mayaState.value = MayaState.IDLE
        }
    }

    fun pauseSpeech() = container.voiceEngine.pauseSpeaking()
    fun resumeSpeech() = container.voiceEngine.resumeSpeaking()
    fun stopSpeech() {
        container.voiceEngine.stopSpeaking()
        _mayaState.value = MayaState.IDLE
    }

    fun speakText(text: String) {
        val prefs = preferences.value
        if (prefs.isMuted) {
            _mayaState.value = MayaState.IDLE
            return
        }
        val geminiKey = container.credentials.getGeminiApiKey()
        val elevenKey = container.credentials.getElevenLabsApiKey()
        _mayaState.value = MayaState.SPEAKING

        container.voiceEngine.speak(
            text = text,
            provider = prefs.voiceProvider,
            languageMode = prefs.languageMode,
            speed = prefs.ttsSpeed,
            pitch = prefs.ttsPitch,
            geminiApiKey = geminiKey,
            geminiTtsModelId = prefs.geminiTtsModelId,
            geminiVoiceName = prefs.geminiVoiceName,
            androidVoiceName = prefs.androidVoiceName,
            elevenLabsApiKey = elevenKey,
            elevenLabsVoiceId = prefs.elevenLabsVoiceId,
            onErrorNote = { err -> _infoToast.value = err },
            onComplete = {
                _mayaState.value = MayaState.IDLE
                if (prefs.continuousConversation && !_isSleeping.value && _currentScreen.value in setOf(MayaScreen.HOME, MayaScreen.VOICE_CONVERSATION)) {
                    startListening()
                }
            }
        )
    }

    fun testVoiceLipSyncSample() {
        val sample = when (preferences.value.languageMode) {
            LanguageMode.ENGLISH -> "Hello! I am Maya speaking with real Gemini API voice. How can I help you today?"
            else -> "হ্যালো! আমি মায়া। এখন আমি সরাসরি জেমিনি এপিআই ভয়েসে কথা বলছি। আজকে তোমাকে কীভাবে সাহায্য করতে পারি?"
        }
        _emotion.value = MayaEmotion.HAPPY
        _activeSubtitle.value = sample
        speakText(sample)
    }

    // Core direct Gemini REST chat + Agent
    fun sendMessage(rawInput: String, triggeredByVoice: Boolean = false) {
        val text = rawInput.trim()
        if (text.isEmpty()) return

        val geminiKey = container.credentials.getGeminiApiKey()
        if (geminiKey.isBlank()) {
            val msg = "Please enter your Google AI Studio Gemini API Key inside API & Keys first."
            _errorBanner.value = msg
            _activeSubtitle.value = msg
            navigateTo(MayaScreen.API_KEY)
            return
        }

        if (_isSleeping.value) _isSleeping.value = false
        clearError()
        container.voiceEngine.stopSpeaking()
        activeAiJob?.cancel()

        activeAiJob = viewModelScope.launch {
            val prefs = preferences.value
            val sessionId = _activeSessionId.value
            val hasBengali = text.any { it in '\u0980'..'\u09FF' }

            container.repository.insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "user",
                    content = text,
                    language = if (hasBengali) "bn" else "en"
                )
            )

            _mayaState.value = MayaState.THINKING
            _emotion.value = MayaEmotion.CURIOUS
            _activeSubtitle.value = if (hasBengali) "ভাবছে..." else "Thinking..."
            _lastPlanSteps.value = emptyList()

            try {
                val plan = container.agentEngine.planAction(geminiKey, prefs.selectedModelId, text)
                if (plan?.action != null) {
                    _lastPlanSteps.value = plan.steps
                    val action = plan.action
                    if (action.requiresConfirmation) _pendingAction.value = action
                    else executeApprovedAction(action, appendChatConfirmation = true)
                }

                val history = chatMessages.first()
                val approvedMemories = container.repository.allMemories.first()
                val placeholderId = container.repository.insertMessage(
                    ChatMessageEntity(
                        sessionId = sessionId,
                        role = "model",
                        content = "...",
                        emotion = "neutral",
                        modelUsed = prefs.selectedModelId
                    )
                )

                val reply = container.aiEngine.streamChatReply(
                    apiKey = geminiKey,
                    userMessage = text,
                    history = history,
                    userName = prefs.userName,
                    languageMode = prefs.languageMode,
                    memories = approvedMemories,
                    modelId = prefs.selectedModelId,
                    onPartial = { partial, emo ->
                        _emotion.value = emo
                        _activeSubtitle.value = partial
                        viewModelScope.launch {
                            container.repository.updateMessage(placeholderId, partial, emo.tag)
                        }
                    }
                )

                container.repository.updateMessage(placeholderId, reply.displayText, reply.emotion.tag)
                _emotion.value = reply.emotion
                _activeSubtitle.value = reply.displayText
                _activeModelStatus.value = "Active via ${reply.modelUsed}"

                if ((prefs.autoSpeakResponses || triggeredByVoice) && !prefs.isMuted) {
                    speakText(reply.displayText)
                } else {
                    _mayaState.value = MayaState.IDLE
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini REST reply failed", e)
                val msg = e.localizedMessage ?: "Gemini API request failed."
                _errorBanner.value = msg
                _mayaState.value = MayaState.ERROR
                _emotion.value = MayaEmotion.APOLOGETIC
                _activeSubtitle.value = msg
                container.repository.insertMessage(
                    ChatMessageEntity(
                        sessionId = sessionId,
                        role = "tool",
                        content = "Error: $msg"
                    )
                )
            }
        }
    }

    fun confirmPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        viewModelScope.launch { executeApprovedAction(action, appendChatConfirmation = true) }
    }

    fun dismissPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        viewModelScope.launch {
            container.repository.logTask(TaskRecordEntity(title = action.displayTitle, toolName = action.toolName, status = "CANCELLED", resultSummary = "Cancelled by user."))
            _infoToast.value = "Action cancelled."
        }
    }

    private suspend fun executeApprovedAction(action: PendingAgentAction, appendChatConfirmation: Boolean) {
        val taskId = container.repository.logTask(TaskRecordEntity(title = action.displayTitle, toolName = action.toolName, status = "RUNNING", resultSummary = action.description))
        val result = if (action.toolName == "save_note") {
            val title = action.parameters["primary"].orEmpty().ifBlank { "Saved Note" }
            val content = action.parameters["secondary"].orEmpty().ifBlank { action.description }
            container.repository.saveMemory(MemoryEntity(category = "Note", title = title, content = content))
            ToolExecutionResult(true, "Saved note '$title' to memory.")
        } else container.deviceControl.executeAction(action)

        container.repository.updateTaskStatus(taskId, if (result.success) "SUCCESS" else "FAILED", result.message)
        _infoToast.value = result.message
        if (appendChatConfirmation) {
            container.repository.insertMessage(ChatMessageEntity(sessionId = _activeSessionId.value, role = "tool", content = "${if (result.success) "✓" else "✕"} ${action.displayTitle}: ${result.message}"))
        }
        if (result.navigateToScreen == "CAMERA_VISION") navigateTo(MayaScreen.CAMERA_VISION)
    }

    fun runDeviceToolDirect(action: PendingAgentAction) {
        viewModelScope.launch { executeApprovedAction(action, appendChatConfirmation = false) }
    }

    // Vision & Document
    fun analyzeBitmap(bitmap: Bitmap, prompt: String) {
        val key = container.credentials.getGeminiApiKey()
        if (key.isBlank()) {
            _visionResponse.value = "Please enter your Google AI Studio Gemini API Key in API & Keys."
            return
        }
        _visionAnalyzing.value = true
        _visionResponse.value = ""
        _mayaState.value = MayaState.THINKING

        viewModelScope.launch {
            try {
                val prefs = preferences.value
                val reply = container.aiEngine.analyzeImageStream(
                    apiKey = key,
                    bitmap = bitmap,
                    prompt = prompt,
                    userName = prefs.userName,
                    languageMode = prefs.languageMode,
                    modelId = prefs.selectedModelId,
                    onPartial = { p, e -> _visionResponse.value = p; _emotion.value = e }
                )
                _visionResponse.value = reply.displayText
                _emotion.value = reply.emotion
                container.repository.logTask(TaskRecordEntity(title = "Vision Analysis", toolName = "gemini_vision", status = "SUCCESS", resultSummary = reply.displayText.take(140)))
                if (prefs.autoSpeakResponses && !prefs.isMuted) speakText(reply.displayText) else _mayaState.value = MayaState.IDLE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _visionResponse.value = "Error: ${e.localizedMessage ?: "Vision analysis failed."}"
                _mayaState.value = MayaState.ERROR
            } finally {
                _visionAnalyzing.value = false
            }
        }
    }

    fun analyzeDocumentUri(uri: Uri, displayName: String, question: String) {
        val key = container.credentials.getGeminiApiKey()
        if (key.isBlank()) {
            _visionResponse.value = "Please enter your Google AI Studio Gemini API Key in API & Keys."
            return
        }
        _visionAnalyzing.value = true
        _visionResponse.value = ""
        _mayaState.value = MayaState.THINKING

        viewModelScope.launch {
            try {
                val (text, pdfBitmap) = container.deviceControl.readDocumentForAnalysis(uri)
                if (pdfBitmap != null) {
                    analyzeBitmap(pdfBitmap, "Document '$displayName'. ${question.ifBlank { "Summarize clearly." }}")
                    return@launch
                }
                if (text.isNullOrBlank()) {
                    _visionResponse.value = "Could not extract text from $displayName."
                    _visionAnalyzing.value = false
                    _mayaState.value = MayaState.IDLE
                    return@launch
                }
                val prefs = preferences.value
                val reply = container.aiEngine.summarizeDocumentStream(
                    apiKey = key,
                    documentName = displayName,
                    extractedText = text,
                    userQuestion = question,
                    userName = prefs.userName,
                    languageMode = prefs.languageMode,
                    modelId = prefs.selectedModelId,
                    onPartial = { p, e -> _visionResponse.value = p; _emotion.value = e }
                )
                _visionResponse.value = reply.displayText
                _emotion.value = reply.emotion
                container.repository.logTask(TaskRecordEntity(title = "Document Summary: $displayName", toolName = "document_summary", status = "SUCCESS", resultSummary = reply.displayText.take(140)))
                if (prefs.autoSpeakResponses && !prefs.isMuted) speakText(reply.displayText) else _mayaState.value = MayaState.IDLE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _visionResponse.value = "Error: ${e.localizedMessage ?: "Document analysis failed."}"
                _mayaState.value = MayaState.ERROR
            } finally {
                _visionAnalyzing.value = false
            }
        }
    }

    // Google AI Studio Gemini API Key + Model Discovery
    fun saveGeminiKey(key: String) {
        val ok = container.credentials.saveGeminiApiKey(key)
        _hasGeminiKey.value = container.credentials.hasGeminiKey()
        _activeModelStatus.value = if (_hasGeminiKey.value) "Google AI Studio Key Saved" else "No Gemini API Key"
        _infoToast.value = if (ok) {
            if (key.isBlank()) "Gemini API Key removed." else "Gemini API Key encrypted in Android Keystore."
        } else "Failed to encrypt key."
    }

    fun getGeminiKeyForUi(): String = container.credentials.getGeminiApiKey()

    fun testGeminiConnection(overrideKey: String? = null, modelId: String = preferences.value.selectedModelId) {
        val key = overrideKey?.takeIf { it.isNotBlank() } ?: container.credentials.getGeminiApiKey()
        _geminiTestState.value = ConnectionTestState.Testing
        viewModelScope.launch {
            val result = container.aiEngine.testConnection(key, modelId)
            result.onSuccess { (msg, ms) ->
                _geminiTestState.value = ConnectionTestState.Success(msg, ms)
                _activeModelStatus.value = msg
            }.onFailure { err ->
                _geminiTestState.value = ConnectionTestState.Failed(err.localizedMessage ?: "Connection failed.")
            }
        }
    }

    fun discoverGeminiModels(overrideKey: String? = null) {
        val key = overrideKey?.takeIf { it.isNotBlank() } ?: container.credentials.getGeminiApiKey()
        _discoveringModels.value = true
        viewModelScope.launch {
            val res = container.aiEngine.discoverModels(key)
            res.onSuccess { list ->
                if (list.isNotEmpty()) {
                    _discoveredModels.value = list
                    // Auto-pick first valid chat & TTS model if current isn't listed
                    val firstTts = list.firstOrNull { it.isTtsCapable }
                    if (firstTts != null && list.none { it.id == preferences.value.geminiTtsModelId }) {
                        updateGeminiTtsModel(firstTts.id)
                    }
                    _infoToast.value = "Discovered ${list.size} real Gemini models!"
                } else {
                    _infoToast.value = "No generateContent models returned."
                }
            }.onFailure { err ->
                _infoToast.value = err.localizedMessage ?: "Model discovery failed."
            }
            _discoveringModels.value = false
        }
    }

    fun saveElevenLabsKey(key: String) {
        val ok = container.credentials.saveElevenLabsApiKey(key)
        _hasElevenLabsKey.value = container.credentials.hasElevenLabsKey()
        _infoToast.value = if (ok) {
            if (key.isBlank()) "ElevenLabs key removed." else "ElevenLabs key encrypted."
        } else "Failed to encrypt key."
    }

    fun getElevenLabsKeyForUi(): String = container.credentials.getElevenLabsApiKey()

    fun testElevenLabsConnection(optionalOverrideKey: String? = null) {
        val key = optionalOverrideKey?.takeIf { it.isNotBlank() } ?: container.credentials.getElevenLabsApiKey()
        _elevenLabsTestState.value = ConnectionTestState.Testing
        val start = System.currentTimeMillis()
        viewModelScope.launch {
            val res = container.elevenLabs.testConnectionAndFetchVoices(key)
            val elapsed = System.currentTimeMillis() - start
            res.onSuccess { voices ->
                _elevenLabsVoices.value = voices
                _elevenLabsTestState.value = ConnectionTestState.Success("Connected • ${voices.size} voices", elapsed)
            }.onFailure { err ->
                _elevenLabsTestState.value = ConnectionTestState.Failed(err.localizedMessage ?: "ElevenLabs failed.")
            }
        }
    }

    // Sessions & Memory
    fun startNewSession() {
        _activeSessionId.value = "chat_${System.currentTimeMillis()}"
        _infoToast.value = "Started new conversation."
    }

    fun switchSession(sessionId: String) {
        _activeSessionId.value = sessionId
        navigateTo(MayaScreen.CHAT)
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            container.repository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) _activeSessionId.value = "default"
        }
    }

    fun setMemorySearch(q: String) { _memorySearchQuery.value = q }

    fun saveMemoryItem(category: String, title: String, content: String, id: Long = 0L) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            val entity = MemoryEntity(id = id, category = category, title = title.ifBlank { content.take(32) }, content = content, updatedAt = System.currentTimeMillis())
            if (id == 0L) container.repository.saveMemory(entity) else container.repository.updateMemory(entity)
            _infoToast.value = "Memory saved."
        }
    }

    fun deleteMemory(id: Long) = viewModelScope.launch { container.repository.deleteMemory(id) }
    suspend fun exportMemoryJson(): String = container.repository.exportMemoryAsJson()

    fun saveRoutine(name: String, instruction: String, scheduleLabel: String) {
        if (name.isBlank() || instruction.isBlank()) return
        viewModelScope.launch { container.repository.saveRoutine(RoutineEntity(name = name, instruction = instruction, scheduleLabel = scheduleLabel)) }
    }

    fun runRoutineInBackground(context: Context, routine: RoutineEntity) {
        MayaBackgroundWorker.enqueueRoutine(context, routine.name, routine.instruction, delayMinutes = 0L)
        viewModelScope.launch {
            container.repository.updateRoutine(routine.copy(lastRunAt = System.currentTimeMillis()))
            _infoToast.value = "Queued '${routine.name}'."
        }
    }

    fun deleteRoutine(id: Long) = viewModelScope.launch { container.repository.deleteRoutine(id) }
    fun clearAllTasks() = viewModelScope.launch { container.repository.clearAllTasks() }
    fun clearAllData() = viewModelScope.launch {
        container.repository.clearAllChats()
        container.repository.clearAllMemories()
        container.repository.clearAllTasks()
        _infoToast.value = "All local Maya memories cleared."
    }

    // Preferences setters
    fun updateUserName(name: String) = viewModelScope.launch { container.preferences.updateUserName(name) }
    fun updateLanguage(mode: LanguageMode) = viewModelScope.launch { container.preferences.updateLanguageMode(mode) }
    fun updateVoiceProvider(provider: VoiceProvider) = viewModelScope.launch { container.preferences.updateVoiceProvider(provider) }
    fun updateSelectedModel(id: String) = viewModelScope.launch { container.preferences.updateSelectedModel(id) }
    fun updateCodeModel(id: String) = viewModelScope.launch { container.preferences.updateCodeModel(id) }
    fun updateGeminiTtsModel(id: String) = viewModelScope.launch { container.preferences.updateGeminiTtsModel(id) }
    fun updateGeminiVoiceName(name: String) = viewModelScope.launch { container.preferences.updateGeminiVoiceName(name) }
    fun updateAutoFailover(enabled: Boolean) = viewModelScope.launch { container.preferences.updateAutoFailover(enabled) }
    fun updateTtsSpeed(speed: Float) = viewModelScope.launch { container.preferences.updateTtsSpeed(speed) }
    fun updateTtsPitch(pitch: Float) = viewModelScope.launch { container.preferences.updateTtsPitch(pitch) }
    fun updateElevenLabsVoice(id: String) = viewModelScope.launch { container.preferences.updateElevenLabsVoiceId(id) }
    fun updateAndroidVoice(name: String) = viewModelScope.launch { container.preferences.updateAndroidVoiceName(name) }
    fun updateAutoSpeak(enabled: Boolean) = viewModelScope.launch { container.preferences.updateAutoSpeak(enabled) }
    fun updateContinuousConv(enabled: Boolean) = viewModelScope.launch { container.preferences.updateContinuousConversation(enabled) }
    fun updateAvatarMode(mode: AvatarRenderMode) = viewModelScope.launch { container.preferences.updateAvatarRenderMode(mode) }
    fun updateReducedMotion(enabled: Boolean) = viewModelScope.launch { container.preferences.updateReducedMotion(enabled) }
    fun updateBatterySaver(enabled: Boolean) = viewModelScope.launch { container.preferences.updateBatterySaver(enabled) }
    fun setEmotionPreview(emotion: MayaEmotion) { _emotion.value = emotion }

    fun toggleBackgroundService(context: Context, enable: Boolean) {
        viewModelScope.launch {
            container.preferences.updateBackgroundAssistantEnabled(enable)
            if (enable) MayaAssistantService.start(context) else MayaAssistantService.stop(context)
        }
    }

    private fun cityFromTimezone(): String {
        val id = TimeZone.getDefault().id
        return id.substringAfter('/').replace('_', ' ').ifBlank { "Local" }
    }

    private suspend fun fetchRealWeather() = withContext(Dispatchers.IO) {
        if (!_isOnline.value) return@withContext
        runCatching {
            val tz = TimeZone.getDefault().id
            val (lat, lon, label) = when {
                tz.contains("Dhaka", true) -> Triple(23.8103, 90.4125, "Dhaka")
                tz.contains("Kolkata", true) -> Triple(22.5726, 88.3639, "Kolkata")
                tz.contains("Riyadh", true) -> Triple(21.4858, 39.1925, "Jeddah")
                else -> Triple(23.8103, 90.4125, cityFromTimezone())
            }
            val http = OkHttpClient.Builder().connectTimeout(6, TimeUnit.SECONDS).readTimeout(6, TimeUnit.SECONDS).build()
            val req = Request.Builder()
                .url("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current_weather=true")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val obj = JSONObject(resp.body?.string().orEmpty()).optJSONObject("current_weather") ?: return@use
                val temp = obj.optDouble("temperature", Double.NaN)
                val code = obj.optInt("weathercode", 0)
                if (!temp.isNaN()) {
                    val cond = when (code) {
                        0 -> "Mainly clear"
                        1, 2, 3 -> "Partly cloudy"
                        in 45..48 -> "Foggy"
                        in 51..67 -> "Rain"
                        in 80..99 -> "Showers"
                        else -> "Clear"
                    }
                    _weather.value = WeatherSnapshot(
                        tempCelsius = "${temp.toInt()}°C",
                        condition = cond,
                        locationLabel = label
                    )
                }
            }
        }
    }

    private fun checkIsOnline(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun registerNetworkMonitor(context: Context) {
        runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { _isOnline.value = true }
                override fun onLost(network: Network) { _isOnline.value = checkIsOnline(context) }
            }
            networkCallback = cb
            val req = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
            cm.registerNetworkCallback(req, cb)
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkCallback?.let { cb ->
            runCatching {
                getApplication<Application>().getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb)
            }
        }
        container.voiceEngine.release()
    }

    class Factory(
        private val application: Application,
        private val container: MayaContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return MayaViewModel(application, container) as T
        }
    }
}
