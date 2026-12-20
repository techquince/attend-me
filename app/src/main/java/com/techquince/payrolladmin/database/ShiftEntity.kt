package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "company_shifts")
data class ShiftEntity(
    @PrimaryKey val shiftId: String,
    val companyId: String,
    val shiftName: String,         // e.g., "General Shift"
    val startTime: String,         // e.g., "09:30 AM"
    val endTime: String,           // e.g., "06:30 PM"
    val graceMinutes: Int = 15,    // Late buffer in minutes
    val fullDayHours: Double = 8.0,
    val halfDayHours: Double = 4.5,
    val createdAt: Long = System.currentTimeMillis()
)