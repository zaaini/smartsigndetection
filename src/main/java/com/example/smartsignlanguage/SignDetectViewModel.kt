package com.example.smartsignlanguage

import android.app.Application
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.*
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Holds all non-UI state:
 *  - TTS engine
 *  - Gesture stability buffer (5-frame rule)
 *  - Confirmed gesture LiveData → observed by Fragment
 */
class SignDetectViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val STABILITY_FRAMES = 5   // frames a sign must appear before committing
        private const val BUFFER_MAX       = 10  // rolling window for smoothing
        private const val TAG              = "SignDetectVM"
    }

    // ── LiveData exposed to the Fragment ─────────────────────────────────
    private val _gestureResult = MutableLiveData<GestureClassifier.GestureResult>()
    val gestureResult: LiveData<GestureClassifier.GestureResult> = _gestureResult

    private val _handResult = MutableLiveData<HandLandmarkerResult?>()
    val handResult: LiveData<HandLandmarkerResult?> = _handResult

    // ── Stability state ───────────────────────────────────────────────────
    private val frameBuffer  = ArrayDeque<String>(BUFFER_MAX)
    private var stableLabel  = ""
    private var stableCount  = 0
    private var confirmedLabel = ""

    // ── Text-to-Speech ────────────────────────────────────────────────────
    private var tts: TextToSpeech? = null
    private val ttsReady = AtomicBoolean(false)
    var ttsEnabled = true

    init {
        tts = TextToSpeech(application) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady.set(true)
                Log.d(TAG, "TTS ready")
            }
        }
    }

    // ── Called from image analysis thread (any thread) ───────────────────
    fun processHandResult(result: HandLandmarkerResult) {
        _handResult.postValue(result)

        val gestureResult: GestureClassifier.GestureResult =
            if (result.landmarks().isEmpty()) {
                GestureClassifier.GestureResult("No Hand Detected", 0)
            } else {
                GestureClassifier.classify(result.landmarks()[0])
            }

        applyStabilityFilter(gestureResult)
    }

    // ── Stability filter ──────────────────────────────────────────────────
    private fun applyStabilityFilter(raw: GestureClassifier.GestureResult) {
        val label = raw.label

        // Push into rolling buffer
        if (frameBuffer.size >= BUFFER_MAX) frameBuffer.removeFirst()
        frameBuffer.addLast(label)

        // Most frequent label in buffer
        val mostFrequent = frameBuffer.groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: label

        if (mostFrequent == stableLabel) {
            stableCount++
        } else {
            stableLabel = mostFrequent
            stableCount = 1
        }

        if (stableCount >= STABILITY_FRAMES && mostFrequent != confirmedLabel) {
            confirmedLabel = mostFrequent
            val finalResult = GestureClassifier.GestureResult(confirmedLabel, raw.confidence)
            _gestureResult.postValue(finalResult)
            speakIfEnabled(confirmedLabel)
        }
    }

    // ── TTS ────────────────────────────────────────────────────────────────
    private fun speakIfEnabled(label: String) {
        if (!ttsEnabled || !ttsReady.get()) return
        if (label == "No Hand Detected" || label == "UNKNOWN SIGN") return
        // Strip emoji and parenthetical for cleaner speech
        val clean = label.replace(Regex("[^\\p{L}\\p{N} /]"), "").trim()
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onCleared() {
        tts?.shutdown()
        super.onCleared()
    }
}