package com.techquince.payrolladmin.activity

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.databinding.ActivityPayslipDetailBinding
import com.techquince.payrolladmin.model.PayrollRecordModel
import com.techquince.payrolladmin.repository.PayrollRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

class PayslipDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPayslipDetailBinding
    private lateinit var repository: PayrollRepository
    private val currencyFormat = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    private var currentRecord: PayrollRecordModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPayslipDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = PayrollRepository(applicationContext)
        val payrollId = intent.getStringExtra("PAYROLL_ID") ?: run {
            finish()
            return
        }

        binding.ivBackPayslip.setOnClickListener { finish() }

        loadPayslip(payrollId)

        binding.btnReopenDraft.setOnClickListener {
            val record = currentRecord ?: return@setOnClickListener
            MaterialAlertDialogBuilder(this)
                .setTitle("Reopen Salary as Draft?")
                .setMessage("This will unlock ${record.empName}'s salary for ${record.monthYear} so you can edit bonus, LOP, or deductions.")
                .setPositiveButton("Reopen Draft") { _, _ ->
                    lifecycleScope.launch {
                        repository.reopenPayrollAsDraft(record.payrollId)
                        Toast.makeText(
                            this@PayslipDetailActivity,
                            "${record.empName} moved back to Draft",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnSharePayslip.setOnClickListener {
            Toast.makeText(this, "Share Payslip will be added soon", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadPayslip(payrollId: String) {
        lifecycleScope.launch {
            val entity = withContext(Dispatchers.IO) {
                AdminDatabase.getInstance(applicationContext).adminDataDao().getPayrollById(payrollId)
            }
            val model = entity?.toModel()
            if (model == null) {
                finish()
                return@launch
            }
            currentRecord = model
            bindUi(model)
        }
    }

    private fun bindUi(record: PayrollRecordModel) {
        binding.tvSlipMonthYear.text = "PAYSLIP • ${record.monthYear.uppercase()}"
        binding.tvSlipEmpName.text = record.empName
        binding.tvSlipEmpMeta.text = "${record.empId} • ${record.branchName} • ${record.designation}"
        binding.tvSlipAttendance.text =
            "Attendance: ${record.presentDays} / ${record.totalWorkingDays} Days (LOP: ${record.unpaidLeaveDays} Days)"

        binding.tvSlipBasic.text = "₹${currencyFormat.format(record.basicSalary)}"
        binding.tvSlipHra.text = "₹${currencyFormat.format(record.hra)}"
        binding.tvSlipAllowances.text = "₹${currencyFormat.format(record.allowances)}"
        binding.tvSlipBonus.text = "+₹${currencyFormat.format(record.bonusAmount)}"

        binding.tvSlipLop.text = "-₹${currencyFormat.format(record.lopDeduction)}"
        binding.tvSlipOtherDed.text = "-₹${currencyFormat.format(record.deductionAmount)}"
        binding.tvSlipNetPay.text = "₹${currencyFormat.format(record.netPayable)}"

        if (record.adjustmentNote.isNotEmpty()) {
            binding.tvSlipNote.visibility = View.VISIBLE
            binding.tvSlipNote.text = "Note: ${record.adjustmentNote}"
        } else {
            binding.tvSlipNote.visibility = View.GONE
        }
    }
}