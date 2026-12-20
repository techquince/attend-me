package com.techquince.payrollapplication.activity

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.techquince.payrollapplication.MainActivity
import com.techquince.payrollapplication.databinding.ActivitySplashBinding
import com.techquince.payrollapplication.utils.PreferenceManager

class SplashActivity : BaseActivity() {

    private lateinit var binding: ActivitySplashBinding
    private lateinit var prefManager: PreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefManager = PreferenceManager(this)

        Handler(Looper.getMainLooper()).postDelayed({
            navigateNext()
        }, 1600)
    }

    private fun navigateNext() {
        val nextIntent = when {
            !prefManager.isLanguageSelected() -> {
                // First time user -> Show Language Selection
                Intent(this, LanguageSelectionActivity::class.java)
            }
            prefManager.isLoggedIn() -> {
                // Already logged in -> Direct MainActivity ()
                Intent(this, MainActivity::class.java)
            }
            else -> {
                // Language selected, not logged in -> Direct Login Screen
                Intent(this, LoginActivity::class.java)
            }
        }
        startActivity(nextIntent)
        finish()
    }
}