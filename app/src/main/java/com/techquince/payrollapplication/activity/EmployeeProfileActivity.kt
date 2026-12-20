package com.techquince.payrollapplication.activity


import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.adapter.EmployeeDocumentAdapter
import com.techquince.payrollapplication.databinding.ActivityEmployeeProfileBinding
import com.techquince.payrollapplication.databinding.DialogEditProfileBinding
import com.techquince.payrollapplication.model.EmployeeProfileUiModel
import com.techquince.payrollapplication.viewmodel.EmployeeProfileViewModel

class EmployeeProfileActivity : BaseActivity() {

    private lateinit var binding: ActivityEmployeeProfileBinding
    private val viewModel: EmployeeProfileViewModel by viewModels()
    private lateinit var documentAdapter: EmployeeDocumentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmployeeProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = Color.WHITE
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true

        setupRecyclerView()
        setupListeners()
        observeProfileState()
    }

    private fun setupRecyclerView() {
        documentAdapter = EmployeeDocumentAdapter { document ->
            val message = if (document.isRestricted) {
                "${document.title}: Restricted preview (${document.maskedReference})"
            } else {
                "Downloading ${document.title}..."
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
        binding.rvEmployeeDocuments.layoutManager = LinearLayoutManager(this)
        binding.rvEmployeeDocuments.adapter = documentAdapter
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }
        binding.btnEditProfile.setOnClickListener {
            viewModel.profileState.value?.let { openEditBottomSheet(it) }
        }
    }

    private fun observeProfileState() {
        viewModel.profileState.observe(this) { profile ->
            bindProfileData(profile)
        }

        viewModel.updateSuccessEvent.observe(this) { updated ->
            if (updated == true) {
                Toast.makeText(this, R.string.profile_updated_msg, Toast.LENGTH_SHORT).show()
                viewModel.consumeUpdateEvent()
            }
        }
    }

    private fun bindProfileData(profile: EmployeeProfileUiModel) {
        binding.tvDetailInitials.text = profile.initials
        binding.tvDetailName.text = profile.fullName
        binding.tvDetailEmpId.text = profile.employeeId
        //binding.tvDetailEmploymentStatus.text = profile.employmentStatus

        binding.tvDetailDesignation.text = profile.designation
        binding.tvDetailDepartment.text = profile.department
        binding.tvDetailBranch.text = profile.branch
        binding.tvDetailDoj.text = profile.dateOfJoining
        binding.tvDetailManager.text = profile.reportingManager

        binding.tvDetailMobile.text = profile.mobileNumber
        binding.tvDetailEmail.text = profile.email
        binding.tvDetailEmergency.text =
            "${profile.emergencyContactName} (+91 ${profile.emergencyContactPhone})"
        binding.tvDetailAddress.text = profile.residentialAddress

        documentAdapter.submitList(profile.documents)
    }

    private fun openEditBottomSheet(profile: EmployeeProfileUiModel) {
        val sheetDialog = BottomSheetDialog(this)
        val sheetBinding = DialogEditProfileBinding.inflate(layoutInflater)
        sheetDialog.setContentView(sheetBinding.root)

        sheetBinding.etEmergencyName.setText(profile.emergencyContactName)
        sheetBinding.etEmergencyPhone.setText(profile.emergencyContactPhone)
        sheetBinding.etResidentialAddress.setText(profile.residentialAddress)

        sheetBinding.btnSaveProfileChanges.setOnClickListener {
            val name = sheetBinding.etEmergencyName.text.toString().trim()
            val phone = sheetBinding.etEmergencyPhone.text.toString().trim()
            val address = sheetBinding.etResidentialAddress.text.toString().trim()

            if (name.length < 2) {
                sheetBinding.etEmergencyName.error = getString(R.string.error_invalid_emergency_name)
                return@setOnClickListener
            }
            if (phone.length != 10 || !phone.all { it.isDigit() }) {
                sheetBinding.etEmergencyPhone.error = getString(R.string.error_invalid_emergency_phone)
                return@setOnClickListener
            }
            if (address.isEmpty()) {
                sheetBinding.etResidentialAddress.error = getString(R.string.error_empty_address)
                return@setOnClickListener
            }

            viewModel.updateEditableDetails(name, phone, address)
            sheetDialog.dismiss()
        }

        sheetDialog.show()
    }
}