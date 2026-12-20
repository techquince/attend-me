package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "admin_members")
data class AdminMemberEntity(
    @PrimaryKey val mobile: String,
    val companyId: String,
    val name: String,
    val role: String,       // "HR_ADMIN" or "BRANCH_MANAGER"
    val branchName: String,
    val createdAt: Long = System.currentTimeMillis()
)