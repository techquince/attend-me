package com.techquince.payrolladmin.activity

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.techquince.payrolladmin.databinding.ActivityKycPreviewBinding
import java.io.File

class KycPreviewActivity : BaseActivity() {

    private lateinit var binding: ActivityKycPreviewBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityKycPreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("DEPRECATION")
        window.statusBarColor = Color.WHITE
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        ViewCompat.setOnApplyWindowInsetsListener(binding.toolbarPreview) { v, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            v.updatePadding(top = top)
            insets
        }

        val title = intent.getStringExtra("DOC_TITLE") ?: "KYC Document"
        val filePath = intent.getStringExtra("FILE_PATH") ?: ""
        val mimeType = intent.getStringExtra("MIME_TYPE") ?: "image/jpeg"

        binding.tvPreviewTitle.text = title
        binding.btnBackPreview.setOnClickListener { finish() }

        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            Toast.makeText(this, "Document file not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (mimeType == "application/pdf" || file.name.endsWith(".pdf", true)) {
            try {
                val contentUri = FileProvider.getUriForFile(
                    this,
                    "${packageName}.fileprovider",
                    file
                )
                val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(pdfIntent, "Open PDF Document"))
                finish()
            } catch (e: Exception) {
                Toast.makeText(this, "No PDF viewer app installed", Toast.LENGTH_SHORT).show()
                finish()
            }
        } else {
            binding.ivDocumentPreview.setImageURI(Uri.fromFile(file))
        }
    }
}