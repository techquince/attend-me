package com.techquince.payrolladmin.model

data class DashboardKpiData(
    val totalStaff: Int,
    val presentCount: Int,
    val absentCount: Int,
    val onLeaveCount: Int,
    val lateCount: Int,
    val onBreakCount: Int,
    val pendingLeaves: Int,
    val pendingRegularisations: Int
)
data class BranchAttendanceModel(
    val branchId: String,
    val branchName: String,
    val presentCount: Int,
    val totalCount: Int
) {
    val percentage: Int
        get() = if (totalCount > 0) (presentCount * 100) / totalCount else 0
}