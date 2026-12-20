package com.techquince.payrollapplication.activity

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.adapter.LanguageAdapter
import com.techquince.payrollapplication.databinding.ActivityLanguageSelectionBinding
import com.techquince.payrollapplication.model.LanguageModel
import com.techquince.payrollapplication.utils.PreferenceManager
import java.util.Locale

class LanguageSelectionActivity :BaseActivity() {

    companion object {
        const val EXTRA_IS_FROM_PROFILE = "extra_is_from_profile"
    }

    private lateinit var binding: ActivityLanguageSelectionBinding
    private lateinit var prefManager: PreferenceManager
    private var initialLangCode = "en"
    private var selectedLangCode = "en"
    private var isFromProfile = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLanguageSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        prefManager = PreferenceManager(this)
        isFromProfile = intent.getBooleanExtra(EXTRA_IS_FROM_PROFILE, false)
        initialLangCode = prefManager.getLanguageCode()
        selectedLangCode = initialLangCode

        setupModeUi()
        updateButtonStateAndText(selectedLangCode)
        setupRecyclerView()

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnContinue.setOnClickListener {
            prefManager.setLanguageSelected(selectedLangCode)
            applyAppLocale(selectedLangCode)

            if (isFromProfile) {

                finish()
            } else {
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }
    }

    private fun setupModeUi() {
        if (isFromProfile) {
            binding.btnBack.visibility = View.VISIBLE
            binding.tvToolbarTitle.text = "Update Language"
            binding.tvTitle.text = "Update Your Language"
            binding.tvSubtitle.text = "Choose a different language to update your app display."
        } else {
            binding.btnBack.visibility = View.GONE
            binding.tvToolbarTitle.text = "Select Language"
            binding.tvTitle.text = "Choose Your Language"
            binding.tvSubtitle.text = "Select your preferred app language. You can change this anytime from settings."
        }
    }

    private fun setupRecyclerView() {
        val languageList = listOf(
            LanguageModel("en", "English"),
            LanguageModel("hi", "हिंदी"),
            LanguageModel("gu", "ગુજરાતી"),
            LanguageModel("mr", "मराठी")
        )

        val adapter = LanguageAdapter(languageList, selectedLangCode) { selected ->
            selectedLangCode = selected.code
            updateButtonStateAndText(selected.code)
        }

        binding.rvLanguages.layoutManager = GridLayoutManager(this, 2)
        binding.rvLanguages.adapter = adapter

        val gapPx = (12 * resources.displayMetrics.density).toInt()
        binding.rvLanguages.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(
                outRect: Rect,
                view: View,
                parent: RecyclerView,
                state: RecyclerView.State
            ) {
                val position = parent.getChildAdapterPosition(view)
                val column = position % 2
                outRect.left = if (column == 0) 0 else gapPx / 2
                outRect.right = if (column == 1) 0 else gapPx / 2
                outRect.bottom = gapPx
            }
        })
    }

    private fun updateButtonStateAndText(langCode: String) {
        val config = Configuration(resources.configuration)
        config.setLocale(Locale(langCode))
        val localizedContext = createConfigurationContext(config)

        if (isFromProfile) {
            binding.btnContinue.text = localizedContext.getString(R.string.btn_update_language)
            binding.btnContinue.isEnabled = langCode != initialLangCode
        } else {
            binding.btnContinue.text = localizedContext.getString(R.string.btn_continue)
            binding.btnContinue.isEnabled = true
        }
    }
    private fun applyAppLocale(langCode: String) {
        val appLocale = LocaleListCompat.forLanguageTags(langCode)
        AppCompatDelegate.setApplicationLocales(appLocale)
    }
}