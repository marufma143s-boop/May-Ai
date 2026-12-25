package com.example

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.MayaScreen
import com.example.core.MayaState
import com.example.core.VoiceProvider
import com.example.ui.MayaViewModel
import com.example.ui.components.MayaDrawerContent
import com.example.ui.components.NeonBackground
import com.example.ui.screens.ApiConfigScreen
import com.example.ui.screens.AssistantSettingsScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.CameraVisionScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ConnectedToolsScreen
import com.example.ui.screens.ConversationHistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryCenterScreen
import com.example.ui.screens.ModelManagerScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.PreferencesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TaskHistoryScreen
import com.example.ui.screens.VoiceConversationScreen
import com.example.ui.screens.VoiceEngineScreen
import com.example.ui.screens.VoicePackScreen
import kotlinx.coroutines.launch

@Composable
fun MayaApp(viewModel: MayaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val mayaState by viewModel.mayaState.collectAsStateWithLifecycle()
    val emotion by viewModel.emotion.collectAsStateWithLifecycle()
    val lipSync by viewModel.lipSyncFrame.collectAsStateWithLifecycle()
    val waveformBars by viewModel.waveformBars.collectAsStateWithLifecycle()
    val subtitle by viewModel.activeSubtitle.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSleeping by viewModel.isSleeping.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val allMessages by viewModel.allMessages.collectAsStateWithLifecycle()
    val sessionIds by viewModel.sessionIds.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val memorySearch by viewModel.memorySearchQuery.collectAsStateWithLifecycle()
    val taskHistory by viewModel.taskHistory.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val lastPlanSteps by viewModel.lastPlanSteps.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val hasGeminiKey by viewModel.hasGeminiKey.collectAsStateWithLifecycle()
    val discoveredModels by viewModel.discoveredModels.collectAsStateWithLifecycle()
    val discoveringModels by viewModel.discoveringModels.collectAsStateWithLifecycle()
    val geminiTest by viewModel.geminiTestState.collectAsStateWithLifecycle()
    val elevenTest by viewModel.elevenLabsTestState.collectAsStateWithLifecycle()
    val elevenVoices by viewModel.elevenLabsVoices.collectAsStateWithLifecycle()
    val androidVoices by viewModel.androidVoices.collectAsStateWithLifecycle()
    val hasElevenKey by viewModel.hasElevenLabsKey.collectAsStateWithLifecycle()
    val visionResponse by viewModel.visionResponse.collectAsStateWithLifecycle()
    val visionAnalyzing by viewModel.visionAnalyzing.collectAsStateWithLifecycle()
    val activeModelStatus by viewModel.activeModelStatus.collectAsStateWithLifecycle()
    val bgRunning by viewModel.bgServiceRunning.collectAsStateWithLifecycle()
    val bgPaused by viewModel.bgServicePaused.collectAsStateWithLifecycle()
    val infoToast by viewModel.infoToast.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startListening()
        } else {
            viewModel.showToast("Microphone permission is needed to talk to Maya.")
        }
    }

    val handleMicAction: () -> Unit = {
        if (mayaState == MayaState.LISTENING) {
            viewModel.stopListening()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.startListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(infoToast) {
        infoToast?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(errorBanner) {
        errorBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // Ensure hardware Back closes drawer first, then pops secondary screens back to Home
    BackHandler(enabled = drawerState.isOpen || currentScreen != MayaScreen.HOME) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.navigateBack()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            MayaDrawerContent(
                currentScreen = currentScreen,
                userName = prefs.userName,
                isOnline = isOnline,
                onSelectScreen = { screen ->
                    scope.launch { drawerState.close() }
                    viewModel.navigateTo(screen)
                },
                onClose = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        NeonBackground(
            mayaState = mayaState,
            reducedMotion = prefs.reducedMotion,
            batterySaver = prefs.batterySaver
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(
                            if (currentScreen == MayaScreen.HOME) Modifier
                            else Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        ),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "screen_transition"
                    ) { screen ->
                        when (screen) {
                            MayaScreen.HOME -> HomeScreen(
                                mayaState = mayaState,
                                emotion = emotion,
                                lipSyncFrame = lipSync,
                                waveformBars = waveformBars,
                                subtitleText = subtitle,
                                weather = weather,
                                isMuted = prefs.isMuted,
                                isSleeping = isSleeping,
                                hasGeminiKey = hasGeminiKey,
                                avatarMode = prefs.avatarRenderMode,
                                reducedMotion = prefs.reducedMotion,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onCycleAvatarMode = { viewModel.cycleAvatarMode() },
                                onToggleMute = { viewModel.toggleMute() },
                                onToggleSleep = { viewModel.toggleSleep() },
                                onStopClick = { viewModel.interruptAssistant() },
                                onMicClick = handleMicAction,
                                onNavigate = { viewModel.navigateTo(it) }
                            )

                            MayaScreen.VOICE_CONVERSATION -> VoiceConversationScreen(
                                mayaState = mayaState,
                                emotion = emotion,
                                lipSyncFrame = lipSync,
                                waveformBars = waveformBars,
                                subtitleText = subtitle,
                                isPaused = voiceState.isPaused,
                                prefs = prefs,
                                providerLabel = voiceState.activeProviderLabel,
                                onBack = { viewModel.navigateBack() },
                                onMicClick = handleMicAction,
                                onInterruptClick = { viewModel.interruptAssistant() },
                                onPauseResumeClick = {
                                    if (voiceState.isPaused) viewModel.resumeSpeech() else viewModel.pauseSpeech()
                                },
                                onSelectEmotionPreview = { viewModel.setEmotionPreview(it) },
                                onToggleContinuous = { viewModel.updateContinuousConv(it) },
                                onTestLipSync = { viewModel.testVoiceLipSyncSample() }
                            )

                            MayaScreen.CHAT -> ChatScreen(
                                messages = messages,
                                mayaState = mayaState,
                                lastPlanSteps = lastPlanSteps,
                                onBack = { viewModel.navigateBack() },
                                onNewChat = { viewModel.startNewSession() },
                                onSendMessage = { viewModel.sendMessage(it) },
                                onMicClick = handleMicAction,
                                onSpeakMessage = { viewModel.speakText(it) },
                                onSaveToMemory = { text ->
                                    viewModel.saveMemoryItem("Note", "From Maya Chat", text)
                                }
                            )

                            MayaScreen.CAMERA_VISION, MayaScreen.SCREEN_SHARE -> CameraVisionScreen(
                                title = if (screen == MayaScreen.SCREEN_SHARE) "Screen Analysis" else "Camera Vision",
                                visionResponse = visionResponse,
                                isAnalyzing = visionAnalyzing,
                                onBack = { viewModel.navigateBack() },
                                onAnalyzeBitmap = { bmp, p -> viewModel.analyzeBitmap(bmp, p) },
                                onAnalyzeDocument = { uri, name, q -> viewModel.analyzeDocumentUri(uri, name, q) },
                                onSpeakResponse = { viewModel.speakText(it) }
                            )

                            MayaScreen.API_KEY -> ApiConfigScreen(
                                prefs = prefs,
                                activeModelStatus = activeModelStatus,
                                geminiTestState = geminiTest,
                                elevenLabsTestState = elevenTest,
                                initialGeminiKey = viewModel.getGeminiKeyForUi(),
                                hasGeminiKey = hasGeminiKey,
                                initialElevenLabsKey = viewModel.getElevenLabsKeyForUi(),
                                hasElevenLabsKey = hasElevenKey,
                                discoveredModels = discoveredModels,
                                discoveringModels = discoveringModels,
                                onBack = { viewModel.navigateBack() },
                                onSaveGeminiKey = { viewModel.saveGeminiKey(it) },
                                onTestGemini = { key, model -> viewModel.testGeminiConnection(key, model) },
                                onDiscoverModels = { key -> viewModel.discoverGeminiModels(key) },
                                onSelectLiveModel = { viewModel.updateSelectedModel(it) },
                                onSelectCodeModel = { viewModel.updateCodeModel(it) },
                                onSelectTtsModel = { viewModel.updateGeminiTtsModel(it) },
                                onSaveElevenLabsKey = { viewModel.saveElevenLabsKey(it) },
                                onTestElevenLabs = { viewModel.testElevenLabsConnection(it) },
                                onOpenUrl = { viewModel.container.deviceControl.openExternalUrl(it) }
                            )

                            MayaScreen.AI_MODEL -> ModelManagerScreen(
                                prefs = prefs,
                                hasGeminiKey = hasGeminiKey,
                                discoveredModels = discoveredModels,
                                discoveringModels = discoveringModels,
                                geminiTestState = geminiTest,
                                onBack = { viewModel.navigateBack() },
                                onDiscoverModels = { viewModel.discoverGeminiModels() },
                                onSelectModel = { viewModel.updateSelectedModel(it) },
                                onSelectTtsModel = { viewModel.updateGeminiTtsModel(it) },
                                onToggleFailover = { viewModel.updateAutoFailover(it) },
                                onTestModel = { modelId -> viewModel.testGeminiConnection(modelId = modelId) }
                            )

                            MayaScreen.VOICE_ENGINE -> VoiceEngineScreen(
                                prefs = prefs,
                                hasGeminiKey = hasGeminiKey,
                                hasElevenLabsKey = hasElevenKey,
                                lastStatusNote = voiceState.lastStatusNote,
                                onBack = { viewModel.navigateBack() },
                                onSelectProvider = { viewModel.updateVoiceProvider(it) },
                                onSelectGeminiVoice = { viewModel.updateGeminiVoiceName(it) },
                                onSelectLanguage = { viewModel.updateLanguage(it) },
                                onChangeSpeed = { viewModel.updateTtsSpeed(it) },
                                onChangePitch = { viewModel.updateTtsPitch(it) },
                                onTestVoice = { viewModel.testVoiceLipSyncSample() },
                                onOpenApiKeys = { viewModel.navigateTo(MayaScreen.API_KEY) }
                            )

                            MayaScreen.VOICE_PACK -> VoicePackScreen(
                                prefs = prefs,
                                androidVoices = androidVoices,
                                elevenLabsVoices = elevenVoices,
                                onBack = { viewModel.navigateBack() },
                                onSelectGeminiVoice = { name ->
                                    viewModel.updateVoiceProvider(VoiceProvider.GEMINI_TTS)
                                    viewModel.updateGeminiVoiceName(name)
                                },
                                onSelectAndroidVoice = { name ->
                                    viewModel.updateVoiceProvider(VoiceProvider.ANDROID_TTS)
                                    viewModel.updateAndroidVoice(name)
                                },
                                onSelectElevenLabsVoice = { id ->
                                    viewModel.updateVoiceProvider(VoiceProvider.ELEVENLABS)
                                    viewModel.updateElevenLabsVoice(id)
                                },
                                onPreviewVoice = { viewModel.testVoiceLipSyncSample() }
                            )

                            MayaScreen.CONVERSATION_HISTORY -> ConversationHistoryScreen(
                                sessionIds = sessionIds,
                                allMessages = allMessages,
                                onBack = { viewModel.navigateBack() },
                                onOpenSession = { viewModel.switchSession(it) },
                                onDeleteSession = { viewModel.deleteSession(it) },
                                onNewChat = {
                                    viewModel.startNewSession()
                                    viewModel.navigateTo(MayaScreen.CHAT)
                                }
                            )

                            MayaScreen.MEMORY_CENTER -> MemoryCenterScreen(
                                memories = memories,
                                searchQuery = memorySearch,
                                onSearchChange = { viewModel.setMemorySearch(it) },
                                onBack = { viewModel.navigateBack() },
                                onSaveMemory = { cat, t, c, id -> viewModel.saveMemoryItem(cat, t, c, id) },
                                onDeleteMemory = { viewModel.deleteMemory(it) },
                                onExportJson = { viewModel.exportMemoryJson() }
                            )

                            MayaScreen.AUTOMATION -> AutomationScreen(
                                routines = routines,
                                bgServiceRunning = bgRunning,
                                bgServicePaused = bgPaused,
                                onBack = { viewModel.navigateBack() },
                                onToggleBgService = { viewModel.toggleBackgroundService(context, it) },
                                onSaveRoutine = { n, i, s -> viewModel.saveRoutine(n, i, s) },
                                onRunRoutine = { viewModel.runRoutineInBackground(context, it) },
                                onDeleteRoutine = { viewModel.deleteRoutine(it) }
                            )

                            MayaScreen.TASK_HISTORY -> TaskHistoryScreen(
                                tasks = taskHistory,
                                onBack = { viewModel.navigateBack() },
                                onClearAll = { viewModel.clearAllTasks() }
                            )

                            MayaScreen.CONNECTED_TOOLS -> ConnectedToolsScreen(
                                installedApps = installedApps,
                                onBack = { viewModel.navigateBack() },
                                onRunTool = { viewModel.runDeviceToolDirect(it) },
                                onLaunchApp = { app ->
                                    val res = viewModel.container.deviceControl.launchPackage(app.packageName, app.label)
                                    viewModel.showToast(res.message)
                                }
                            )

                            MayaScreen.PERMISSIONS -> PermissionsScreen(
                                bgServiceRunning = bgRunning,
                                speechRecognizerAvailable = viewModel.container.voiceEngine.isSpeechRecognitionAvailable(),
                                onBack = { viewModel.navigateBack() },
                                onOpenAppSettings = { viewModel.container.deviceControl.openAppSettings() }
                            )

                            MayaScreen.PROFILE -> ProfileScreen(
                                prefs = prefs,
                                onBack = { viewModel.navigateBack() },
                                onUpdateName = {
                                    viewModel.updateUserName(it)
                                    viewModel.showToast("Profile updated.")
                                },
                                onUpdateLanguage = { viewModel.updateLanguage(it) }
                            )

                            MayaScreen.PREFERENCES -> PreferencesScreen(
                                prefs = prefs,
                                onBack = { viewModel.navigateBack() },
                                onChangeAvatarMode = { viewModel.updateAvatarMode(it) },
                                onToggleAutoSpeak = { viewModel.updateAutoSpeak(it) },
                                onToggleContinuous = { viewModel.updateContinuousConv(it) },
                                onToggleReducedMotion = { viewModel.updateReducedMotion(it) },
                                onToggleBatterySaver = { viewModel.updateBatterySaver(it) }
                            )

                            MayaScreen.ASSISTANT_SETTINGS -> AssistantSettingsScreen(
                                onBack = { viewModel.navigateBack() },
                                onNavigate = { viewModel.navigateTo(it) },
                                onClearAllData = { viewModel.clearAllData() }
                            )
                        }
                    }
                }
            }
        }
    }

    // Autonomous Agent Confirmation Dialog for sensitive actions
    pendingAction?.let { action ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingAction() },
            title = { Text("Confirm: ${action.displayTitle}") },
            text = { Text(action.description) },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmPendingAction() }) {
                    Text("Allow & Run")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPendingAction() }) {
                    Text("Cancel")
                }
            }
        )
    }
}
