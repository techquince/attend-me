package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.techquince.payrolladmin.model.StaffMemberModel

@Entity(tableName = "staff_members")
data class StaffMemberEntity(
    @PrimaryKey val empId: String,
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
    val isActive: Boolean,
    val hasAadhaar: Boolean,
    val hasPan: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = StaffMemberModel(
        empId = empId,
        name = name,
        mobile = mobile,
        email = email,
        department = department,
        designation = designation,
        branchId = branchId,
        branchName = branchName,
        reportingManager = reportingManager,
        joiningDate = joiningDate,
        shiftName = shiftName,
        geofenceMode = geofenceMode,
        faceStatus = faceStatus,
        basicSalary = basicSalary,
        hra = hra,
        allowances = allowances,
        isActive = isActive,
        hasAadhaar = hasAadhaar,
        hasPan = hasPan
    )

    companion object {
        fun fromModel(m: StaffMemberModel) = StaffMemberEntity(
            empId = m.empId,
            name = m.name,
            mobile = m.mobile,
            email = m.email,
            department = m.department,
            designation = m.designation,
            branchId = m.branchId,
            branchName = m.branchName,
            reportingManager = m.reportingManager,
            joiningDate = m.joiningDate,
            shiftName = m.shiftName,
            geofenceMode = m.geofenceMode,
            faceStatus = m.faceStatus,
            basicSalary = m.basicSalary,
            hra = m.hra,
            allowances = m.allowances,
            isActive = m.isActive,
            hasAadhaar = m.hasAadhaar,
            hasPan = m.hasPan
        )
    }
}