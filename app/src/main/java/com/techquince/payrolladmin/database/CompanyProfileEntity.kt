package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "company_profile")
data class CompanyProfileEntity(
    @PrimaryKey val companyId: String = "COMP_PRIMARY",
    val companyName: String,
    val legalName: String,
    val gstNumber: String,
    val panNumber: String,
    val industryType: String,
    val officialEmail: String,
    val officialPhone: String,
    val website: String,
    val registeredAddress: String,
    val cityStatePin: String,
    val updatedAt: Long = System.currentTimeMillis()
)