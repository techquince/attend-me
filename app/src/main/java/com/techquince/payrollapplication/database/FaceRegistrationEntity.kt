package com.techquince.payrollapplication.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "face_registration")
data class FaceRegistrationEntity(
    @PrimaryKey val employeeId: String,
    val encodedFaceSignature: String,
    val sampleCount: Int,
    val consentGiven: Boolean,
    val approvalStatus: String,
    val registeredAt: Long,
    val updatedAt: Long,
    val lastSyncedAt: Long = 0L,
    val deletedAt: Long = 0L,
    val syncStatus: String
)