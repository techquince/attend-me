package com.techquince.payrollapplication.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.techquince.payrollapplication.model.ShiftScheduleUiModel
import com.techquince.payrollapplication.model.UpcomingRosterItem

class ShiftScheduleViewModel : ViewModel() {

    private val _shiftState = MutableLiveData<ShiftScheduleUiModel>()
    val shiftState: LiveData<ShiftScheduleUiModel> = _shiftState

    init {
        loadShiftSchedule()
    }

    private fun loadShiftSchedule() {
        val rosterList = listOf(
            UpcomingRosterItem("25 Nov 2026", "Wednesday", "General Shift", "09:30 AM - 06:30 PM", false, false),
            UpcomingRosterItem("26 Nov 2026", "Thursday", "General Shift", "09:30 AM - 06:30 PM", false, false),
            UpcomingRosterItem("27 Nov 2026", "Friday", "General Shift", "09:30 AM - 06:30 PM", false, false),
            UpcomingRosterItem("28 Nov 2026", "Saturday", "Morning Sprint Shift", "08:30 AM - 05:30 PM", false, true),
            UpcomingRosterItem("29 Nov 2026", "Sunday", "Weekly Off", "Full Day Off", true, false),
            UpcomingRosterItem("30 Nov 2026", "Monday", "General Shift", "09:30 AM - 06:30 PM", false, false),
            UpcomingRosterItem("01 Dec 2026", "Tuesday", "General Shift", "09:30 AM - 06:30 PM", false, false)
        )

        _shiftState.value = ShiftScheduleUiModel(
            currentShiftName = "General Shift",
            shiftStartTime = "10:00 AM",
            shiftEndTime = "06:00 PM",
            breakTimings = "01:30 PM - 02:00 PM (1Hr)",
            weeklyOff = "Sunday",
            assignedBranch = "Vadodra HQ",
            shiftChangeNotice = "Release deployment shift assigned on Sat, 28 Nov (08:30 AM - 05:30 PM).",
            upcomingRoster = rosterList
        )
    }
}