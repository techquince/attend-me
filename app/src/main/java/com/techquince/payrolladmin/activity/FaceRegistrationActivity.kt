package com.techquince.payrolladmin.activity

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.techquince.payrolladmin.databinding.ActivityFaceRegistrationBinding
import com.techquince.payrolladmin.viewmodel.FaceRegistrationViewModel
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.hypot

class FaceRegistrationActivity : BaseActivity() {

    private lateinit var binding: ActivityFaceRegistrationBinding
    private val viewModel: FaceRegistrationViewModel by viewModels()
    private lateinit var cameraExecutor: ExecutorService
    private var cameraProvider: ProcessCameraProvider? = null

    private var completedZones = emptySet<String>()
    private var isVerificationComplete = false
    private var savedTemplateResult = ""

    private var straightHoldStartMs = 0L
    private var leftHoldStartMs = 0L
    private var rightHoldStartMs = 0L

    private val straightHoldRequiredMs = 200L
    private val sideTurnHoldRequiredMs = 160L

    private var sawEyesOpenBeforeBlink = false
    private var sawEyesClosedDuringBlink = false
    private var lastGuidanceText = ""

    private val faceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.24f)
            .build()
        FaceDetection.getClient(options)
    }

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startFrontCamera()
            } else {
                Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show()
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFaceRegistrationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("DEPRECATION")
        window.statusBarColor = Color.WHITE
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = true

        cameraExecutor = Executors.newSingleThreadExecutor()

        val empId = intent.getStringExtra("TARGET_EMP_ID").orEmpty()
        val empName = intent.getStringExtra("TARGET_EMP_NAME").orEmpty()
        viewModel.targetEmployeeId = empId

        if (empName.isNotEmpty()) {
            binding.tvHeaderTitle.text = "Face Scan • $empName"
        }

        binding.btnContinue.setOnClickListener {
            val resultIntent = Intent().apply {
                putExtra("ENCODED_FACE_TEMPLATE", savedTemplateResult)
                putExtra("FACE_STATUS", "APPROVED")
            }
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }
        binding.btnBack.setOnClickListener { finish() }

        observeViewModel()
        checkAndRequestCameraPermission()
    }

    private fun observeViewModel() {
        viewModel.capturedZoneMap.observe(this) { zoneMap ->
            completedZones = zoneMap.keys
            binding.faceOverlay.setProgress(
                completedZones.size / FaceRegistrationViewModel.REQUIRED_SAMPLES.toFloat()
            )
        }

        viewModel.registrationSavedEvent.observe(this) { encodedTemplate ->
            if (!encodedTemplate.isNullOrEmpty() && !isVerificationComplete) {
                isVerificationComplete = true
                savedTemplateResult = encodedTemplate

                val frozenBitmap = binding.previewView.bitmap
                if (frozenBitmap != null) {
                    binding.ivFrozenFace.setImageBitmap(frozenBitmap)
                    binding.ivFrozenFace.visibility = View.VISIBLE
                }

                cameraProvider?.unbindAll()

                binding.faceOverlay.setCompleted(true)
                binding.tvFaceGuidance.visibility = View.GONE
                binding.tvVerifiedTitle.visibility = View.VISIBLE
                binding.btnContinue.visibility = View.VISIBLE
                binding.btnContinue.bringToFront()

                Toast.makeText(this, "Face saved to local database", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkAndRequestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startFrontCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startFrontCamera() {
        if (isVerificationComplete) return

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            if (isVerificationComplete) return@addListener

            cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        processImageProxy(imageProxy)
                    }
                }

            cameraProvider?.unbindAll()
            cameraProvider?.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                imageAnalyzer
            )
        }, ContextCompat.getMainExecutor(this))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        if (isVerificationComplete) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val rotation = imageProxy.imageInfo.rotationDegrees
        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        faceDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                if (!isVerificationComplete) {
                    evaluateFaces(faces, inputImage.width, inputImage.height, imageProxy, rotation)
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun evaluateFaces(
        faces: List<Face>,
        imgWidth: Int,
        imgHeight: Int,
        imageProxy: ImageProxy,
        rotationDegrees: Int
    ) {
        if (completedZones.size >= FaceRegistrationViewModel.REQUIRED_SAMPLES || isVerificationComplete) return

        if (faces.isEmpty()) {
            resetHoldTimers()
            setOverlayAligned(false)
            updateGuidance("Position face inside the circle")
            return
        }

        if (faces.size > 1) {
            resetHoldTimers()
            setOverlayAligned(false)
            updateGuidance("Only one face allowed in frame")
            return
        }

        val face = faces[0]
        val box = face.boundingBox
        val faceCenterX = box.centerX().toFloat() / imgWidth.toFloat()
        val faceCenterY = box.centerY().toFloat() / imgHeight.toFloat()
        val faceWidthRatio = box.width().toFloat() / imgWidth.toFloat()

        if (faceCenterX !in 0.18f..0.82f || faceCenterY !in 0.16f..0.84f ||
            faceWidthRatio !in 0.22f..0.85f
        ) {
            resetHoldTimers()
            setOverlayAligned(false)
            updateGuidance("Center face properly inside the circle")
            return
        }

        val leftEyeOpen = face.leftEyeOpenProbability ?: -1f
        val rightEyeOpen = face.rightEyeOpenProbability ?: -1f
        if (leftEyeOpen < 0f || rightEyeOpen < 0f) {
            resetHoldTimers()
            setOverlayAligned(false)
            updateGuidance("Ensure clear lighting on face")
            return
        }

        if (isCenterFaceOccludedByPixels(face, imageProxy, rotationDegrees)) {
            resetHoldTimers()
            setOverlayAligned(false)
            updateGuidance("Keep face uncovered — remove hand or mask")
            return
        }

        val vector = buildStrictFaceVector(face)
        if (vector == null) {
            resetHoldTimers()
            setOverlayAligned(false)
            updateGuidance("Keep full face clearly visible")
            return
        }

        val avgEyeOpen = (leftEyeOpen + rightEyeOpen) / 2f
        val areEyesOpen = leftEyeOpen > 0.50f && rightEyeOpen > 0.50f

        setOverlayAligned(true)

        val yaw = face.headEulerAngleY
        val pitch = face.headEulerAngleX
        val now = System.currentTimeMillis()

        // 1. STRAIGHT
        if ("STRAIGHT" !in completedZones) {
            updateGuidance("Step 1/4: Look straight at the camera")
            if (areEyesOpen && yaw in -8f..8f && pitch in -22f..22f) {
                if (straightHoldStartMs == 0L) straightHoldStartMs = now
                if (now - straightHoldStartMs >= straightHoldRequiredMs) {
                    straightHoldStartMs = 0L
                    captureZoneOnUi("STRAIGHT", vector)
                }
            } else {
                straightHoldStartMs = 0L
            }
            return
        }

        // 2. LEFT
        if ("LEFT" !in completedZones) {
            updateGuidance("Step 2/4: Straight done! Turn head slightly LEFT")
            if (areEyesOpen && yaw in 7f..30f) {
                if (leftHoldStartMs == 0L) leftHoldStartMs = now
                if (now - leftHoldStartMs >= sideTurnHoldRequiredMs) {
                    leftHoldStartMs = 0L
                    captureZoneOnUi("LEFT", vector)
                }
            } else {
                leftHoldStartMs = 0L
            }
            return
        }

        // 3. RIGHT
        if ("RIGHT" !in completedZones) {
            updateGuidance("Step 3/4: Left done! Turn head slightly RIGHT")
            if (areEyesOpen && yaw in -30f..-7f) {
                if (rightHoldStartMs == 0L) rightHoldStartMs = now
                if (now - rightHoldStartMs >= sideTurnHoldRequiredMs) {
                    rightHoldStartMs = 0L
                    captureZoneOnUi("RIGHT", vector)
                }
            } else {
                rightHoldStartMs = 0L
            }
            return
        }

        // 4. BLINK
        if ("BLINK" !in completedZones) {
            updateGuidance("Step 4/4: Right done! Blink your eyes now")
            if (areEyesOpen) {
                if (sawEyesOpenBeforeBlink && sawEyesClosedDuringBlink) {
                    sawEyesOpenBeforeBlink = false
                    sawEyesClosedDuringBlink = false
                    captureZoneOnUi("BLINK", vector)
                    return
                }
                sawEyesOpenBeforeBlink = true
            } else if (sawEyesOpenBeforeBlink && avgEyeOpen < 0.42f) {
                sawEyesClosedDuringBlink = true
            }
        }
    }

    private fun updateGuidance(message: String) {
        if (lastGuidanceText == message) return
        lastGuidanceText = message
        runOnUiThread {
            if (!isVerificationComplete) {
                binding.tvFaceGuidance.text = message
            }
        }
    }

    private fun isCenterFaceOccludedByPixels(
        face: Face,
        imageProxy: ImageProxy,
        rotationDegrees: Int
    ): Boolean {
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return true
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return true
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return true
        val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position ?: return true

        val yPlane = imageProxy.planes.firstOrNull() ?: return true
        val buffer = yPlane.buffer
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride
        val rawW = imageProxy.width
        val rawH = imageProxy.height

        fun sampleLuma(uprightX: Float, uprightY: Float): Int? {
            val ux = uprightX.toInt()
            val uy = uprightY.toInt()
            val (rx, ry) = when (rotationDegrees) {
                90 -> uy to (rawH - 1 - ux)
                270 -> (rawW - 1 - uy) to ux
                180 -> (rawW - 1 - ux) to (rawH - 1 - uy)
                else -> ux to uy
            }
            if (rx !in 0 until rawW || ry !in 0 until rawH) return null
            val idx = ry * rowStride + rx * pixelStride
            if (idx < 0 || idx >= buffer.limit()) return null
            return buffer.get(idx).toInt() and 0xFF
        }

        val bridgeX = (leftEye.x + rightEye.x) / 2f
        val bridgeY = (leftEye.y + rightEye.y) / 2f
        val bridgeLuma = sampleLuma(bridgeX, bridgeY) ?: return false
        val noseLuma = sampleLuma(nose.x, nose.y) ?: return false
        val mouthLuma = sampleLuma(mouthBottom.x, mouthBottom.y) ?: return false

        val maxDiff = maxOf(
            abs(bridgeLuma - noseLuma),
            abs(noseLuma - mouthLuma),
            abs(bridgeLuma - mouthLuma)
        )

        return maxDiff < 10
    }

    private fun buildStrictFaceVector(face: Face): String? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return null
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position ?: return null
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position ?: return null
        val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position ?: return null
        val leftCheek = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position ?: return null
        val rightCheek = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position ?: return null

        val noseBridge = face.getContour(FaceContour.NOSE_BRIDGE)?.points ?: return null
        val noseBottom = face.getContour(FaceContour.NOSE_BOTTOM)?.points ?: return null
        val upperLip = face.getContour(FaceContour.UPPER_LIP_TOP)?.points ?: return null
        val lowerLip = face.getContour(FaceContour.LOWER_LIP_BOTTOM)?.points ?: return null
        val faceOval = face.getContour(FaceContour.FACE)?.points ?: return null
        val leftBrow = face.getContour(FaceContour.LEFT_EYEBROW_TOP)?.points ?: return null
        val rightBrow = face.getContour(FaceContour.RIGHT_EYEBROW_TOP)?.points ?: return null

        if (noseBridge.size < 2 || noseBottom.size < 3 || upperLip.size < 5 ||
            lowerLip.size < 5 || faceOval.size < 20 || leftBrow.isEmpty() || rightBrow.isEmpty()
        ) {
            return null
        }

        val box = face.boundingBox
        val points = listOf(leftEye, rightEye, nose, mouthLeft, mouthRight, mouthBottom, leftCheek, rightCheek)
        if (points.any { it.x < box.left || it.x > box.right || it.y < box.top || it.y > box.bottom }) {
            return null
        }

        val avgEyeY = (leftEye.y + rightEye.y) / 2f
        val avgMouthY = (mouthLeft.y + mouthRight.y) / 2f
        val lipTopY = upperLip.minOf { it.y }
        if (!(avgEyeY < nose.y && nose.y < lipTopY && lipTopY < avgMouthY && avgMouthY <= mouthBottom.y)) {
            return null
        }

        val eyeDist = hypot((rightEye.x - leftEye.x).toDouble(), (rightEye.y - leftEye.y).toDouble()).coerceAtLeast(1.0)
        val noseToLipRatio = abs(lipTopY - nose.y).toDouble() / eyeDist
        if (noseToLipRatio !in 0.14..0.52) return null

        val r1 = hypot((nose.x - leftEye.x).toDouble(), (nose.y - leftEye.y).toDouble()) / eyeDist
        val r2 = hypot((nose.x - rightEye.x).toDouble(), (nose.y - rightEye.y).toDouble()) / eyeDist
        val r3 = hypot((mouthRight.x - mouthLeft.x).toDouble(), (mouthRight.y - mouthLeft.y).toDouble()) / eyeDist
        val r4 = hypot((rightCheek.x - leftCheek.x).toDouble(), (rightCheek.y - leftCheek.y).toDouble()) / eyeDist
        val r5 = abs(nose.y - avgEyeY).toDouble() / eyeDist
        val r6 = abs(mouthBottom.y - nose.y).toDouble() / eyeDist
        val chinY = faceOval.maxOf { it.y }
        val r7 = abs(chinY - mouthBottom.y).toDouble() / eyeDist
        val noseWidth = abs(noseBottom.last().x - noseBottom.first().x).toDouble()
        val r8 = noseWidth / eyeDist
        val lipThickness = abs(lowerLip.maxOf { it.y } - lipTopY).toDouble()
        val r9 = lipThickness / eyeDist
        val avgBrowY = (leftBrow.map { it.y }.average() + rightBrow.map { it.y }.average()) / 2.0
        val r10 = abs(avgEyeY - avgBrowY) / eyeDist
        val faceWidth = abs(faceOval.maxOf { it.x } - faceOval.minOf { it.x }).toDouble()
        val r11 = faceWidth / eyeDist
        val r12 = hypot((mouthLeft.x - leftEye.x).toDouble(), (mouthLeft.y - leftEye.y).toDouble()) / eyeDist

        return String.format(
            Locale.US,
            "%.4f:%.4f:%.4f:%.4f:%.4f:%.4f:%.4f:%.4f:%.4f:%.4f:%.4f:%.4f",
            r1, r2, r3, r4, r5, r6, r7, r8, r9, r10, r11, r12
        )
    }

    private fun resetHoldTimers() {
        straightHoldStartMs = 0L
        leftHoldStartMs = 0L
        rightHoldStartMs = 0L
    }

    private fun captureZoneOnUi(zone: String, vector: String) {
        runOnUiThread {
            viewModel.addCapturedZone(zone, vector)
        }
    }

    private fun setOverlayAligned(aligned: Boolean) {
        runOnUiThread {
            binding.faceOverlay.setAligned(aligned)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraProvider?.unbindAll()
        cameraExecutor.shutdown()
        faceDetector.close()
    }

    override fun onResume() {
        super.onResume()
        if (!isVerificationComplete && ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startFrontCamera()
        }
    }
}