package com.techquince.payrolladmin.activity

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.canhub.cropper.CropImageView
import com.techquince.payrolladmin.databinding.ActivityCustomCropBinding
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class CustomCropActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomCropBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.parseColor("#1C1C1E")
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.parseColor("#1C1C1E")

        binding = ActivityCustomCropBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.customToolbar) { view, insets ->
            val statusBarInsets = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            view.setPadding(
                view.paddingLeft,
                statusBarInsets.top,
                view.paddingRight,
                view.paddingBottom
            )
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomActionBar) { view, insets ->
            val navBarInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val params = view.layoutParams as ViewGroup.MarginLayoutParams
            val defaultMarginBottom = (24 * resources.displayMetrics.density).toInt()
            params.bottomMargin = navBarInsets.bottom + defaultMarginBottom
            view.layoutParams = params
            insets
        }

        val imageUriStr = intent.getStringExtra("IMAGE_URI")
        val docTitle = intent.getStringExtra("DOC_TITLE") ?: "Crop Document"
        val isIdCard = intent.getBooleanExtra("IS_ID_CARD", true)

        binding.tvCropTitle.text = docTitle

        if (imageUriStr != null) {
            binding.cropImageView.setImageUriAsync(Uri.parse(imageUriStr))
        } else {
            Toast.makeText(this, "Image not found!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.cropImageView.scaleType = CropImageView.ScaleType.FIT_CENTER
        binding.cropImageView.guidelines = CropImageView.Guidelines.ON

        if (isIdCard) {
            binding.cropImageView.setAspectRatio(8, 5)
        }
        binding.cropImageView.setFixedAspectRatio(false)

        binding.btnCropClose.setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }

        binding.btnCropRotate.setOnClickListener {
            binding.cropImageView.rotateImage(90)
        }

        binding.btnCropSave.setOnClickListener {
            val croppedBitmap = binding.cropImageView.getCroppedImage()
            if (croppedBitmap != null) {
                try {
                    val maxDimension = 1280 // Sharp readable text for Aadhaar/PAN
                    val width = croppedBitmap.width
                    val height = croppedBitmap.height

                    val resizedBitmap = if (width > maxDimension || height > maxDimension) {
                        val ratio = width.toFloat() / height.toFloat()
                        val targetWidth = if (ratio > 1) maxDimension else (maxDimension * ratio).toInt()
                        val targetHeight = if (ratio > 1) (maxDimension / ratio).toInt() else maxDimension
                        Bitmap.createScaledBitmap(croppedBitmap, targetWidth, targetHeight, true)
                    } else {
                        croppedBitmap
                    }

                    val finalBytes = compressBitmapToKb(resizedBitmap, maxKbSize = 350)
                    val outFile = File(cacheDir, "kyc_crop_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(outFile).use { out ->
                        out.write(finalBytes)
                        out.flush()
                    }

                    val resultIntent = Intent().apply {
                        putExtra("CROPPED_URI", Uri.fromFile(outFile).toString())
                    }
                    setResult(RESULT_OK, resultIntent)
                    finish()
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this, "Failed to save cropped document", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Cropping failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun compressBitmapToKb(bitmap: Bitmap, maxKbSize: Int): ByteArray {
        val stream = ByteArrayOutputStream()
        var quality = 92
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)

        while (stream.toByteArray().size / 1024 > maxKbSize && quality > 25) {
            stream.reset()
            quality -= 10
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        }
        return stream.toByteArray()
    }
}