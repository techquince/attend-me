package com.techquince.payrolladmin.repository

import android.content.Context
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.PayrollEntity
import com.techquince.payrolladmin.model.PayrollRecordModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PayrollRepository(private val context: Context) {

    private val dao = AdminDatabase.getInstance(context).adminDataDao()

    suspend fun getPayrollForMonth(monthYear: String): List<PayrollRecordModel> = withContext(Dispatchers.IO) {
        val activeStaff = dao.getAllStaff().filter { it.isActive }
        if (activeStaff.isEmpty()) {
            return@withContext emptyList()
        }

        val savedRecords = dao.getPayrollByMonth(monthYear)
        val toUpsert = mutableListOf<PayrollEntity>()

        for (staff in activeStaff) {
            val existing = savedRecords.find { it.empId == staff.empId }
            if (existing != null) {

                val synced = if (existing.status == "DRAFT") {
                    existing.copy(
                        empName = staff.name,
                        designation = staff.designation,
                        branchId = staff.branchId,
                        branchName = staff.branchName,
                        basicSalary = staff.basicSalary,
                        hra = staff.hra,
                        allowances = staff.allowances
                    )
                } else {
                    existing
                }
                toUpsert.add(synced)
            } else {

                toUpsert.add(
                    PayrollEntity(
                        payrollId = "PAY_${monthYear.replace(" ", "_")}_${staff.empId}",
                        empId = staff.empId,
                        empName = staff.name,
                        designation = staff.designation,
                        branchId = staff.branchId,
                        branchName = staff.branchName,
                        monthYear = monthYear,
                        basicSalary = staff.basicSalary,
                        hra = staff.hra,
                        allowances = staff.allowances,
                        totalWorkingDays = 30,
                        presentDays = 30f,
                        unpaidLeaveDays = 0f,
                        bonusAmount = 0,
                        deductionAmount = 0,
                        adjustmentNote = "",
                        status = "DRAFT"
                    )
                )
            }
        }

        dao.upsertPayrollList(toUpsert)
        return@withContext dao.getPayrollByMonth(monthYear).map { it.toModel() }
    }

    suspend fun updateAdjustment(
        payrollId: String,
        newBonus: Int,
        newDeduction: Int,
        newLopDays: Float,
        note: String
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getPayrollById(payrollId) ?: return@withContext
        val updated = existing.copy(
            bonusAmount = newBonus,
            deductionAmount = newDeduction,
            unpaidLeaveDays = newLopDays,
            presentDays = (existing.totalWorkingDays - newLopDays).coerceAtLeast(0f),
            adjustmentNote = note
        )
        dao.upsertPayroll(updated)
    }

    suspend fun markBranchPayrollAsPaid(monthYear: String, branchId: String) = withContext(Dispatchers.IO) {
        val list = dao.getPayrollByMonth(monthYear)
        val updatedList = list.map { item ->
            if (branchId == "ALL" || item.branchId == branchId) {
                item.copy(status = "PAID")
            } else {
                item
            }
        }
        dao.upsertPayrollList(updatedList)
    }

    suspend fun reopenPayrollAsDraft(payrollId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getPayrollById(payrollId) ?: return@withContext
        dao.upsertPayroll(existing.copy(status = "DRAFT"))
    }
}