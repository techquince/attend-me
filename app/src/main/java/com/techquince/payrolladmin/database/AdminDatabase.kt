package com.techquince.payrolladmin.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FaceRegistrationEntity::class,
        FaceAuditLogEntity::class,
        EmployeeDocumentEntity::class,
        StaffMemberEntity::class,
        DailyAttendanceEntity::class,
        RegularisationRequestEntity::class,
        PayrollEntity::class,
        HolidayEntity::class,
        CompanyProfileEntity::class,
        AdminMemberEntity::class,
        AnnouncementEntity::class,
        ShiftEntity::class



    ],
    version = 10,
    exportSchema = false
)
abstract class AdminDatabase : RoomDatabase() {

    abstract fun faceDao(): AdminFaceDao
    abstract fun adminDataDao(): AdminDataDao

    companion object {
        @Volatile
        private var INSTANCE: AdminDatabase? = null

        fun getInstance(context: Context): AdminDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AdminDatabase::class.java,
                    "hrms_admin_local.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}