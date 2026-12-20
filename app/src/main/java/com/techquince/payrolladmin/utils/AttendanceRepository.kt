package com.techquince.payrolladmin.utils

import android.content.Context
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.DailyAttendanceEntity
import com.techquince.payrolladmin.database.RegularisationRequestEntity
import com.techquince.payrolladmin.model.DailyAttendanceModel
import com.techquince.payrolladmin.model.RegularisationRequestModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AttendanceRepository {

    val dailyAttendanceList = mutableListOf<DailyAttendanceModel>()
    val correctionRequestsList = mutableListOf<RegularisationRequestModel>()

    suspend fun initFromDatabase(context: Context) {
        val dao = AdminDatabase.getInstance(context).adminDataDao()
        val dbDaily = dao.getAllDailyAttendance()
        val dbReqs = dao.getAllRegularisationRequests()

        if (dbDaily.isEmpty() && dbReqs.isEmpty()) {
            ensureSampleDataLoaded()
            dao.insertAllDailyAttendance(dailyAttendanceList.map { DailyAttendanceEntity.fromModel(it) })
            dao.insertAllRequests(correctionRequestsList.map { RegularisationRequestEntity.fromModel(it) })
        } else {
            dailyAttendanceList.clear()
            dailyAttendanceList.addAll(dbDaily.map { it.toModel() })
            correctionRequestsList.clear()
            correctionRequestsList.addAll(dbReqs.map { it.toModel() })
        }
    }

    fun ensureSampleDataLoaded() {
        if (dailyAttendanceList.isNotEmpty()) return

        dailyAttendanceList.addAll(
            listOf(
                DailyAttendanceModel(
                    recordId = "ATT-01", empId = "EMP-101", empName = "Shah Samarth",
                    department = "IT", branchId = "BR_SURAT", branchName = "Surat HQ",
                    dateStr = "04 Dec 2026", shiftName = "General (9:30 - 6:30)",
                    punchInTime = "09:28 AM", punchOutTime = "Working...",
                    status = "PRESENT", authMethod = "FACE_VERIFIED",
                    isInsideGeofence = true, distanceMeters = 22
                ),
                DailyAttendanceModel(
                    recordId = "ATT-02", empId = "EMP-102", empName = "Arth patel",
                    department = "HR", branchId = "BR_SURAT", branchName = "Surat HQ",
                    dateStr = "04 Dec 2026", shiftName = "General (9:30 - 6:30)",
                    punchInTime = "09:52 AM", punchOutTime = "Working...",
                    status = "LATE", lateMinutes = 22, authMethod = "FACE_VERIFIED",
                    isInsideGeofence = true, distanceMeters = 18
                ),
                DailyAttendanceModel(
                    recordId = "ATT-03", empId = "EMP-103", empName = "Deep Prajapati",
                    department = "Sales", branchId = "BR_AHM", branchName = "Ahmedabad",
                    dateStr = "04 Dec 2026", shiftName = "General (9:30 - 6:30)",
                    punchInTime = "09:35 AM", punchOutTime = "Working...",
                    status = "PRESENT", authMethod = "MOBILE_GPS",
                    isInsideGeofence = false, distanceMeters = 1850
                ),
                DailyAttendanceModel(
                    recordId = "ATT-04", empId = "EMP-104", empName = "Sager Patel",
                    department = "Accounts", branchId = "BR_SURAT", branchName = "Surat HQ",
                    dateStr = "04 Dec 2026", shiftName = "General (9:30 - 6:30)",
                    punchInTime = "--:--", punchOutTime = "--:--",
                    status = "ABSENT", authMethod = "NONE",
                    isInsideGeofence = false, distanceMeters = 1400
                ),
                DailyAttendanceModel(
                    recordId = "ATT-05", empId = "EMP-105", empName = "Vikram Joshi",
                    department = "Operations", branchId = "BR_VAD", branchName = "Vadodara",
                    dateStr = "04 Dec 2026", shiftName = "General (9:30 - 6:30)",
                    punchInTime = "--:--", punchOutTime = "--:--",
                    status = "ON_LEAVE", authMethod = "NONE",
                    isInsideGeofence = true, distanceMeters = 0
                )
            )
        )

        correctionRequestsList.addAll(
            listOf(
                RegularisationRequestModel(
                    requestId = "REQ-201", empId = "EMP-104", empName = "Gopal Shaha",
                    requesterRole = "EMPLOYEE", branchId = "BR_SURAT", branchName = "Surat HQ",
                    dateStr = "04 Dec 2026", requestType = "Missed Punch-In",
                    originalTime = "In: --:-- • Out: --:--",
                    requestedTime = "Req: In 09:30 AM • Out Working...",
                    requestedInOnly = "09:30 AM", requestedOutOnly = "Working...",
                    distanceMeters = 30,
                    reason = "Camera focus issue at front desk during morning rush"
                ),
                RegularisationRequestModel(
                    requestId = "REQ-202", empId = "EMP-102", empName = "Kevin Patel (HR Admin)",
                    requesterRole = "HR_ADMIN", branchId = "BR_SURAT", branchName = "Surat HQ",
                    dateStr = "04 Dec 2026", requestType = "Wrong Punch Time",
                    originalTime = "In: 09:52 AM • Out: Working...",
                    requestedTime = "Req: In 09:30 AM • Out Working...",
                    requestedInOnly = "09:30 AM", requestedOutOnly = "Working...",
                    distanceMeters = 15,
                    reason = "Entered office on time, biometric sync delayed"
                ),
                RegularisationRequestModel(
                    requestId = "REQ-203", empId = "EMP-106", empName = "Karan Goswami",
                    requesterRole = "EMPLOYEE", branchId = "BR_AHM", branchName = "Ahmedabad",
                    dateStr = "04 Dec 2026", requestType = "Location Exception",
                    originalTime = "In: --:-- • Out: --:--",
                    requestedTime = "Req: In 09:40 AM • Out 06:30 PM",
                    requestedInOnly = "09:40 AM", requestedOutOnly = "06:30 PM",
                    distanceMeters = 2400,
                    reason = "Direct client visit at SG Highway branch"
                )
            )
        )
    }

    fun canCurrentUserApprove(currentAdminRole: String, request: RegularisationRequestModel): Boolean {
        return when (currentAdminRole) {
            "COMPANY_OWNER" -> true
            "HR_ADMIN" -> request.requesterRole != "HR_ADMIN"
            "BRANCH_MANAGER" -> request.requesterRole == "EMPLOYEE"
            else -> false
        }
    }

    fun processRequest(
        requestId: String,
        isApproved: Boolean,
        approverRoleLabel: String,
        dateLabel: String,
        context: Context? = null
    ) {
        val req = correctionRequestsList.find { it.requestId == requestId } ?: return
        req.status = if (isApproved) "APPROVED" else "REJECTED"
        req.actionByText = if (isApproved) {
            "Approved by $approverRoleLabel • $dateLabel"
        } else {
            "Rejected by $approverRoleLabel • $dateLabel"
        }

        var updatedAtt: DailyAttendanceModel? = null
        if (isApproved) {
            val attIndex = dailyAttendanceList.indexOfFirst { it.empId == req.empId }
            if (attIndex >= 0) {
                val old = dailyAttendanceList[attIndex]
                updatedAtt = old.copy(
                    punchInTime = req.requestedInOnly,
                    punchOutTime = req.requestedOutOnly,
                    status = "PRESENT",
                    lateMinutes = 0,
                    authMethod = "FACE_VERIFIED",
                    isInsideGeofence = true,
                    isManuallyEdited = true,
                    editedByNote = "Regularised by $approverRoleLabel"
                )
                dailyAttendanceList[attIndex] = updatedAtt
            }
        }

        context?.let { ctx ->
            CoroutineScope(Dispatchers.IO).launch {
                val dao = AdminDatabase.getInstance(ctx).adminDataDao()
                dao.upsertRequest(RegularisationRequestEntity.fromModel(req))
                updatedAtt?.let { dao.upsertDailyAttendance(DailyAttendanceEntity.fromModel(it)) }
            }
        }
    }

    fun saveManualEdit(record: DailyAttendanceModel, context: Context) {
        val idx = dailyAttendanceList.indexOfFirst { it.recordId == record.recordId }
        if (idx >= 0) {
            dailyAttendanceList[idx] = record
        }
        CoroutineScope(Dispatchers.IO).launch {
            AdminDatabase.getInstance(context)
                .adminDataDao()
                .upsertDailyAttendance(DailyAttendanceEntity.fromModel(record))
        }
    }
}