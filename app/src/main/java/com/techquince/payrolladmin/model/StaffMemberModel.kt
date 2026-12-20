package com.techquince.payrolladmin.model

import java.io.Serializable

data class StaffMemberModel(
    val empId: String,
    val name: String,
    val mobile: String,
    val email: String,
    val department: String,
    val designation: String,
    val branchId: String,
    val branchName: String,
    val reportingManager: String,
    val joiningDate: String,
    val shiftName: String,
    val geofenceMode: String,
    val faceStatus: String,
    val basicSalary: Int,
    val hra: Int,
    val allowances: Int,
    val isActive: Boolean = true,
    val hasAadhaar: Boolean = false,
    val hasPan: Boolean = false
) : Serializable {
    val netSalary: Int
        get() = basicSalary + hra + allowances
}