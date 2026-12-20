package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "company_holidays")
data class HolidayEntity(
    @PrimaryKey val holidayId: String,
    val companyId: String,
    val title: String,
    val dateStr: String,       // e.g., "26 Jan 2026"
    val dayOfWeek: String,     // e.g., "Monday"
    val holidayType: String,   // "Public Holiday" or "Company Holiday"
    val timestamp: Long
)