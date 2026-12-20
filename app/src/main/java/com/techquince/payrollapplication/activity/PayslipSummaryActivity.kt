package com.techquince.payrollapplication.activity

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.techquince.payrollapplication.databinding.ActivityPayslipSummaryBinding
import com.techquince.payrollapplication.model.PayslipModel
import java.text.NumberFormat
import java.util.Locale

class PayslipSummaryActivity : BaseActivity() {

    companion object {
        const val EXTRA_PAYSLIP = "extra_payslip"
    }

    private lateinit var binding: ActivityPayslipSummaryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPayslipSummaryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnBack.setOnClickListener { finish() }

        val payslip = getPayslipFromIntent() ?: run {
            finish()
            return
        }

        bindSummary(payslip)

        binding.btnDownloadPayslip.setOnClickListener {
            Toast.makeText(this, "Payslip download coming soon", Toast.LENGTH_SHORT).show()
        }
    }

    @Suppress("DEPRECATION")
    private fun getPayslipFromIntent(): PayslipModel? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_PAYSLIP, PayslipModel::class.java)
        } else {
            intent.getSerializableExtra(EXTRA_PAYSLIP) as? PayslipModel
        }
    }

    private fun bindSummary(item: PayslipModel) {
        binding.tvSummaryMonth.text = item.monthLabel
        binding.tvPaidDays.text = "${item.paidDays} • Paid ${item.creditDate}"
        binding.tvNetSalary.text = formatRupees(item.netSalary)
        binding.tvSummaryGross.text = formatRupees(item.grossEarnings)
        binding.tvSummaryDeductions.text = formatRupees(item.totalDeductions)

        binding.tvBasicSalary.text = formatRupees(item.basicSalary)
        binding.tvHra.text = formatRupees(item.hra)
        binding.tvSpecialAllowance.text = formatRupees(item.specialAllowance)
        binding.tvOvertimePay.text = formatRupees(item.overtimePay)
        binding.tvGrossEarnings.text = formatRupees(item.grossEarnings)

        binding.tvPfDeduction.text = formatRupees(item.pfDeduction)
        binding.tvProfessionalTax.text = formatRupees(item.professionalTax)
        binding.tvTdsDeduction.text = formatRupees(item.tdsDeduction)
        binding.tvTotalDeductions.text = formatRupees(item.totalDeductions)
    }

    private fun formatRupees(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "₹${formatter.format(amount)}"
    }
}