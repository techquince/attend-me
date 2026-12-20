package com.techquince.payrollapplication.activity

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.techquince.payrollapplication.adapter.UpcomingRosterAdapter
import com.techquince.payrollapplication.databinding.ActivityShiftScheduleBinding
import com.techquince.payrollapplication.model.ShiftScheduleUiModel
import com.techquince.payrollapplication.viewmodel.ShiftScheduleViewModel

class ShiftScheduleActivity : BaseActivity() {

    private lateinit var binding: ActivityShiftScheduleBinding
    private val viewModel: ShiftScheduleViewModel by viewModels()
    private lateinit var rosterAdapter: UpcomingRosterAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShiftScheduleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = Color.WHITE
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true


        setupRecyclerView()
        binding.btnBack.setOnClickListener { finish() }
        observeShiftState()
    }

    private fun setupRecyclerView() {
        rosterAdapter = UpcomingRosterAdapter()
        binding.rvUpcomingRoster.layoutManager = LinearLayoutManager(this)
        binding.rvUpcomingRoster.adapter = rosterAdapter
    }

    private fun observeShiftState() {
        viewModel.shiftState.observe(this) { state ->
            bindShiftData(state)
        }
    }

    private fun bindShiftData(state: ShiftScheduleUiModel) {
        binding.tvCurrentShiftName.text = state.currentShiftName
        binding.tvShiftBranchBadge.text = state.assignedBranch
        binding.tvShiftTimingRange.text = "${state.shiftStartTime} - ${state.shiftEndTime}"
        binding.tvShiftBreakTiming.text = state.breakTimings
        binding.tvShiftWeeklyOff.text = state.weeklyOff

        if (!state.shiftChangeNotice.isNullOrBlank()) {
            binding.cardShiftChangeNotice.visibility = View.VISIBLE
            binding.tvShiftChangeNotice.text = state.shiftChangeNotice
        } else {
            binding.cardShiftChangeNotice.visibility = View.GONE
        }

        rosterAdapter.submitList(state.upcomingRoster)
    }
}