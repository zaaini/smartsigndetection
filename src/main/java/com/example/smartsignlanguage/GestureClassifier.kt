package com.example.smartsignlanguage

import android.util.Log
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.*

/**
 * Pure-logic class: takes a list of 21 MediaPipe NormalizedLandmarks
 * and returns a [GestureResult] containing the label and a 0-100 confidence.
 *
 * WHY THIS VERSION FIXES THE FLICKER / MISCLASSIFICATION ISSUES:
 *
 * 1. SCALE NORMALIZATION
 *    The old version compared raw x/y coordinates. Those coordinates
 *    change with how close the hand is to the camera and how it's rotated,
 *    so the same physical sign produced different booleans at different
 *    distances/angles. This version normalizes every distance against
 *    handSize (wrist -> middle-finger-knuckle distance), so thresholds
 *    behave consistently regardless of hand size on screen.
 *
 * 2. ROTATION-TOLERANT "IS FINGER EXTENDED" CHECK
 *    Instead of "tip.y < pip.y" (which assumes the hand is held upright),
 *    we compare distance(wrist, tip) vs distance(wrist, pip). A finger
 *    that's extended is always farther from the wrist than its own middle
 *    knuckle, regardless of which way the hand is rotated in-frame.
 *
 * 3. HYSTERESIS MARGIN
 *    Each extended/folded decision requires clearing a small margin
 *    (scaled to hand size) rather than a razor's-edge >/< comparison.
 *    This alone removes most single-frame flicker at the boundary.
 *
 * 4. PROPER THUMB DETECTION
 *    The old code used thumb.x < thumb_ip.x, which only works for an
 *    upright, mirrored front-camera hand. This version instead measures
 *    how far the thumb tip has moved away from the base of the pinky
 *    (folded thumbs stay close to the palm; extended thumbs move away),
 *    which tolerates hand rotation much better. We also now detect thumb
 *    DIRECTION (up vs down) so "GOOD" (thumbs up) and "BAD" (thumbs down)
 *    are correctly told apart -- the old code only had "GOOD".
 *
 * 5. TEMPORAL SMOOTHING (the main fix for "same sign gives different
 *    labels")
 *    A single camera frame can be noisy: a landmark can jitter by a few
 *    pixels and flip a boolean. Rather than trust one frame, this class
 *    keeps a short rolling history of raw per-frame classifications and
 *    returns the MAJORITY vote label across that window, with its average
 *    confidence. This is the standard approach used in production gesture
 *    pipelines and it is what actually stabilizes the output.
 *    -> Call reset() whenever hand tracking is lost (no landmarks) so the
 *       history doesn't leak a stale gesture into the next detection.
 *
 * 6. 22 DISTINCT SIGNS
 *    Every finger-up/down combination maps to at most ONE label (no
 *    duplicate/overlapping conditions like the very first version had),
 *    plus 2 distance/direction-based special cases (OK sign, thumb
 *    direction), for 22 total recognizable signs.
 */
object GestureClassifier {

    data class GestureResult(val label: String, val confidence: Int)

    // MediaPipe hand landmark indices, named for readability.
    private const val WRIST = 0
    private const val THUMB_MCP = 2
    private const val THUMB_TIP = 4
    private const val INDEX_MCP = 5
    private const val INDEX_PIP = 6
    private const val INDEX_TIP = 8
    private const val MIDDLE_MCP = 9
    private const val MIDDLE_PIP = 10
    private const val MIDDLE_TIP = 12
    private const val RING_PIP = 14
    private const val RING_TIP = 16
    private const val PINKY_MCP = 17
    private const val PINKY_PIP = 18
    private const val PINKY_TIP = 20

    // Flip to false once things look good on-device; logs one line per
    // frame at VERBOSE-ish rate so it's easy to compare "what I'm making"
    // vs "what the math thinks", without needing to attach a debugger.
    private const val DEBUG_LOGGING = true
    private const val TAG = "GestureClassifier"

    // How many recent frames to smooth over. Higher = more stable but more
    // lag before a new sign is recognized. 5-7 is a good balance at ~15-30fps.
    private const val HISTORY_SIZE = 6

    private val history = ArrayDeque<GestureResult>(HISTORY_SIZE)

    /** Call this when the hand disappears (no landmarks detected) so a
     * previous gesture doesn't "stick" and bias the next real detection. */
    fun reset() {
        history.clear()
    }

    // Public entry point
    fun classify(landmarks: List<NormalizedLandmark>): GestureResult {
        if (landmarks.size < 21) {
            reset()
            return GestureResult("No Hand", 0)
        }

        val raw = classifyRaw(landmarks)

        history.addLast(raw)
        while (history.size > HISTORY_SIZE) history.removeFirst()

        return smoothedResult()
    }

    /** Classifies a single frame with no temporal smoothing applied. */
    private fun classifyRaw(l: List<NormalizedLandmark>): GestureResult {
        val fs = fingerStates(l)
        val d = keyDistances(l)
        val spread = dist(l[INDEX_TIP], l[MIDDLE_TIP])
        val handSize = dist(l[WRIST], l[MIDDLE_MCP]).coerceAtLeast(0.001f)

        return detect(fs, d, spread, handSize, l)
    }

    /** Majority vote across the recent history window. */
    private fun smoothedResult(): GestureResult {
        val counts = history.groupingBy { it.label }.eachCount()
        val topLabel = counts.maxByOrNull { it.value }!!.key
        val matching = history.filter { it.label == topLabel }
        val avgConfidence = matching.sumOf { it.confidence } / matching.size
        return GestureResult(topLabel, avgConfidence)
    }

    // Finger state helpers

    private data class FingerStates(
        val thumb: Boolean,
        val index: Boolean,
        val middle: Boolean,
        val ring: Boolean,
        val pinky: Boolean
    ) {
        /** 5-char code, e.g. "11111" = all extended, "00000" = fist. */
        fun code(): String = buildString {
            append(if (thumb) '1' else '0')
            append(if (index) '1' else '0')
            append(if (middle) '1' else '0')
            append(if (ring) '1' else '0')
            append(if (pinky) '1' else '0')
        }
    }

    private fun dist(a: NormalizedLandmark, b: NormalizedLandmark): Float {
        val dx = a.x() - b.x(); val dy = a.y() - b.y()
        return sqrt(dx * dx + dy * dy)
    }

    private fun fingerStates(l: List<NormalizedLandmark>): FingerStates {
        val handSize = dist(l[WRIST], l[MIDDLE_MCP]).coerceAtLeast(0.001f)
        val margin = handSize * 0.05f // hysteresis buffer, ~5% of hand size

        fun tipExtended(tip: Int, pip: Int): Boolean =
            dist(l[WRIST], l[tip]) > dist(l[WRIST], l[pip]) + margin

        val indexUp = tipExtended(INDEX_TIP, INDEX_PIP)
        val middleUp = tipExtended(MIDDLE_TIP, MIDDLE_PIP)
        val ringUp = tipExtended(RING_TIP, RING_PIP)
        val pinkyUp = tipExtended(PINKY_TIP, PINKY_PIP)

        // Thumb: measured two ways and OR'd together, since a single
        // distance reference was unreliable for natural open-hand poses:
        //  (a) distance from thumb tip to the INDEX knuckle -- a folded
        //      thumb curls in close to this point; an extended thumb
        //      (sideways or up) moves clearly away from it.
        //  (b) distance from thumb tip to wrist, vs thumb's own base
        //      joint to wrist -- same pattern used for the other 4 fingers.
        // Using OR biases toward "extended" so a genuinely open hand
        // reliably reads as HI instead of missing the thumb bit.
        val thumbAwayFromIndex =
            dist(l[THUMB_TIP], l[INDEX_MCP]) > handSize * 0.5f
        val thumbAwayFromWrist =
            dist(l[WRIST], l[THUMB_TIP]) > dist(l[WRIST], l[THUMB_MCP]) + margin
        val thumbUp = thumbAwayFromIndex || thumbAwayFromWrist

        if (DEBUG_LOGGING) {
            Log.d(
                TAG,
                "thumb=$thumbUp(idxDist=${dist(l[THUMB_TIP], l[INDEX_MCP])}, " +
                        "thr=${handSize * 0.5f}) index=$indexUp middle=$middleUp " +
                        "ring=$ringUp pinky=$pinkyUp handSize=$handSize"
            )
        }

        return FingerStates(thumbUp, indexUp, middleUp, ringUp, pinkyUp)
    }

    private data class KeyDistances(
        val thumbIndexTip: Float
    )

    private fun keyDistances(l: List<NormalizedLandmark>) = KeyDistances(
        thumbIndexTip = dist(l[THUMB_TIP], l[INDEX_TIP])
    )

    // Lookup table: finger-code -> (label, confidence)
    // Each code appears exactly once; unmapped codes fall back to UNKNOWN.

    private val CODE_TABLE: Map<String, Pair<String, Int>> = mapOf(
        "00000" to ("YES" to 95),            // fist
        "11111" to ("HI" to 95),             // open palm, all fingers out
        "01000" to ("YOU" to 90),            // index only (pointing)
        "00001" to ("ME" to 85),             // pinky only
        "00010" to ("WAIT" to 78),           // ring only
        "00011" to ("BYE" to 82),            // ring + pinky
        "00100" to ("STOP" to 85),           // middle only
        "00110" to ("SORRY" to 80),          // middle + ring
        "00111" to ("THREE" to 84),          // middle + ring + pinky
        "01001" to ("ROCK ON" to 85),        // index + pinky
        "01100" to ("PEACE" to 90),          // index + middle (V sign)
        "01110" to ("THANK YOU" to 88),      // index + middle + ring
        "01111" to ("FRIEND" to 88),         // index+middle+ring+pinky, no thumb
        "10001" to ("CALL ME" to 90),        // thumb + pinky (shaka)
        "10011" to ("CHILL" to 82),          // thumb + ring + pinky
        "10111" to ("FOUR" to 85),           // thumb+middle+ring+pinky, no index
        "11000" to ("LOOK" to 87),           // thumb + index (L shape)
        "11001" to ("I LOVE YOU" to 93),     // thumb + index + pinky (ASL ILY)
        "11011" to ("SUPERHERO" to 78),      // thumb+index+ring+pinky, no middle
        "11100" to ("two" to 84),          // thumb + index + middle
        "11110" to ("three" to 88)            // thumb+index+middle+ring, no pinky
        // "10000" is handled separately below (GOOD vs BAD by thumb direction)
    )

    // Main detection

    private fun detect(
        fs: FingerStates,
        d: KeyDistances,
        spread: Float,
        handSize: Float,
        l: List<NormalizedLandmark>
    ): GestureResult {

        // Distance-based special case: OK sign (thumb tip touching index
        // tip, other three fingers extended). Checked first since it can't
        // be expressed as a plain finger-code.
        if (d.thumbIndexTip < handSize * 0.35f && fs.middle && fs.ring && fs.pinky) {
            return GestureResult("OK", 92)
        }

        // Thumb-only shape: disambiguate GOOD (thumbs up) vs BAD (thumbs
        // down) using thumb tip position relative to the wrist.
        if (fs.code() == "10000") {
            val thumbAboveWrist = l[THUMB_TIP].y() < l[WRIST].y() - handSize * 0.2f
            val thumbBelowWrist = l[THUMB_TIP].y() > l[WRIST].y() + handSize * 0.2f
            return when {
                thumbAboveWrist -> GestureResult("GOOD", 92)
                thumbBelowWrist -> GestureResult("BAD", 90)
                else -> GestureResult("GOOD", 75) // ambiguous, default to GOOD
            }
        }

        // Peace/V sign confidence bump if fingers are clearly spread apart.
        if (fs.code() == "01100" && spread > handSize * 0.3f) {
            return GestureResult("PEACE", 93)
        }

        val (label, conf) = CODE_TABLE[fs.code()] ?: ("UNKNOWN" to 40)
        return GestureResult(label, conf)
    }
}