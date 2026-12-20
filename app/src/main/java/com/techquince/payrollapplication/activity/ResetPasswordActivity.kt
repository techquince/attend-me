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
import com.techquince.payrollapplication.databinding.ActivityResetPasswordBinding

class ResetPasswordActivity : BaseActivity() {

    private lateinit var binding: ActivityResetPasswordBinding
    private var mobileNumber: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityResetPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val navBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

            val bottomPadding = if (ime.bottom > 0) ime.bottom else navBar.bottom
            binding.main.setPadding(statusBar.left, statusBar.top, statusBar.right, bottomPadding)
            insets
        }

        mobileNumber = intent.getStringExtra("MOBILE_NUMBER") ?: ""

        setupResetHeader()
        setupRealTimeValidation()
        setupFocusListeners()

        binding.btnResetPassword.setOnClickListener {
            val newPassword = binding.etNewPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()

            if (newPassword.length < 6) {
                binding.tilNewPassword.isErrorEnabled = true
                binding.tilNewPassword.error = "Password must be at least 6 characters"
                return@setOnClickListener
            }

            if (newPassword != confirmPassword) {
                binding.tilConfirmPassword.isErrorEnabled = true
                binding.tilConfirmPassword.error = "Passwords do not match"
                return@setOnClickListener
            }

            Toast.makeText(
                this,
                "Password updated successfully! Please login with your new password.",
                Toast.LENGTH_LONG
            ).show()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finishAffinity()
        }
    }

    private fun setupResetHeader() {
        val headerText = "Reset Password"
        val spannable = SpannableString(headerText)
        val primaryColor = ContextCompat.getColor(this, R.color.brand_primary)

        val targetWord = "Password"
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
        val focusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.main.postDelayed({
                    binding.main.smoothScrollTo(0, binding.btnResetPassword.bottom + 100)
                }, 200)
            }
        }
        binding.etNewPassword.onFocusChangeListener = focusChangeListener
        binding.etConfirmPassword.onFocusChangeListener = focusChangeListener
    }

    private fun setupRealTimeValidation() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                validateInputs()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        binding.etNewPassword.addTextChangedListener(watcher)
        binding.etConfirmPassword.addTextChangedListener(watcher)
    }

    private fun validateInputs() {
        val newPassword = binding.etNewPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        val isNewPasswordValid = newPassword.length >= 6
        val doPasswordsMatch = newPassword == confirmPassword && confirmPassword.isNotEmpty()

        if (newPassword.isNotEmpty() && !isNewPasswordValid) {
            binding.tilNewPassword.isErrorEnabled = true
            binding.tilNewPassword.error = "Password must be at least 6 characters"
        } else {
            binding.tilNewPassword.error = null
            binding.tilNewPassword.isErrorEnabled = false
        }

        if (confirmPassword.isNotEmpty() && !doPasswordsMatch) {
            binding.tilConfirmPassword.isErrorEnabled = true
            binding.tilConfirmPassword.error = "Passwords do not match"
        } else {
            binding.tilConfirmPassword.error = null
            binding.tilConfirmPassword.isErrorEnabled = false
        }

        binding.btnResetPassword.isEnabled = isNewPasswordValid && doPasswordsMatch
    }
}