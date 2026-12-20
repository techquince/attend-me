package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "company_announcements")
data class AnnouncementEntity(
    @PrimaryKey val announcementId: String,
    val companyId: String,
    val title: String,
    val message: String,
    val category: String,
    val targetBranch: String,
    val postedByName: String,
    val postedByRole: String,
    val ispinned: Boolean = false,
    val createdat: Long = System.currentTimeMillis(),
    val updatedAt: Long = 0L
)