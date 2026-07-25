package com.example.smartsignlanguage

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.os.Bundle
import android.util.Log
import android.view.*
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.smartsignlanguage.databinding.FragmentSignDectectBinding
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.io.ByteArrayOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class SignDectectFragment : Fragment() {

    private var _binding: FragmentSignDectectBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SignDetectViewModel by viewModels()

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var handLandmarker: HandLandmarker

    private var lastImageWidth = 480
    private var lastImageHeight = 640

    // ── Lifecycle ─────────────────────────────────────────────────────────

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSignDectectBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnStart.setOnClickListener {
            binding.viewtostart.visibility = View.GONE
            binding.Mainfuncation.visibility = View.VISIBLE
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
        setupHandLandmarker()
        observeViewModel()
        setupUiControls()

        if (allPermissionsGranted()) startCamera()
        else requestPermissions(arrayOf(Manifest.permission.CAMERA), REQUEST_CODE_PERMISSIONS)
    }

    // ── Hand landmarker setup ─────────────────────────────────────────────

    private fun setupHandLandmarker() {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("model/hand_landmarker.task")
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.IMAGE)
            .setNumHands(1)
            .setMinHandDetectionConfidence(0.55f)
            .setMinHandPresenceConfidence(0.55f)
            .setMinTrackingConfidence(0.55f)
            .build()

        handLandmarker = HandLandmarker.createFromOptions(requireContext(), options)
    }

    // ── Camera setup ──────────────────────────────────────────────────────

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
                .also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setTargetResolution(android.util.Size(640, 480))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build()
                .also { analyzer ->
                    analyzer.setAnalyzer(cameraExecutor) { imageProxy ->
                        lastImageWidth = imageProxy.width
                        lastImageHeight = imageProxy.height
                        val bitmap = imageProxy.toBitmap()
                        val mpImage = BitmapImageBuilder(bitmap).build()
                        val result = handLandmarker.detect(mpImage)
                        viewModel.processHandResult(result)
                        imageProxy.close()
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    imageAnalyzer
                )
            } catch (e: Exception) {
                Log.e(TAG, "Camera binding failed", e)
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    // ── Observe ViewModel ─────────────────────────────────────────────────

    private fun observeViewModel() {
        // Hand skeleton overlay (every frame)
        viewModel.handResult.observe(viewLifecycleOwner) { result ->
            if (result != null && result.landmarks().isNotEmpty()) {
                binding.handOverlay.setResults(result, lastImageHeight, lastImageWidth)
            } else {
                binding.handOverlay.clear()
            }
        }

        // Stable gesture (only on confirmed change)
        viewModel.gestureResult.observe(viewLifecycleOwner) { gesture ->
            updateGestureUI(gesture)
        }
    }

    // ── Gesture UI update with animations ─────────────────────────────────

    private fun updateGestureUI(gesture: GestureClassifier.GestureResult) {
        val label = gesture.label
        val conf = gesture.confidence

        // Confidence bar
        binding.progressConfidence.progress = conf

        // Confidence text
        binding.txtConfidence.text = "Confidence: $conf%"

        // Sign label with fade + scale animation
        animateTextChange(label)

        // Status dot color
        val dotColor = when {
            conf >= 85 -> android.graphics.Color.parseColor("#00FFCC")
            conf >= 60 -> android.graphics.Color.parseColor("#FFAA00")
            else -> android.graphics.Color.parseColor("#FF4444")
        }
        binding.statusDot.setColorFilter(dotColor)
    }

    private fun animateTextChange(newText: String) {
        val view = binding.txtGesture

        // Fade + shrink out
        val fadeOut = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, "alpha", 1f, 0f).setDuration(100),
                ObjectAnimator.ofFloat(view, "scaleX", 1f, 0.85f).setDuration(100),
                ObjectAnimator.ofFloat(view, "scaleY", 1f, 0.85f).setDuration(100)
            )
        }
        // Fade + bounce in
        val fadeIn = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, "alpha", 0f, 1f).apply {
                    duration = 250
                    interpolator = AccelerateDecelerateInterpolator()
                },
                ObjectAnimator.ofFloat(view, "scaleX", 0.85f, 1f).apply {
                    duration = 250
                    interpolator = OvershootInterpolator(1.5f)
                },
                ObjectAnimator.ofFloat(view, "scaleY", 0.85f, 1f).apply {
                    duration = 250
                    interpolator = OvershootInterpolator(1.5f)
                }
            )
        }

        fadeOut.start()
        view.postDelayed({
            view.text = newText
            fadeIn.start()
        }, 110)
    }

    // ── UI Controls ───────────────────────────────────────────────────────

    private fun setupUiControls() {
        binding.btnToggleTts.setOnClickListener {
            viewModel.ttsEnabled = !viewModel.ttsEnabled
            val icon = if (viewModel.ttsEnabled)
                R.drawable.ic_volume_on else R.drawable.ic_volume_off
            binding.btnToggleTts.setImageResource(icon)
        }
    }

    // ── Permissions ───────────────────────────────────────────────────────

    private fun allPermissionsGranted() =
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        if (requestCode == REQUEST_CODE_PERMISSIONS &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        }
    }

    // ── Bitmap conversion ─────────────────────────────────────────────────

    private fun ImageProxy.toBitmap(): Bitmap {
        val yBuffer = planes[0].buffer
        val uBuffer = planes[1].buffer
        val vBuffer = planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, width, height), 90, out)
        val bytes = out.toByteArray()

        var bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        val matrix = Matrix().apply { postRotate(imageInfo.rotationDegrees.toFloat()) }
        bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        return bmp
    }

    // ── Cleanup ───────────────────────────────────────────────────────────

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        cameraExecutor.shutdown()
    }

    companion object {
        private const val TAG = "SignDetectFragment"
        private const val REQUEST_CODE_PERMISSIONS = 101
    }
}