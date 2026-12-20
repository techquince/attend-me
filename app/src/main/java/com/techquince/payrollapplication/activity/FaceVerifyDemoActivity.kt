package com.techquince.payrollapplication.activity

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.database.AppDatabase
import com.techquince.payrollapplication.database.FaceRegistrationEntity
import com.techquince.payrollapplication.databinding.ActivityFaceVerifyDemoBinding
import com.techquince.payrollapplication.utils.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.hypot

class FaceVerifyDemoActivity : BaseActivity() {

    private lateinit var binding: ActivityFaceVerifyDemoBinding
    private lateinit var prefManager: PreferenceManager
    private lateinit var cameraExecutor: ExecutorService
    private var cameraProvider: ProcessCameraProvider? = null

    private var savedRegistration: FaceRegistrationEntity? = null
    private var isCheckCompleted = false
    private var holdStartMs = 0L

    private val faceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.24f)
            .build()
        FaceDetection.getClient(options)
    }

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startFrontCamera() else finish()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFaceVerifyDemoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = android.graphics.Color.WHITE
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = true

        prefManager = PreferenceManager(this)
        cameraExecutor = Executors.newSingleThreadExecutor()

        binding.btnBack.setOnClickListener { finish() }
        binding.btnRetryTest.setOnClickListener { resetDemoForRetry() }

        loadRegisteredRecordFromDb()
    }

    private fun loadRegisteredRecordFromDb() {
        val empId = prefManager.getEmployeeId()
        lifecycleScope.launch(Dispatchers.IO) {
            val reg = AppDatabase.getInstance(this@FaceVerifyDemoActivity)
                .attendanceDao()
                .getFaceRegistration(empId)

            withContext(Dispatchers.Main) {
                if (reg == null || reg.deletedAt != 0L) {
                    Toast.makeText(
                        this@FaceVerifyDemoActivity,
                        "No registered face found. Please register first.",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                } else {
                    savedRegistration = reg
                    checkPermissionAndStart()
                }
            }
        }
    }

    private fun resetDemoForRetry() {
        isCheckCompleted = false
        holdStartMs = 0L
        binding.ivFrozenFace.visibility = View.GONE
        binding.tvMatchResult.visibility = View.GONE
        binding.btnRetryTest.visibility = View.GONE
        binding.tvGuidePrompt.visibility = View.VISIBLE
        binding.faceOverlay.setCompleted(false)
        binding.faceOverlay.setProgress(0f)
        startFrontCamera()
    }

    private fun checkPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startFrontCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startFrontCamera() {
        if (isCheckCompleted) return
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            if (isCheckCompleted) return@addListener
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
            cameraProvider?.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview, imageAnalyzer)
        }, ContextCompat.getMainExecutor(this))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        if (isCheckCompleted) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image ?: run {
            imageProxy.close()
            return
        }
        val rotation = imageProxy.imageInfo.rotationDegrees
        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        faceDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                if (!isCheckCompleted) evaluateLiveFace(faces, inputImage.width, inputImage.height, imageProxy, rotation)
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    private fun evaluateLiveFace(
        faces: List<Face>,
        imgWidth: Int,
        imgHeight: Int,
        imageProxy: ImageProxy,
        rotationDegrees: Int
    ) {
        if (faces.size != 1) {
            resetScannerProgress()
            return
        }

        val face = faces[0]
        val box = face.boundingBox
        val cx = box.centerX().toFloat() / imgWidth.toFloat()
        val cy = box.centerY().toFloat() / imgHeight.toFloat()
        val widthRatio = box.width().toFloat() / imgWidth.toFloat()

        if (cx !in 0.18f..0.82f || cy !in 0.16f..0.84f || widthRatio !in 0.22f..0.85f) {
            resetScannerProgress()
            return
        }


        if (face.headEulerAngleY !in -26f..26f || face.headEulerAngleX !in -22f..22f) {
            resetScannerProgress()
            return
        }

        // Dono aankhein khuli aur saaf dikhni chahiye (hath se dhaki na hon)
        val leftEyeOpen = face.leftEyeOpenProbability ?: -1f
        val rightEyeOpen = face.rightEyeOpenProbability ?: -1f
        if (leftEyeOpen < 0.55f || rightEyeOpen < 0.55f) {
            resetScannerProgress()
            return
        }


        if (isCenterFaceOccludedByPixels(face, imageProxy, rotationDegrees)) {
            resetScannerProgress()
            return
        }

        val liveVector = buildStrictNormalizedFaceVector(face)
        if (liveVector == null) {
            resetScannerProgress()
            return
        }

        val now = System.currentTimeMillis()
        if (holdStartMs == 0L) holdStartMs = now
        val elapsed = now - holdStartMs

        runOnUiThread {
            binding.faceOverlay.setAligned(true)
            binding.faceOverlay.setProgress((elapsed / 500f).coerceIn(0f, 1f))
        }

        if (elapsed >= 500L) {
            verifyAgainstStoredTemplate(liveVector)
        }
    }

    private fun resetScannerProgress() {
        holdStartMs = 0L
        runOnUiThread {
            binding.faceOverlay.setAligned(false)
            binding.faceOverlay.setProgress(0f)
        }
    }

    private fun verifyAgainstStoredTemplate(liveVector: List<Double>) {
        val reg = savedRegistration ?: return
        isCheckCompleted = true


        val decodedRaw = String(Base64.decode(reg.encodedFaceSignature, Base64.NO_WRAP), Charsets.UTF_8)
        val storedVectors = decodedRaw.split("|").mapNotNull { chunk ->
            val parts = chunk.split(":")
            if (parts.size == liveVector.size) parts.mapNotNull { it.toDoubleOrNull() } else null
        }

        var bestDiff = Double.MAX_VALUE
        for (stored in storedVectors) {
            if (stored.size == liveVector.size) {
                var sumDiff = 0.0
                for (i in liveVector.indices) {
                    sumDiff += abs(liveVector[i] - stored[i])
                }
                val avgDiff = sumDiff / liveVector.size
                if (avgDiff < bestDiff) bestDiff = avgDiff
            }
        }


        val isMatched = bestDiff <= 0.052

        runOnUiThread {
            val frozenBitmap = binding.previewView.bitmap
            if (frozenBitmap != null) {
                binding.ivFrozenFace.setImageBitmap(frozenBitmap)
                binding.ivFrozenFace.visibility = View.VISIBLE
            }
            cameraProvider?.unbindAll()

            binding.faceOverlay.setCompleted(true)
            binding.tvGuidePrompt.visibility = View.GONE
            binding.tvMatchResult.visibility = View.VISIBLE
            binding.btnRetryTest.visibility = View.VISIBLE

            if (isMatched) {
                binding.tvMatchResult.text = "Record Found"
                binding.tvMatchResult.setTextColor(ContextCompat.getColor(this, R.color.leave_approved))
            } else {
                binding.tvMatchResult.text = "Record Not Found"
                binding.tvMatchResult.setTextColor(ContextCompat.getColor(this, R.color.leave_rejected))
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

    private fun buildStrictNormalizedFaceVector(face: Face): List<Double>? {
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

        val chinY = faceOval.maxOf { it.y }
        val chinRatio = abs(chinY - mouthBottom.y).toDouble() / eyeDist
        if (chinRatio !in 0.35..0.95) return null

        val r1 = hypot((nose.x - leftEye.x).toDouble(), (nose.y - leftEye.y).toDouble()) / eyeDist
        val r2 = hypot((nose.x - rightEye.x).toDouble(), (nose.y - rightEye.y).toDouble()) / eyeDist
        val r3 = hypot((mouthRight.x - mouthLeft.x).toDouble(), (mouthRight.y - mouthLeft.y).toDouble()) / eyeDist
        val r4 = hypot((rightCheek.x - leftCheek.x).toDouble(), (rightCheek.y - leftCheek.y).toDouble()) / eyeDist
        val r5 = abs(nose.y - avgEyeY).toDouble() / eyeDist
        val r6 = abs(mouthBottom.y - nose.y).toDouble() / eyeDist
        val r7 = chinRatio
        val noseWidth = abs(noseBottom.last().x - noseBottom.first().x).toDouble()
        val r8 = noseWidth / eyeDist
        val lipThickness = abs(lowerLip.maxOf { it.y } - lipTopY).toDouble()
        val r9 = lipThickness / eyeDist
        val avgBrowY = (leftBrow.map { it.y }.average() + rightBrow.map { it.y }.average()) / 2.0
        val r10 = abs(avgEyeY - avgBrowY) / eyeDist
        val faceWidth = abs(faceOval.maxOf { it.x } - faceOval.minOf { it.x }).toDouble()
        val r11 = faceWidth / eyeDist
        val r12 = hypot((mouthLeft.x - leftEye.x).toDouble(), (mouthLeft.y - leftEye.y).toDouble()) / eyeDist

        return listOf(r1, r2, r3, r4, r5, r6, r7, r8, r9, r10, r11, r12)
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraProvider?.unbindAll()
        cameraExecutor.shutdown()
        faceDetector.close()
    }
}