package com.techquince.payrollapplication.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance_punches")
data class AttendancePunchEntity(
    @PrimaryKey val eventId: String,
    val employeeId: String,
    val dateKey: String,
    val punchType: String,
    val punchTimestamp: Long,
    val formattedTime: String,
    val latitude: Double,
    val longitude: Double,
    val locationAccuracyMeters: Float,
    val isWithinGeofence: Boolean,
    val verificationMethod: String,
    val syncStatus: String,
    val updatedAt: Long,
    val lastSyncedAt: Long = 0L,
    val deletedAt: Long = 0L
)