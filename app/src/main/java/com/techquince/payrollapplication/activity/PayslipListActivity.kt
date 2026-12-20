package com.techquince.payrollapplication.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.techquince.payrollapplication.adapter.PayslipMonthAdapter
import com.techquince.payrollapplication.databinding.ActivityPayslipListBinding
import com.techquince.payrollapplication.model.PayslipModel
import java.util.Calendar

class PayslipListActivity : BaseActivity() {

    private lateinit var binding: ActivityPayslipListBinding
    private lateinit var lastFiveYears: List<String>
    private var currentYearIndex = 0

    private val allPayslips = listOf(
        // 2026-2027
        PayslipModel("2026-2027", "October 2026", "01 Oct 2026 - 31 Oct 2026", "22 / 22 Days", "01 Nov 2026", 28000, 14000, 12500, 1500, 1800, 200, 1600),
        PayslipModel("2026-2027", "September 2026", "01 Sep 2026 - 30 Sep 2026", "21 / 22 Days", "01 Oct 2026", 26727, 13364, 11932, 0, 1800, 200, 1400),
        PayslipModel("2026-2027", "August 2026", "01 Aug 2026 - 31 Aug 2026", "22 / 22 Days", "01 Sep 2026", 28000, 14000, 12500, 800, 1800, 200, 1500),
        PayslipModel("2026-2027", "July 2026", "01 Jul 2026 - 31 Jul 2026", "23 / 23 Days", "01 Aug 2026", 28000, 14000, 12500, 0, 1800, 200, 1500),
        PayslipModel("2026-2027", "June 2026", "01 Jun 2026 - 30 Jun 2026", "22 / 22 Days", "01 Jul 2026", 28000, 14000, 12500, 500, 1800, 200, 1500),

        // 2025-2026
        PayslipModel("2025-2026", "March 2026", "01 Mar 2026 - 31 Mar 2026", "22 / 22 Days", "01 Apr 2026", 25000, 12500, 11000, 1000, 1800, 200, 1200),
        PayslipModel("2025-2026", "February 2026", "01 Feb 2026 - 28 Feb 2026", "20 / 20 Days", "01 Mar 2026", 25000, 12500, 11000, 0, 1800, 200, 1200),
        PayslipModel("2025-2026", "January 2026", "01 Jan 2026 - 31 Jan 2026", "22 / 22 Days", "01 Feb 2026", 25000, 12500, 11000, 500, 1800, 200, 1200)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPayslipListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        lastFiveYears = buildLastFiveFinancialYears()

        binding.btnBack.setOnClickListener { finish() }
        binding.rvPayslips.layoutManager = LinearLayoutManager(this)

        binding.btnPrevYear.setOnClickListener {
            if (currentYearIndex < lastFiveYears.lastIndex) {
                currentYearIndex++
                updateYearState()
            }
        }

        binding.btnNextYear.setOnClickListener {
            if (currentYearIndex > 0) {
                currentYearIndex--
                updateYearState()
            }
        }

        updateYearState()
    }

    private fun buildLastFiveFinancialYears(): List<String> {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val startYear = if (month >= Calendar.APRIL) year else year - 1

        return (0 until 5).map { offset ->
            val fyStart = startYear - offset
            "${fyStart}-${fyStart + 1}"
        }
    }

    private fun updateYearState() {
        val selectedFy = lastFiveYears[currentYearIndex]
        binding.tvSelectedYear.text = selectedFy

        val canGoPrev = currentYearIndex < lastFiveYears.lastIndex
        val canGoNext = currentYearIndex > 0

        binding.btnPrevYear.isEnabled = canGoPrev
        binding.btnPrevYear.alpha = if (canGoPrev) 1.0f else 0.3f

        binding.btnNextYear.isEnabled = canGoNext
        binding.btnNextYear.alpha = if (canGoNext) 1.0f else 0.3f

        val filtered = allPayslips.filter { it.financialYear == selectedFy }
        if (filtered.isEmpty()) {
            binding.rvPayslips.visibility = View.GONE
            binding.llEmptyPayslips.visibility = View.VISIBLE
        } else {
            binding.rvPayslips.visibility = View.VISIBLE
            binding.llEmptyPayslips.visibility = View.GONE
            binding.rvPayslips.adapter = PayslipMonthAdapter(filtered) { selected ->
                val intent = Intent(this, PayslipSummaryActivity::class.java).apply {
                    putExtra(PayslipSummaryActivity.EXTRA_PAYSLIP, selected)
                }
                startActivity(intent)
            }
        }
    }
}