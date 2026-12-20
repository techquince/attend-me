package com.techquince.payrolladmin.activity

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Base64
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.EmployeeDocumentEntity
import com.techquince.payrolladmin.databinding.ActivityAddEditStaffBinding
import com.techquince.payrolladmin.model.StaffMemberModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AddEditStaffActivity : BaseActivity() {

    private lateinit var binding: ActivityAddEditStaffBinding

    private var selectedBranchId = "BR_SURAT"
    private var selectedBranchName = "Surat HQ"
    private var selectedDept = "IT"
    private var selectedShift = "General (9:30 - 6:30)"
    private var selectedGeofence = "Branch Office Only"
    private var currentFaceStatus = "NOT_REGISTERED"
    private var existingStaff: StaffMemberModel? = null
    private var generatedEmpIdForDemo = "EMP-107"

    private var activeDocType = "AADHAAR"
    private var tempCameraUri: Uri? = null
    private var hasAadhaarDoc = false
    private var hasPanDoc = false

    private var oldEmail = ""
    private var oldBranchId = ""
    private var oldDept = ""
    private var oldDesignation = ""
    private var oldShift = ""
    private var oldGeofence = ""
    private var oldBasic = ""
    private var oldHra = ""
    private var oldAllowances = ""
    private var oldFaceStatus = ""
    private var isKycUpdatedInSession = false


    private val faceScanLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            currentFaceStatus = result.data?.getStringExtra("FACE_STATUS") ?: "APPROVED"
            updateFaceStatusUi()
            checkIfFormChanged()
        }
    }


    private val customCropLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val croppedUriStr = result.data?.getStringExtra("CROPPED_URI")
            if (!croppedUriStr.isNullOrEmpty()) {
                saveDocumentWithBase64(Uri.parse(croppedUriStr), activeDocType, isPdf = false)
            }
        }
    }

    private val galleryPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { launchCustomCrop(it) }
    }

    private val cameraCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            launchCustomCrop(tempCameraUri!!)
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openSystemCamera()
        } else {
            Toast.makeText(this, "Camera permission is required to capture document", Toast.LENGTH_SHORT).show()
        }
    }

    // 6. Direct PDF Picker Launcher
    private val pdfPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { saveDocumentWithBase64(it, activeDocType, isPdf = true) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditStaffBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWhiteStatusBar()
        setupKeyboardInsets()

        @Suppress("DEPRECATION")
        existingStaff = intent.getSerializableExtra("EDIT_STAFF") as? StaffMemberModel

        if (existingStaff != null) {
            populateEditData(existingStaff!!)
            loadExistingDocuments(existingStaff!!.empId)
            binding.btnSaveStaff.isEnabled = false
        } else {
            generatedEmpIdForDemo = intent.getStringExtra("NEXT_EMP_ID") ?: "EMP-107"
            binding.tvFormTitle.text = "Add New Staff"
            binding.btnSaveStaff.text = "Save Staff Details"
            binding.tvFormEmpId.visibility = View.GONE
            binding.btnSaveStaff.isEnabled = true
            updateFaceStatusUi()
        }

        setupTextChangeWatchers()
        setupClickListeners()
    }

    private fun setupWhiteStatusBar() {
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.WHITE
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
    }

    private fun setupKeyboardInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomOffset = maxOf(systemBars.bottom, imeInsets.bottom)

            binding.topToolbarStaffForm.updatePadding(top = systemBars.top)
            binding.bottomActionContainer.updatePadding(bottom = bottomOffset)
            insets
        }
    }

    private fun populateEditData(staff: StaffMemberModel) {
        binding.tvFormTitle.text = "Edit Staff"
        binding.btnSaveStaff.text = "Update Staff Details"
        binding.tvFormEmpId.text = staff.empId
        binding.tvFormEmpId.visibility = View.VISIBLE

        binding.etStaffName.setText(staff.name)
        binding.etStaffName.isEnabled = false
        binding.etStaffName.isFocusable = false
        binding.etStaffName.alpha = 0.65f

        binding.etStaffMobile.setText(staff.mobile)
        binding.etStaffMobile.isEnabled = false
        binding.etStaffMobile.isFocusable = false
        binding.etStaffMobile.alpha = 0.65f


        oldEmail = staff.email
        oldBranchId = staff.branchId
        oldDept = staff.department
        oldDesignation = staff.designation
        oldShift = staff.shiftName
        oldGeofence = staff.geofenceMode
        oldBasic = staff.basicSalary.toString()
        oldHra = staff.hra.toString()
        oldAllowances = staff.allowances.toString()
        oldFaceStatus = staff.faceStatus


        binding.etStaffEmail.setText(oldEmail)
        binding.etStaffDesignation.setText(oldDesignation)

        selectedBranchId = staff.branchId
        selectedBranchName = staff.branchName
        binding.tvFormBranch.text = staff.branchName

        selectedDept = staff.department
        binding.tvFormDept.text = staff.department

        selectedShift = staff.shiftName
        binding.tvFormShift.text = staff.shiftName

        selectedGeofence = staff.geofenceMode
        binding.tvFormGeofence.text = staff.geofenceMode

        binding.etBasicSalary.setText(oldBasic)
        binding.etHraSalary.setText(oldHra)
        binding.etAllowances.setText(oldAllowances)

        currentFaceStatus = staff.faceStatus
        hasAadhaarDoc = staff.hasAadhaar
        hasPanDoc = staff.hasPan
        updateFaceStatusUi()
    }

    private fun setupTextChangeWatchers() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                checkIfFormChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        }

        binding.etStaffEmail.addTextChangedListener(watcher)
        binding.etStaffDesignation.addTextChangedListener(watcher)
        binding.etBasicSalary.addTextChangedListener(watcher)
        binding.etHraSalary.addTextChangedListener(watcher)
        binding.etAllowances.addTextChangedListener(watcher)
    }

    private fun checkIfFormChanged() {
        // In Add Mode, button always stays enabled
        if (existingStaff == null) {
            binding.btnSaveStaff.isEnabled = true
            return
        }

        val currentEmail = binding.etStaffEmail.text.toString().trim()
        val currentDesignation = binding.etStaffDesignation.text.toString().trim()
        val currentBasic = binding.etBasicSalary.text.toString().trim()
        val currentHra = binding.etHraSalary.text.toString().trim().ifEmpty { "0" }
        val currentAllowances = binding.etAllowances.text.toString().trim().ifEmpty { "0" }

        val originalHraNormalized = oldHra.ifEmpty { "0" }
        val originalAllowancesNormalized = oldAllowances.ifEmpty { "0" }

        val hasAnyChange = currentEmail != oldEmail ||
                selectedBranchId != oldBranchId ||
                selectedDept != oldDept ||
                currentDesignation != oldDesignation ||
                selectedShift != oldShift ||
                selectedGeofence != oldGeofence ||
                currentBasic != oldBasic ||
                currentHra != originalHraNormalized ||
                currentAllowances != originalAllowancesNormalized ||
                currentFaceStatus != oldFaceStatus ||
                isKycUpdatedInSession

        binding.btnSaveStaff.isEnabled = hasAnyChange
    }

    private fun loadExistingDocuments(empId: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val docs = AdminDatabase.getInstance(this@AddEditStaffActivity)
                .faceDao()
                .getDocumentsForEmployee(empId)

            runOnUiThread {
                docs.forEach { doc ->
                    if (doc.docType == "AADHAAR") {
                        hasAadhaarDoc = true
                        binding.tvAadhaarStatus.text = "Uploaded (${doc.fileName})"
                        binding.tvAadhaarStatus.setTextColor(
                            ContextCompat.getColor(this@AddEditStaffActivity, R.color.status_present)
                        )
                        binding.btnUploadAadhaar.text = "Replace"
                    } else if (doc.docType == "PAN") {
                        hasPanDoc = true
                        binding.tvPanStatus.text = "Uploaded (${doc.fileName})"
                        binding.tvPanStatus.setTextColor(
                            ContextCompat.getColor(this@AddEditStaffActivity, R.color.status_present)
                        )
                        binding.btnUploadPan.text = "Replace"
                    }
                }
            }
        }
    }

    private fun updateFaceStatusUi() {
        if (currentFaceStatus == "APPROVED") {
            binding.tvFormFaceStatus.text = "Registered & Approved"
            binding.tvFormFaceStatus.setTextColor(
                ContextCompat.getColor(this, R.color.status_present)
            )
            binding.tvFormFaceSubtext.text = "Biometric face verified and locked"
            binding.btnFormRegisterFace.visibility = View.GONE
            binding.tvFormFaceLockedBadge.visibility = View.VISIBLE
        } else {
            binding.tvFormFaceStatus.text = "Not Registered"
            binding.tvFormFaceStatus.setTextColor(
                ContextCompat.getColor(this, R.color.text_secondary)
            )
            binding.tvFormFaceSubtext.text = "Scan employee face for attendance"
            binding.btnFormRegisterFace.visibility = View.VISIBLE
            binding.tvFormFaceLockedBadge.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.btnBackStaffForm.setOnClickListener { finish() }

        binding.boxSelectBranch.setOnClickListener {
            val names = arrayOf("Surat HQ", "Ahmedabad", "Vadodara")
            val ids = arrayOf("BR_SURAT", "BR_AHM", "BR_VAD")
            MaterialAlertDialogBuilder(this)
                .setTitle("Select Branch")
                .setItems(names) { _, which ->
                    selectedBranchId = ids[which]
                    selectedBranchName = names[which]
                    binding.tvFormBranch.text = names[which]
                    checkIfFormChanged()
                }
                .show()
        }

        binding.boxSelectDept.setOnClickListener {
            val depts = arrayOf("IT", "HR", "Sales", "Accounts", "Operations")
            MaterialAlertDialogBuilder(this)
                .setTitle("Select Department")
                .setItems(depts) { _, which ->
                    selectedDept = depts[which]
                    binding.tvFormDept.text = depts[which]
                    checkIfFormChanged()
                }
                .show()
        }

        binding.boxSelectShift.setOnClickListener {
            val shifts = arrayOf(
                "General (9:30 - 6:30)",
                "Morning (9:00 - 6:00)",
                "Afternoon (2:00 - 11:00)"
            )
            MaterialAlertDialogBuilder(this)
                .setTitle("Select Shift")
                .setItems(shifts) { _, which ->
                    selectedShift = shifts[which]
                    binding.tvFormShift.text = shifts[which]
                    checkIfFormChanged()
                }
                .show()
        }

        binding.boxSelectGeofence.setOnClickListener {
            val modes = arrayOf(
                "Branch Office Only",
                "Multiple Branches",
                "Field Work"
            )
            MaterialAlertDialogBuilder(this)
                .setTitle("Attendance Location Mode")
                .setItems(modes) { _, which ->
                    selectedGeofence = modes[which]
                    binding.tvFormGeofence.text = modes[which]
                    checkIfFormChanged()
                }
                .show()
        }

        binding.btnFormRegisterFace.setOnClickListener {
            val empId = existingStaff?.empId ?: generatedEmpIdForDemo
            val empName = existingStaff?.name ?: binding.etStaffName.text.toString().trim()
            val intent = Intent(this, FaceRegistrationActivity::class.java).apply {
                putExtra("TARGET_EMP_ID", empId)
                putExtra("TARGET_EMP_NAME", empName)
            }
            faceScanLauncher.launch(intent)
        }

        binding.btnUploadAadhaar.setOnClickListener {
            activeDocType = "AADHAAR"
            showDocumentUploadOptions("Upload Aadhaar Card")
        }

        binding.btnUploadPan.setOnClickListener {
            activeDocType = "PAN"
            showDocumentUploadOptions("Upload PAN Card")
        }

        binding.btnSaveStaff.setOnClickListener {
            validateAndSave()
        }
    }

    private fun showDocumentUploadOptions(title: String) {
        val options = arrayOf(
            "Take Photo",
            "Choose from Gallery",
            "Upload PDF"
        )
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                            == PackageManager.PERMISSION_GRANTED
                        ) {
                            openSystemCamera()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                    1 -> galleryPickerLauncher.launch("image/*")
                    2 -> pdfPickerLauncher.launch(arrayOf("application/pdf"))
                }
            }
            .show()
    }

    private fun openSystemCamera() {
        try {
            val tempFile = File(filesDir, "TEMP_KYC_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                tempFile
            )
            tempCameraUri = uri
            cameraCaptureLauncher.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Camera error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchCustomCrop(sourceUri: Uri) {
        val title = if (activeDocType == "AADHAAR") "Crop Aadhaar Card" else "Crop PAN Card"
        val intent = Intent(this, CustomCropActivity::class.java).apply {
            putExtra("IMAGE_URI", sourceUri.toString())
            putExtra("DOC_TITLE", title)
            putExtra("IS_ID_CARD", true)
        }
        customCropLauncher.launch(intent)
    }

    private fun saveDocumentWithBase64(sourceUri: Uri, docType: String, isPdf: Boolean) {
        val empId = existingStaff?.empId ?: generatedEmpIdForDemo
        val extension = if (isPdf) "pdf" else "jpg"
        val mimeType = if (isPdf) "application/pdf" else "image/jpeg"

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val bytes = contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                    ?: return@launch

                if (isPdf && bytes.size > 5 * 1024 * 1024) {
                    runOnUiThread {
                        Toast.makeText(this@AddEditStaffActivity, "PDF must be under 5 MB", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                val kycDir = File(filesDir, "kyc_docs").apply { if (!exists()) mkdirs() }
                val fileName = "${empId}_${docType.lowercase()}.$extension"
                val destFile = File(kycDir, fileName)
                destFile.writeBytes(bytes)

                val base64Encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val existingDoc = AdminDatabase.getInstance(this@AddEditStaffActivity)
                    .faceDao()
                    .getDocumentByType(empId, docType)

                val docEntity = EmployeeDocumentEntity(
                    documentId = existingDoc?.documentId ?: UUID.randomUUID().toString(),
                    employeeId = empId,
                    docType = docType,
                    fileName = fileName,
                    localFilePath = destFile.absolutePath,
                    mimeType = mimeType,
                    fileSizeBytes = destFile.length(),
                    base64Data = base64Encoded,
                    uploadedAt = System.currentTimeMillis() / 1000L,
                    syncStatus = "PENDING_SYNC"
                )

                AdminDatabase.getInstance(this@AddEditStaffActivity)
                    .faceDao()
                    .saveEmployeeDocument(docEntity)

                runOnUiThread {
                    isKycUpdatedInSession = true
                    if (docType == "AADHAAR") {
                        hasAadhaarDoc = true
                        binding.tvAadhaarStatus.text = "Uploaded ($fileName)"
                        binding.tvAadhaarStatus.setTextColor(
                            ContextCompat.getColor(this@AddEditStaffActivity, R.color.status_present)
                        )
                        binding.btnUploadAadhaar.text = "Replace"
                    } else {
                        hasPanDoc = true
                        binding.tvPanStatus.text = "Uploaded ($fileName)"
                        binding.tvPanStatus.setTextColor(
                            ContextCompat.getColor(this@AddEditStaffActivity, R.color.status_present)
                        )
                        binding.btnUploadPan.text = "Replace"
                    }
                    checkIfFormChanged()
                    Toast.makeText(this@AddEditStaffActivity, "$docType saved", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@AddEditStaffActivity, "Error saving document", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun validateAndSave() {
        // Preserve original Name & Mobile if editing existing staff
        val name = existingStaff?.name ?: binding.etStaffName.text.toString().trim()
        val mobile = existingStaff?.mobile ?: binding.etStaffMobile.text.toString().trim()
        val email = binding.etStaffEmail.text.toString().trim()
        val designation = binding.etStaffDesignation.text.toString().trim()
        val basicStr = binding.etBasicSalary.text.toString().trim()

        if (name.isEmpty()) {
            binding.etStaffName.error = "Enter full name"
            return
        }
        if (mobile.length != 10) {
            binding.etStaffMobile.error = "Enter valid 10-digit mobile number"
            return
        }
        if (designation.isEmpty()) {
            binding.etStaffDesignation.error = "Enter designation"
            return
        }
        val basic = basicStr.toIntOrNull()
        if (basic == null || basic <= 0) {
            binding.etBasicSalary.error = "Enter valid basic salary"
            return
        }

        val hra = binding.etHraSalary.text.toString().trim().toIntOrNull() ?: 0
        val allowances = binding.etAllowances.text.toString().trim().toIntOrNull() ?: 0
        val todayStr = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())

        val staffModel = StaffMemberModel(
            empId = existingStaff?.empId ?: generatedEmpIdForDemo,
            name = name,
            mobile = mobile,
            email = email.ifEmpty { "notprovided@techquince.com" },
            department = selectedDept,
            designation = designation,
            branchId = selectedBranchId,
            branchName = selectedBranchName,
            reportingManager = existingStaff?.reportingManager ?: "Rajesh Patel",
            joiningDate = existingStaff?.joiningDate ?: todayStr,
            shiftName = selectedShift,
            geofenceMode = selectedGeofence,
            faceStatus = currentFaceStatus,
            basicSalary = basic,
            hra = hra,
            allowances = allowances,
            isActive = existingStaff?.isActive ?: true,
            hasAadhaar = hasAadhaarDoc,
            hasPan = hasPanDoc
        )

        val resultIntent = Intent().putExtra("STAFF_DATA", staffModel)
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }
}