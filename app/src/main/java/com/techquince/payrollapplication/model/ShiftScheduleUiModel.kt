package com.techquince.payrollapplication.model

data class ShiftScheduleUiModel(
    val currentShiftName: String,
    val shiftStartTime: String,
    val shiftEndTime: String,
    val breakTimings: String,
    val weeklyOff: String,
    val assignedBranch: String,
    val shiftChangeNotice: String?,
    val upcomingRoster: List<UpcomingRosterItem>
)

data class UpcomingRosterItem(
    val dateLabel: String,
    val dayName: String,
    val shiftName: String,
    val shiftTiming: String,
    val isWeeklyOff: Boolean,
    val isModifiedShift: Boolean
)