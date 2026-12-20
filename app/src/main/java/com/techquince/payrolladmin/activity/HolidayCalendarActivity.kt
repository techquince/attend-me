package com.techquince.payrolladmin.activity

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.adapter.CalendarDayCellModel
import com.techquince.payrolladmin.adapter.CalendarGridAdapter
import com.techquince.payrolladmin.adapter.DayCellType
import com.techquince.payrolladmin.adapter.HolidayAdapter
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.HolidayEntity
import com.techquince.payrolladmin.databinding.ActivityHolidayCalendarBinding
import com.techquince.payrolladmin.databinding.BottomSheetAddHolidayBinding
import com.techquince.payrolladmin.databinding.BottomSheetVisualCalendarBinding
import com.techquince.payrolladmin.utils.AdminSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HolidayCalendarActivity : BaseActivity() {

    private lateinit var binding: ActivityHolidayCalendarBinding
    private lateinit var sessionManager: AdminSessionManager
    private lateinit var adapter: HolidayAdapter

    private var canManageHolidays = false
    private var companyId = "COMP_01"
    private var festivalHolidays: List<HolidayEntity> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHolidayCalendarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        sessionManager = AdminSessionManager(this)
        companyId = sessionManager.getCompanyId()
        val role = sessionManager.getAdminRole()
        canManageHolidays = (role == "COMPANY_OWNER" || role == "HR_ADMIN")

        setupRecyclerView()
        setupRoleUi()
        setupListeners()
        loadHolidays()
    }

    private fun setupRecyclerView() {
        adapter = HolidayAdapter()
        binding.rvHolidays.layoutManager = LinearLayoutManager(this)
        binding.rvHolidays.adapter = adapter
    }

    private fun setupRoleUi() {
        binding.footerHolidays.visibility = if (canManageHolidays) View.VISIBLE else View.GONE
        if (!canManageHolidays) {
            binding.tvEmptyHolidaysSub.text = "No holidays have been declared yet."
        }
    }

    private fun setupListeners() {
        binding.btnBackHolidays.setOnClickListener { finish() }

        binding.btnOpenCalendarView.setOnClickListener {
            showVisualCalendarSheet()
        }

        binding.btnAddHoliday.setOnClickListener {
            showAddHolidayBottomSheet()
        }
    }

    private fun loadHolidays() {
        lifecycleScope.launch(Dispatchers.IO) {
            val dao = AdminDatabase.getInstance(this@HolidayCalendarActivity).adminDataDao()
            val dbList = dao.getHolidaysForCompany(companyId)

            val satRule = sessionManager.getSaturdayOffRule(companyId)
            val combinedList = buildCombinedYearList(dbList, satRule)

            withContext(Dispatchers.Main) {
                festivalHolidays = dbList
                adapter.submitList(combinedList)
                binding.rvHolidays.visibility = if (combinedList.isEmpty()) View.GONE else View.VISIBLE
                binding.layoutEmptyHolidays.visibility = if (combinedList.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun isWeeklyOffDate(cal: Calendar, satRule: String): Pair<Boolean, String> {

        if (satRule == "UNSET") return false to ""

        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        if (dayOfWeek == Calendar.SUNDAY) {
            return true to "Sunday Weekly Off"
        }
        if (dayOfWeek == Calendar.SATURDAY) {
            val nthSat = cal.get(Calendar.DAY_OF_WEEK_IN_MONTH)
            return when (satRule) {
                "ALL_SAT" -> true to "Saturday Weekly Off"
                "SECOND_FOURTH" -> {
                    if (nthSat == 2) true to "2nd Saturday Weekly Off"
                    else if (nthSat == 4) true to "4th Saturday Weekly Off"
                    else false to ""
                }
                else -> false to ""
            }
        }
        return false to ""
    }

    private fun buildCombinedYearList(
        festivals: List<HolidayEntity>,
        satRule: String
    ): List<HolidayEntity> {
        if (festivals.isEmpty() && satRule == "UNSET") {
            return emptyList()
        }

        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        val dayFormat = SimpleDateFormat("EEEE", Locale.ENGLISH)

        val festivalByDate = festivals.associateBy { it.dateStr }
        val result = mutableListOf<HolidayEntity>()

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val cal = Calendar.getInstance().apply {
            set(currentYear, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        while (cal.get(Calendar.YEAR) == currentYear) {
            val dateStr = dateFormat.format(cal.time)
            val fest = festivalByDate[dateStr]

            if (fest != null) {
                result.add(fest)
            } else {
                val (isOff, offLabel) = isWeeklyOffDate(cal, satRule)
                if (isOff) {
                    result.add(
                        HolidayEntity(
                            holidayId = "WO_$dateStr",
                            companyId = companyId,
                            title = offLabel,
                            dateStr = dateStr,
                            dayOfWeek = dayFormat.format(cal.time),
                            holidayType = "Weekly Off",
                            timestamp = cal.timeInMillis
                        )
                    )
                }
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        return result.sortedBy { it.timestamp }
    }

    private fun showVisualCalendarSheet() {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetVisualCalendarBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val currentCal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val satRule = sessionManager.getSaturdayOffRule(companyId)
        val festivalMap = festivalHolidays.associateBy { it.dateStr }
        val monthTitleFormat = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
        val dateKeyFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

        val gridAdapter = CalendarGridAdapter { clickedCell ->
            if (clickedCell.dayType != DayCellType.WORKING && clickedCell.dayType != DayCellType.EMPTY) {
                Toast.makeText(this, clickedCell.title, Toast.LENGTH_SHORT).show()
            }
        }

        sheet.rvCalendarGrid.layoutManager = GridLayoutManager(this, 7)
        sheet.rvCalendarGrid.adapter = gridAdapter

        fun updateMonthGrid() {
            sheet.tvCalendarMonthTitle.text = monthTitleFormat.format(currentCal.time)

            val tempCal = currentCal.clone() as Calendar
            tempCal.set(Calendar.DAY_OF_MONTH, 1)
            val firstDayOffset = tempCal.get(Calendar.DAY_OF_WEEK) - 1
            val daysInMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)

            val cells = mutableListOf<CalendarDayCellModel>()

            repeat(firstDayOffset) {
                cells.add(CalendarDayCellModel(0, "", DayCellType.EMPTY, "", ""))
            }

            for (dayNum in 1..daysInMonth) {
                val cellCal = (currentCal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, dayNum)
                }
                val dateKey = dateKeyFormat.format(cellCal.time)
                val fest = festivalMap[dateKey]
                val (isWeeklyOff, weeklyOffLabel) = isWeeklyOffDate(cellCal, satRule)

                val model = when {
                    fest != null -> CalendarDayCellModel(
                        dayNumber = dayNum,
                        dateKey = dateKey,
                        dayType = DayCellType.FESTIVAL_HOLIDAY,
                        title = "$dateKey • ${fest.title}",
                        subtitle = ""
                    )
                    isWeeklyOff -> CalendarDayCellModel(
                        dayNumber = dayNum,
                        dateKey = dateKey,
                        dayType = DayCellType.WEEKLY_OFF,
                        title = "$dateKey • $weeklyOffLabel",
                        subtitle = ""
                    )
                    else -> CalendarDayCellModel(
                        dayNumber = dayNum,
                        dateKey = dateKey,
                        dayType = DayCellType.WORKING,
                        title = "",
                        subtitle = ""
                    )
                }
                cells.add(model)
            }

            gridAdapter.submitDays(cells)
        }

        sheet.btnPrevMonth.setOnClickListener {
            currentCal.add(Calendar.MONTH, -1)
            updateMonthGrid()
        }

        sheet.btnNextMonth.setOnClickListener {
            currentCal.add(Calendar.MONTH, 1)
            updateMonthGrid()
        }

        updateMonthGrid()
        dialog.show()
    }

    private fun showAddHolidayBottomSheet() {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetAddHolidayBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        var isWeeklyOffMode = false
        val activeColor = ContextCompat.getColor(this, R.color.brand_primary)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_secondary)

        when (sessionManager.getSaturdayOffRule(companyId)) {
            "NONE" -> sheet.rbSatNone.isChecked = true
            "SECOND_FOURTH" -> sheet.rbSatSecondFourth.isChecked = true
            "ALL_SAT" -> sheet.rbSatAll.isChecked = true
            else -> sheet.rgSaturdayRule.clearCheck() // Nothing pre-selected initially
        }

        fun updateSheetMode() {
            sheet.tabSingleHoliday.setBackgroundResource(
                if (!isWeeklyOffMode) R.drawable.bg_quick_action else R.drawable.bg_dashbord
            )
            sheet.tabSingleHoliday.setTextColor(if (!isWeeklyOffMode) activeColor else inactiveColor)

            sheet.tabWeeklyOffRule.setBackgroundResource(
                if (isWeeklyOffMode) R.drawable.bg_quick_action else R.drawable.bg_dashbord
            )
            sheet.tabWeeklyOffRule.setTextColor(if (isWeeklyOffMode) activeColor else inactiveColor)

            sheet.layoutSingleHolidayForm.visibility = if (!isWeeklyOffMode) View.VISIBLE else View.GONE
            sheet.layoutWeeklyOffForm.visibility = if (isWeeklyOffMode) View.VISIBLE else View.GONE
            sheet.btnSaveHoliday.text = if (isWeeklyOffMode) "Save Weekly Off Rule" else "Save Holiday"
        }

        sheet.tabSingleHoliday.setOnClickListener {
            isWeeklyOffMode = false
            updateSheetMode()
        }

        sheet.tabWeeklyOffRule.setOnClickListener {
            isWeeklyOffMode = true
            updateSheetMode()
        }

        val selectedCal = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        val dayFormat = SimpleDateFormat("EEEE", Locale.ENGLISH)

        sheet.tvSelectedHolidayDate.text =
            "${dateFormat.format(selectedCal.time)} (${dayFormat.format(selectedCal.time)})"

        sheet.cardPickHolidayDate.setOnClickListener {
            DatePickerDialog(
                this,
                R.style.HRMS_DatePickerTheme,
                { _, year, month, dayOfMonth ->
                    selectedCal.set(year, month, dayOfMonth, 0, 0, 0)
                    selectedCal.set(Calendar.MILLISECOND, 0)
                    sheet.tvSelectedHolidayDate.text =
                        "${dateFormat.format(selectedCal.time)} (${dayFormat.format(selectedCal.time)})"
                },
                selectedCal.get(Calendar.YEAR),
                selectedCal.get(Calendar.MONTH),
                selectedCal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        sheet.btnSaveHoliday.setOnClickListener {
            if (isWeeklyOffMode) {
                val checkedId = sheet.rgSaturdayRule.checkedRadioButtonId
                if (checkedId == -1) {
                    Toast.makeText(this, "Please select a weekly off rule", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val selectedRule = when (checkedId) {
                    R.id.rbSatNone -> "NONE"
                    R.id.rbSatAll -> "ALL_SAT"
                    else -> "SECOND_FOURTH"
                }
                sessionManager.setSaturdayOffRule(companyId, selectedRule)
                Toast.makeText(this, "Weekly off rule saved", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                loadHolidays()
                return@setOnClickListener
            }

            val title = sheet.etHolidayTitle.text.toString().trim()
            if (title.isEmpty()) {
                sheet.tilHolidayTitle.error = "Enter holiday title"
                return@setOnClickListener
            } else {
                sheet.tilHolidayTitle.error = null
            }

            val newHoliday = HolidayEntity(
                holidayId = "${companyId}_HOL_${System.currentTimeMillis()}",
                companyId = companyId,
                title = title,
                dateStr = dateFormat.format(selectedCal.time),
                dayOfWeek = dayFormat.format(selectedCal.time),
                holidayType = "Holiday",
                timestamp = selectedCal.timeInMillis
            )

            lifecycleScope.launch(Dispatchers.IO) {
                AdminDatabase.getInstance(this@HolidayCalendarActivity)
                    .adminDataDao()
                    .upsertHoliday(newHoliday)

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@HolidayCalendarActivity, "Holiday added", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    loadHolidays()
                }
            }
        }

        dialog.show()
    }
}