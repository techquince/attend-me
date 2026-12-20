package com.techquince.payrolladmin.activity

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.EmployeeDocumentEntity
import com.techquince.payrolladmin.databinding.ActivityStaffDetailBinding
import com.techquince.payrolladmin.model.StaffMemberModel
import com.techquince.payrolladmin.utils.AdminSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class StaffDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityStaffDetailBinding
    private lateinit var sessionManager: AdminSessionManager
    private lateinit var currentStaff: StaffMemberModel

    private var aadhaarDoc: EmployeeDocumentEntity? = null
    private var panDoc: EmployeeDocumentEntity? = null

    private val editStaffLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val updated = result.data?.getSerializableExtra("STAFF_DATA") as? StaffMemberModel
            if (updated != null) {
                currentStaff = updated
                bindStaffData()
                loadEmployeeKycDocs()
                setResult(Activity.RESULT_OK, Intent().putExtra("STAFF_DATA", currentStaff))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStaffDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("DEPRECATION")
        window.statusBarColor = Color.WHITE
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        sessionManager = AdminSessionManager(this)

        @Suppress("DEPRECATION")
        val staff = intent.getSerializableExtra("STAFF_DETAIL") as? StaffMemberModel
        if (staff == null) {
            finish()
            return
        }
        currentStaff = staff

        setupRoleVisibility()
        bindStaffData()
        loadEmployeeKycDocs()
        setupListeners()
    }

    private fun setupRoleVisibility() {
        val isBranchManager = sessionManager.getAdminRole() == "BRANCH_MANAGER"
        binding.layoutDetailSalarySection.visibility = if (isBranchManager) View.GONE else View.VISIBLE
        binding.layoutDetailBottomActions.visibility = if (isBranchManager) View.GONE else View.VISIBLE
    }

    private fun bindStaffData() {
        binding.tvDetailName.text = currentStaff.name
        binding.tvDetailRole.text = "${currentStaff.designation} • ${currentStaff.department}"
        binding.tvDetailEmpId.text = "Employee ID: ${currentStaff.empId}"

        if (currentStaff.isActive) {
            binding.tvDetailStatus.text = "Active"
            binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.status_present))
            binding.btnToggleStaffStatus.text = "Deactivate"
            binding.btnToggleStaffStatus.setTextColor(ContextCompat.getColor(this, R.color.status_absent))
        } else {
            binding.tvDetailStatus.text = "Inactive"
            binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.status_absent))
            binding.btnToggleStaffStatus.text = "Reactivate"
            binding.btnToggleStaffStatus.setTextColor(ContextCompat.getColor(this, R.color.status_present))
        }

        val formattedFaceStatus = when (currentStaff.faceStatus) {
            "APPROVED" -> "Approved"
            "PENDING" -> "Pending Approval"
            else -> "Not Registered"
        }

        binding.tvDetailMobile.text = "Mobile: ${currentStaff.mobile}"
        binding.tvDetailEmail.text = "Email: ${currentStaff.email}"
        binding.tvDetailBranch.text = "Branch: ${currentStaff.branchName}"
        binding.tvDetailShift.text = "Shift: ${currentStaff.shiftName}"
        binding.tvDetailGeofence.text = "Location Mode: ${currentStaff.geofenceMode}"
        binding.tvDetailFace.text = "Face Registration: $formattedFaceStatus"

        binding.tvDetailBasic.text = "Basic Salary: ₹${currentStaff.basicSalary}"
        binding.tvDetailHra.text = "HRA: ₹${currentStaff.hra}"
        binding.tvDetailAllowance.text = "Special Allowances: ₹${currentStaff.allowances}"
        binding.tvDetailNetSalary.text = "Net Monthly Salary: ₹${currentStaff.netSalary}"
    }

    private fun loadEmployeeKycDocs() {
        lifecycleScope.launch(Dispatchers.IO) {
            val docs = AdminDatabase.getInstance(this@StaffDetailActivity)
                .faceDao()
                .getDocumentsForEmployee(currentStaff.empId)

            aadhaarDoc = docs.find { it.docType == "AADHAAR" }
            panDoc = docs.find { it.docType == "PAN" }

            runOnUiThread {
                if (aadhaarDoc != null) {
                    binding.tvDetailAadhaarStatus.text = "Uploaded (${aadhaarDoc!!.fileName})"
                    binding.tvDetailAadhaarStatus.setTextColor(
                        ContextCompat.getColor(this@StaffDetailActivity, R.color.status_present)
                    )
                    binding.btnViewAadhaar.visibility = View.VISIBLE
                } else {
                    binding.tvDetailAadhaarStatus.text = "Not Uploaded"
                    binding.tvDetailAadhaarStatus.setTextColor(
                        ContextCompat.getColor(this@StaffDetailActivity, R.color.text_secondary)
                    )
                    binding.btnViewAadhaar.visibility = View.GONE
                }

                if (panDoc != null) {
                    binding.tvDetailPanStatus.text = "Uploaded (${panDoc!!.fileName})"
                    binding.tvDetailPanStatus.setTextColor(
                        ContextCompat.getColor(this@StaffDetailActivity, R.color.status_present)
                    )
                    binding.btnViewPan.visibility = View.VISIBLE
                } else {
                    binding.tvDetailPanStatus.text = "Not Uploaded"
                    binding.tvDetailPanStatus.setTextColor(
                        ContextCompat.getColor(this@StaffDetailActivity, R.color.text_secondary)
                    )
                    binding.btnViewPan.visibility = View.GONE
                }
            }
        }
    }

    private fun setupListeners() {
        binding.btnBackDetail.setOnClickListener { finish() }

        binding.btnEditStaffFromDetail.setOnClickListener {
            val intent = Intent(this, AddEditStaffActivity::class.java)
            intent.putExtra("EDIT_STAFF", currentStaff)
            editStaffLauncher.launch(intent)
        }

        binding.btnToggleStaffStatus.setOnClickListener {
            currentStaff = currentStaff.copy(isActive = !currentStaff.isActive)
            bindStaffData()
            setResult(Activity.RESULT_OK, Intent().putExtra("STAFF_DATA", currentStaff))
        }

        binding.btnViewAadhaar.setOnClickListener {
            aadhaarDoc?.let { doc ->
                startActivity(Intent(this, KycPreviewActivity::class.java).apply {
                    putExtra("DOC_TITLE", "${currentStaff.name} - Aadhaar Card")
                    putExtra("FILE_PATH", doc.localFilePath)
                    putExtra("MIME_TYPE", doc.mimeType)
                })
            }
        }

        binding.btnViewPan.setOnClickListener {
            panDoc?.let { doc ->
                startActivity(Intent(this, KycPreviewActivity::class.java).apply {
                    putExtra("DOC_TITLE", "${currentStaff.name} - PAN Card")
                    putExtra("FILE_PATH", doc.localFilePath)
                    putExtra("MIME_TYPE", doc.mimeType)
                })
            }
        }
    }
}