package com.example.smartsignlanguage

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlin.math.min

class HandOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var results: HandLandmarkerResult? = null
    private var imageWidth: Int = 1
    private var imageHeight: Int = 1
    private var scaleFactor: Float = 1f

    // ── Neon glow paint for bones ──────────────────────────────────────────
    private val boneGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 18f
        color = Color.argb(60, 0, 255, 200)   // wide, faint cyan halo
    }

    private val bonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 5f
        color = Color.argb(230, 0, 255, 200)  // bright cyan core
    }

    // ── Landmark dot paints ────────────────────────────────────────────────
    private val landmarkGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(80, 180, 255, 255)
    }

    private val landmarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }

    // Fingertip accent
    private val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(255, 80, 255, 200)
    }

    private val tipGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(100, 0, 255, 180)
    }

    // ── Finger connection map ──────────────────────────────────────────────
    companion object {
        private val HAND_CONNECTIONS = listOf(
            // Wrist → palm base
            0 to 1, 0 to 5, 0 to 9, 0 to 13, 0 to 17,
            // Palm
            1 to 2, 2 to 3, 3 to 4,          // thumb
            5 to 6, 6 to 7, 7 to 8,           // index
            9 to 10, 10 to 11, 11 to 12,       // middle
            13 to 14, 14 to 15, 15 to 16,      // ring
            17 to 18, 18 to 19, 19 to 20,      // pinky
            // Knuckle bar
            5 to 9, 9 to 13, 13 to 17
        )
        private val FINGERTIPS = setOf(4, 8, 12, 16, 20)
    }

    // ── Public API ─────────────────────────────────────────────────────────
    fun setResults(
        handLandmarkerResult: HandLandmarkerResult,
        imageHeight: Int,
        imageWidth: Int
    ) {
        results = handLandmarkerResult
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        scaleFactor = min(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
        invalidate()
    }

    fun clear() {
        results = null
        invalidate()
    }

    // ── Draw ───────────────────────────────────────────────────────────────
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val result = results ?: return
        if (result.landmarks().isEmpty()) return

        // Centre the overlay if aspect ratio doesn't match
        val offsetX = (width - imageWidth * scaleFactor) / 2f
        val offsetY = (height - imageHeight * scaleFactor) / 2f

        for (hand in result.landmarks()) {

            // ── Bones ──────────────────────────────────────────────────────
            for ((start, end) in HAND_CONNECTIONS) {
                val s = hand[start]
                val e = hand[end]
                val sx = mirrorX(s.x()) * imageWidth * scaleFactor + offsetX
                val sy = s.y() * imageHeight * scaleFactor + offsetY
                val ex = mirrorX(e.x()) * imageWidth * scaleFactor + offsetX
                val ey = e.y() * imageHeight * scaleFactor + offsetY

                canvas.drawLine(sx, sy, ex, ey, boneGlowPaint)
                canvas.drawLine(sx, sy, ex, ey, bonePaint)
            }

            // ── Landmarks ─────────────────────────────────────────────────
            for ((idx, lm) in hand.withIndex()) {
                val cx = mirrorX(lm.x()) * imageWidth * scaleFactor + offsetX
                val cy = lm.y() * imageHeight * scaleFactor + offsetY

                if (idx in FINGERTIPS) {
                    canvas.drawCircle(cx, cy, 18f, tipGlowPaint)
                    canvas.drawCircle(cx, cy, 8f, tipPaint)
                } else {
                    canvas.drawCircle(cx, cy, 12f, landmarkGlowPaint)
                    canvas.drawCircle(cx, cy, 5f, landmarkPaint)
                }
            }
        }
    }

    // Front camera mirrors X — flip back for natural display
    private fun mirrorX(x: Float): Float = 1f - x
}