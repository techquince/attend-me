package com.techquince.payrollapplication.model

enum class DayStatus {
    EMPTY,
    PRESENT,
    ABSENT,
    HALF_DAY,
    PAID_LEAVE,
    UNPAID_LEAVE,
    WEEKLY_OFF,
    PUBLIC_HOLIDAY,
    LATE_ARRIVAL,
    EARLY_DEPARTURE,
    PENDING_REGULARISATION,
    HOLIDAY_WORKING,
    UPCOMING
}

data class CalendarDayCell(
    val day: Int,
    val status: DayStatus,
    val dateLabel: String = "",
    val shiftName: String = "General Shift (09:30 AM - 06:30 PM)",
    val punchIn: String = "--:--",
    val punchOut: String = "--:--",
    val workingHrs: String = "00h 00m",
    val breakDuration: String = "--",
    val overtime: String = "00h 00m",
    val lateEarly: String = "--",
    val hasOvertime: Boolean = false
)