package com.techquince.payrollapplication.model

data class PayslipRecord(
    val id: String,
    val monthLabel: String,
    val payPeriod: String,
    val paymentStatus: String,
    val paidDate: String,
    val bankAccountMask: String,
    val payableDays: String,
    val basicSalary: Double,
    val hra: Double,
    val allowances: Double,
    val incentives: Double,
    val overtime: Double,
    val pfDeduction: Double,
    val esicDeduction: Double,
    val professionalTax: Double,
    val tds: Double,
    val otherDeductions: Double
) {
    val grossSalary: Double
        get() = basicSalary + hra + allowances + incentives + overtime

    val totalDeductions: Double
        get() = pfDeduction + esicDeduction + professionalTax + tds + otherDeductions

    val netSalary: Double
        get() = (grossSalary - totalDeductions).coerceAtLeast(0.0)
}