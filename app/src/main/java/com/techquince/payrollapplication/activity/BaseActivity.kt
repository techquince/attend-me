package com.techquince.payrollapplication.activity

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatActivity

open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        val configuration = Configuration(newBase.resources.configuration)
        if (configuration.fontScale != 1.0f) {
            configuration.fontScale = 1.0f
            val updatedContext = newBase.createConfigurationContext(configuration)
            super.attachBaseContext(updatedContext)
        } else {
            super.attachBaseContext(newBase)
        }
    }
}