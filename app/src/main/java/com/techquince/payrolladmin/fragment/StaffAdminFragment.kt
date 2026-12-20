package com.techquince.payrolladmin.fragment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.activity.AddEditStaffActivity
import com.techquince.payrolladmin.activity.StaffDetailActivity
import com.techquince.payrolladmin.adapter.StaffAdapter
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.StaffMemberEntity
import com.techquince.payrolladmin.databinding.FragmentStaffAdminBinding
import com.techquince.payrolladmin.model.StaffMemberModel
import com.techquince.payrolladmin.utils.AdminSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StaffAdminFragment : Fragment() {

    private var _binding: FragmentStaffAdminBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: AdminSessionManager
    private lateinit var staffAdapter: StaffAdapter

    private var selectedBranchId = "ALL"
    private var selectedStatusFilter = "ALL" // "ALL", "ACTIVE", "INACTIVE"
    private var searchQuery = ""

    private val masterStaffList = mutableListOf<StaffMemberModel>()

    private val staffActionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val savedStaff = result.data?.getSerializableExtra("STAFF_DATA") as? StaffMemberModel
            if (savedStaff != null) {
                val existingIndex = masterStaffList.indexOfFirst { it.empId == savedStaff.empId }
                if (existingIndex >= 0) {
                    masterStaffList[existingIndex] = savedStaff
                    Toast.makeText(requireContext(), "Staff details updated", Toast.LENGTH_SHORT).show()
                } else {
                    masterStaffList.add(0, savedStaff)
                    Toast.makeText(requireContext(), "Staff member added", Toast.LENGTH_SHORT).show()
                }
                applyFilters()

                lifecycleScope.launch(Dispatchers.IO) {
                    AdminDatabase.getInstance(requireContext())
                        .adminDataDao()
                        .upsertStaff(StaffMemberEntity.fromModel(savedStaff))
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStaffAdminBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = AdminSessionManager(requireContext())

        setupRecyclerView()
        setupRolePermissions()
        setupListeners()
        loadStaffFromDb()
    }

    private fun loadStaffFromDb() {
        lifecycleScope.launch(Dispatchers.IO) {
            val savedEntities = AdminDatabase.getInstance(requireContext())
                .adminDataDao()
                .getAllStaff()
            withContext(Dispatchers.Main) {
                if (_binding != null) {
                    masterStaffList.clear()
                    masterStaffList.addAll(savedEntities.map { it.toModel() })
                    applyFilters()
                }
            }
        }
    }

    private fun setupRecyclerView() {
        staffAdapter = StaffAdapter(emptyList()) { staff ->
            val intent = Intent(requireContext(), StaffDetailActivity::class.java)
            intent.putExtra("STAFF_DETAIL", staff)
            staffActionLauncher.launch(intent)
        }
        binding.rvStaffList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = staffAdapter
        }
    }

    private fun setupRolePermissions() {
        val role = sessionManager.getAdminRole()
        if (role == "BRANCH_MANAGER") {
            selectedBranchId = sessionManager.getBranchId().let {
                if (it == "ALL") "BR_SURAT" else it
            }
            binding.tvStaffSelectedBranch.text = sessionManager.getBranchName()
            binding.ivStaffBranchDropdown.visibility = View.GONE
            binding.cardStaffBranchFilter.isClickable = false
            binding.cardStaffBranchFilter.setBackgroundResource(R.drawable.bg_dashbord)
            binding.btnAddStaff.visibility = View.GONE
        } else {
            selectedBranchId = "ALL"
            binding.tvStaffSelectedBranch.text = "All Branches"
            binding.ivStaffBranchDropdown.visibility = View.VISIBLE
            binding.cardStaffBranchFilter.isClickable = true
            binding.cardStaffBranchFilter.setBackgroundResource(R.drawable.bg_quick_action)
            binding.btnAddStaff.visibility = View.VISIBLE
        }
    }

    private fun setupListeners() {
        binding.cardStaffBranchFilter.setOnClickListener {
            if (sessionManager.getAdminRole() != "BRANCH_MANAGER") {
                val branchNames = arrayOf("All Branches", "Surat HQ", "Ahmedabad", "Vadodara")
                val branchIds = arrayOf("ALL", "BR_SURAT", "BR_AHM", "BR_VAD")
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Select Branch")
                    .setItems(branchNames) { _, which ->
                        selectedBranchId = branchIds[which]
                        binding.tvStaffSelectedBranch.text = branchNames[which]
                        applyFilters()
                    }
                    .show()
            }
        }

        binding.etSearchStaff.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.tabAllStaff.setOnClickListener { updateStatusTab("ALL") }
        binding.tabActiveStaff.setOnClickListener { updateStatusTab("ACTIVE") }
        binding.tabInactiveStaff.setOnClickListener { updateStatusTab("INACTIVE") }

        binding.btnAddStaff.setOnClickListener {
            val intent = Intent(requireContext(), AddEditStaffActivity::class.java)
            intent.putExtra("NEXT_EMP_ID", "EMP-${101 + masterStaffList.size}")
            staffActionLauncher.launch(intent)
        }
    }

    private fun updateStatusTab(status: String) {
        selectedStatusFilter = status
        val activeColor = ContextCompat.getColor(requireContext(), R.color.brand_primary)
        val inactiveColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        binding.tabAllStaff.setBackgroundResource(if (status == "ALL") R.drawable.bg_quick_action else R.drawable.bg_dashbord)
        binding.tabAllStaff.setTextColor(if (status == "ALL") activeColor else inactiveColor)

        binding.tabActiveStaff.setBackgroundResource(if (status == "ACTIVE") R.drawable.bg_quick_action else R.drawable.bg_dashbord)
        binding.tabActiveStaff.setTextColor(if (status == "ACTIVE") activeColor else inactiveColor)

        binding.tabInactiveStaff.setBackgroundResource(if (status == "INACTIVE") R.drawable.bg_quick_action else R.drawable.bg_dashbord)
        binding.tabInactiveStaff.setTextColor(if (status == "INACTIVE") activeColor else inactiveColor)

        applyFilters()
    }

    private fun applyFilters() {
        val filtered = masterStaffList.filter { staff ->
            val matchesBranch = (selectedBranchId == "ALL" || staff.branchId == selectedBranchId)
            val matchesStatus = when (selectedStatusFilter) {
                "ACTIVE" -> staff.isActive
                "INACTIVE" -> !staff.isActive
                else -> true
            }
            val matchesSearch = searchQuery.isEmpty() ||
                    staff.name.contains(searchQuery, ignoreCase = true) ||
                    staff.empId.contains(searchQuery, ignoreCase = true) ||
                    staff.mobile.contains(searchQuery)

            matchesBranch && matchesStatus && matchesSearch
        }

        staffAdapter.updateList(filtered)

        binding.tvStaffCount.text = when (filtered.size) {
            0 -> "Manage your team"
            1 -> "1 Employee"
            else -> "${filtered.size} Employees"
        }

        if (filtered.isEmpty()) {
            binding.rvStaffList.visibility = View.GONE
            binding.layoutEmptyStaff.visibility = View.VISIBLE
            updateEmptyStateText()
        } else {
            binding.rvStaffList.visibility = View.VISIBLE
            binding.layoutEmptyStaff.visibility = View.GONE
        }
    }

    private fun updateEmptyStateText() {
        if (searchQuery.isNotEmpty()) {
            binding.tvEmptyStaffTitle.text = "No Matching Results"
            binding.tvEmptyStaffSubtitle.text = "Try searching with a different name, ID, or mobile number."
            return
        }

        when (selectedStatusFilter) {
            "ACTIVE" -> {
                binding.tvEmptyStaffTitle.text = "No Active Staff"
                binding.tvEmptyStaffSubtitle.text = "Active team members will appear here once onboarded."
            }
            "INACTIVE" -> {
                binding.tvEmptyStaffTitle.text = "No Inactive Staff"
                binding.tvEmptyStaffSubtitle.text = "Deactivated employee records will show up in this tab."
            }
            else -> {
                if (sessionManager.getAdminRole() == "BRANCH_MANAGER") {
                    binding.tvEmptyStaffTitle.text = "No Staff Assigned Yet"
                    binding.tvEmptyStaffSubtitle.text = "Employees assigned to your branch will appear here."
                } else {
                    binding.tvEmptyStaffTitle.text = "Your Team Directory is Empty"
                    binding.tvEmptyStaffSubtitle.text = "Onboard your employees to manage shifts, attendance, and payroll in one place."
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}