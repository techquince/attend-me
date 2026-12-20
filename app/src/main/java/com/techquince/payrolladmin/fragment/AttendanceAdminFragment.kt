package com.techquince.payrolladmin.fragment

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.activity.CorrectionHistoryActivity
import com.techquince.payrolladmin.adapter.DailyAttendanceAdapter
import com.techquince.payrolladmin.adapter.PendingCorrectionHorizontalAdapter
import com.techquince.payrolladmin.databinding.BottomSheetEditAttendanceBinding
import com.techquince.payrolladmin.databinding.FragmentAttendanceAdminBinding
import com.techquince.payrolladmin.model.DailyAttendanceModel
import com.techquince.payrolladmin.model.RegularisationRequestModel
import com.techquince.payrolladmin.utils.AdminSessionManager
import com.techquince.payrolladmin.utils.AttendanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AttendanceAdminFragment : Fragment() {

    private var _binding: FragmentAttendanceAdminBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: AdminSessionManager
    private lateinit var pendingAdapter: PendingCorrectionHorizontalAdapter
    private lateinit var dailyAdapter: DailyAttendanceAdapter

    private val calendar = Calendar.getInstance()
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

    private var selectedDateStr = "04 Dec 2026"
    private var selectedBranchId = "ALL"
    private var selectedStatusChip = "ALL"
    private var searchQuery = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAttendanceAdminBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = AdminSessionManager(requireContext())

        selectedDateStr = displayDateFormat.format(calendar.time)
        binding.tvAttendanceDate.text = selectedDateStr

        setupRoleAccess()
        setupRecyclerViews()
        setupListeners()

        lifecycleScope.launch(Dispatchers.IO) {
            AttendanceRepository.initFromDatabase(requireContext())
            withContext(Dispatchers.Main) {
                if (_binding != null) refreshDashboard()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDashboard()
    }

    private fun setupRoleAccess() {
        val role = sessionManager.getAdminRole()
        if (role == "BRANCH_MANAGER") {
            selectedBranchId = sessionManager.getBranchId().let { if (it == "ALL") "BR_SURAT" else it }
            binding.tvAttendanceBranch.text = sessionManager.getBranchName()
            binding.ivAttendanceBranchDrop.visibility = View.GONE
            binding.cardAttendanceBranch.isClickable = false
            binding.cardAttendanceBranch.setBackgroundResource(R.drawable.bg_dashbord)
        } else {
            selectedBranchId = "ALL"
            binding.tvAttendanceBranch.text = "All Branches"
            binding.ivAttendanceBranchDrop.visibility = View.VISIBLE
            binding.cardAttendanceBranch.isClickable = true
        }
    }

    private fun setupRecyclerViews() {
        val currentRole = sessionManager.getAdminRole()
        val canEditManual = currentRole != "BRANCH_MANAGER"

        pendingAdapter = PendingCorrectionHorizontalAdapter(
            items = emptyList(),
            currentAdminRole = currentRole,
            onCardClick = {
                val intent = Intent(requireContext(), CorrectionHistoryActivity::class.java)
                intent.putExtra(CorrectionHistoryActivity.EXTRA_VIEW_MODE, CorrectionHistoryActivity.MODE_TODAY_QUEUE)
                intent.putExtra(CorrectionHistoryActivity.EXTRA_SELECTED_DATE, selectedDateStr)
                startActivity(intent)
            },
            onApproveClick = { req -> handleRequestAction(req, isApproved = true) },
            onRejectClick = { req -> handleRequestAction(req, isApproved = false) }
        )

        binding.rvPendingCorrectionsHorizontal.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = pendingAdapter
        }

        dailyAdapter = DailyAttendanceAdapter(
            items = emptyList(),
            canEditAttendance = canEditManual,
            onEditClick = { record -> showManualEditBottomSheet(record) }
        )

        binding.rvDailyAttendanceList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = dailyAdapter
        }
    }

    private fun setupListeners() {
        binding.cardAttendanceDate.setOnClickListener {
            val picker = DatePickerDialog(
                requireContext(),
                R.style.HRMS_DatePickerTheme,
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    selectedDateStr = displayDateFormat.format(calendar.time)
                    binding.tvAttendanceDate.text = selectedDateStr
                    refreshDashboard()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            picker.show()
        }

        binding.cardAttendanceBranch.setOnClickListener {
            if (sessionManager.getAdminRole() != "BRANCH_MANAGER") {
                val names = arrayOf("All Branches", "Surat HQ", "Ahmedabad", "Vadodara")
                val ids = arrayOf("ALL", "BR_SURAT", "BR_AHM", "BR_VAD")
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Select Branch")
                    .setItems(names) { _, which ->
                        selectedBranchId = ids[which]
                        binding.tvAttendanceBranch.text = names[which]
                        refreshDashboard()
                    }
                    .show()
            }
        }

        binding.ivAttendanceMoreMenu.setOnClickListener { anchorView ->
            val popup = android.widget.PopupMenu(requireContext(), anchorView)
            popup.menu.add(0, 1, 0, "Regularisation History")

            popup.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    1 -> {
                        val intent = Intent(requireContext(), CorrectionHistoryActivity::class.java)
                        intent.putExtra(
                            CorrectionHistoryActivity.EXTRA_VIEW_MODE,
                            CorrectionHistoryActivity.MODE_FULL_HISTORY
                        )
                        startActivity(intent)
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }

        binding.tvViewAllCorrections.setOnClickListener {
            val intent = Intent(requireContext(), CorrectionHistoryActivity::class.java)
            intent.putExtra(CorrectionHistoryActivity.EXTRA_VIEW_MODE, CorrectionHistoryActivity.MODE_TODAY_QUEUE)
            intent.putExtra(CorrectionHistoryActivity.EXTRA_SELECTED_DATE, selectedDateStr)
            startActivity(intent)
        }

        binding.etSearchAttendance.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                refreshDashboard()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.chipAttAll.setOnClickListener { updateFilterChip("ALL") }
        binding.chipAttPresent.setOnClickListener { updateFilterChip("PRESENT") }
        binding.chipAttAbsent.setOnClickListener { updateFilterChip("ABSENT") }
        binding.chipAttLate.setOnClickListener { updateFilterChip("LATE") }
        binding.chipAttOutside.setOnClickListener { updateFilterChip("OUTSIDE") }

        binding.boxStatPresent.setOnClickListener { updateFilterChip("PRESENT") }
        binding.boxStatAbsent.setOnClickListener { updateFilterChip("ABSENT") }
        binding.boxStatLate.setOnClickListener { updateFilterChip("LATE") }
    }

    private fun updateFilterChip(chip: String) {
        selectedStatusChip = chip
        val activeColor = ContextCompat.getColor(requireContext(), R.color.brand_primary)
        val inactiveColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        val chipMap = mapOf(
            "ALL" to binding.chipAttAll,
            "PRESENT" to binding.chipAttPresent,
            "ABSENT" to binding.chipAttAbsent,
            "LATE" to binding.chipAttLate,
            "OUTSIDE" to binding.chipAttOutside
        )

        chipMap.forEach { (key, view) ->
            view.setBackgroundResource(if (key == chip) R.drawable.bg_quick_action else R.drawable.bg_dashbord)
            view.setTextColor(if (key == chip) activeColor else inactiveColor)
        }
        refreshDashboard()
    }

    private fun handleRequestAction(req: RegularisationRequestModel, isApproved: Boolean) {
        val roleLabel = when (sessionManager.getAdminRole()) {
            "COMPANY_OWNER" -> "Company Owner"
            "HR_ADMIN" -> "HR Admin"
            else -> "Branch Manager"
        }


        AttendanceRepository.processRequest(
            requestId = req.requestId,
            isApproved = isApproved,
            approverRoleLabel = roleLabel,
            dateLabel = selectedDateStr,
            context = requireContext()
        )

        val msg = if (isApproved) "Approved & attendance updated" else "Correction request rejected"
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
        refreshDashboard()
    }

    private fun refreshDashboard() {
        val branchDaily = AttendanceRepository.dailyAttendanceList.filter {
            selectedBranchId == "ALL" || it.branchId == selectedBranchId
        }

        binding.tvStatPresentCount.text = branchDaily.count { it.status == "PRESENT" || it.status == "LATE" }.toString()
        binding.tvStatAbsentCount.text = branchDaily.count { it.status == "ABSENT" }.toString()
        binding.tvStatLateCount.text = branchDaily.count { it.status == "LATE" }.toString()
        binding.tvStatLeaveCount.text = branchDaily.count { it.status == "ON_LEAVE" }.toString()

        val pendingBranchReqs = AttendanceRepository.correctionRequestsList.filter {
            it.status == "PENDING" && (selectedBranchId == "ALL" || it.branchId == selectedBranchId)
        }

        if (pendingBranchReqs.isEmpty()) {
            binding.layoutPendingCorrectionsSection.visibility = View.GONE
        } else {
            binding.layoutPendingCorrectionsSection.visibility = View.VISIBLE
            pendingAdapter.updateList(pendingBranchReqs.take(5))
        }

        val filteredDaily = branchDaily.filter { record ->
            val matchesChip = when (selectedStatusChip) {
                "PRESENT" -> record.status == "PRESENT" || record.status == "LATE"
                "ABSENT" -> record.status == "ABSENT"
                "LATE" -> record.status == "LATE"
                "OUTSIDE" -> !record.isInsideGeofence || record.distanceMeters >= 500
                else -> true
            }
            val matchesSearch = searchQuery.isEmpty() ||
                    record.empName.contains(searchQuery, ignoreCase = true) ||
                    record.empId.contains(searchQuery, ignoreCase = true)

            matchesChip && matchesSearch
        }

        dailyAdapter.updateList(filteredDaily)

        if (filteredDaily.isEmpty()) {
            binding.rvDailyAttendanceList.visibility = View.GONE
            binding.layoutEmptyAttendance.visibility = View.VISIBLE
        } else {
            binding.rvDailyAttendanceList.visibility = View.VISIBLE
            binding.layoutEmptyAttendance.visibility = View.GONE
        }
    }

    private fun showManualEditBottomSheet(record: DailyAttendanceModel) {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetEditAttendanceBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        var chosenStatus = if (record.status == "ON_LEAVE") "PRESENT" else record.status
        var chosenIn = if (record.punchInTime == "--:--") "09:30 AM" else record.punchInTime
        var chosenOut = if (record.punchOutTime == "--:--") "06:30 PM" else record.punchOutTime

        sheetBinding.tvSheetEmpTitle.text = "Edit: ${record.empName}"
        sheetBinding.tvSheetEmpSub.text = "${record.empId} • ${record.branchName} • ${record.dateStr}"
        sheetBinding.tvSheetPunchIn.text = "In: $chosenIn"
        sheetBinding.tvSheetPunchOut.text = "Out: $chosenOut"

        fun updateStatusPills() {
            val activeColor = ContextCompat.getColor(requireContext(), R.color.brand_primary)
            val inactiveColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

            sheetBinding.tvOptPresent.setBackgroundResource(if (chosenStatus == "PRESENT") R.drawable.bg_quick_action else R.drawable.bg_dashbord)
            sheetBinding.tvOptPresent.setTextColor(if (chosenStatus == "PRESENT") activeColor else inactiveColor)

            sheetBinding.tvOptHalfDay.setBackgroundResource(if (chosenStatus == "HALF_DAY") R.drawable.bg_quick_action else R.drawable.bg_dashbord)
            sheetBinding.tvOptHalfDay.setTextColor(if (chosenStatus == "HALF_DAY") activeColor else inactiveColor)

            sheetBinding.tvOptAbsent.setBackgroundResource(if (chosenStatus == "ABSENT") R.drawable.bg_quick_action else R.drawable.bg_dashbord)
            sheetBinding.tvOptAbsent.setTextColor(if (chosenStatus == "ABSENT") activeColor else inactiveColor)
        }
        updateStatusPills()

        sheetBinding.tvOptPresent.setOnClickListener { chosenStatus = "PRESENT"; updateStatusPills() }
        sheetBinding.tvOptHalfDay.setOnClickListener { chosenStatus = "HALF_DAY"; updateStatusPills() }
        sheetBinding.tvOptAbsent.setOnClickListener { chosenStatus = "ABSENT"; updateStatusPills() }

        sheetBinding.boxPickPunchIn.setOnClickListener {
            TimePickerDialog(requireContext(), R.style.HRMS_DatePickerTheme, { _, hour, min ->
                chosenIn = format12HourTime(hour, min)
                sheetBinding.tvSheetPunchIn.text = "In: $chosenIn"
            }, 9, 30, false).show()
        }

        sheetBinding.boxPickPunchOut.setOnClickListener {
            TimePickerDialog(requireContext(), R.style.HRMS_DatePickerTheme, { _, hour, min ->
                chosenOut = format12HourTime(hour, min)
                sheetBinding.tvSheetPunchOut.text = "Out: $chosenOut"
            }, 18, 30, false).show()
        }

        sheetBinding.btnSaveManualAttendance.setOnClickListener {
            val reason = sheetBinding.etSheetAuditReason.text.toString().trim()
            if (reason.isEmpty()) {
                sheetBinding.etSheetAuditReason.error = "Enter audit reason"
                return@setOnClickListener
            }

            val roleLabel = if (sessionManager.getAdminRole() == "COMPANY_OWNER") "Owner" else "HR Admin"
            val updatedRecord = record.copy(
                status = chosenStatus,
                punchInTime = if (chosenStatus == "ABSENT") "--:--" else chosenIn,
                punchOutTime = if (chosenStatus == "ABSENT") "--:--" else chosenOut,
                lateMinutes = 0,
                isManuallyEdited = true,
                editedByNote = "Edited by $roleLabel: $reason"
            )

            AttendanceRepository.saveManualEdit(updatedRecord, requireContext())

            Toast.makeText(requireContext(), "Attendance updated with audit log", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            refreshDashboard()
        }

        dialog.show()
    }

    private fun format12HourTime(hour24: Int, minute: Int): String {
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.ENGLISH, "%02d:%02d %s", hour12, minute, amPm)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}