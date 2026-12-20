package com.techquince.payrolladmin.activity

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.adapter.CorrectionHistoryAdapter
import com.techquince.payrolladmin.databinding.ActivityCorrectionHistoryBinding
import com.techquince.payrolladmin.model.RegularisationRequestModel
import com.techquince.payrolladmin.utils.AdminSessionManager
import com.techquince.payrolladmin.utils.AttendanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CorrectionHistoryActivity : BaseActivity() {

    companion object {
        const val EXTRA_VIEW_MODE = "extra_view_mode"
        const val EXTRA_SELECTED_DATE = "extra_selected_date"
        const val MODE_TODAY_QUEUE = "TODAY_QUEUE"
        const val MODE_FULL_HISTORY = "FULL_HISTORY"
    }

    private lateinit var binding: ActivityCorrectionHistoryBinding
    private lateinit var sessionManager: AdminSessionManager
    private lateinit var historyAdapter: CorrectionHistoryAdapter

    private var viewMode = MODE_FULL_HISTORY
    private var targetDateStr = ""
    private var selectedTab = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCorrectionHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("DEPRECATION")
        window.statusBarColor = Color.WHITE
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        sessionManager = AdminSessionManager(this)

        viewMode = intent.getStringExtra(EXTRA_VIEW_MODE) ?: MODE_FULL_HISTORY
        targetDateStr = intent.getStringExtra(EXTRA_SELECTED_DATE)
            ?: SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())

        setupModeUI()
        setupRecyclerView()
        setupListeners()


        lifecycleScope.launch(Dispatchers.IO) {
            AttendanceRepository.initFromDatabase(this@CorrectionHistoryActivity)
            withContext(Dispatchers.Main) {
                filterHistory()
            }
        }
    }

    private fun setupModeUI() {
        if (viewMode == MODE_TODAY_QUEUE) {
            binding.tvHistoryToolbarTitle.text = "Request Regularize"
            binding.layoutHistoryTabs.visibility = View.GONE
            binding.dividerHistory.visibility = View.GONE
        } else {
            binding.tvHistoryToolbarTitle.text = "Regularisation History"
            binding.layoutHistoryTabs.visibility = View.VISIBLE
            binding.dividerHistory.visibility = View.VISIBLE
        }
    }

    private fun setupRecyclerView() {
        historyAdapter = CorrectionHistoryAdapter(
            items = emptyList(),
            currentAdminRole = sessionManager.getAdminRole(),
            onApproveClick = { req -> onActionTaken(req, true) },
            onRejectClick = { req -> onActionTaken(req, false) }
        )
        binding.rvHistoryList.apply {
            layoutManager = LinearLayoutManager(this@CorrectionHistoryActivity)
            adapter = historyAdapter
        }
    }

    private fun setupListeners() {
        binding.btnBackHistory.setOnClickListener { finish() }
        binding.tabHistAll.setOnClickListener { selectTab("ALL") }
        binding.tabHistPending.setOnClickListener { selectTab("PENDING") }
        binding.tabHistApproved.setOnClickListener { selectTab("APPROVED") }
        binding.tabHistRejected.setOnClickListener { selectTab("REJECTED") }
    }

    private fun selectTab(tab: String) {
        selectedTab = tab
        val active = ContextCompat.getColor(this, R.color.brand_primary)
        val inactive = ContextCompat.getColor(this, R.color.text_secondary)

        val tabs = mapOf(
            "ALL" to binding.tabHistAll,
            "PENDING" to binding.tabHistPending,
            "APPROVED" to binding.tabHistApproved,
            "REJECTED" to binding.tabHistRejected
        )
        tabs.forEach { (key, tv) ->
            tv.setBackgroundResource(if (key == tab) R.drawable.bg_quick_action else R.drawable.bg_dashbord)
            tv.setTextColor(if (key == tab) active else inactive)
        }
        filterHistory()
    }

    private fun onActionTaken(req: RegularisationRequestModel, approved: Boolean) {
        val roleLabel = when (sessionManager.getAdminRole()) {
            "COMPANY_OWNER" -> "Company Owner"
            "HR_ADMIN" -> "HR Admin"
            else -> "Branch Manager"
        }
        val today = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())


        AttendanceRepository.processRequest(req.requestId, approved, roleLabel, today, this)

        Toast.makeText(
            this,
            if (approved) "Request approved" else "Request rejected",
            Toast.LENGTH_SHORT
        ).show()
        filterHistory()
    }

    private fun filterHistory() {
        val role = sessionManager.getAdminRole()
        val managerBranch = sessionManager.getBranchId()

        val filtered = AttendanceRepository.correctionRequestsList.filter { req ->
            val matchesBranch = role != "BRANCH_MANAGER" || req.branchId == managerBranch

            if (viewMode == MODE_TODAY_QUEUE) {

                val isPendingOrTodayActioned =
                    req.status == "PENDING" || req.dateStr == targetDateStr
                matchesBranch && isPendingOrTodayActioned
            } else {

                val matchesStatus = selectedTab == "ALL" || req.status == selectedTab
                matchesBranch && matchesStatus
            }
        }

        historyAdapter.updateList(filtered)
        binding.tvEmptyHistory.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }
}