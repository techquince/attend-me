package com.techquince.payrolladmin.model

import java.io.Serializable

data class PayrollRecordModel(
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
    val totalWorkingDays: Int = 30,
    val presentDays: Float,
    val unpaidLeaveDays: Float,
    val bonusAmount: Int = 0,
    val deductionAmount: Int = 0,
    val adjustmentNote: String = "",
    val status: String = "DRAFT"
) : Serializable {

    val grossSalary: Int
        get() = basicSalary + hra + allowances

    val perDaySalary: Double
        get() = if (totalWorkingDays > 0) grossSalary.toDouble() / totalWorkingDays else 0.0

    val lopDeduction: Int
        get() = Math.round(perDaySalary * unpaidLeaveDays).toInt()

    val netPayable: Int
        get() = maxOf(0, grossSalary - lopDeduction - deductionAmount + bonusAmount)
}