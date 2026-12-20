package com.techquince.payrollapplication.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.techquince.payrollapplication.MainActivity
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.adapter.NotificationAdapter
import com.techquince.payrollapplication.databinding.ActivityNotificationsBinding
import com.techquince.payrollapplication.model.NotificationModel
import com.techquince.payrollapplication.utils.AppCustomDialog
import com.techquince.payrollapplication.utils.NotificationStore
import com.techquince.payrollapplication.utils.ShiftReminderReceiver

class NotificationsActivity : BaseActivity() {

    private lateinit var binding: ActivityNotificationsBinding

    // 1. Android 13+ Notification Permission launcher
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                ShiftReminderReceiver.triggerInFiveSeconds(this)
                Toast.makeText(
                    this,
                    "App close kar de! 5 second mein notification aayega",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Notification permission allow karein",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.rvNotifications.layoutManager = LinearLayoutManager(this)
        binding.btnBack.setOnClickListener { finish() }

        binding.main.setOnLongClickListener {
            triggerDemoNotificationWithPermission()
            true
        }

        NotificationStore.notificationList.observe(this) { list ->
            renderList(list)
        }
    }

    private fun triggerDemoNotificationWithPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!isGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        ShiftReminderReceiver.triggerInFiveSeconds(this)
        Toast.makeText(
            this,
            "App close kar de! 5 second mein notification aayega",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun renderList(items: List<NotificationModel>) {
        if (items.isEmpty()) {
            binding.rvNotifications.visibility = View.GONE
            binding.llEmptyNotifications.visibility = View.VISIBLE
        } else {
            binding.rvNotifications.visibility = View.VISIBLE
            binding.llEmptyNotifications.visibility = View.GONE
            binding.rvNotifications.adapter = NotificationAdapter(items) { clicked ->
                handleNotificationClick(clicked)
            }
        }
    }

    private fun handleNotificationClick(item: NotificationModel) {
        if (!item.isRead) {
            NotificationStore.markAsRead(item.id)
        }

        when (item.category) {
            "LEAVES" -> openMainTab(R.id.leavesFragment)
            "ATTENDANCE" -> {
                if (item.title.contains("Shift", ignoreCase = true)) {
                    startActivity(Intent(this, ShiftScheduleActivity::class.java))
                } else {
                    openMainTab(R.id.attendanceFragment)
                }
            }
            else -> {
                AppCustomDialog.show(
                    context = this,
                    title = item.title,
                    message = item.message,
                    positiveText = "OK",
                    negativeText = "Close",
                    onPositiveClick = {}
                )
            }
        }
    }

    private fun openMainTab(destinationId: Int) {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_TAB, destinationId)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }
}