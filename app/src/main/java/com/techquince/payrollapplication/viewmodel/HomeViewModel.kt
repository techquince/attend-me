package com.techquince.payrollapplication.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

data class TodayPunchUiState(
    val isPunchedIn: Boolean = false,
    val punchInTime: String = "--:--",
    val punchOutTime: String = "--:--",
    val punchInMillis: Long = 0L,
    val workedHoursText: String = "00h 00m",
    val statusLabel: String = "Not Punched In"
)

class HomeViewModel : ViewModel() {

    private val _monthlySummary = MutableLiveData<MonthlyDashboardSummary>()
    val monthlySummary: LiveData<MonthlyDashboardSummary> = _monthlySummary

    private val _todayPunchState = MutableLiveData(TodayPunchUiState())
    val todayPunchState: LiveData<TodayPunchUiState> = _todayPunchState

    init {
        loadMonthlySummary()
    }

    fun toggleDummyPunch() {
        val current = _todayPunchState.value ?: TodayPunchUiState()
        val nowMillis = System.currentTimeMillis()
        val timeText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(nowMillis))

        if (!current.isPunchedIn) {
            _todayPunchState.value = current.copy(
                isPunchedIn = true,
                punchInTime = if (current.punchInTime == "--:--") timeText else current.punchInTime,
                punchOutTime = "--:--",
                punchInMillis = nowMillis,
                statusLabel = "Punched In"
            )
        } else {
            val diffMillis = (nowMillis - current.punchInMillis).coerceAtLeast(0L)
            val totalMins = (diffMillis / (1000 * 60)).toInt()
            val formattedHrs = String.format(Locale.getDefault(), "%02dh %02dm", totalMins / 60, totalMins % 60)

            _todayPunchState.value = current.copy(
                isPunchedIn = false,
                punchOutTime = timeText,
                workedHoursText = formattedHrs,
                statusLabel = "Punched Out"
            )
        }
    }

    private fun loadMonthlySummary() {
        val monthFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())
        val present = 18
        val absent = 1
        val late = 1
        val totalWorkingDays = 22
        val percentage = ((present.toFloat() / (present + absent)) * 100).toInt().coerceIn(0, 100)

        _monthlySummary.value = MonthlyDashboardSummary(
            monthLabel = monthFormat.format(Date()),
            attendancePercent = percentage,
            workedHoursText = "148h 30m / 176h 00m",
            workingDaysText = "$present of $totalWorkingDays Days  •  02 Leaves Left",
            presentCount = present,
            absentCount = absent,
            lateCount = late,
            overtimeHours = 3
        )
    }
}