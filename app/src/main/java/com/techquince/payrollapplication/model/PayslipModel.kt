package com.techquince.payrollapplication.model

import java.io.Serializable

data class PayslipModel(
    val financialYear: String,
    val monthLabel: String,
    val payPeriod: String,
    val paidDays: String,
    val creditDate: String,
    val basicSalary: Int,
    val hra: Int,
    val specialAllowance: Int,
    val overtimePay: Int,
    val pfDeduction: Int,
    val professionalTax: Int,
    val tdsDeduction: Int
) : Serializable {
    val grossEarnings: Int get() = basicSalary + hra + specialAllowance + overtimePay
    val totalDeductions: Int get() = pfDeduction + professionalTax + tdsDeduction
    val netSalary: Int get() = grossEarnings - totalDeductions
}