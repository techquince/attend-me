package com.techquince.payrolladmin.activity

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.techquince.payrolladmin.MainActivity
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.CompanyProfileEntity
import com.techquince.payrolladmin.databinding.ActivityCompanyProfileBinding
import com.techquince.payrolladmin.utils.AdminSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompanyProfileActivity : BaseActivity() {

    private lateinit var binding: ActivityCompanyProfileBinding
    private lateinit var sessionManager: AdminSessionManager

    private var isFirstTimeSetup = false
    private var currentCompanyId = "COMP_01"

    private var originalProfile: CompanyProfileEntity? = null
    private var isPopulatingFields = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCompanyProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomPadding = if (ime.bottom > 0) ime.bottom else bars.bottom
            v.setPadding(bars.left, bars.top, bars.right, bottomPadding)
            insets
        }

        sessionManager = AdminSessionManager(this)
        isFirstTimeSetup = intent.getBooleanExtra("IS_FIRST_TIME_SETUP", false)
        currentCompanyId = sessionManager.getCompanyId().ifEmpty { "COMP_${System.currentTimeMillis()}" }
        setupModeAndPermissions()
        setupChangeWatchers()

        if (!isFirstTimeSetup) {
            loadCompanyProfile()
        } else {
            clearFormForNewCompany()
        }
        setupListeners()
    }

    private fun allEditTexts() = listOf(
        binding.etCompanyName,
        binding.etLegalName,
        binding.etGstNumber,
        binding.etPanNumber,
        binding.etIndustryType,
        binding.etOfficialEmail,
        binding.etOfficialPhone,
        binding.etWebsite,
        binding.etAddress,
        binding.etCityStatePin
    )

    private fun setupModeAndPermissions() {
        val role = sessionManager.getAdminRole()
        val canEdit = (role == "COMPANY_OWNER" || role == "HR_ADMIN")

        allEditTexts().forEach { it.isEnabled = canEdit }

        if (isFirstTimeSetup) {
            binding.btnBackCompany.visibility = View.GONE
            binding.tvHeaderTitle.text = "Organization Setup"
            binding.layoutFirstCompanyHeader.visibility = View.VISIBLE
            binding.tvReadOnlyBanner.visibility = View.GONE
            binding.footerContainer.visibility = View.VISIBLE
            binding.btnSaveCompanyProfile.text = "Save & Continue"
            setSaveButtonEnabled(false)
        } else {
            binding.btnBackCompany.visibility = View.VISIBLE
            binding.tvHeaderTitle.text = "Company Profile"
            binding.layoutFirstCompanyHeader.visibility = View.GONE
            binding.tvReadOnlyBanner.visibility = if (canEdit) View.GONE else View.VISIBLE
            binding.footerContainer.visibility = if (canEdit) View.VISIBLE else View.GONE
            binding.btnSaveCompanyProfile.text = "Save Changes"
            setSaveButtonEnabled(false)
        }
    }

    private fun setSaveButtonEnabled(enabled: Boolean) {
        binding.btnSaveCompanyProfile.isEnabled = enabled
    }

    private fun setupChangeWatchers() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!isPopulatingFields) {
                    evaluateButtonState()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        }

        allEditTexts().forEach { it.addTextChangedListener(watcher) }
    }

    private fun evaluateButtonState() {
        val companyName = binding.etCompanyName.text.toString().trim()
        val legalName = binding.etLegalName.text.toString().trim()
        val gst = binding.etGstNumber.text.toString().trim().uppercase()
        val pan = binding.etPanNumber.text.toString().trim().uppercase()
        val industry = binding.etIndustryType.text.toString().trim()
        val email = binding.etOfficialEmail.text.toString().trim()
        val phone = binding.etOfficialPhone.text.toString().trim()
        val website = binding.etWebsite.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
        val cityStatePin = binding.etCityStatePin.text.toString().trim()

        if (isFirstTimeSetup) {
            val readyToCreate = companyName.isNotEmpty() && legalName.isNotEmpty()
            setSaveButtonEnabled(readyToCreate)
            return
        }

        val orig = originalProfile
        if (orig == null) {

            val hasAnyInput = companyName.isNotEmpty() || legalName.isNotEmpty()
            setSaveButtonEnabled(hasAnyInput)
            return
        }

        val isModified =
            companyName != orig.companyName ||
                    legalName != orig.legalName ||
                    gst != orig.gstNumber ||
                    pan != orig.panNumber ||
                    industry != orig.industryType ||
                    email != orig.officialEmail ||
                    phone != orig.officialPhone ||
                    website != orig.website ||
                    address != orig.registeredAddress ||
                    cityStatePin != orig.cityStatePin

        setSaveButtonEnabled(isModified)
    }

    private fun clearFormForNewCompany() {
        isPopulatingFields = true
        originalProfile = null
        allEditTexts().forEach { it.setText("") }
        isPopulatingFields = false
        setSaveButtonEnabled(false)
    }

    private fun loadCompanyProfile() {
        lifecycleScope.launch(Dispatchers.IO) {
            val dao = AdminDatabase.getInstance(this@CompanyProfileActivity).adminDataDao()
            val profile = dao.getCompanyById(currentCompanyId)

            withContext(Dispatchers.Main) {
                if (profile != null) {
                    bindProfileToUi(profile)
                } else {
                    clearFormForNewCompany()
                }
            }
        }
    }

    private fun bindProfileToUi(profile: CompanyProfileEntity) {
        isPopulatingFields = true
        originalProfile = profile

        binding.etCompanyName.setText(profile.companyName)
        binding.etLegalName.setText(profile.legalName)
        binding.etGstNumber.setText(profile.gstNumber)
        binding.etPanNumber.setText(profile.panNumber)
        binding.etIndustryType.setText(profile.industryType)
        binding.etOfficialEmail.setText(profile.officialEmail)
        binding.etOfficialPhone.setText(profile.officialPhone)
        binding.etWebsite.setText(profile.website)
        binding.etAddress.setText(profile.registeredAddress)
        binding.etCityStatePin.setText(profile.cityStatePin)

        isPopulatingFields = false

        setSaveButtonEnabled(false)
    }

    private fun setupListeners() {
        binding.btnBackCompany.setOnClickListener { finish() }

        binding.btnSaveCompanyProfile.setOnClickListener {
            validateAndSave()
        }
    }

    private fun validateAndSave() {
        val companyName = binding.etCompanyName.text.toString().trim()
        val legalName = binding.etLegalName.text.toString().trim()
        val gst = binding.etGstNumber.text.toString().trim().uppercase()
        val pan = binding.etPanNumber.text.toString().trim().uppercase()
        val industry = binding.etIndustryType.text.toString().trim()
        val email = binding.etOfficialEmail.text.toString().trim()
        val phone = binding.etOfficialPhone.text.toString().trim()
        val website = binding.etWebsite.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
        val cityStatePin = binding.etCityStatePin.text.toString().trim()

        if (companyName.isEmpty()) {
            binding.tilCompanyName.error = "Enter brand/company name"
            return
        } else {
            binding.tilCompanyName.error = null
        }

        if (legalName.isEmpty()) {
            binding.tilLegalName.error = "Enter registered legal name"
            return
        } else {
            binding.tilLegalName.error = null
        }

        if (gst.isNotEmpty() && gst.length != 15) {
            binding.tilGstNumber.error = "GSTIN must be 15 characters"
            return
        } else {
            binding.tilGstNumber.error = null
        }

        if (pan.isNotEmpty() && pan.length != 10) {
            binding.tilPanNumber.error = "PAN must be 10 characters"
            return
        } else {
            binding.tilPanNumber.error = null
        }

        val updatedProfile = CompanyProfileEntity(
            companyId = currentCompanyId,
            companyName = companyName,
            legalName = legalName,
            gstNumber = gst,
            panNumber = pan,
            industryType = industry,
            officialEmail = email,
            officialPhone = phone,
            website = website,
            registeredAddress = address,
            cityStatePin = cityStatePin
        )

        lifecycleScope.launch(Dispatchers.IO) {
            AdminDatabase.getInstance(this@CompanyProfileActivity)
                .adminDataDao()
                .upsertCompanyProfile(updatedProfile)

            sessionManager.setActiveCompany(currentCompanyId, companyName)
            sessionManager.setCompanySetupDone(true)

            withContext(Dispatchers.Main) {

                bindProfileToUi(updatedProfile)

                if (isFirstTimeSetup) {
                    Toast.makeText(
                        this@CompanyProfileActivity,
                        "$companyName created successfully!",
                        Toast.LENGTH_SHORT
                    ).show()
                    val intent = Intent(this@CompanyProfileActivity, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(
                        this@CompanyProfileActivity,
                        "Company changes saved",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}