package com.techquince.payrollapplication.utils

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.techquince.payrollapplication.model.NotificationModel

object NotificationStore {

    private val _notificationList = MutableLiveData<List<NotificationModel>>(
        listOf(
            NotificationModel(
                id = "NTF-01",
                title = "Leave Request Approved",
                message = "Your Sick Leave for 19 Nov 2026 (0.5 Day) has been approved.",
                timeText = "15m ago",
                category = "LEAVES",
                isRead = false
            ),
            NotificationModel(
                id = "NTF-02",
                title = "Shift Schedule Updated",
                message = "Your shift has been updated to General Shift (09:30 AM - 06:30 PM).",
                timeText = "2h ago",
                category = "ATTENDANCE",
                isRead = false
            ),
            NotificationModel(
                id = "NTF-03",
                title = "Payslip Generated",
                message = "Your monthly payslip for October 2026 is now available to download.",
                timeText = "Yesterday",
                category = "PAYROLL",
                isRead = false
            ),
            NotificationModel(
                id = "NTF-04",
                title = "Late Arrival Marked",
                message = "You punched in 14 mins late on 26 Nov 2026. Submit regularisation if required.",
                timeText = "2 days ago",
                category = "ATTENDANCE",
                isRead = true
            ),
            NotificationModel(
                id = "NTF-05",
                title = "New HR Policy Published",
                message = "Updated attendance and leave guidelines for 2026 have been uploaded.",
                timeText = "3 days ago",
                category = "ANNOUNCEMENTS",
                isRead = true
            )
        )
    )

    val notificationList: LiveData<List<NotificationModel>> = _notificationList

    fun markAsRead(id: String) {
        val current = _notificationList.value ?: return
        _notificationList.value = current.map {
            if (it.id == id) it.copy(isRead = true) else it
        }
    }

    fun markAllAsRead() {
        val current = _notificationList.value ?: return
        _notificationList.value = current.map { it.copy(isRead = true) }
    }
}