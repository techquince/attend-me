package com.techquince.payrollapplication.activity

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.techquince.payrollapplication.MainActivity
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.databinding.ActivityLoginBinding
import com.techquince.payrollapplication.utils.PreferenceManager

class LoginActivity : BaseActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var prefManager: PreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefManager = PreferenceManager(this)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val navBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

            val bottomPadding = if (ime.bottom > 0) ime.bottom else navBar.bottom
            binding.main.setPadding(statusBar.left, statusBar.top, statusBar.right, bottomPadding)
            insets
        }

        setupHeaderSpannable()
        setupRealTimeValidation()
        setupFocusListeners()
        setupClickListeners()
    }

    private fun setupHeaderSpannable() {
        val welcomePart = getString(R.string.login_welcome)
        val backPart = getString(R.string.login_back)
        val fullHeader = welcomePart + backPart

        val spannable = SpannableString(fullHeader)
        val primaryColor = ContextCompat.getColor(this, R.color.brand_primary)

        spannable.setSpan(
            ForegroundColorSpan(primaryColor),
            welcomePart.length,
            fullHeader.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        binding.tvHeader.text = spannable
    }

    private fun setupRealTimeValidation() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                validateInputs()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        binding.etMobile.addTextChangedListener(watcher)
        binding.etPassword.addTextChangedListener(watcher)
    }

    private fun validateInputs() {
        val mobile = binding.etMobile.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (mobile.length == 10) {
            binding.tilMobile.error = null
            binding.tilMobile.isErrorEnabled = false
        }
        if (password.length >= 6) {
            binding.tilPassword.error = null
            binding.tilPassword.isErrorEnabled = false
        }

        val isFormValid = mobile.length == 10 && password.length >= 6
        if (binding.progressBar.visibility != View.VISIBLE) {
            binding.btnLogin.isEnabled = isFormValid
        }
    }

    private fun setupClickListeners() {
        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        binding.btnLogin.setOnClickListener {
            val mobile = binding.etMobile.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            var isValid = true
            if (mobile.length != 10) {
                binding.tilMobile.isErrorEnabled = true
                binding.tilMobile.error = getString(R.string.error_invalid_mobile)
                isValid = false
            } else {
                binding.tilMobile.error = null
                binding.tilMobile.isErrorEnabled = false
            }

            if (password.length < 6) {
                binding.tilPassword.isErrorEnabled = true
                binding.tilPassword.error = getString(R.string.error_invalid_password)
                isValid = false
            } else {
                binding.tilPassword.error = null
                binding.tilPassword.isErrorEnabled = false
            }

            if (!isValid) return@setOnClickListener

            // Demo / Local session flow until API integration
            prefManager.setLoggedIn(true)
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun setupFocusListeners() {
        val focusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.main.postDelayed({
                    binding.main.smoothScrollTo(0, binding.btnLogin.bottom + 100)
                }, 200)
            }
        }
        binding.etMobile.onFocusChangeListener = focusChangeListener
        binding.etPassword.onFocusChangeListener = focusChangeListener
    }
}