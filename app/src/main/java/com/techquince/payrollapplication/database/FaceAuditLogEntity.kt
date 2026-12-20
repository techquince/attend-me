package com.techquince.payrollapplication.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "face_audit_logs")
data class FaceAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val attemptType: String,
    val failureReason: String,
    val createdAt: Long
)