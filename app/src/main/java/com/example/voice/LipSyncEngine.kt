package com.example.voice

import com.example.core.LipSyncFrame
import com.example.core.Viseme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Real-time audio- and phoneme-aware lip-sync engine supporting Bengali and English.
 *
 * Drives smooth viseme shapes (openness, width, roundness) from:
 * 1) Android TTS UtteranceProgressListener.onRangeStart word boundaries (exact spoken word timing)
 * 2) Real-time MediaPlayer Visualizer / audio RMS energy envelope (for ElevenLabs audio playback)
 * 3) Graceful energy-based cadence fallback only when a device TTS engine omits onRangeStart events.
 */
class LipSyncEngine(private val scope: CoroutineScope) {

    private val _frame = MutableStateFlow(LipSyncFrame())
    val frame: StateFlow<LipSyncFrame> = _frame.asStateFlow()

    private val _waveformBars = MutableStateFlow(List(24) { 0.08f })
    val waveformBars: StateFlow<List<Float>> = _waveformBars.asStateFlow()

    private var activeWordQueue: List<Viseme> = emptyList()
    private var activeWordStartMs: Long = 0L
    private var activeWordDurationMs: Long = 0L
    private var isSpeaking = false
    private var isPaused = false
    private var hasReceivedAudioAmp = false
    private var latestAudioAmplitude = 0f
    private var smoothOpenness = 0f
    private var smoothWidth = 0.5f
    private var smoothRoundness = 0f
    private var currentViseme = Viseme.REST
    private var driverJob: Job? = null
    private var fallbackWordIndex = 0
    private var fallbackWords: List<String> = emptyList()
    private var fallbackStartMs = 0L
    private var fallbackReceivedRangeEvent = false
    private var speechSpeed = 1.0f

    fun startSpeechSession(fullText: String, speed: Float = 1.0f) {
        speechSpeed = speed.coerceIn(0.6f, 1.8f)
        isSpeaking = true
        isPaused = false
        hasReceivedAudioAmp = false
        fallbackReceivedRangeEvent = false
        latestAudioAmplitude = 0f
        fallbackWords = fullText.split(Regex("\\s+")).filter { it.isNotBlank() }
        fallbackWordIndex = 0
        fallbackStartMs = System.currentTimeMillis()
        activeWordQueue = emptyList()
        startDriverLoop()
    }

    /**
     * Called directly from Android TextToSpeech.UtteranceProgressListener.onRangeStart
     * whenever the TTS engine begins pronouncing an actual word span.
     */
    fun onSpokenWordRange(text: String, start: Int, end: Int) {
        if (!isSpeaking || isPaused) return
        fallbackReceivedRangeEvent = true
        val safeStart = start.coerceIn(0, text.length)
        val safeEnd = end.coerceIn(safeStart, text.length)
        val word = text.substring(safeStart, safeEnd).trim()
        if (word.isEmpty()) return

        val visemes = wordToVisemes(word)
        activeWordQueue = visemes
        activeWordStartMs = System.currentTimeMillis()
        // Estimate duration scaled by phoneme count & user TTS speed
        val baseMs = (visemes.size * 72L).coerceIn(110L, 620L)
        activeWordDurationMs = (baseMs / speechSpeed).toLong().coerceAtLeast(90L)
    }

    /**
     * Called directly from Android AudioEffect Visualizer waveform bytes or audio RMS calculation
     * during ElevenLabs or live playback.
     */
    fun updateFromAudioAmplitude(normalizedRms: Float, spectrumBars: List<Float>? = null) {
        if (!isSpeaking || isPaused) return
        hasReceivedAudioAmp = true
        latestAudioAmplitude = normalizedRms.coerceIn(0f, 1f)
        if (spectrumBars != null && spectrumBars.size >= 24) {
            _waveformBars.value = spectrumBars.take(24)
        } else {
            pushBarSample(latestAudioAmplitude)
        }
    }

    /**
     * Called directly from SpeechRecognizer.onRmsChanged while the user is talking.
     */
    fun updateListeningRms(rmsDb: Float) {
        val norm = ((rmsDb + 2f) / 12f).coerceIn(0.05f, 1f)
        pushBarSample(norm)
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
        if (paused) {
            targetRest()
        }
    }

    fun stopSpeechSession() {
        isSpeaking = false
        isPaused = false
        hasReceivedAudioAmp = false
        latestAudioAmplitude = 0f
        activeWordQueue = emptyList()
        fallbackWords = emptyList()
        targetRest()
        driverJob?.cancel()
        driverJob = null
    }

    private fun targetRest() {
        _frame.value = LipSyncFrame(
            viseme = Viseme.REST,
            openness = 0f,
            width = 0.5f,
            roundness = 0f,
            activeSpeech = false
        )
        _waveformBars.value = List(24) { 0.08f }
    }

    private fun startDriverLoop() {
        driverJob?.cancel()
        driverJob = scope.launch(Dispatchers.Default) {
            while (isActive && isSpeaking) {
                val now = System.currentTimeMillis()
                if (isPaused) {
                    smoothOpenness *= 0.65f
                    _frame.value = LipSyncFrame(Viseme.REST, smoothOpenness, 0.5f, 0f, false)
                    delay(20L)
                    continue
                }

                // If TTS engine does not support onRangeStart and we have no Visualizer amp,
                // schedule spoken word cadence aligned strictly to the active TTS speech session start.
                if (!fallbackReceivedRangeEvent && !hasReceivedAudioAmp && fallbackWords.isNotEmpty()) {
                    val elapsed = now - fallbackStartMs
                    val estWordMs = (240L / speechSpeed).toLong().coerceAtLeast(130L)
                    val idx = (elapsed / estWordMs).toInt()
                    if (idx != fallbackWordIndex && idx < fallbackWords.size) {
                        fallbackWordIndex = idx
                        val visemes = wordToVisemes(fallbackWords[idx])
                        activeWordQueue = visemes
                        activeWordStartMs = now
                        activeWordDurationMs = estWordMs
                    } else if (idx >= fallbackWords.size) {
                        activeWordQueue = listOf(Viseme.REST)
                    }
                }

                // Select target viseme from current word queue
                val targetViseme = if (activeWordQueue.isNotEmpty() && activeWordDurationMs > 0L) {
                    val localElapsed = now - activeWordStartMs
                    if (localElapsed in 0 until activeWordDurationMs) {
                        val frac = localElapsed.toFloat() / activeWordDurationMs.toFloat()
                        val idx = (frac * activeWordQueue.size).toInt().coerceIn(0, activeWordQueue.lastIndex)
                        activeWordQueue[idx]
                    } else {
                        Viseme.REST
                    }
                } else if (hasReceivedAudioAmp) {
                    if (latestAudioAmplitude < 0.08f) Viseme.REST
                    else if (latestAudioAmplitude > 0.62f) Viseme.AA
                    else if (latestAudioAmplitude > 0.38f) Viseme.OH
                    else if (latestAudioAmplitude > 0.2f) Viseme.EE
                    else Viseme.LNTD
                } else {
                    Viseme.REST
                }

                currentViseme = targetViseme
                val (baseOpen, baseWidth, baseRound) = visemeTargets(targetViseme)
                // Modulate opening directly with actual audio amplitude whenever available
                val finalTargetOpen = if (hasReceivedAudioAmp) {
                    (baseOpen * 0.45f + latestAudioAmplitude * 0.75f).coerceIn(0f, 1f)
                        .let { if (latestAudioAmplitude < 0.05f) 0f else it }
                } else {
                    baseOpen
                }

                // Smooth exponential interpolation (fast attack, natural close)
                val attack = if (finalTargetOpen > smoothOpenness) 0.52f else 0.34f
                smoothOpenness += (finalTargetOpen - smoothOpenness) * attack
                smoothWidth += (baseWidth - smoothWidth) * 0.38f
                smoothRoundness += (baseRound - smoothRoundness) * 0.38f

                _frame.value = LipSyncFrame(
                    viseme = targetViseme,
                    openness = smoothOpenness.coerceIn(0f, 1f),
                    width = smoothWidth.coerceIn(0f, 1f),
                    roundness = smoothRoundness.coerceIn(0f, 1f),
                    activeSpeech = true
                )

                if (!hasReceivedAudioAmp) {
                    pushBarSample((smoothOpenness * 0.9f + 0.08f).coerceIn(0.08f, 1f))
                }

                delay(18L)
            }
            targetRest()
        }
    }

    private fun pushBarSample(level: Float) {
        val prev = _waveformBars.value
        val next = ArrayList<Float>(24)
        for (i in 0 until 23) {
            next.add(prev.getOrElse(i + 1) { 0.08f })
        }
        val sculpted = (level * (0.72f + (Math.sin(System.currentTimeMillis() / 90.0).toFloat() * 0.28f)))
            .coerceIn(0.06f, 1f)
        next.add(sculpted)
        _waveformBars.value = next
    }

    private fun visemeTargets(v: Viseme): Triple<Float, Float, Float> = when (v) {
        Viseme.REST -> Triple(0.0f, 0.5f, 0.0f)
        Viseme.MBP  -> Triple(0.03f, 0.44f, 0.15f)
        Viseme.AA   -> Triple(0.92f, 0.58f, 0.10f)
        Viseme.EE   -> Triple(0.38f, 0.88f, 0.0f)
        Viseme.OH   -> Triple(0.62f, 0.28f, 0.78f)
        Viseme.OO   -> Triple(0.34f, 0.16f, 0.96f)
        Viseme.FV   -> Triple(0.18f, 0.56f, 0.05f)
        Viseme.SZ   -> Triple(0.22f, 0.76f, 0.0f)
        Viseme.LNTD -> Triple(0.35f, 0.54f, 0.05f)
    }

    /**
     * Converts English or Bengali words into an ordered viseme sequence.
     */
    fun wordToVisemes(word: String): List<Viseme> {
        val clean = word.lowercase().trim()
        if (clean.isEmpty()) return listOf(Viseme.REST)

        val result = mutableListOf<Viseme>()
        var i = 0
        while (i < clean.length) {
            val ch = clean[i]
            val next = clean.getOrNull(i + 1)

            // Bengali Unicode block (U+0980..U+09FF)
            val v = when {
                ch == 'আ' || ch == 'অ' || ch == 'া' -> Viseme.AA
                ch == 'ই' || ch == 'ঈ' || ch == 'ি' || ch == 'ী' || ch == 'এ' || ch == 'ে' || ch == 'ৈ' -> Viseme.EE
                ch == 'উ' || ch == 'ঊ' || ch == 'ু' || ch == 'ূ' -> Viseme.OO
                ch == 'ও' || ch == 'ঔ' || ch == 'ো' || ch == 'ৌ' -> Viseme.OH
                ch == 'ম' || ch == 'ব' || ch == 'প' -> Viseme.MBP
                ch == 'ফ' || ch == 'ভ' -> Viseme.FV
                ch == 'স' || ch == 'শ' || ch == 'ষ' || ch == 'চ' || ch == 'ছ' || ch == 'জ' || ch == 'ঝ' -> Viseme.SZ
                ch in '\u0995'..'\u09B9' -> Viseme.LNTD
                // English digraphs
                ch == 'o' && next == 'o' -> { i++; Viseme.OO }
                ch == 'e' && next == 'e' -> { i++; Viseme.EE }
                ch == 's' && next == 'h' -> { i++; Viseme.SZ }
                ch == 'c' && next == 'h' -> { i++; Viseme.SZ }
                ch == 't' && next == 'h' -> { i++; Viseme.LNTD }
                // English letters
                ch == 'a' -> Viseme.AA
                ch == 'e' || ch == 'i' || ch == 'y' -> Viseme.EE
                ch == 'o' -> Viseme.OH
                ch == 'u' || ch == 'w' -> Viseme.OO
                ch == 'm' || ch == 'b' || ch == 'p' -> Viseme.MBP
                ch == 'f' || ch == 'v' -> Viseme.FV
                ch == 's' || ch == 'z' || ch == 'c' || ch == 'x' -> Viseme.SZ
                ch in 'a'..'z' -> Viseme.LNTD
                ch == ',' || ch == '.' || ch == '।' || ch == '?' || ch == '!' -> Viseme.REST
                else -> null
            }
            if (v != null && result.lastOrNull() != v) {
                result.add(v)
            }
            i++
        }
        return result.ifEmpty { listOf(Viseme.REST) }
    }
}
