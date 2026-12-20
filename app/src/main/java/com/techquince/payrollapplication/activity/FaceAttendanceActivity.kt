package com.techquince.payrollapplication.activity

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.OptIn
import androidx.appcompat.app.AlertDialog
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.databinding.ActivityFaceAttendanceBinding
import com.techquince.payrollapplication.viewmodel.FaceAttendanceViewModel
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class FaceAttendanceActivity : BaseActivity() {

    private lateinit var binding: ActivityFaceAttendanceBinding
    private val viewModel: FaceAttendanceViewModel by viewModels()
    private lateinit var cameraExecutor: ExecutorService
    private var cameraProvider: ProcessCameraProvider? = null

    private var eyesWereOpen = false
    private var livenessVerified = false
    private var isPunchSubmitted = false

    private val faceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.25f)
            .build()
        FaceDetection.getClient(options)
    }

    private val permissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
            val cameraGranted = perms[Manifest.permission.CAMERA] == true
            val locationGranted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (cameraGranted) {
                binding.previewView.postDelayed({ startFrontCamera() }, 200)
            } else {
                Toast.makeText(this, "Camera permission required for face attendance", Toast.LENGTH_LONG).show()
                finish()
            }

            if (locationGranted) {
                fetchCurrentLocation()
            } else {
                viewModel.markGpsUnavailable()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFaceAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cameraExecutor = Executors.newSingleThreadExecutor()

        binding.btnBack.setOnClickListener { finish() }
        observeViewModel()
        requestCameraAndLocationPermissions()
    }

    private fun observeViewModel() {
        viewModel.nextPunchType.observe(this) { type ->
            binding.tvAttendanceHeaderTitle.text =
                if (type == "OUT") "Face Punch-Out" else "Face Punch-In"
        }

        viewModel.geofenceStatus.observe(this) { (inside, message) ->
            binding.tvGeofenceStatus.text = message
            val colorRes = if (inside) R.color.leave_approved else R.color.leave_pending
            binding.tvGeofenceStatus.setTextColor(ContextCompat.getColor(this, colorRes))
        }

        viewModel.punchResult.observe(this) { result ->
            if (result != null) {
                showResultDialog(result.isSuccess, result.title, "${result.subtitle}\nTime: ${result.formattedTime}")
            }
        }
    }

    private fun showResultDialog(isSuccess: Boolean, title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("Done") { dialog, _ ->
                dialog.dismiss()
                if (isSuccess) {
                    finish()
                } else {
                    eyesWereOpen = false
                    livenessVerified = false
                    isPunchSubmitted = false
                    binding.tvLivenessBadge.text = "Blink to Verify"
                    binding.tvLivenessBadge.setTextColor(ContextCompat.getColor(this, R.color.brand_primary))
                }
            }
            .show()
    }

    private fun requestCameraAndLocationPermissions() {
        val needed = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val allGranted = needed.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            binding.previewView.postDelayed({ startFrontCamera() }, 200)
            fetchCurrentLocation()
        } else {
            permissionsLauncher.launch(needed)
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentLocation() {
        val fusedClient = LocationServices.getFusedLocationProviderClient(this)
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.updateCurrentLocation(location)
                } else {
                    viewModel.markGpsUnavailable()
                }
            }
            .addOnFailureListener {
                viewModel.markGpsUnavailable()
            }
    }

    private fun startFrontCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            if (isFinishing || isDestroyed) return@addListener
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
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        faceDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                evaluateLiveness(faces, inputImage.width, inputImage.height)
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun evaluateLiveness(faces: List<Face>, imgWidth: Int, imgHeight: Int) {
        if (isPunchSubmitted) return

        if (faces.isEmpty()) {
            updatePrompt("No face detected. Look into the circle", false)
            return
        }
        if (faces.size > 1) {
            updatePrompt("Multiple faces detected. Only one person allowed", false)
            return
        }

        val face = faces[0]
        val box = face.boundingBox
        val centerX = box.centerX().toFloat() / imgWidth.toFloat()
        val centerY = box.centerY().toFloat() / imgHeight.toFloat()

        if (centerX !in 0.25f..0.75f || centerY !in 0.20f..0.80f) {
            updatePrompt("Center your face inside the circle", false)
            return
        }

        val leftEyeOpen = face.leftEyeOpenProbability ?: -1f
        val rightEyeOpen = face.rightEyeOpenProbability ?: -1f

        if (!livenessVerified && leftEyeOpen >= 0f && rightEyeOpen >= 0f) {
            if (leftEyeOpen > 0.70f && rightEyeOpen > 0.70f) {
                eyesWereOpen = true
            } else if (eyesWereOpen && leftEyeOpen < 0.35f && rightEyeOpen < 0.35f) {
                livenessVerified = true
            }
        }

        if (!livenessVerified) {
            updatePrompt("Face aligned! Now blink your eyes once", true)
            return
        }

        // Liveness verified -> Automatically trigger Punch-In / Punch-Out
        isPunchSubmitted = true
        runOnUiThread {
            binding.tvLivePrompt.text = "Liveness Verified! Recording Attendance..."
            binding.faceOverlay.setAligned(true)
            binding.tvLivenessBadge.text = "Liveness: Verified"
            binding.tvLivenessBadge.setTextColor(ContextCompat.getColor(this, R.color.leave_approved))
            viewModel.recordVerifiedPunch(
                verificationMethod = "FACE",
                allowOutsideGeofenceDemo = binding.cbDemoOverrideGps.isChecked
            )
        }
    }

    private fun updatePrompt(text: String, ready: Boolean) {
        runOnUiThread {
            binding.tvLivePrompt.text = text
            binding.faceOverlay.setAligned(ready)
        }
    }

    override fun onPause() {
        super.onPause()
        cameraProvider?.unbindAll()
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        faceDetector.close()
    }
}