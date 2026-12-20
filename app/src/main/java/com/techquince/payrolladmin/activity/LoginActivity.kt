package com.techquince.payrolladmin.activity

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
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.MainActivity
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.databinding.ActivityLoginBinding
import com.techquince.payrolladmin.utils.AdminSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : BaseActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: AdminSessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = AdminSessionManager(this)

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
            Toast.makeText(this, "Password reset flow will be added soon", Toast.LENGTH_SHORT).show()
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

            binding.btnLogin.isEnabled = false
            binding.progressBar.visibility = View.VISIBLE

            lifecycleScope.launch(Dispatchers.IO) {
                val dao = AdminDatabase.getInstance(this@LoginActivity).adminDataDao()
                val assignedAdmin = dao.getAdminByMobile(mobile)
                val allCompanies = dao.getAllCompanies()

                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.btnLogin.isEnabled = true

                    if (assignedAdmin != null) {
                        // Owner ne is mobile number ko HR Admin ya Branch Manager assign kiya hai
                        val assignedCompany = allCompanies.find { it.companyId == assignedAdmin.companyId }
                            ?: allCompanies.firstOrNull()

                        val finalCompId = assignedCompany?.companyId ?: assignedAdmin.companyId
                        val finalCompName = assignedCompany?.companyName ?: sessionManager.getActiveCompanyName()

                        sessionManager.saveAdminSession(
                            token = "admin_token_${System.currentTimeMillis()}",
                            mobile = assignedAdmin.mobile,
                            role = assignedAdmin.role,
                            name = assignedAdmin.name,
                            companyId = finalCompId,
                            branchId = if (assignedAdmin.role == "HR_ADMIN") "ALL" else "BR_01",
                            branchName = assignedAdmin.branchName
                        )
                        if (finalCompName.isNotEmpty()) {
                            sessionManager.setActiveCompany(finalCompId, finalCompName)
                        }
                        goToMainDashboard()
                    } else {
                        // Owner Login
                        val existingCompany = allCompanies.firstOrNull()
                        val ownerCompId = existingCompany?.companyId ?: ""

                        sessionManager.saveAdminSession(
                            token = "owner_token_${System.currentTimeMillis()}",
                            mobile = mobile,
                            role = "COMPANY_OWNER",
                            name = "Sarvagna Mehta",
                            companyId = ownerCompId,
                            branchId = "ALL",
                            branchName = "All Branches"
                        )

                        if (existingCompany == null) {
                            // First-time install -> Khali Company Create screen khulegi
                            val intent = Intent(this@LoginActivity, CompanyProfileActivity::class.java)
                            intent.putExtra("IS_FIRST_TIME_SETUP", true)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        } else if (allCompanies.size > 1) {
                            // Multiple companies hone par selection dialog dikhao
                            showCompanySelectionDialog(allCompanies.map { it.companyId }, allCompanies.map { it.companyName })
                        } else {
                            sessionManager.setActiveCompany(existingCompany.companyId, existingCompany.companyName)
                            sessionManager.setCompanySetupDone(true)
                            goToMainDashboard()
                        }
                    }
                }
            }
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

    private fun showCompanySelectionDialog(companyIds: List<String>, companyNames: List<String>) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Select Company")
            .setCancelable(false)
            .setItems(companyNames.toTypedArray()) { _, which ->
                sessionManager.setActiveCompany(companyIds[which], companyNames[which])
                sessionManager.setCompanySetupDone(true)
                goToMainDashboard()
            }
            .show()
    }

    private fun goToMainDashboard() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}