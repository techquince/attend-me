package com.techquince.payrollapplication.fragment

import android.app.TimePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.adapter.AttendanceHistoryAdapter
import com.techquince.payrollapplication.adapter.CalendarAdapter
import com.techquince.payrollapplication.databinding.FragmentAttendanceBinding
import com.techquince.payrollapplication.model.CalendarDayCell
import com.techquince.payrollapplication.viewmodel.AttendanceViewModel
import java.util.Locale

class AttendanceFragment : Fragment() {

    private var _binding: FragmentAttendanceBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AttendanceViewModel by viewModels()
    private var activeAttachmentLabel: TextView? = null

    private val docPickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "document_attached"
                activeAttachmentLabel?.text = "Attached: $fileName"
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAttendanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvCalendarDays.layoutManager = GridLayoutManager(requireContext(), 7)
        binding.rvFilteredHistory.layoutManager = LinearLayoutManager(requireContext())

        setupListeners()
        observeAttendanceState()
    }

    private fun setupListeners() {
        binding.cardFilterPresent.setOnClickListener { viewModel.toggleFilter("PRESENT") }
        binding.cardFilterAbsent.setOnClickListener { viewModel.toggleFilter("ABSENT") }
        binding.cardFilterLate.setOnClickListener { viewModel.toggleFilter("LATE") }
        binding.cardFilterOvertime.setOnClickListener { viewModel.toggleFilter("OVERTIME") }
        binding.btnClearFilter.setOnClickListener { viewModel.toggleFilter(null) }

        binding.ivPrevMonth.setOnClickListener { viewModel.changeMonth(-1) }
        binding.ivNextMonth.setOnClickListener { viewModel.changeMonth(1) }

        binding.btnRegulariseHeader.setOnClickListener {
            val selectedCell = viewModel.selectedDayCell.value
            if (selectedCell != null && selectedCell.day > 0) {
                showRegularisationBottomSheet(selectedCell)
            }
        }
    }

    private fun observeAttendanceState() {
        viewModel.monthTitle.observe(viewLifecycleOwner) { title ->
            binding.tvCurrentMonthYear.text = title
        }

        viewModel.summaryCounts.observe(viewLifecycleOwner) { counts ->
            binding.tvMonthPresent.text = String.format(Locale.getDefault(), "%02d", counts.present)
            binding.tvMonthAbsent.text = String.format(Locale.getDefault(), "%02d", counts.absent)
            binding.tvMonthLate.text = String.format(Locale.getDefault(), "%02d", counts.late)
            binding.tvMonthOvertime.text = String.format(Locale.getDefault(), "%02dd", counts.overtimeDays)
        }

        viewModel.monthCells.observe(viewLifecycleOwner) { refreshCalendarGrid() }
        viewModel.selectedDay.observe(viewLifecycleOwner) { refreshCalendarGrid() }
        viewModel.activeFilter.observe(viewLifecycleOwner) { filter ->
            updateFilterSelection(filter)
            refreshCalendarGrid()
        }

        viewModel.selectedDayCell.observe(viewLifecycleOwner) { cell ->
            if (cell != null && cell.day > 0) {
                updateSelectedDayDetails(cell)
            }
        }

        viewModel.filteredHistory.observe(viewLifecycleOwner) { filteredList ->
            val filter = viewModel.activeFilter.value
            if (filter == null) {
                binding.llSelectedDaySection.visibility = View.VISIBLE
                binding.llFilteredHistorySection.visibility = View.GONE
            } else {
                binding.llSelectedDaySection.visibility = View.GONE
                binding.llFilteredHistorySection.visibility = View.VISIBLE
                binding.tvFilteredSectionTitle.text =
                    "${filter.lowercase().replaceFirstChar { it.uppercase() }} Records (${filteredList.size})"
                binding.rvFilteredHistory.adapter = AttendanceHistoryAdapter(filteredList) { clicked ->
                    viewModel.selectDay(clicked.day)
                    viewModel.toggleFilter(null)
                }
            }
        }
    }

    private fun refreshCalendarGrid() {
        val cells = viewModel.monthCells.value ?: return
        val selected = viewModel.selectedDay.value ?: 1
        val today = viewModel.todayDay.value ?: -1
        val filter = viewModel.activeFilter.value

        binding.rvCalendarDays.adapter = CalendarAdapter(
            items = cells,
            selectedDay = selected,
            todayDay = today,
            activeFilter = filter
        ) { clicked ->
            viewModel.selectDay(clicked.day)
        }
    }

    private fun updateFilterSelection(activeFilter: String?) {
        val cards = mapOf(
            "PRESENT" to binding.cardFilterPresent,
            "ABSENT" to binding.cardFilterAbsent,
            "LATE" to binding.cardFilterLate,
            "OVERTIME" to binding.cardFilterOvertime
        )
        cards.forEach { (key, cardView) ->
            if (activeFilter == key) {
                cardView.setBackgroundResource(R.drawable.bg_filter_card_selected)
            } else {
                cardView.setBackgroundResource(R.drawable.bg_filter_card_default)
            }
        }
    }

    private fun updateSelectedDayDetails(cell: CalendarDayCell) {
        binding.tvSelectedDateTitle.text = viewModel.getFormattedFullDate(cell.day)

        val (label, colorResId) = AttendanceHistoryAdapter.getStatusLabelAndColorRes(cell.status)
        binding.tvSelectedDayStatus.text = label
        binding.tvSelectedDayStatus.setTextColor(ContextCompat.getColor(requireContext(), colorResId))
        binding.tvSelectedShiftInfo.text = cell.shiftName
        binding.tvDetailPunchIn.text = cell.punchIn
        binding.tvDetailPunchOut.text = cell.punchOut
        binding.tvDetailWorkingHrs.text = cell.workingHrs
        binding.tvDetailBreak.text = cell.breakDuration
        binding.tvDetailOvertime.text = cell.overtime
        binding.tvDetailLateEarly.text = cell.lateEarly
    }

    private fun showRegularisationBottomSheet(cell: CalendarDayCell) {
        val dialog = BottomSheetDialog(requireContext())
        val sheetView = layoutInflater.inflate(R.layout.bottom_sheet_regularisation, null)
        dialog.setContentView(sheetView)

        val tvDate = sheetView.findViewById<TextView>(R.id.tvRegSelectedDate)
        val tvOriginal = sheetView.findViewById<TextView>(R.id.tvRegOriginalLog)
        val spinner = sheetView.findViewById<Spinner>(R.id.spinnerRegType)
        val tvReqIn = sheetView.findViewById<TextView>(R.id.tvReqPunchIn)
        val tvReqOut = sheetView.findViewById<TextView>(R.id.tvReqPunchOut)
        val etReason = sheetView.findViewById<EditText>(R.id.etRegReason)
        val btnAttach = sheetView.findViewById<TextView>(R.id.btnAttachRegDoc)
        val btnSubmit = sheetView.findViewById<Button>(R.id.btnSubmitRegularisation)

        tvDate.text = "Date: ${cell.dateLabel}"
        tvOriginal.text = "Punch In: ${cell.punchIn}  •  Punch Out: ${cell.punchOut}"

        val requestTypes = listOf(
            "Missed Punch-In",
            "Missed Punch-Out",
            "Incorrect Punch Time",
            "Missing Attendance",
            "Incorrect Shift",
            "Location Exception"
        )
        spinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            requestTypes
        )

        var punchInMinutes: Int? = null
        var punchOutMinutes: Int? = null

        tvReqIn.setOnClickListener {
            val defaultHour = (punchInMinutes ?: (9 * 60 + 30)) / 60
            val defaultMin = (punchInMinutes ?: (9 * 60 + 30)) % 60

            TimePickerDialog(
                requireContext(),
                R.style.HRMS_DatePickerTheme,
                { _, hourOfDay, minute ->
                    val selectedInMins = hourOfDay * 60 + minute

                    if (punchOutMinutes != null && selectedInMins >= punchOutMinutes!!) {
                        Toast.makeText(
                            requireContext(),
                            "Punch-In time must be before Punch-Out time",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@TimePickerDialog
                    }

                    punchInMinutes = selectedInMins
                    val amPm = if (hourOfDay >= 12) "PM" else "AM"
                    val h = if (hourOfDay % 12 == 0) 12 else hourOfDay % 12
                    tvReqIn.text = String.format(Locale.getDefault(), "%02d:%02d %s", h, minute, amPm)
                },
                defaultHour,
                defaultMin,
                false
            ).show()
        }

        tvReqOut.setOnClickListener {
            val defaultHour = (punchOutMinutes ?: (18 * 60 + 30)) / 60
            val defaultMin = (punchOutMinutes ?: (18 * 60 + 30)) % 60

            TimePickerDialog(
                requireContext(),
                R.style.HRMS_DatePickerTheme,
                { _, hourOfDay, minute ->
                    val selectedOutMins = hourOfDay * 60 + minute

                    if (punchInMinutes != null && selectedOutMins <= punchInMinutes!!) {
                        Toast.makeText(
                            requireContext(),
                            "Punch-Out time must be after Punch-In time",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@TimePickerDialog
                    }

                    punchOutMinutes = selectedOutMins
                    val amPm = if (hourOfDay >= 12) "PM" else "AM"
                    val h = if (hourOfDay % 12 == 0) 12 else hourOfDay % 12
                    tvReqOut.text = String.format(Locale.getDefault(), "%02d:%02d %s", h, minute, amPm)
                },
                defaultHour,
                defaultMin,
                false
            ).show()
        }

        btnAttach.setOnClickListener {
            activeAttachmentLabel = btnAttach
            docPickerLauncher.launch("*/*")
        }

        btnSubmit.setOnClickListener {
            val reasonText = etReason.text.toString().trim()

            if (punchInMinutes != null && punchOutMinutes != null && punchOutMinutes!! <= punchInMinutes!!) {
                Toast.makeText(
                    requireContext(),
                    "Punch-Out time must be after Punch-In time",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (reasonText.isEmpty()) {
                etReason.error = "Please enter reason"
                return@setOnClickListener
            }

            viewModel.submitRegularisation(cell.day)
            Toast.makeText(
                requireContext(),
                "Regularisation submitted for ${cell.dateLabel}",
                Toast.LENGTH_SHORT
            ).show()
            dialog.dismiss()
        }

        dialog.show()
        dialog.setOnShowListener { dialogInterface ->
            val bottomSheetDialog = dialogInterface as BottomSheetDialog
            val bottomSheet = bottomSheetDialog.findViewById<View>(
                com.google.android.material.R.id.design_bottom_sheet
            )
            bottomSheet?.setBackgroundResource(android.R.color.transparent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        activeAttachmentLabel = null
        _binding = null
    }
}