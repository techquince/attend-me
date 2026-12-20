package com.techquince.payrolladmin.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AdminFaceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFaceRegistration(registration: FaceRegistrationEntity)

    @Query("SELECT * FROM face_registration WHERE employeeId = :empId LIMIT 1")
    suspend fun getFaceRegistration(empId: String): FaceRegistrationEntity?

    @Query("SELECT * FROM face_registration WHERE employeeId = :empId LIMIT 1")
    fun observeFaceRegistration(empId: String): LiveData<FaceRegistrationEntity?>

    @Query("DELETE FROM face_registration WHERE employeeId = :empId")
    suspend fun deleteFaceRegistration(empId: String)

    @Insert
    suspend fun insertAuditLog(log: FaceAuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveEmployeeDocument(doc: EmployeeDocumentEntity)

    @Query("SELECT * FROM employee_documents WHERE employeeId = :empId")
    suspend fun getDocumentsForEmployee(empId: String): List<EmployeeDocumentEntity>



    @Query("SELECT * FROM employee_documents WHERE employeeId = :empId AND docType = :docType LIMIT 1")
    suspend fun getDocumentByType(empId: String, docType: String): EmployeeDocumentEntity?



}