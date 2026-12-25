package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.Visualizer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.core.LanguageMode
import com.example.core.VoiceProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.abs

private const val TAG = "MayaVoiceEngine"

data class VoicePlaybackState(
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val isListening: Boolean = false,
    val activeProviderLabel: String = "Gemini API Voice",
    val partialTranscript: String = "",
    val lastStatusNote: String = ""
)

/**
 * Unified voice engine prioritizing real Google AI Studio Gemini API Voice (NOT phone default TTS!).
 *
 * Provider priority:
 * 1) GEMINI_TTS (DEFAULT): Real natural Bengali/English voice via Gemini API PCM 24kHz AudioTrack + exact RMS lip-sync.
 * 2) ELEVENLABS (OPTIONAL): Real ElevenLabs multilingual v2 voice.
 * 3) ANDROID_TTS (MANUAL BACKUP ONLY): Only used when explicitly chosen by user or when no API key exists yet.
 */
class MayaVoiceEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    val lipSync: LipSyncEngine,
    private val geminiTts: GeminiTtsClient,
    private val elevenLabs: ElevenLabsClient
) {
    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    private val _availableAndroidVoices = MutableStateFlow<List<Voice>>(emptyList())
    val availableAndroidVoices: StateFlow<List<Voice>> = _availableAndroidVoices.asStateFlow()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaPlayer: MediaPlayer? = null
    private var visualizer: Visualizer? = null
    private var activePlaybackJob: Job? = null

    private var queuedSentences: MutableList<String> = mutableListOf()
    private var currentSentenceIndex = 0
    private var currentFullText = ""
    private var currentSpeed = 1.0f
    private var currentPitch = 1.0f
    private var currentLanguageMode = LanguageMode.AUTO
    private var currentAndroidVoiceName = ""
    private var onSpeechFinishedCallback: (() -> Unit)? = null

    init {
        initBackupAndroidTts()
    }

    private fun initBackupAndroidTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(isSpeaking = true, isPaused = false)
                        }

                        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                            val activeSentence = queuedSentences.getOrNull(currentSentenceIndex) ?: currentFullText
                            lipSync.onSpokenWordRange(activeSentence, start, end)
                        }

                        override fun onDone(utteranceId: String?) {
                            if (_state.value.isPaused) return
                            if (currentSentenceIndex + 1 < queuedSentences.size) {
                                currentSentenceIndex++
                                scope.launch(Dispatchers.Main) { speakCurrentSentence() }
                            } else finishSpeaking()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) = finishSpeaking()
                        override fun onError(utteranceId: String?, errorCode: Int) = finishSpeaking()
                    })
                    refreshAndroidVoices()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Backup Android TTS init failed", e)
        }
    }

    fun refreshAndroidVoices() {
        if (!ttsReady) return
        _availableAndroidVoices.value = runCatching {
            tts?.voices?.filter { it.locale.language == "en" || it.locale.language == "bn" }
                ?.sortedWith(compareBy({ it.locale.language }, { it.name })) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    fun startListening(
        languageMode: LanguageMode,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        if (!isSpeechRecognitionAvailable()) {
            onError("Speech recognition service is unavailable on this device.")
            return
        }

        scope.launch(Dispatchers.Main) {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _state.value = _state.value.copy(
                                isListening = true,
                                partialTranscript = "",
                                lastStatusNote = "শুনছি..."
                            )
                        }
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) = lipSync.updateListeningRms(rmsdB)
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {
                            _state.value = _state.value.copy(isListening = false)
                        }
                        override fun onError(error: Int) {
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during listening."
                                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap mic and try again."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                                else -> "Speech error ($error)."
                            }
                            _state.value = _state.value.copy(isListening = false, lastStatusNote = msg)
                            if (error != SpeechRecognizer.ERROR_CLIENT) onError(msg)
                        }
                        override fun onResults(results: Bundle?) {
                            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()?.trim().orEmpty()
                            _state.value = _state.value.copy(isListening = false, partialTranscript = text)
                            if (text.isNotEmpty()) onResult(text) else onError("No words recognized.")
                        }
                        override fun onPartialResults(partialResults: Bundle?) {
                            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull().orEmpty()
                            if (text.isNotEmpty()) _state.value = _state.value.copy(partialTranscript = text)
                        }
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }

                val langTag = when (languageMode) {
                    LanguageMode.BENGALI -> "bn-BD"
                    LanguageMode.ENGLISH -> "en-US"
                    LanguageMode.AUTO -> "bn-BD"
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isListening = false)
                onError(e.localizedMessage ?: "Could not start voice recognition.")
            }
        }
    }

    fun stopListening() {
        scope.launch(Dispatchers.Main) {
            runCatching { speechRecognizer?.stopListening() }
            _state.value = _state.value.copy(isListening = false)
        }
    }

    fun speak(
        text: String,
        provider: VoiceProvider,
        languageMode: LanguageMode,
        speed: Float,
        pitch: Float,
        geminiApiKey: String,
        geminiTtsModelId: String,
        geminiVoiceName: String,
        androidVoiceName: String,
        elevenLabsApiKey: String,
        elevenLabsVoiceId: String,
        onErrorNote: ((String) -> Unit)? = null,
        onComplete: (() -> Unit)? = null
    ) {
        val cleaned = text.replace(Regex("[*_`#]+"), "").trim()
        if (cleaned.isEmpty()) {
            onComplete?.invoke()
            return
        }

        stopSpeaking()
        currentFullText = cleaned
        currentSpeed = speed
        currentPitch = pitch
        currentLanguageMode = languageMode
        currentAndroidVoiceName = androidVoiceName
        onSpeechFinishedCallback = onComplete

        when (provider) {
            VoiceProvider.GEMINI_TTS -> {
                if (geminiApiKey.isBlank()) {
                    val msg = "Gemini API Key missing — add your Google AI Studio key in API & Keys for real Gemini Voice."
                    _state.value = _state.value.copy(
                        isSpeaking = false,
                        activeProviderLabel = "Gemini Voice (No Key)",
                        lastStatusNote = msg
                    )
                    onErrorNote?.invoke(msg)
                    onComplete?.invoke()
                    return
                }
                _state.value = _state.value.copy(
                    isSpeaking = true,
                    isPaused = false,
                    activeProviderLabel = "Gemini Voice ($geminiVoiceName)",
                    lastStatusNote = "Generating natural Gemini voice..."
                )
                activePlaybackJob = scope.launch {
                    val res = geminiTts.synthesizePcm(
                        apiKey = geminiApiKey,
                        preferredModelId = geminiTtsModelId,
                        voiceName = geminiVoiceName,
                        text = cleaned
                    )
                    res.onSuccess { pcm ->
                        _state.value = _state.value.copy(
                            isSpeaking = true,
                            isPaused = false,
                            activeProviderLabel = "Gemini Voice ($geminiVoiceName)",
                            lastStatusNote = ""
                        )
                        lipSync.startSpeechSession(cleaned, speed)
                        geminiTts.playPcmWithAmplitude(pcm) { rms, bars ->
                            lipSync.updateFromAudioAmplitude(rms, bars)
                        }
                        finishSpeaking()
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "Gemini Voice failed."
                        Log.e(TAG, "Gemini TTS failed: $msg", err)
                        _state.value = _state.value.copy(lastStatusNote = msg)
                        onErrorNote?.invoke(msg)
                        finishSpeaking()
                    }
                }
            }

            VoiceProvider.ELEVENLABS -> {
                if (elevenLabsApiKey.isBlank()) {
                    val msg = "ElevenLabs API Key missing. Add it in API & Keys or switch to Gemini Voice."
                    _state.value = _state.value.copy(lastStatusNote = msg, isSpeaking = false)
                    onErrorNote?.invoke(msg)
                    onComplete?.invoke()
                    return
                }
                _state.value = _state.value.copy(
                    isSpeaking = true,
                    isPaused = false,
                    activeProviderLabel = "ElevenLabs",
                    lastStatusNote = "Generating ElevenLabs voice..."
                )
                activePlaybackJob = scope.launch {
                    val outFile = File(context.cacheDir, "maya_tts_${System.currentTimeMillis()}.mp3")
                    val result = elevenLabs.synthesizeToFile(elevenLabsApiKey, elevenLabsVoiceId, cleaned, speed, outFile)
                    result.onSuccess { file ->
                        playAudioFileWithVisualizer(file, cleaned, speed)
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "ElevenLabs failed."
                        onErrorNote?.invoke(msg)
                        finishSpeaking()
                    }
                }
            }

            VoiceProvider.ANDROID_TTS -> {
                speakWithAndroidTts(cleaned)
            }
        }
    }

    private fun playAudioFileWithVisualizer(file: File, spokenText: String, speed: Float) {
        scope.launch(Dispatchers.Main) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(file.absolutePath)
                    prepare()
                    setOnCompletionListener {
                        file.delete()
                        finishSpeaking()
                    }
                    setOnErrorListener { _, _, _ ->
                        file.delete()
                        finishSpeaking()
                        true
                    }
                }
                mediaPlayer = mp
                lipSync.startSpeechSession(spokenText, speed)
                attachVisualizer(mp.audioSessionId)
                mp.start()
            } catch (e: Exception) {
                file.delete()
                finishSpeaking()
            }
        }
    }

    private fun attachVisualizer(audioSessionId: Int) {
        runCatching {
            visualizer?.release()
            visualizer = Visualizer(audioSessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(512)
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) {
                        if (waveform == null || waveform.isEmpty()) return
                        var sum = 0.0
                        for (b in waveform) sum += abs((b.toInt() and 0xFF) - 128)
                        val norm = ((sum / waveform.size) / 64.0).toFloat().coerceIn(0f, 1f)
                        val bars = List(24) { idx ->
                            val step = (waveform.size / 24).coerceAtLeast(1)
                            val sample = abs(((waveform[(idx * step).coerceAtMost(waveform.lastIndex)].toInt() and 0xFF) - 128)) / 72f
                            (sample * 0.85f + norm * 0.35f).coerceIn(0.06f, 1f)
                        }
                        lipSync.updateFromAudioAmplitude(norm, bars)
                    }
                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {}
                }, Visualizer.getMaxCaptureRate() / 2, true, false)
                enabled = true
            }
        }
    }

    private fun speakWithAndroidTts(cleaned: String) {
        if (!ttsReady || tts == null) {
            _state.value = _state.value.copy(isSpeaking = false, lastStatusNote = "Phone TTS is not ready.")
            onSpeechFinishedCallback?.invoke()
            return
        }
        val hasBengali = cleaned.any { it in '\u0980'..'\u09FF' }
        val locale = if (hasBengali || currentLanguageMode == LanguageMode.BENGALI) Locale.forLanguageTag("bn-BD") else Locale.US
        scope.launch(Dispatchers.Main) {
            tts?.let { engine ->
                val res = engine.setLanguage(locale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) engine.setLanguage(Locale.US)
                if (currentAndroidVoiceName.isNotBlank()) {
                    _availableAndroidVoices.value.firstOrNull { it.name == currentAndroidVoiceName }?.let { runCatching { engine.voice = it } }
                }
                engine.setSpeechRate(currentSpeed)
                engine.setPitch(currentPitch)
                queuedSentences = cleaned.split(Regex("(?<=[.!?।])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                if (queuedSentences.isEmpty()) queuedSentences.add(cleaned)
                currentSentenceIndex = 0
                lipSync.startSpeechSession(cleaned, currentSpeed)
                _state.value = _state.value.copy(isSpeaking = true, isPaused = false, activeProviderLabel = "Phone Backup TTS")
                speakCurrentSentence()
            }
        }
    }

    private fun speakCurrentSentence() {
        val sentence = queuedSentences.getOrNull(currentSentenceIndex) ?: return finishSpeaking()
        tts?.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "maya_${System.currentTimeMillis()}_$currentSentenceIndex")
    }

    fun pauseSpeaking() {
        if (!_state.value.isSpeaking) return
        _state.value = _state.value.copy(isPaused = true)
        lipSync.setPaused(true)
        geminiTts.setPaused(true)
        mediaPlayer?.let { if (it.isPlaying) it.pause() }
        tts?.stop()
    }

    fun resumeSpeaking() {
        if (!_state.value.isSpeaking || !_state.value.isPaused) return
        _state.value = _state.value.copy(isPaused = false)
        lipSync.setPaused(false)
        geminiTts.setPaused(false)
        mediaPlayer?.start()
    }

    fun stopSpeaking() {
        activePlaybackJob?.cancel()
        activePlaybackJob = null
        geminiTts.stop()
        queuedSentences.clear()
        currentSentenceIndex = 0
        runCatching { tts?.stop() }
        runCatching { visualizer?.enabled = false; visualizer?.release(); visualizer = null }
        runCatching { mediaPlayer?.stop(); mediaPlayer?.release(); mediaPlayer = null }
        lipSync.stopSpeechSession()
        _state.value = _state.value.copy(isSpeaking = false, isPaused = false)
        onSpeechFinishedCallback = null
    }

    private fun finishSpeaking() {
        runCatching { visualizer?.enabled = false; visualizer?.release(); visualizer = null }
        runCatching { mediaPlayer?.release(); mediaPlayer = null }
        lipSync.stopSpeechSession()
        _state.value = _state.value.copy(isSpeaking = false, isPaused = false)
        val cb = onSpeechFinishedCallback
        onSpeechFinishedCallback = null
        cb?.invoke()
    }

    fun release() {
        stopSpeaking()
        scope.launch(Dispatchers.Main) {
            runCatching { speechRecognizer?.destroy() }
            runCatching { tts?.shutdown() }
        }
    }
}
