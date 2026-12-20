package com.techquince.payrolladmin.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.activity.AnnouncementsActivity
import com.techquince.payrolladmin.activity.CompanyProfileActivity
import com.techquince.payrolladmin.activity.HolidayCalendarActivity
import com.techquince.payrolladmin.activity.LoginActivity
import com.techquince.payrolladmin.activity.RolesPermissionsActivity
import com.techquince.payrolladmin.activity.ShiftRulesActivity
import com.techquince.payrolladmin.databinding.FragmentMoreAdminBinding
import com.techquince.payrolladmin.utils.AdminSessionManager

class MoreAdminFragment : Fragment() {

    private var _binding: FragmentMoreAdminBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: AdminSessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMoreAdminBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = AdminSessionManager(requireContext())

        bindUserProfileAndRole()
        setupClickListeners()
    }

    private fun bindUserProfileAndRole() {
        val name = sessionManager.getAdminName()
        val role = sessionManager.getAdminRole()
        val branchName = sessionManager.getBranchName()
        val mobile = sessionManager.getAdminMobile()

        // Generate Initials (e.g., "Sarvagna Mehta" -> "SM")
        val initials = name.trim()
            .split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "AD" }

        binding.tvMoreAvatar.text = initials
        binding.tvMoreUserName.text = name
        binding.tvMoreMobile.text = if (mobile.isNotEmpty()) "+91 $mobile" else "TechQuince HRMS"

        val readableRole = when (role) {
            "COMPANY_OWNER" -> "Company Owner"
            "HR_ADMIN" -> "HR Admin"
            "BRANCH_MANAGER" -> "Branch Manager"
            else -> role
        }
        binding.tvMoreRoleBranch.text = "$readableRole • $branchName"

        // Role-Based Section Visibility
        when (role) {
            "COMPANY_OWNER" -> {
                binding.sectionOwnerControls.visibility = View.VISIBLE
                binding.sectionOrgSetup.visibility = View.VISIBLE
                binding.tvHolidaySub.text = "Manage public & company holidays"
            }
            "HR_ADMIN" -> {
                binding.sectionOwnerControls.visibility = View.GONE
                binding.sectionOrgSetup.visibility = View.VISIBLE
                binding.tvHolidaySub.text = "Manage public & company holidays"
            }
            "BRANCH_MANAGER" -> {
                binding.sectionOwnerControls.visibility = View.GONE
                binding.sectionOrgSetup.visibility = View.GONE
                binding.tvHolidaySub.text = "View declared company holidays"
            }
        }

        // Current Language Label
        binding.tvCurrentLang.text = when (sessionManager.getSelectedLanguage()) {
            "hi" -> "हिंदी"
            "gu" -> "ગુજરાતી"
            else -> "English"
        }
    }

    private fun setupClickListeners() {
        binding.rowRolesPermissions.setOnClickListener {
            startActivity(Intent(requireContext(), RolesPermissionsActivity::class.java))
        }

        binding.rowCompanyProfile.setOnClickListener {
            startActivity(Intent(requireContext(), CompanyProfileActivity::class.java))
        }

        binding.rowBranches.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Branches & Geofencing...", Toast.LENGTH_SHORT).show()
        }

        binding.rowDepartments.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Departments & Designations...", Toast.LENGTH_SHORT).show()
        }

        binding.rowShiftRules.setOnClickListener {
            startActivity(Intent(requireContext(), ShiftRulesActivity::class.java))
        }

        binding.rowHolidays.setOnClickListener {
            startActivity(Intent(requireContext(), HolidayCalendarActivity::class.java))
        }

        binding.rowAnnouncements.setOnClickListener {
            startActivity(Intent(requireContext(), AnnouncementsActivity::class.java))

                    }

        binding.rowReports.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Monthly Reports...", Toast.LENGTH_SHORT).show()
        }

        binding.rowLanguage.setOnClickListener {
            val languages = arrayOf("English", "हिंदी (Hindi)", "ગુજરાતી (Gujarati)")
            val codes = arrayOf("en", "hi", "gu")
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select App Language")
                .setItems(languages) { _, which ->
                    sessionManager.setLanguageSelected(codes[which])
                    bindUserProfileAndRole()
                    Toast.makeText(requireContext(), "Language updated", Toast.LENGTH_SHORT).show()
                }
                .show()
        }

        binding.rowLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Logout?")
                .setMessage("Are you sure you want to logout from ${sessionManager.getAdminName()}?")
                .setPositiveButton("Logout") { _, _ ->
                    sessionManager.logout()
                    val intent = Intent(requireContext(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    requireActivity().finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}