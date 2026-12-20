package com.techquince.payrollapplication.model

data class NotificationModel(
    val id: String,
    val title: String,
    val message: String,
    val timeText: String,
    val category: String, // "ALL", "ATTENDANCE", "LEAVES", "PAYROLL", "ANNOUNCEMENTS"
    val isRead: Boolean = false
)