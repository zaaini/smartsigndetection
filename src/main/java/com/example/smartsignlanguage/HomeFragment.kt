package com.example.smartsignlanguage

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.smartsignlanguage.databinding.FragmentHomeBinding
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.gesturerecognizer.GestureRecognizer
import com.google.mediapipe.tasks.vision.gesturerecognizer.GestureRecognizerResult
import java.util.LinkedList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var gestureRecognizer: GestureRecognizer

    // Stability tracking
    private var lastGesture = ""
    private var stableCount = 0
    private val STABLE_THRESHOLD = 3 // frames before confirming gesture

    // Gesture history (max 6 recent gestures)
    private val gestureHistory = LinkedList<String>()
    private val MAX_HISTORY = 6

    // Emoji map for known MediaPipe gestures + ASL letters
    private val gestureEmojiMap = mapOf(
        "Thumb_Up" to "👍",
        "Thumb_Down" to "👎",
        "Open_Palm" to "✋",
        "Closed_Fist" to "✊",
        "Victory" to "✌️",
        "ILoveYou" to "🤟",
        "Pointing_Up" to "☝️",
        "None" to "❓",
        // ASL letters (if your model supports them)
        "A" to "🅰️", "B" to "🅱️", "C" to "©️",
        "D" to "D", "E" to "E", "F" to "F",
        "G" to "G", "H" to "H", "I" to "ℹ️",
        "K" to "K", "L" to "L", "M" to "M",
        "N" to "N", "O" to "🅾️", "P" to "P",
        "Q" to "Q", "R" to "R", "S" to "S",
        "T" to "T", "U" to "U", "V" to "V",
        "W" to "W", "X" to "X", "Y" to "Y"
    )

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera()
            else binding.txtGesture.text = "❌ Camera Permission Denied"
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
       binding.btnStartCamera.setOnClickListener {
           binding.viewStarts.visibility = View.GONE
           binding.ViewMainFunc.visibility = View.VISIBLE
       }
        cameraExecutor = Executors.newSingleThreadExecutor()
        setupGestureRecognizer()
        checkCameraPermission()
        initUI()
    }

    private fun initUI() {
        binding.txtGesture.text = "Show Hand Gesture"
        binding.txtEmoji.text = "🖐"
        binding.txtConfidence.text = ""
        binding.txtHistory.text = "History: —"
        binding.progressConfidence.progress = 0
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun setupGestureRecognizer() {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath("model/gesture_recognizer.task")
                .build()

            val options = GestureRecognizer.GestureRecognizerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE)
                .setMinHandDetectionConfidence(0.5f)
                .setMinHandPresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setNumHands(1)
                .build()

            gestureRecognizer = GestureRecognizer.createFromOptions(requireContext(), options)
        } catch (e: Exception) {
            e.printStackTrace()
            activity?.runOnUiThread {
                binding.txtGesture.text = "⚠️ Model load failed: ${e.message}"
            }
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(binding.previewView.surfaceProvider)

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()

            imageAnalyzer.setAnalyzer(cameraExecutor) { imageProxy ->
                recognizeGesture(imageProxy)
            }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    imageAnalyzer
                )
                binding.txtGesture.text = "Show Hand Gesture"
            } catch (e: Exception) {
                e.printStackTrace()
                binding.txtGesture.text = "❌ Camera Error: ${e.message}"
            }

        }, ContextCompat.getMainExecutor(requireContext()))
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun recognizeGesture(imageProxy: ImageProxy) {
        try {
            val bitmap = imageProxy.toBitmap() ?: return

            val rotatedBitmap = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees)
            val mpImage = BitmapImageBuilder(rotatedBitmap).build()
            val result = gestureRecognizer.recognize(mpImage)

            activity?.runOnUiThread {
                handleGestureResult(result)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            imageProxy.close()
        }
    }

    private fun handleGestureResult(result: GestureRecognizerResult) {
        if (!isAdded || _binding == null) return

        if (result.gestures().isNotEmpty() && result.gestures()[0].isNotEmpty()) {

            val gesture = result.gestures()[0][0]
            val gestureName = gesture.categoryName()
            val score = (gesture.score() * 100).toInt()

            // Stability filter — only update UI when same gesture held for N frames
            if (gestureName == lastGesture) {
                stableCount++
            } else {
                stableCount = 0
                lastGesture = gestureName
            }

            if (stableCount >= STABLE_THRESHOLD) {
                val emoji = gestureEmojiMap[gestureName] ?: "🤚"

                // Add to history only on new stable gesture
                if (gestureHistory.isEmpty() || gestureHistory.first != gestureName) {
                    gestureHistory.addFirst("$emoji $gestureName")
                    if (gestureHistory.size > MAX_HISTORY) gestureHistory.removeLast()
                }

                // Update gesture name + confidence
                binding.txtGesture.text = gestureName
                binding.txtEmoji.text = emoji
                binding.txtConfidence.text = "$score%"
                binding.progressConfidence.progress = score

                // Animate emoji on new detection
                if (stableCount == STABLE_THRESHOLD) {
                    animateEmoji()
                }

                // Color confidence bar based on score
                val color = when {
                    score >= 80 -> android.graphics.Color.parseColor("#00E676") // green
                    score >= 60 -> android.graphics.Color.parseColor("#FFEB3B") // yellow
                    else -> android.graphics.Color.parseColor("#FF5252") // red
                }
                binding.progressConfidence.progressTintList =
                    android.content.res.ColorStateList.valueOf(color)

                // Update history display
                binding.txtHistory.text = "History:\n" +
                        gestureHistory.joinToString("  →  ")
            }

        } else {
            // No hand detected
            stableCount = 0
            lastGesture = ""
            binding.txtGesture.text = "No Gesture"
            binding.txtEmoji.text = "🖐"
            binding.txtConfidence.text = ""
            binding.progressConfidence.progress = 0
        }
    }

    private fun animateEmoji() {
        binding.txtEmoji.animate()
            .scaleX(1.4f).scaleY(1.4f).setDuration(150)
            .withEndAction {
                binding.txtEmoji.animate()
                    .scaleX(1f).scaleY(1f).setDuration(150).start()
            }.start()
    }

    private fun rotateBitmap(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
        val matrix = android.graphics.Matrix()
        matrix.postRotate(rotationDegrees.toFloat())
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        cameraExecutor.shutdown()
        if (::gestureRecognizer.isInitialized) gestureRecognizer.close()
    }
}