package com.techquince.payrollapplication.activity

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.KeyEvent
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.databinding.ActivityOtpverificationBinding
import java.util.Locale

class OTPVerificationActivity : BaseActivity() {

    private lateinit var binding: ActivityOtpverificationBinding
    private var timer: CountDownTimer? = null
    private var mobileNumber: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOtpverificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val navBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

            val bottomPadding = if (ime.bottom > 0) ime.bottom else navBar.bottom
            view.setPadding(statusBar.left, statusBar.top, statusBar.right, bottomPadding)
            insets
        }

        mobileNumber = intent.getStringExtra("MOBILE_NUMBER") ?: ""

        setupUIElements()
        customizingEnterOtp()
        setupFocusListeners()
        startTimer()

        binding.btnSubmit.setOnClickListener {
            val otp = getEnteredOtp()
            if (otp.length == 6) {
                Toast.makeText(this, "OTP Verified Successfully!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, ResetPasswordActivity::class.java)
                intent.putExtra("MOBILE_NUMBER", mobileNumber)
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Please enter valid 6-digit OTP", Toast.LENGTH_SHORT).show()
            }
        }

        binding.tvResendOtp.setOnClickListener {
            clearOtpInputs()
            Toast.makeText(this, "OTP resent to $mobileNumber", Toast.LENGTH_SHORT).show()
            startTimer()
        }
    }

    private fun setupUIElements() {
        val headerText = "Verify OTP"
        val spannableHeader = SpannableString(headerText)
        val primaryColor = ContextCompat.getColor(this, R.color.brand_primary)
        val otpIndex = headerText.indexOf("OTP")

        if (otpIndex != -1) {
            spannableHeader.setSpan(
                ForegroundColorSpan(primaryColor),
                otpIndex,
                otpIndex + "OTP".length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        binding.tvHeader.text = spannableHeader

        val formattedMobile = if (mobileNumber.length == 10) {
            "${mobileNumber.substring(0, 5)} ${mobileNumber.substring(5)}"
        } else {
            mobileNumber
        }

        binding.tvSubHeader.text =
            "We've sent a 6-digit code to\n$formattedMobile\nPlease enter the OTP below to continue."
    }

    private fun setupFocusListeners() {
        val editTexts = arrayOf(
            binding.etOtp1, binding.etOtp2, binding.etOtp3,
            binding.etOtp4, binding.etOtp5, binding.etOtp6
        )

        val focusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.main.postDelayed({
                    binding.main.smoothScrollTo(0, binding.btnSubmit.bottom + 100)
                }, 150)
            }
        }

        for (et in editTexts) {
            et.onFocusChangeListener = focusChangeListener
        }
    }

    private fun startTimer() {
        timer?.cancel()
        binding.tvResendOtp.visibility = View.GONE
        binding.tvTimer.visibility = View.VISIBLE

        timer = object : CountDownTimer(120000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSeconds = millisUntilFinished / 1000
                val minutes = totalSeconds / 60
                val seconds = totalSeconds % 60
                binding.tvTimer.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
            }

            override fun onFinish() {
                binding.tvTimer.visibility = View.GONE
                binding.tvResendOtp.visibility = View.VISIBLE
            }
        }.start()
    }

    private fun getEnteredOtp(): String {
        return binding.etOtp1.text.toString().trim() +
                binding.etOtp2.text.toString().trim() +
                binding.etOtp3.text.toString().trim() +
                binding.etOtp4.text.toString().trim() +
                binding.etOtp5.text.toString().trim() +
                binding.etOtp6.text.toString().trim()
    }

    private fun clearOtpInputs() {
        binding.etOtp1.setText("")
        binding.etOtp2.setText("")
        binding.etOtp3.setText("")
        binding.etOtp4.setText("")
        binding.etOtp5.setText("")
        binding.etOtp6.setText("")
        binding.etOtp1.requestFocus()
        validateOtpInputs()
    }

    private fun validateOtpInputs() {
        binding.btnSubmit.isEnabled = getEnteredOtp().length == 6
    }

    private fun customizingEnterOtp() {
        val editTexts = arrayOf(
            binding.etOtp1, binding.etOtp2, binding.etOtp3,
            binding.etOtp4, binding.etOtp5, binding.etOtp6
        )

        for (i in editTexts.indices) {
            editTexts[i].setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    editTexts[i].selectAll()
                }
            }

            editTexts[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (!s.isNullOrEmpty() && i < editTexts.size - 1) {
                        editTexts[i + 1].requestFocus()
                    }
                    validateOtpInputs()
                }
            })

            editTexts[i].setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DEL) {
                    if (editTexts[i].text.isNullOrEmpty() && i > 0) {
                        editTexts[i - 1].requestFocus()
                        editTexts[i - 1].setText("")
                        validateOtpInputs()
                        return@setOnKeyListener true
                    }
                }
                false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
    }
}