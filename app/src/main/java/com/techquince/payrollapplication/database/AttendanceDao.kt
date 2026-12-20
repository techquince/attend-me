package com.techquince.payrollapplication.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AttendanceDao {

    // Face Registration Queries
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFaceRegistration(registration: FaceRegistrationEntity)

    @Query("SELECT * FROM face_registration WHERE employeeId = :empId LIMIT 1")
    suspend fun getFaceRegistration(empId: String): FaceRegistrationEntity?

    @Query("SELECT * FROM face_registration WHERE employeeId = :empId LIMIT 1")
    fun observeFaceRegistration(empId: String): LiveData<FaceRegistrationEntity?>

    @Query("DELETE FROM face_registration WHERE employeeId = :empId")
    suspend fun deleteFaceRegistration(empId: String)

    // Attendance Punch Queries
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPunch(punch: AttendancePunchEntity)

    @Query("SELECT * FROM attendance_punches WHERE employeeId = :empId AND dateKey = :dateKey ORDER BY punchTimestamp ASC")
    fun observeTodayPunches(empId: String, dateKey: String): LiveData<List<AttendancePunchEntity>>

    @Query("SELECT * FROM attendance_punches WHERE employeeId = :empId AND dateKey = :dateKey ORDER BY punchTimestamp DESC LIMIT 1")
    suspend fun getLastPunchForDate(empId: String, dateKey: String): AttendancePunchEntity?

    @Query("SELECT * FROM attendance_punches WHERE syncStatus = 'PENDING_SYNC'")
    suspend fun getPendingSyncPunches(): List<AttendancePunchEntity>

    // Failed Attempt Audit Logs
    @Insert
    suspend fun insertAuditLog(log: FaceAuditLogEntity)
}