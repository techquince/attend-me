package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "employee_documents")
data class EmployeeDocumentEntity(
    @PrimaryKey val documentId: String,
    val employeeId: String,
    val docType: String,
    val fileName: String,
    val localFilePath: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val base64Data: String,
    val uploadedAt: Long,
    val syncStatus: String = "PENDING_SYNC"
)