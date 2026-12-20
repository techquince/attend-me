package com.techquince.payrolladmin.fragment

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.activity.PayslipDetailActivity
import com.techquince.payrolladmin.adapter.PayrollAdapter
import com.techquince.payrolladmin.databinding.BottomSheetPayrollAdjustBinding
import com.techquince.payrolladmin.databinding.FragmentPayRollAdminBinding
import com.techquince.payrolladmin.model.PayrollRecordModel
import com.techquince.payrolladmin.utils.AdminSessionManager
import com.techquince.payrolladmin.viewmodel.PayrollViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PayRollAdminFragment : Fragment() {

    private var _binding: FragmentPayRollAdminBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PayrollViewModel by viewModels()
    private lateinit var sessionManager: AdminSessionManager
    private lateinit var payrollAdapter: PayrollAdapter

    private val currencyFormat = NumberFormat.getIntegerInstance(Locale("en", "IN"))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPayRollAdminBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = AdminSessionManager(requireContext())

        setupRecyclerView()
        setupRoleAccess()
        setupListeners()
        observeViewModel()

        val currentMonthStr = SimpleDateFormat("MMM yyyy", Locale.ENGLISH)
            .format(Calendar.getInstance().time)
        viewModel.loadPayroll(currentMonthStr)
    }

    override fun onResume() {
        super.onResume()

        viewModel.loadPayroll()
    }

    private fun setupRecyclerView() {
        payrollAdapter = PayrollAdapter(emptyList()) { record ->
            if (record.status == "PAID") {
                val intent = Intent(requireContext(), PayslipDetailActivity::class.java)
                intent.putExtra("PAYROLL_ID", record.payrollId)
                startActivity(intent)
            } else {
                showAdjustSalaryBottomSheet(record)
            }
        }
        binding.rvPayrollList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = payrollAdapter
        }
    }

    private fun setupRoleAccess() {
        val role = sessionManager.getAdminRole()
        if (role == "BRANCH_MANAGER") {
            val branchId = sessionManager.getBranchId().let { if (it == "ALL") "BR_SURAT" else it }
            val branchName = sessionManager.getBranchName()
            viewModel.setBranch(branchId, branchName)
            binding.ivPayrollBranchDrop.visibility = View.GONE
            binding.cardPayrollBranchFilter.isClickable = false
            binding.cardPayrollBranchFilter.setBackgroundResource(R.drawable.bg_dashbord)
        } else {
            viewModel.setBranch("ALL", "All Branches")
            binding.ivPayrollBranchDrop.visibility = View.VISIBLE
            binding.cardPayrollBranchFilter.isClickable = true
        }
    }

    private fun setupListeners() {
        binding.cardPayrollMonthFilter.setOnClickListener {
            val months = getLastSixMonths()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select Payroll Month")
                .setItems(months) { _, which ->
                    viewModel.loadPayroll(months[which])
                }
                .show()
        }

        binding.cardPayrollBranchFilter.setOnClickListener {
            if (sessionManager.getAdminRole() != "BRANCH_MANAGER") {
                val names = arrayOf("All Branches", "Surat HQ", "Ahmedabad", "Vadodara")
                val ids = arrayOf("ALL", "BR_SURAT", "BR_AHM", "BR_VAD")
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Select Branch")
                    .setItems(names) { _, which ->
                        viewModel.setBranch(ids[which], names[which])
                    }
                    .show()
            }
        }

        binding.etSearchPayroll.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString()?.trim().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.tabPayrollAll.setOnClickListener { viewModel.setStatusFilter("ALL") }
        binding.tabPayrollDraft.setOnClickListener { viewModel.setStatusFilter("DRAFT") }
        binding.tabPayrollPaid.setOnClickListener { viewModel.setStatusFilter("PAID") }

        binding.btnRunPayroll.setOnClickListener {
            val state = viewModel.uiState.value ?: return@setOnClickListener
            if (state.draftCount == 0) {
                Toast.makeText(requireContext(), "All records are already marked as Paid", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Run & Mark Payroll Paid?")
                .setMessage("This will lock salary for ${state.draftCount} draft employees in ${state.branchName} (${state.monthYear}).")
                .setPositiveButton("Confirm & Pay") { _, _ ->
                    viewModel.runAndMarkPaid()
                    Toast.makeText(requireContext(), "Payroll marked as Paid", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }


    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            binding.tvSelectedPayrollMonth.text = state.monthYear
            binding.tvSelectedPayrollBranch.text = state.branchName

            binding.tvTotalNetPayout.text = "₹${currencyFormat.format(state.totalNetPayout)}"
            binding.tvTotalDeductions.text = "₹${currencyFormat.format(state.totalDeductions)}"
            binding.tvDraftCount.text = state.draftCount.toString()
            binding.tvPaidCount.text = state.paidCount.toString()

            val showMarkAllPaid = state.statusFilter == "DRAFT" && state.draftCount > 0
            binding.layoutDraftBulkAction.visibility =
                if (showMarkAllPaid) View.VISIBLE else View.GONE
            binding.tvDraftBulkLabel.text =
                "${state.draftCount} ${if (state.draftCount == 1) "Salary" else "Salaries"} Pending"

            updateTabStyling(state.statusFilter)
            payrollAdapter.updateList(state.records, state.statusFilter)

            if (state.records.isEmpty()) {
                binding.rvPayrollList.visibility = View.GONE
                binding.layoutEmptyPayroll.visibility = View.VISIBLE
            } else {
                binding.rvPayrollList.visibility = View.VISIBLE
                binding.layoutEmptyPayroll.visibility = View.GONE
            }
        }
    }

    private fun updateTabStyling(activeTab: String) {
        val activeColor = ContextCompat.getColor(requireContext(), R.color.brand_primary)
        val inactiveColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        val map = mapOf(
            "ALL" to binding.tabPayrollAll,
            "DRAFT" to binding.tabPayrollDraft,
            "PAID" to binding.tabPayrollPaid
        )
        map.forEach { (key, view) ->
            view.setBackgroundResource(if (key == activeTab) R.drawable.bg_quick_action else R.drawable.bg_dashbord)
            view.setTextColor(if (key == activeTab) activeColor else inactiveColor)
        }
    }

    private fun showAdjustSalaryBottomSheet(record: PayrollRecordModel) {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetPayrollAdjustBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        sheetBinding.tvAdjustEmpTitle.text = "Adjust Salary: ${record.empName}"
        sheetBinding.tvAdjustEmpSub.text =
            "${record.empId} • Gross: ₹${currencyFormat.format(record.grossSalary)} • ${record.monthYear}"

        sheetBinding.etAdjustLopDays.setText(
            if (record.unpaidLeaveDays == 0f) "" else record.unpaidLeaveDays.toString()
        )
        sheetBinding.etAdjustBonus.setText(
            if (record.bonusAmount == 0) "" else record.bonusAmount.toString()
        )
        sheetBinding.etAdjustDeduction.setText(
            if (record.deductionAmount == 0) "" else record.deductionAmount.toString()
        )
        sheetBinding.etAdjustNote.setText(record.adjustmentNote)

        sheetBinding.btnSavePayrollAdjustment.setOnClickListener {
            val lopDays = sheetBinding.etAdjustLopDays.text.toString().trim().toFloatOrNull() ?: 0f
            if (lopDays < 0f || lopDays > record.totalWorkingDays) {
                sheetBinding.etAdjustLopDays.error = "Enter days between 0 and ${record.totalWorkingDays}"
                return@setOnClickListener
            }

            val bonus = sheetBinding.etAdjustBonus.text.toString().trim().toIntOrNull() ?: 0
            val deduction = sheetBinding.etAdjustDeduction.text.toString().trim().toIntOrNull() ?: 0
            val note = sheetBinding.etAdjustNote.text.toString().trim()

            viewModel.saveSalaryAdjustment(
                payrollId = record.payrollId,
                bonus = bonus,
                deduction = deduction,
                lopDays = lopDays,
                note = note
            )
            Toast.makeText(requireContext(), "Salary updated", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun getLastSixMonths(): Array<String> {
        val fmt = SimpleDateFormat("MMM yyyy", Locale.ENGLISH)
        val cal = Calendar.getInstance()
        return Array(6) { index ->
            if (index > 0) cal.add(Calendar.MONTH, -1)
            fmt.format(cal.time)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}