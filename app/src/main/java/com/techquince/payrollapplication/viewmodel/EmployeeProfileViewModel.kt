package com.techquince.payrollapplication.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.techquince.payrollapplication.model.EmployeeDocumentItem
import com.techquince.payrollapplication.model.EmployeeProfileUiModel

class EmployeeProfileViewModel : ViewModel() {

    private val _profileState = MutableLiveData<EmployeeProfileUiModel>()
    val profileState: LiveData<EmployeeProfileUiModel> = _profileState

    private val _updateSuccessEvent = MutableLiveData<Boolean>()
    val updateSuccessEvent: LiveData<Boolean> = _updateSuccessEvent

    init {
        loadEmployeeProfile()
    }

    private fun loadEmployeeProfile() {
        val sampleDocs = listOf(
            EmployeeDocumentItem(
                id = "doc_1",
                title = "Aadhaar Card",
                maskedReference = "XXXX-XXXX-4821",
                fileMeta = "PDF  •  1.2 MB",
                status = "Verified",
                isRestricted = true,
                downloadUrl = ""
            ),
            EmployeeDocumentItem(
                id = "doc_2",
                title = "PAN Card",
                maskedReference = "XXXXX8492K",
                fileMeta = "PDF  •  840 KB",
                status = "Verified",
                isRestricted = true,
                downloadUrl = ""
            ),
            EmployeeDocumentItem(
                id = "doc_3",
                title = "Appointment & Offer Letter",
                maskedReference = "HR/2024/1024",
                fileMeta = "PDF  •  2.1 MB",
                status = "Verified",
                isRestricted = false,
                downloadUrl = ""
            )
        )

        _profileState.value = EmployeeProfileUiModel(
            employeeId = "IU-0047",
            fullName = "Shah Samarth",
            initials = "SS",
            profilePhotoUrl = null,
            mobileNumber = "+91 9726513204",
            email = "samarthsh2002@gamail.com",
            dateOfJoining = "15 november 2026",
            designation = "Android Developer",
            department = "Engineering",
            branch = "Vadodra HQ",
            reportingManager = "Sarvagna Mehta (Tech Lead)",
            employmentStatus = "Active • Confirmed",
            emergencyContactName = "SuketuBhai",
            emergencyContactPhone = "9978196399",
            residentialAddress = "B/22, Kotiyark Society,Bayad - 383325",
            documents = sampleDocs
        )
    }

    fun updateEditableDetails(
        emergencyName: String,
        emergencyPhone: String,
        address: String
    ) {
        val current = _profileState.value ?: return
        _profileState.value = current.copy(
            emergencyContactName = emergencyName.trim(),
            emergencyContactPhone = emergencyPhone.trim(),
            residentialAddress = address.trim()
        )
        _updateSuccessEvent.value = true
    }

    fun consumeUpdateEvent() {
        _updateSuccessEvent.value = false
    }
}