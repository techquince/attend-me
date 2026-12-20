package com.techquince.payrollapplication.model

data class MonthlyDashboardSummary(
    val monthLabel: String,
    val attendancePercent: Int,
    val workedHoursText: String,
    val workingDaysText: String,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val overtimeHours: Int
)
