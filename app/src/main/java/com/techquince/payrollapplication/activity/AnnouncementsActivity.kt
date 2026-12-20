package com.techquince.payrollapplication.activity

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.techquince.payrollapplication.adapter.AnnouncementAdapter
import com.techquince.payrollapplication.databinding.ActivityAnnouncementsBinding
import com.techquince.payrollapplication.model.AnnouncementModel
import com.techquince.payrollapplication.utils.AppCustomDialog

class AnnouncementsActivity : BaseActivity() {

    private lateinit var binding: ActivityAnnouncementsBinding
    private lateinit var adapter: AnnouncementAdapter

    private val announcements = mutableListOf(
        AnnouncementModel(
            id = "ANN-01",
            title = "November Payroll Cutoff & Regularisation Reminder",
            category = "Payroll",
            dateText = "26 Nov 2026",
            summary = "Submit all missed punch and leave requests before 28th Nov 6:00 PM.",
            fullMessage = "Dear Team,\n\nPlease ensure all pending attendance regularisation and leave requests for November 2026 are submitted and approved by your reporting manager before 28th November, 6:00 PM for timely salary processing.",
            isRead = false
        ),
        AnnouncementModel(
            id = "ANN-02",
            title = "Christmas Holiday & Year-End Office Schedule",
            category = "Holiday",
            dateText = "22 Nov 2026",
            summary = "Vadodara HQ & regional branches will remain closed on 25th Dec 2026.",
            fullMessage = "All offices will remain closed on Friday, 25th December 2026 on account of Christmas. Regular shift operations will resume on Monday, 28th December 2026.",
            isRead = false
        ),
        AnnouncementModel(
            id = "ANN-03",
            title = "Shift Attendance & Grace Period Guidelines",
            category = "General",
            dateText = "15 Nov 2026",
            summary = "Please punch in within your assigned shift window and verify GPS location.",
            fullMessage = "Employees are requested to mark their daily punch-in and punch-out on time within the permitted branch location. For any missed punch, submit an attendance regularisation request within 48 hours.",
            isRead = true
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAnnouncementsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.rvAnnouncements.layoutManager = LinearLayoutManager(this)

        adapter = AnnouncementAdapter(announcements) { item, pos ->
            if (!item.isRead) {
                item.isRead = true
                adapter.notifyItemChanged(pos)
            }
            AppCustomDialog.show(
                context = this,
                title = item.title,
                message = "${item.category} • ${item.dateText}\n\n${item.fullMessage}",
                positiveText = "OK"
            )
        }
        binding.rvAnnouncements.adapter = adapter
    }
}