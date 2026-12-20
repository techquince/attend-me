package com.techquince.payrollapplication.model

data class LeaveBalanceItem(
    val code: String,      // e.g., "CL", "SL", "EL", "PL", "CO", "LWP"
    val name: String,      // e.g., "Casual Leave"
    val available: Double, // e.g., 6.5
    val total: Double,     // e.g., 12.0
    val colorResId: Int
)