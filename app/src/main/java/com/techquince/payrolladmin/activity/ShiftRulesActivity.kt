package com.techquince.payrolladmin.activity

import android.app.TimePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.adapter.ShiftAdapter
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.ShiftEntity
import com.techquince.payrolladmin.databinding.ActivityShiftRulesBinding
import com.techquince.payrolladmin.databinding.BottomSheetAddShiftBinding
import com.techquince.payrolladmin.utils.AdminSessionManager
import com.techquince.payrolladmin.utils.DialogOptionItem
import com.techquince.payrolladmin.utils.HrmsDialogHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ShiftRulesActivity : BaseActivity() {

    private lateinit var binding: ActivityShiftRulesBinding
    private lateinit var sessionManager: AdminSessionManager
    private lateinit var adapter: ShiftAdapter

    private var companyId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityShiftRulesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        sessionManager = AdminSessionManager(this)
        companyId = sessionManager.getCompanyId()

        setupRecyclerView()
        setupListeners()
        loadShifts()
    }

    private fun setupRecyclerView() {
        adapter = ShiftAdapter { shift ->
            showShiftOptions(shift)
        }
        binding.rvShifts.layoutManager = LinearLayoutManager(this)
        binding.rvShifts.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBackShiftRules.setOnClickListener { finish() }

        binding.btnAddShift.setOnClickListener {
            showAddOrEditShiftSheet(existingShift = null)
        }
    }

    private fun loadShifts() {
        lifecycleScope.launch(Dispatchers.IO) {
            val list = AdminDatabase.getInstance(this@ShiftRulesActivity)
                .adminDataDao()
                .getShiftsForCompany(companyId)

            withContext(Dispatchers.Main) {
                adapter.submitList(list)
                binding.scrollShiftsContainer.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                binding.layoutEmptyShifts.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun showShiftOptions(shift: ShiftEntity) {
        val options = listOf(
            DialogOptionItem("Edit Shift"),
            DialogOptionItem("Delete Shift", isDestructive = true)
        )
        HrmsDialogHelper.showOptionsDialog(
            context = this,
            title = shift.shiftName,
            options = options
        ) { which ->
            when (which) {
                0 -> showAddOrEditShiftSheet(existingShift = shift)
                1 -> {
                    HrmsDialogHelper.showConfirmDialog(
                        context = this,
                        title = "Delete Shift?",
                        message = "Are you sure you want to delete \"${shift.shiftName}\"?",
                        confirmText = "Delete",
                        isDestructive = true
                    ) {
                        lifecycleScope.launch(Dispatchers.IO) {
                            AdminDatabase.getInstance(this@ShiftRulesActivity)
                                .adminDataDao()
                                .deleteShiftById(shift.shiftId)
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@ShiftRulesActivity, "Shift deleted", Toast.LENGTH_SHORT).show()
                                loadShifts()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun showAddOrEditShiftSheet(existingShift: ShiftEntity?) {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetAddShiftBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val isEdit = existingShift != null
        var startTimeStr = existingShift?.startTime ?: "09:30 AM"
        var endTimeStr = existingShift?.endTime ?: "06:30 PM"
        var graceMins = existingShift?.graceMinutes ?: 15

        sheet.tvShiftSheetHeading.text = if (isEdit) "Edit Office Shift" else "Add Office Shift"
        sheet.btnSaveShift.text = if (isEdit) "Update Shift" else "Save Shift"

        if (existingShift != null) {
            sheet.etShiftName.setText(existingShift.shiftName)
            sheet.etFullDayHrs.setText(existingShift.fullDayHours.toString())
            sheet.etHalfDayHrs.setText(existingShift.halfDayHours.toString())
        }

        sheet.tvShiftStartTime.text = startTimeStr
        sheet.tvShiftEndTime.text = endTimeStr
        sheet.tvShiftGrace.text = if (graceMins == 0) "No Grace (0 mins)" else "$graceMins mins"

        fun evaluateShiftButton() {
            val name = sheet.etShiftName.text.toString().trim()
            val fullHrs = sheet.etFullDayHrs.text.toString().toDoubleOrNull()
            val halfHrs = sheet.etHalfDayHrs.text.toString().toDoubleOrNull()
            val isValid = name.isNotEmpty() && fullHrs != null && halfHrs != null

            if (!isEdit) {
                sheet.btnSaveShift.isEnabled = isValid
                return
            }

            val orig = existingShift!!
            val isChanged =
                name != orig.shiftName.trim() ||
                        startTimeStr != orig.startTime ||
                        endTimeStr != orig.endTime ||
                        graceMins != orig.graceMinutes ||
                        fullHrs != orig.fullDayHours ||
                        halfHrs != orig.halfDayHours

            sheet.btnSaveShift.isEnabled = isValid && isChanged
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                evaluateShiftButton()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        sheet.etShiftName.addTextChangedListener(watcher)
        sheet.etFullDayHrs.addTextChangedListener(watcher)
        sheet.etHalfDayHrs.addTextChangedListener(watcher)

        val timeFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)

        sheet.cardShiftStartTime.setOnClickListener {
            TimePickerDialog(this, R.style.HRMS_DatePickerTheme, { _, hour, minute ->
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                }
                startTimeStr = timeFormat.format(cal.time)
                sheet.tvShiftStartTime.text = startTimeStr
                evaluateShiftButton()
            }, 9, 30, false).show()
        }

        sheet.cardShiftEndTime.setOnClickListener {
            TimePickerDialog(this, R.style.HRMS_DatePickerTheme, { _, hour, minute ->
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                }
                endTimeStr = timeFormat.format(cal.time)
                sheet.tvShiftEndTime.text = endTimeStr
                evaluateShiftButton()
            }, 18, 30, false).show()
        }

        sheet.cardShiftGrace.setOnClickListener {
            val graceOptions = listOf(
                DialogOptionItem("No Grace (0 mins)"),
                DialogOptionItem("10 mins"),
                DialogOptionItem("15 mins"),
                DialogOptionItem("30 mins")
            )
            val graceValues = listOf(0, 10, 15, 30)

            HrmsDialogHelper.showOptionsDialog(
                context = this,
                title = "Select Grace Period",
                options = graceOptions
            ) { which ->
                graceMins = graceValues[which]
                sheet.tvShiftGrace.text = graceOptions[which].label
                evaluateShiftButton()
            }
        }

        evaluateShiftButton()

        sheet.btnSaveShift.setOnClickListener {
            val name = sheet.etShiftName.text.toString().trim()
            val fullHrs = sheet.etFullDayHrs.text.toString().toDoubleOrNull() ?: 8.0
            val halfHrs = sheet.etHalfDayHrs.text.toString().toDoubleOrNull() ?: 4.5

            if (name.isEmpty()) {
                sheet.tilShiftName.error = "Enter shift name"
                return@setOnClickListener
            }

            val shiftEntity = if (existingShift != null) {
                existingShift.copy(
                    shiftName = name,
                    startTime = startTimeStr,
                    endTime = endTimeStr,
                    graceMinutes = graceMins,
                    fullDayHours = fullHrs,
                    halfDayHours = halfHrs
                )
            } else {
                ShiftEntity(
                    shiftId = "${companyId}_SHF_${System.currentTimeMillis()}",
                    companyId = companyId,
                    shiftName = name,
                    startTime = startTimeStr,
                    endTime = endTimeStr,
                    graceMinutes = graceMins,
                    fullDayHours = fullHrs,
                    halfDayHours = halfHrs
                )
            }

            lifecycleScope.launch(Dispatchers.IO) {
                AdminDatabase.getInstance(this@ShiftRulesActivity)
                    .adminDataDao()
                    .upsertShift(shiftEntity)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@ShiftRulesActivity,
                        if (isEdit) "Shift updated" else "Shift added",
                        Toast.LENGTH_SHORT
                    ).show()
                    dialog.dismiss()
                    loadShifts()
                }
            }
        }

        dialog.show()
    }
}