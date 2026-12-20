package com.techquince.payrolladmin.fragment

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.adapter.BranchAttendanceAdapter
import com.techquince.payrolladmin.databinding.FragmentAdminDashboardBinding
import com.techquince.payrolladmin.model.BranchAttendanceModel
import com.techquince.payrolladmin.model.DashboardKpiData
import com.techquince.payrolladmin.utils.AdminSessionManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: AdminSessionManager
    private lateinit var branchAdapter: BranchAttendanceAdapter

    private var selectedBranchId = "ALL"
    private val calendar = Calendar.getInstance()

    private val allBranchesData = listOf(
        BranchAttendanceModel("BR_SURAT", "Surat HQ", 44, 50),
        BranchAttendanceModel("BR_AHM", "Ahmedabad", 32, 40),
        BranchAttendanceModel("BR_VAD", "Vadodara", 22, 30)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = AdminSessionManager(requireContext())

        setupRecyclerView()
        setupDateDisplay()
        setupListeners()
        applyRoleAndLoadDashboard()
    }

    private fun setupRecyclerView() {
        branchAdapter = BranchAttendanceAdapter(emptyList())
        binding.rvBranchAttendance.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = branchAdapter
        }
    }

    private fun setupDateDisplay() {
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        binding.tvSelectedDate.text = formatter.format(calendar.time)
    }

    private fun setupListeners() {
        binding.cardDateFilter.setOnClickListener {
            val dialog = DatePickerDialog(requireContext(), R.style.HRMS_DatePickerTheme, { _, year, month, day ->
                    calendar.set(year, month, day)
                    setupDateDisplay()
                    loadDashboardData()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            dialog.datePicker.maxDate = System.currentTimeMillis()
            dialog.show()
        }

        binding.cardBranchFilter.setOnClickListener {
            if (sessionManager.getAdminRole() != "BRANCH_MANAGER") {
                showBranchSelectionDialog()
            }
        }

        binding.cardPendingLeaves.setOnClickListener {
            navigateToTab(R.id.attendanceAdminFragment)
        }

        binding.cardPendingReg.setOnClickListener {
            navigateToTab(R.id.attendanceAdminFragment)
        }
    }

    private fun applyRoleAndLoadDashboard() {
        val role = sessionManager.getAdminRole()
        binding.tvWelcome.text = sessionManager.getAdminName()

        if (role == "BRANCH_MANAGER") {
            selectedBranchId = sessionManager.getBranchId().let {
                if (it == "ALL") "BR_SURAT" else it
            }
            binding.tvSelectedBranch.text = sessionManager.getBranchName()
            binding.ivBranchDropdown.visibility = View.GONE
            binding.cardBranchFilter.isClickable = false
            binding.cardBranchFilter.setBackgroundResource(R.drawable.bg_dashbord)
        } else {
            selectedBranchId = "ALL"
            binding.tvSelectedBranch.text = "All Branches"
            binding.ivBranchDropdown.visibility = View.VISIBLE
            binding.cardBranchFilter.isClickable = true
            binding.cardBranchFilter.setBackgroundResource(R.drawable.bg_quick_action)
        }

        updateBottomNavVisibility(role)
        loadDashboardData()
    }

    private fun loadDashboardData() {
        val kpi = when (selectedBranchId) {
            "BR_SURAT" -> DashboardKpiData(50, 44, 2, 2, 1, 1, 2, 1)
            "BR_AHM" -> DashboardKpiData(40, 32, 3, 2, 2, 1, 1, 1)
            "BR_VAD" -> DashboardKpiData(30, 22, 3, 2, 2, 1, 1, 1)
            else -> DashboardKpiData(120, 98, 8, 6, 5, 3, 4, 3)
        }

        binding.tvTotalStaff.text = kpi.totalStaff.toString()
        binding.tvPresentCount.text = kpi.presentCount.toString()
        binding.tvAbsentCount.text = kpi.absentCount.toString()
        binding.tvLeaveCount.text = kpi.onLeaveCount.toString()
        binding.tvLateCount.text = kpi.lateCount.toString()
        binding.tvBreakCount.text = kpi.onBreakCount.toString()
        binding.tvPendingLeaveCount.text = kpi.pendingLeaves.toString()
        binding.tvPendingRegCount.text = kpi.pendingRegularisations.toString()

        val filteredBranches = if (selectedBranchId == "ALL") {
            allBranchesData
        } else {
            allBranchesData.filter { it.branchId == selectedBranchId }
        }
        branchAdapter.updateData(filteredBranches)
    }

    private fun showBranchSelectionDialog() {
        val branchNames = arrayOf("All Branches", "Surat HQ", "Ahmedabad", "Vadodara")
        val branchIds = arrayOf("ALL", "BR_SURAT", "BR_AHM", "BR_VAD")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Select Branch")
            .setItems(branchNames) { _, which ->
                selectedBranchId = branchIds[which]
                binding.tvSelectedBranch.text = branchNames[which]
                loadDashboardData()
            }
            .show()
    }

    private fun updateBottomNavVisibility(role: String) {
        val bottomNav = activity?.findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNav?.menu?.findItem(R.id.payRollAdminFragment)?.isVisible = (role != "BRANCH_MANAGER")
    }

    private fun navigateToTab(menuItemId: Int) {
        val bottomNav = activity?.findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNav?.selectedItemId = menuItemId
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}