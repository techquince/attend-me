package com.techquince.payrollapplication.activity

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.databinding.ActivityForgotPasswordBinding

class ForgotPasswordActivity : BaseActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val navBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

            val bottomPadding = if (ime.bottom > 0) ime.bottom else navBar.bottom
            binding.main.setPadding(statusBar.left, statusBar.top, statusBar.right, bottomPadding)
            insets
        }

        setupHeader()
        setupRealTimeValidation()
        setupFocusListeners()

        binding.tvBackToLogin.setOnClickListener {
            finish()
        }

        binding.btnSendOtp.setOnClickListener {
            val cleanMobile = binding.etMobile.text.toString().replace(Regex("[^0-9]"), "")
            val finalMobile = if (cleanMobile.length > 10) cleanMobile.takeLast(10) else cleanMobile

            if (finalMobile.length == 10) {
                val intent = Intent(this, OTPVerificationActivity::class.java)
                intent.putExtra("MOBILE_NUMBER", finalMobile)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please enter a valid 10-digit mobile number", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupHeader() {
        val headerText = "Forgot Password?"
        val spannable = SpannableString(headerText)
        val primaryColor = ContextCompat.getColor(this, R.color.brand_primary)

        val targetWord = "Password?"
        val startIndex = headerText.indexOf(targetWord)
        if (startIndex != -1) {
            spannable.setSpan(
                ForegroundColorSpan(primaryColor),
                startIndex,
                startIndex + targetWord.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        binding.tvHeader.text = spannable
    }

    private fun setupFocusListeners() {
        binding.etMobile.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.main.postDelayed({
                    binding.main.smoothScrollTo(0, binding.btnSendOtp.bottom + 100)
                }, 200)
            }
        }
    }

    private fun setupRealTimeValidation() {
        binding.etMobile.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val input = s.toString()
                val cleaned = input.replace(Regex("[^0-9]"), "")
                if (input != cleaned) {
                    binding.etMobile.setText(cleaned)
                    binding.etMobile.setSelection(cleaned.length)
                }

                if (cleaned.length == 10) {
                    binding.tilMobile.error = null
                    binding.tilMobile.isErrorEnabled = false
                    binding.btnSendOtp.isEnabled = true
                } else {
                    if (cleaned.isNotEmpty()) {
                        binding.tilMobile.isErrorEnabled = true
                        binding.tilMobile.error = "Enter exact 10-digit mobile number"
                    } else {
                        binding.tilMobile.error = null
                        binding.tilMobile.isErrorEnabled = false
                    }
                    binding.btnSendOtp.isEnabled = false
                }
            }
        })
    }
}