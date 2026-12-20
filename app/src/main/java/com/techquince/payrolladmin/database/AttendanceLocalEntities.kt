package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.techquince.payrolladmin.model.DailyAttendanceModel
import com.techquince.payrolladmin.model.RegularisationRequestModel

@Entity(tableName = "daily_attendance")
data class DailyAttendanceEntity(
    @PrimaryKey val recordId: String,
    val empId: String,
    val empName: String,
    val department: String,
    val branchId: String,
    val branchName: String,
    val dateStr: String,
    val shiftName: String,
    val punchInTime: String,
    val punchOutTime: String,
    val status: String,
    val lateMinutes: Int,
    val authMethod: String,
    val isInsideGeofence: Boolean,
    val distanceMeters: Int,
    val isManuallyEdited: Boolean,
    val editedByNote: String
) {
    fun toModel() = DailyAttendanceModel(
        recordId, empId, empName, department, branchId, branchName,
        dateStr, shiftName, punchInTime, punchOutTime, status,
        lateMinutes, authMethod, isInsideGeofence, distanceMeters,
        isManuallyEdited, editedByNote
    )

    companion object {
        fun fromModel(m: DailyAttendanceModel) = DailyAttendanceEntity(
            m.recordId, m.empId, m.empName, m.department, m.branchId, m.branchName,
            m.dateStr, m.shiftName, m.punchInTime, m.punchOutTime, m.status,
            m.lateMinutes, m.authMethod, m.isInsideGeofence, m.distanceMeters,
            m.isManuallyEdited, m.editedByNote
        )
    }
}

@Entity(tableName = "regularisation_requests")
data class RegularisationRequestEntity(
    @PrimaryKey val requestId: String,
    val empId: String,
    val empName: String,
    val requesterRole: String,
    val branchId: String,
    val branchName: String,
    val dateStr: String,
    val requestType: String,
    val originalTime: String,
    val requestedTime: String,
    val requestedInOnly: String,
    val requestedOutOnly: String,
    val distanceMeters: Int,
    val reason: String,
    val status: String,
    val actionByText: String
) {
    fun toModel() = RegularisationRequestModel(
        requestId, empId, empName, requesterRole, branchId, branchName,
        dateStr, requestType, originalTime, requestedTime,
        requestedInOnly, requestedOutOnly, distanceMeters, reason, status, actionByText
    )

    companion object {
        fun fromModel(m: RegularisationRequestModel) = RegularisationRequestEntity(
            m.requestId, m.empId, m.empName, m.requesterRole, m.branchId, m.branchName,
            m.dateStr, m.requestType, m.originalTime, m.requestedTime,
            m.requestedInOnly, m.requestedOutOnly, m.distanceMeters, m.reason, m.status, m.actionByText
        )
    }
}