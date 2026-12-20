package com.techquince.payrollapplication.model

enum class LeaveApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED
}

data class LeaveRequestItem(
    val id: String,
    val leaveType: String,
    val dateRange: String,
    val daysCountText: String, // e.g., "2 Days" or "0.5 Day (First Half)"
    val reason: String,
    val appliedOn: String,
    val status: LeaveApprovalStatus
)