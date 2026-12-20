package com.techquince.payrollapplication.model
data class AnnouncementModel(
    val id: String,
    val title: String,
    val category: String, // e.g. "Urgent", "Holiday", "Payroll", "General"
    val dateText: String,
    val summary: String,
    val fullMessage: String,
    var isRead: Boolean = false
)