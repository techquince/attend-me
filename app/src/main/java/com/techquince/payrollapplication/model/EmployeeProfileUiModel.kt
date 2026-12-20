package com.techquince.payrollapplication.model

data class EmployeeProfileUiModel(

val employeeId: String,
val fullName: String,
val initials: String,
val profilePhotoUrl: String?,
val mobileNumber: String,
val email: String,
val dateOfJoining: String,
val designation: String,
val department: String,
val branch: String,
val reportingManager: String,
val employmentStatus: String,
val emergencyContactName: String,
val emergencyContactPhone: String,
val residentialAddress: String,
val documents: List<EmployeeDocumentItem>

)

data class EmployeeDocumentItem(
    val id: String,
    val title: String,
    val maskedReference: String,
    val fileMeta: String,
    val status: String,
    val isRestricted: Boolean,
    val downloadUrl: String
)
