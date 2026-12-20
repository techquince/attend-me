package com.techquince.payrollapplication.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.techquince.payrollapplication.model.CalendarDayCell
import com.techquince.payrollapplication.model.DayStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class AttendanceSummaryCount(
    val present: Int = 0,
    val absent: Int = 0,
    val late: Int = 0,
    val overtimeDays: Int = 0
)

class AttendanceViewModel : ViewModel() {

    private val currentCalendar: Calendar = Calendar.getInstance()

    private val _monthTitle = MutableLiveData<String>()
    val monthTitle: LiveData<String> = _monthTitle

    private val _monthCells = MutableLiveData<List<CalendarDayCell>>(emptyList())
    val monthCells: LiveData<List<CalendarDayCell>> = _monthCells

    private val _selectedDay = MutableLiveData(currentCalendar.get(Calendar.DAY_OF_MONTH))
    val selectedDay: LiveData<Int> = _selectedDay

    private val _todayDay = MutableLiveData<Int>()
    val todayDay: LiveData<Int> = _todayDay

    private val _activeFilter = MutableLiveData<String?>(null)
    val activeFilter: LiveData<String?> = _activeFilter

    private val _summaryCounts = MutableLiveData(AttendanceSummaryCount())
    val summaryCounts: LiveData<AttendanceSummaryCount> = _summaryCounts

    private val _selectedDayCell = MutableLiveData<CalendarDayCell?>()
    val selectedDayCell: LiveData<CalendarDayCell?> = _selectedDayCell

    private val _filteredHistory = MutableLiveData<List<CalendarDayCell>>(emptyList())
    val filteredHistory: LiveData<List<CalendarDayCell>> = _filteredHistory

    init {
        loadMonthData()
    }

    fun changeMonth(offset: Int) {
        currentCalendar.add(Calendar.MONTH, offset)
        _selectedDay.value = 1
        loadMonthData()
    }

    fun selectDay(day: Int) {
        if (day <= 0) return
        _selectedDay.value = day
        val cells = _monthCells.value.orEmpty()
        _selectedDayCell.value = cells.firstOrNull { it.day == day }
    }

    fun toggleFilter(filterKey: String?) {
        val nextFilter = if (_activeFilter.value == filterKey) null else filterKey
        _activeFilter.value = nextFilter

        val cells = _monthCells.value.orEmpty()
        if (nextFilter != null) {
            val firstMatch = cells.firstOrNull { matchesFilter(it, nextFilter) }
            if (firstMatch != null) {
                _selectedDay.value = firstMatch.day
                _selectedDayCell.value = firstMatch
            }
        }
        refreshFilteredHistory()
    }

    fun submitRegularisation(day: Int) {
        val updated = _monthCells.value.orEmpty().map { cell ->
            if (cell.day == day) cell.copy(status = DayStatus.PENDING_REGULARISATION) else cell
        }
        _monthCells.value = updated
        updateSummary(updated)
        refreshFilteredHistory()
        _selectedDayCell.value = updated.firstOrNull { it.day == _selectedDay.value }
    }

    fun getFormattedFullDate(day: Int): String {
        val detailCal = currentCalendar.clone() as Calendar
        detailCal.set(Calendar.DAY_OF_MONTH, day)
        return SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(detailCal.time)
    }

    private fun loadMonthData() {
        val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        _monthTitle.value = monthFormat.format(currentCalendar.time)

        val todayCal = Calendar.getInstance()
        val isCurrentMonth =
            todayCal.get(Calendar.YEAR) == currentCalendar.get(Calendar.YEAR) &&
                    todayCal.get(Calendar.MONTH) == currentCalendar.get(Calendar.MONTH)
        _todayDay.value = if (isCurrentMonth) todayCal.get(Calendar.DAY_OF_MONTH) else -1

        val tempCal = currentCalendar.clone() as Calendar
        tempCal.set(Calendar.DAY_OF_MONTH, 1)

        val firstDayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK) - 1
        val maxDays = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val fullDateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())

        val cells = mutableListOf<CalendarDayCell>()
        repeat(firstDayOfWeek) { cells.add(CalendarDayCell(0, DayStatus.EMPTY)) }

        for (day in 1..maxDays) {
            tempCal.set(Calendar.DAY_OF_MONTH, day)
            val dow = tempCal.get(Calendar.DAY_OF_WEEK)
            val dateStr = fullDateFormat.format(tempCal.time)

            val cell = when {
                dow == Calendar.SUNDAY -> CalendarDayCell(day, DayStatus.WEEKLY_OFF, dateStr)
                day == 12 -> CalendarDayCell(day, DayStatus.ABSENT, dateStr)
                day == 7 -> CalendarDayCell(day, DayStatus.PAID_LEAVE, dateStr)
                day == 19 -> CalendarDayCell(
                    day, DayStatus.HALF_DAY, dateStr,
                    punchIn = "09:30 AM", punchOut = "01:45 PM",
                    workingHrs = "04h 15m", breakDuration = "00h 00m"
                )
                day == 16 -> CalendarDayCell(
                    day, DayStatus.LATE_ARRIVAL, dateStr,
                    punchIn = "09:48 AM", punchOut = "06:30 PM",
                    workingHrs = "07h 42m", breakDuration = "01h 00m", lateEarly = "18m / 0m"
                )
                day == 18 -> CalendarDayCell(
                    day, DayStatus.PENDING_REGULARISATION, dateStr,
                    punchIn = "09:31 AM", punchOut = "--:--", workingHrs = "00h 00m"
                )
                day <= 27 -> {
                    val hasOt = (day == 5 || day == 10 || day == 21)
                    CalendarDayCell(
                        day = day,
                        status = DayStatus.PRESENT,
                        dateLabel = dateStr,
                        punchIn = "09:28 AM",
                        punchOut = if (hasOt) "07:45 PM" else "06:35 PM",
                        workingHrs = if (hasOt) "09h 17m" else "08h 07m",
                        breakDuration = "01h 00m",
                        overtime = if (hasOt) "01h 15m" else "00h 05m",
                        lateEarly = "0m / 0m",
                        hasOvertime = hasOt
                    )
                }
                else -> CalendarDayCell(day, DayStatus.UPCOMING, dateStr)
            }
            cells.add(cell)
        }

        _monthCells.value = cells
        updateSummary(cells)
        refreshFilteredHistory()

        val activeDay = _selectedDay.value ?: 1
        _selectedDayCell.value = cells.firstOrNull { it.day == activeDay }
    }

    private fun updateSummary(cells: List<CalendarDayCell>) {
        _summaryCounts.value = AttendanceSummaryCount(
            present = cells.count { it.status == DayStatus.PRESENT || it.status == DayStatus.HOLIDAY_WORKING },
            absent = cells.count { it.status == DayStatus.ABSENT },
            late = cells.count { it.status == DayStatus.LATE_ARRIVAL || it.status == DayStatus.EARLY_DEPARTURE },
            overtimeDays = cells.count { it.hasOvertime }
        )
    }

    private fun refreshFilteredHistory() {
        val filter = _activeFilter.value
        val cells = _monthCells.value.orEmpty()
        _filteredHistory.value = if (filter == null) emptyList() else cells.filter { matchesFilter(it, filter) }
    }

    private fun matchesFilter(cell: CalendarDayCell, filter: String): Boolean {
        return when (filter) {
            "PRESENT" -> cell.status == DayStatus.PRESENT || cell.status == DayStatus.HOLIDAY_WORKING
            "ABSENT" -> cell.status == DayStatus.ABSENT
            "LATE" -> cell.status == DayStatus.LATE_ARRIVAL || cell.status == DayStatus.EARLY_DEPARTURE
            "OVERTIME" -> cell.hasOvertime
            else -> false
        }
    }
}