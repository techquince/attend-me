package com.techquince.payrolladmin.activity

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.techquince.payrolladmin.MainActivity
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.databinding.ActivitySplashBinding
import com.techquince.payrolladmin.utils.AdminSessionManager

class SplashActivity : BaseActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = ContextCompat.getColor(this, R.color.brand_primary)
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false

        val session = AdminSessionManager(this)

        Handler(Looper.getMainLooper()).postDelayed({
            val nextIntent = when {
                !session.isLanguageSelected() -> Intent(this, LanguageSelectionActivity::class.java)
                !session.isLoggedIn() -> Intent(this, LoginActivity::class.java)
                session.getAdminRole() == "COMPANY_OWNER" && !session.isCompanySetupDone() -> {
                    Intent(this, CompanyProfileActivity::class.java).apply {
                        putExtra("IS_FIRST_TIME_SETUP", true)
                    }
                }
                else -> Intent(this, MainActivity::class.java)
            }
            startActivity(nextIntent)
            finish()
        }, 1500L)
    }
}