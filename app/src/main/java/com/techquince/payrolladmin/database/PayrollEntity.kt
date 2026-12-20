package com.techquince.payrolladmin.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.techquince.payrolladmin.model.PayrollRecordModel

@Entity(tableName = "payroll_records")
data class PayrollEntity(
    @PrimaryKey
    val payrollId: String,
    val empId: String,
    val empName: String,
    val designation: String,
    val branchId: String,
    val branchName: String,
    val monthYear: String,
    val basicSalary: Int,
    val hra: Int,
    val allowances: Int,
    val totalWorkingDays: Int,
    val presentDays: Float,
    val unpaidLeaveDays: Float,
    val bonusAmount: Int,
    val deductionAmount: Int,
    val adjustmentNote: String,
    val status: String
) {
    fun toModel(): PayrollRecordModel {
        return PayrollRecordModel(
            payrollId = payrollId,
            empId = empId,
            empName = empName,
            designation = designation,
            branchId = branchId,
            branchName = branchName,
            monthYear = monthYear,
            basicSalary = basicSalary,
            hra = hra,
            allowances = allowances,
            totalWorkingDays = totalWorkingDays,
            presentDays = presentDays,
            unpaidLeaveDays = unpaidLeaveDays,
            bonusAmount = bonusAmount,
            deductionAmount = deductionAmount,
            adjustmentNote = adjustmentNote,
            status = status
        )
    }

    companion object {
        fun fromModel(model: PayrollRecordModel): PayrollEntity {
            return PayrollEntity(
                payrollId = model.payrollId,
                empId = model.empId,
                empName = model.empName,
                designation = model.designation,
                branchId = model.branchId,
                branchName = model.branchName,
                monthYear = model.monthYear,
                basicSalary = model.basicSalary,
                hra = model.hra,
                allowances = model.allowances,
                totalWorkingDays = model.totalWorkingDays,
                presentDays = model.presentDays,
                unpaidLeaveDays = model.unpaidLeaveDays,
                bonusAmount = model.bonusAmount,
                deductionAmount = model.deductionAmount,
                adjustmentNote = model.adjustmentNote,
                status = model.status
            )
        }
    }
}