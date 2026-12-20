package com.techquince.payrolladmin.model

import java.io.Serializable

data class DailyAttendanceModel(
    val recordId: String,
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
    val lateMinutes: Int = 0,
    val authMethod: String,
    val isInsideGeofence: Boolean = true,
    val distanceMeters: Int = 0,
    val isManuallyEdited: Boolean = false,
    val editedByNote: String = ""
) : Serializable

data class RegularisationRequestModel(
    val requestId: String,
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
    val distanceMeters: Int = 0,
    val reason: String,
    var status: String = "PENDING",
    var actionByText: String = ""
) : Serializable