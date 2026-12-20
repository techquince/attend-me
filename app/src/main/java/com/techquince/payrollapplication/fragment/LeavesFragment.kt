package com.techquince.payrollapplication.fragment

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.adapter.LeaveBalanceAdapter
import com.techquince.payrollapplication.adapter.LeaveHistoryAdapter
import com.techquince.payrollapplication.databinding.FragmentLeavesBinding
import com.techquince.payrollapplication.model.LeaveApprovalStatus
import com.techquince.payrollapplication.model.LeaveBalanceItem
import com.techquince.payrollapplication.model.LeaveRequestItem
import com.techquince.payrollapplication.utils.AppCustomDialog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class LeavesFragment : Fragment() {

    private var _binding: FragmentLeavesBinding? = null
    private val binding get() = _binding!!

    private var selectedStatusFilter: LeaveApprovalStatus? = null
    private val leaveHistoryList = mutableListOf<LeaveRequestItem>()
    private var activeDocLabel: TextView? = null

    private val leaveDocPickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "supporting_doc"
                activeDocLabel?.text = "Attached: $fileName"
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLeavesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvLeaveBalances.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvLeaveHistory.layoutManager = LinearLayoutManager(requireContext())

        loadDummyData()
        setupFilterChips()
        renderHistoryList()

        binding.btnApplyLeaveHeader.setOnClickListener {
            showApplyLeaveBottomSheet()
        }
    }

    private fun loadDummyData() {
        val balances = listOf(
            LeaveBalanceItem("CL", "Casual Leave", 6.5, 12.0, R.color.status_paid_leave),
            LeaveBalanceItem("SL", "Sick Leave", 4.0, 8.0, R.color.status_absent),
            LeaveBalanceItem("EL", "Earned Leave", 10.0, 15.0, R.color.status_present),
            LeaveBalanceItem("PL", "Privilege Leave", 5.0, 10.0, R.color.status_holiday_working),
            LeaveBalanceItem("CO", "Compensatory Off", 2.0, 2.0, R.color.status_late_arrival),
            LeaveBalanceItem("LWP", "Unpaid Leave", 1.0, 0.0, R.color.status_unpaid_leave)
        )
        binding.rvLeaveBalances.adapter = LeaveBalanceAdapter(balances)

        if (leaveHistoryList.isEmpty()) {
            leaveHistoryList.addAll(
                listOf(
                    LeaveRequestItem(
                        id = "LV-104",
                        leaveType = "Casual Leave",
                        dateRange = "25 Nov 2026 - 26 Nov 2026",
                        daysCountText = "2 Days",
                        reason = "Attending cousin's wedding function out of station.",
                        appliedOn = "20 Nov 2026",
                        status = LeaveApprovalStatus.PENDING
                    ),
                    LeaveRequestItem(
                        id = "LV-103",
                        leaveType = "Paid Leave",
                        dateRange = "07 Nov 2026",
                        daysCountText = "1 Day",
                        reason = "Personal bank and documentation work.",
                        appliedOn = "02 Nov 2026",
                        status = LeaveApprovalStatus.APPROVED
                    ),
                    LeaveRequestItem(
                        id = "LV-102",
                        leaveType = "Sick Leave",
                        dateRange = "19 Nov 2026",
                        daysCountText = "0.5 Day (Second Half)",
                        reason = "Dental checkup appointment in the afternoon.",
                        appliedOn = "18 Nov 2026",
                        status = LeaveApprovalStatus.APPROVED
                    ),
                    LeaveRequestItem(
                        id = "LV-101",
                        leaveType = "Earned Leave",
                        dateRange = "10 Oct 2026 - 12 Oct 2026",
                        daysCountText = "3 Days",
                        reason = "Planned family trip.",
                        appliedOn = "05 Oct 2026",
                        status = LeaveApprovalStatus.REJECTED
                    )
                )
            )
        }
    }

    private fun setupFilterChips() {
        binding.chipLeaveAll.setOnClickListener { applyStatusFilter(null) }
        binding.chipLeavePending.setOnClickListener { applyStatusFilter(LeaveApprovalStatus.PENDING) }
        binding.chipLeaveApproved.setOnClickListener { applyStatusFilter(LeaveApprovalStatus.APPROVED) }
        binding.chipLeaveRejected.setOnClickListener { applyStatusFilter(LeaveApprovalStatus.REJECTED) }
        binding.chipLeaveCancelled.setOnClickListener { applyStatusFilter(LeaveApprovalStatus.CANCELLED) }
        updateChipStyles()
    }

    private fun applyStatusFilter(status: LeaveApprovalStatus?) {
        selectedStatusFilter = status
        updateChipStyles()
        renderHistoryList()
    }

    private fun updateChipStyles() {
        val context = requireContext()
        val chips = listOf(
            binding.chipLeaveAll to null,
            binding.chipLeavePending to LeaveApprovalStatus.PENDING,
            binding.chipLeaveApproved to LeaveApprovalStatus.APPROVED,
            binding.chipLeaveRejected to LeaveApprovalStatus.REJECTED,
            binding.chipLeaveCancelled to LeaveApprovalStatus.CANCELLED
        )

        chips.forEach { (chipView, status) ->
            val isSelected = selectedStatusFilter == status
            chipView.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isSelected) R.color.brand_primary else R.color.text_secondary
                )
            )
            chipView.setBackgroundResource(
                if (isSelected) R.drawable.bg_filter_card_selected
                else R.drawable.bg_filter_card_default
            )
        }
    }

    private fun renderHistoryList() {
        val filtered = if (selectedStatusFilter == null) {
            leaveHistoryList
        } else {
            leaveHistoryList.filter { it.status == selectedStatusFilter }
        }

        val titlePrefix = selectedStatusFilter?.name?.lowercase()
            ?.replaceFirstChar { it.uppercase() } ?: "Leave"
        binding.tvLeaveHistoryTitle.text = "$titlePrefix History (${filtered.size})"

        if (filtered.isEmpty()) {
            binding.rvLeaveHistory.visibility = View.GONE
            binding.llLeaveEmptyState.visibility = View.VISIBLE
            binding.tvEmptyTitle.text = "No $titlePrefix Requests"
            binding.tvEmptySubtitle.text = "You don't have any ${titlePrefix.lowercase()} leave records right now."
        } else {
            binding.rvLeaveHistory.visibility = View.VISIBLE
            binding.llLeaveEmptyState.visibility = View.GONE
            binding.rvLeaveHistory.adapter = LeaveHistoryAdapter(filtered) { itemToCancel ->
                confirmCancelLeave(itemToCancel)
            }
        }
    }

    private fun confirmCancelLeave(item: LeaveRequestItem) {
        AppCustomDialog.show(
            context = requireContext(),
            title = "Cancel Leave Request",
            message = "Are you sure you want to cancel your ${item.leaveType} (${item.dateRange})?",
            positiveText = "Yes",
            negativeText = "No",
            onPositiveClick = {
                val idx = leaveHistoryList.indexOfFirst { it.id == item.id }
                if (idx != -1) {
                    leaveHistoryList[idx] =
                        leaveHistoryList[idx].copy(status = LeaveApprovalStatus.CANCELLED)
                    renderHistoryList()
                    Toast.makeText(
                        requireContext(),
                        "Leave request cancelled",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun showApplyLeaveBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetView = layoutInflater.inflate(R.layout.bottom_sheet_apply_leave, null)
        dialog.setContentView(sheetView)

        val spinnerType = sheetView.findViewById<Spinner>(R.id.spinnerLeaveType)
        val switchHalfDay = sheetView.findViewById<SwitchCompat>(R.id.switchHalfDay)
        val spinnerSession = sheetView.findViewById<Spinner>(R.id.spinnerHalfDaySession)
        val tvStartLabel = sheetView.findViewById<TextView>(R.id.tvStartDateLabel)
        val tvStartDate = sheetView.findViewById<TextView>(R.id.tvLeaveStartDate)
        val llEndDate = sheetView.findViewById<LinearLayout>(R.id.llEndDateContainer)
        val tvEndDate = sheetView.findViewById<TextView>(R.id.tvLeaveEndDate)
        val etReason = sheetView.findViewById<EditText>(R.id.etLeaveReason)
        val btnAttach = sheetView.findViewById<TextView>(R.id.btnAttachLeaveDoc)
        val btnSubmit = sheetView.findViewById<Button>(R.id.btnSubmitLeave)

        val leaveTypes = listOf(
            "Casual Leave",
            "Sick Leave",
            "Earned Leave",
            "Privilege Leave",
            "Compensatory Off",
            "Unpaid Leave"
        )
        spinnerType.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            leaveTypes
        )

        val sessions = listOf("First Half (Morning)", "Second Half (Afternoon)")
        spinnerSession.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            sessions
        )

        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())


        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startCal = (todayCal.clone() as Calendar)
        val endCal = (todayCal.clone() as Calendar)

        switchHalfDay.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                spinnerSession.visibility = View.VISIBLE
                llEndDate.visibility = View.GONE
                tvStartLabel.text = "Leave Date *"
            } else {
                spinnerSession.visibility = View.GONE
                llEndDate.visibility = View.VISIBLE
                tvStartLabel.text = "From Date *"
            }
        }


        tvStartDate.setOnClickListener {
            val startPicker = DatePickerDialog(
                requireContext(),
                R.style.HRMS_DatePickerTheme,
                { _, year, month, dayOfMonth ->
                    startCal.set(year, month, dayOfMonth, 0, 0, 0)
                    startCal.set(Calendar.MILLISECOND, 0)
                    val formattedStart = dateFormat.format(startCal.time)
                    tvStartDate.text = formattedStart

                    if (tvEndDate.text.toString() != "Select Date" && endCal.before(startCal)) {
                        endCal.timeInMillis = startCal.timeInMillis
                        tvEndDate.text = formattedStart
                    }
                },
                startCal.get(Calendar.YEAR),
                startCal.get(Calendar.MONTH),
                startCal.get(Calendar.DAY_OF_MONTH)
            )
            startPicker.datePicker.minDate = todayCal.timeInMillis
            startPicker.show()
        }


        tvEndDate.setOnClickListener {
            if (tvStartDate.text.toString() == "Select Date") {
                Toast.makeText(requireContext(), "Please select From Date first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val endPicker = DatePickerDialog(
                requireContext(),
                R.style.HRMS_DatePickerTheme,
                { _, year, month, dayOfMonth ->
                    endCal.set(year, month, dayOfMonth, 0, 0, 0)
                    endCal.set(Calendar.MILLISECOND, 0)
                    tvEndDate.text = dateFormat.format(endCal.time)
                },
                endCal.get(Calendar.YEAR),
                endCal.get(Calendar.MONTH),
                endCal.get(Calendar.DAY_OF_MONTH)
            )
            endPicker.datePicker.minDate = startCal.timeInMillis
            endPicker.show()
        }

        btnAttach.setOnClickListener {
            activeDocLabel = btnAttach
            leaveDocPickerLauncher.launch("*/*")
        }

        btnSubmit.setOnClickListener {
            val startStr = tvStartDate.text.toString()
            val endStr = tvEndDate.text.toString()
            val reasonStr = etReason.text.toString().trim()
            val isHalfDay = switchHalfDay.isChecked

            if (startStr == "Select Date") {
                Toast.makeText(requireContext(), "Please select start date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (startCal.before(todayCal)) {
                Toast.makeText(requireContext(), "Leave cannot be applied for past dates", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!isHalfDay && endStr == "Select Date") {
                Toast.makeText(requireContext(), "Please select end date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!isHalfDay && endCal.before(startCal)) {
                Toast.makeText(requireContext(), "To Date cannot be before From Date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (reasonStr.isEmpty()) {
                etReason.error = "Please enter reason"
                return@setOnClickListener
            }

            val dateRangeText = if (isHalfDay || startStr == endStr) startStr else "$startStr - $endStr"
            val daysLabel = if (isHalfDay) {
                "0.5 Day (${spinnerSession.selectedItem})"
            } else {
                val diffMillis = endCal.timeInMillis - startCal.timeInMillis
                val days = (diffMillis / (1000 * 60 * 60 * 24)).toInt() + 1
                if (days <= 1) "1 Day" else "$days Days"
            }

            val todayStr = dateFormat.format(Calendar.getInstance().time)
            val newRequest = LeaveRequestItem(
                id = "LV-${105 + leaveHistoryList.size}",
                leaveType = spinnerType.selectedItem.toString(),
                dateRange = dateRangeText,
                daysCountText = daysLabel,
                reason = reasonStr,
                appliedOn = todayStr,
                status = LeaveApprovalStatus.PENDING
            )

            leaveHistoryList.add(0, newRequest)
            renderHistoryList()
            Toast.makeText(requireContext(), "Leave application submitted!", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.setOnShowListener { dialogInterface ->
            val bottomSheetDialog = dialogInterface as BottomSheetDialog
            val bottomSheet = bottomSheetDialog.findViewById<View>(
                com.google.android.material.R.id.design_bottom_sheet
            )
            bottomSheet?.setBackgroundResource(android.R.color.transparent)
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        activeDocLabel = null
        _binding = null
    }
}