package com.techquince.payrolladmin.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AdminDataDao {

    // --- STAFF MEMBERS ---
    @Query("SELECT * FROM staff_members ORDER BY updatedAt DESC")
    suspend fun getAllStaff(): List<StaffMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaff(staff: StaffMemberEntity)

    // --- DAILY ATTENDANCE ---
    @Query("SELECT * FROM daily_attendance")
    suspend fun getAllDailyAttendance(): List<DailyAttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDailyAttendance(list: List<DailyAttendanceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyAttendance(item: DailyAttendanceEntity)

    // --- REGULARISATION REQUESTS ---
    @Query("SELECT * FROM regularisation_requests")
    suspend fun getAllRegularisationRequests(): List<RegularisationRequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRequests(list: List<RegularisationRequestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRequest(item: RegularisationRequestEntity)

    // --- Payroll Queries ---
    @Query("SELECT * FROM payroll_records WHERE monthYear = :monthYear ORDER BY empName ASC")
    suspend fun getPayrollByMonth(monthYear: String): List<PayrollEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayrollList(records: List<PayrollEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayroll(record: PayrollEntity)

    @Query("SELECT * FROM payroll_records WHERE payrollId = :payrollId LIMIT 1")
    suspend fun getPayrollById(payrollId: String): PayrollEntity?

    // --- COMPANY PROFILE (Multi-Company Support) ---
    @Query("SELECT * FROM company_profile ORDER BY updatedAt DESC")
    suspend fun getAllCompanies(): List<CompanyProfileEntity>

    @Query("SELECT * FROM company_profile WHERE companyId = :companyId LIMIT 1")
    suspend fun getCompanyById(companyId: String): CompanyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompanyProfile(profile: CompanyProfileEntity)

    // --- COMPANY HOLIDAYS ---
    @Query("SELECT * FROM company_holidays WHERE companyId = :companyId ORDER BY timestamp ASC")
    suspend fun getHolidaysForCompany(companyId: String): List<HolidayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHoliday(holiday: HolidayEntity)

    @Query("DELETE FROM company_holidays WHERE holidayId = :holidayId")
    suspend fun deleteHolidayById(holidayId: String)

    //-------- Assigned  Admins Roles & Permission

    // --- ASSIGNED ADMINS (Role & Permissions) ---
    @Query("SELECT * FROM admin_members WHERE companyId = :companyId ORDER BY createdAt DESC")
    suspend fun getAdminsForCompany(companyId: String): List<AdminMemberEntity>

    @Query("SELECT * FROM admin_members WHERE mobile = :mobile LIMIT 1")
    suspend fun getAdminByMobile(mobile: String): AdminMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdminMember(member: AdminMemberEntity)

    @Query("DELETE FROM admin_members WHERE mobile = :mobile")
    suspend fun deleteAdminByMobile(mobile: String)

    //---- Annoucement

    //---- Announcement
    @Query("SELECT * FROM company_announcements WHERE companyId = :companyId ORDER BY createdat DESC")
    suspend fun getAnnouncementsForCompany(companyId: String): List<AnnouncementEntity>
    @Insert(onConflict=OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncement(item: AnnouncementEntity)

    @Query("DELETE FROM company_announcements WHERE announcementId = :announcementId")
    suspend fun deleteAnnouncementById(announcementId: String)

    // --- COMPANY SHIFTS ---
    @Query("SELECT * FROM company_shifts WHERE companyId = :companyId ORDER BY createdAt ASC")
    suspend fun getShiftsForCompany(companyId: String): List<ShiftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShift(shift: ShiftEntity)

    @Query("DELETE FROM company_shifts WHERE shiftId = :shiftId")
    suspend fun deleteShiftById(shiftId: String)

}