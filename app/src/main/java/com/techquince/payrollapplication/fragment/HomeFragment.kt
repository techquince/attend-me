package com.techquince.payrollapplication.fragment

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.activity.NotificationsActivity
import com.techquince.payrollapplication.activity.PayslipListActivity
import com.techquince.payrollapplication.databinding.FragmentHomeBinding
import com.techquince.payrollapplication.utils.NotificationStore
import com.techquince.payrollapplication.viewmodel.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()
    private var isPunchedIn = false
    private var punchInMillis: Long = 0L

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            updateLiveClock()
            clockHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        updateLiveClock()
        observeDashboardData()
        setupClickListeners()
    }

    override fun onResume() {
        super.onResume()
        clockHandler.post(clockRunnable)
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockRunnable)
    }

    private fun observeDashboardData() {
        viewModel.monthlySummary.observe(viewLifecycleOwner) { summary ->
            binding.tvSummaryMonthLabel.text = summary.monthLabel
            binding.pbAttendanceCircle.progress = summary.attendancePercent
            binding.tvAttendancePercent.text = "${summary.attendancePercent}%"
            binding.tvMonthlyWorkedHours.text = summary.workedHoursText
            binding.tvMonthlyWorkingDays.text = summary.workingDaysText

            binding.tvPresentCount.text = String.format(Locale.getDefault(), "%02d", summary.presentCount)
            binding.tvAbsentCount.text = String.format(Locale.getDefault(), "%02d", summary.absentCount)
            binding.tvLateCount.text = String.format(Locale.getDefault(), "%02d", summary.lateCount)
            binding.tvOvertimeCount.text = String.format(Locale.getDefault(), "%02dh", summary.overtimeHours)
        }

        viewModel.todayPunchState.observe(viewLifecycleOwner) { state ->
            isPunchedIn = state.isPunchedIn
            punchInMillis = state.punchInMillis

            binding.tvPunchInTime.text = state.punchInTime
            binding.tvPunchOutTime.text = state.punchOutTime
            binding.tvPunchStatus.text = state.statusLabel
            binding.btnPunchAction.text = if (state.isPunchedIn) {
                getString(R.string.btn_punch_out)
            } else {
                getString(R.string.btn_punch_in)
            }

            if (!state.isPunchedIn) {
                binding.tvTotalHours.text = state.workedHoursText
            }
        }

        NotificationStore.notificationList.observe(viewLifecycleOwner) { list ->
            val unreadCount = list.count { !it.isRead }
            if (unreadCount > 0) {
                binding.tvNotificationBadge.visibility = View.VISIBLE
                binding.tvNotificationBadge.text = if (unreadCount > 99) "99+" else unreadCount.toString()
            } else {
                binding.tvNotificationBadge.visibility = View.GONE
            }
        }
    }

    private fun updateLiveClock() {
        val now = Date()
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault())
        binding.tvLiveTime.text = timeFmt.format(now)
        binding.tvLiveDate.text = dateFmt.format(now)

        if (isPunchedIn && punchInMillis > 0L) {
            val diffMillis = (System.currentTimeMillis() - punchInMillis).coerceAtLeast(0L)
            val totalMinutes = (diffMillis / (1000 * 60)).toInt()
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            binding.tvTotalHours.text = String.format(Locale.getDefault(), "%02dh %02dm", hours, minutes)
        }
    }

    private fun setupClickListeners() {
        binding.btnPunchAction.setOnClickListener {
            viewModel.toggleDummyPunch()
            val msg = if (isPunchedIn) "Punched In Successfully" else "Punched Out Successfully"
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
        }

        binding.boxApplyLeave.setOnClickListener {
            switchBottomTab(R.id.leavesFragment)
        }

        binding.boxRegularise.setOnClickListener {
            switchBottomTab(R.id.attendanceFragment)
        }

        binding.boxPayslip.setOnClickListener {
            startActivity(Intent(requireContext(), PayslipListActivity::class.java))
        }

//        binding.boxHolidays.setOnClickListener {
//            startActivity(Intent(requireContext(), HolidaysActivity::class.java))
//        }

        binding.flNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
    }

    private fun switchBottomTab(tabId: Int) {
        val bottomNav = requireActivity().findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(
            R.id.bottomNavigation
        )
        bottomNav?.selectedItemId = tabId
    }

    override fun onDestroyView() {
        super.onDestroyView()
        clockHandler.removeCallbacks(clockRunnable)
        _binding = null
    }
}