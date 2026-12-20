package com.techquince.payrolladmin.activity

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.adapter.AnnouncementAdapter
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.AnnouncementEntity
import com.techquince.payrolladmin.databinding.ActivityAnnouncementsBinding
import com.techquince.payrolladmin.databinding.BottomSheetAddAnnouncementBinding
import com.techquince.payrolladmin.utils.AdminSessionManager
import com.techquince.payrolladmin.utils.DialogOptionItem
import com.techquince.payrolladmin.utils.HrmsDialogHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnnouncementsActivity : BaseActivity() {

    private lateinit var binding: ActivityAnnouncementsBinding
    private lateinit var sessionManager: AdminSessionManager
    private lateinit var adapter: AnnouncementAdapter

    private var companyId = ""
    private var role = "COMPANY_OWNER"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAnnouncementsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        sessionManager = AdminSessionManager(this)
        companyId = sessionManager.getCompanyId()
        role = sessionManager.getAdminRole()

        setupRecyclerView()
        setupListeners()
        loadAnnouncements()
    }

    private fun setupRecyclerView() {
        adapter = AnnouncementAdapter { announcement ->
            showAnnouncementOptions(announcement)
        }
        binding.rvAnnouncements.layoutManager = LinearLayoutManager(this)
        binding.rvAnnouncements.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBackAnnouncements.setOnClickListener { finish() }

        binding.btnPostAnnouncement.setOnClickListener {
            showPostAnnouncementSheet(existingItem = null)
        }
    }

    private fun loadAnnouncements() {
        lifecycleScope.launch(Dispatchers.IO) {
            val list = AdminDatabase.getInstance(this@AnnouncementsActivity)
                .adminDataDao()
                .getAnnouncementsForCompany(companyId)

            withContext(Dispatchers.Main) {
                adapter.submitList(list)
                binding.rvAnnouncements.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                binding.layoutEmptyAnnouncements.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun showAnnouncementOptions(item: AnnouncementEntity) {
        val canManage = (role == "COMPANY_OWNER" || role == "HR_ADMIN")
        if (!canManage) {
            HrmsDialogHelper.showInfoDialog(
                context = this,
                title = item.title,
                message = item.message,
                badgeText = "${item.category} • ${item.targetBranch}"
            )
            return
        }

        val options = listOf(
            DialogOptionItem("View Full Notice"),
            DialogOptionItem("Edit Announcement"),
            DialogOptionItem("Delete Announcement", isDestructive = true)
        )

        HrmsDialogHelper.showOptionsDialog(
            context = this,
            title = item.title,
            options = options
        ) { which ->
            when (which) {
                0 -> {
                    HrmsDialogHelper.showInfoDialog(
                        context = this,
                        title = item.title,
                        message = item.message,
                        badgeText = "${item.category} • ${item.targetBranch}"
                    )
                }
                1 -> {
                    showPostAnnouncementSheet(existingItem = item)
                }
                2 -> {
                    HrmsDialogHelper.showConfirmDialog(
                        context = this,
                        title = "Delete Announcement?",
                        message = "Are you sure you want to remove \"${item.title}\"? This cannot be undone.",
                        confirmText = "Delete",
                        isDestructive = true
                    ) {
                        lifecycleScope.launch(Dispatchers.IO) {
                            AdminDatabase.getInstance(this@AnnouncementsActivity)
                                .adminDataDao()
                                .deleteAnnouncementById(item.announcementId)
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@AnnouncementsActivity, "Announcement deleted", Toast.LENGTH_SHORT).show()
                                loadAnnouncements()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun showPostAnnouncementSheet(existingItem: AnnouncementEntity? = null) {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetAddAnnouncementBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val isEditMode = existingItem != null
        var selectedCategory = existingItem?.category ?: "GENERAL"
        var targetBranch = existingItem?.targetBranch ?: if (role == "BRANCH_MANAGER") {
            sessionManager.getBranchName()
        } else {
            "All Branches"
        }

        // Uses PrimaryButtonStyle's selector drawable automatically
        fun setButtonEnabled(enabled: Boolean) {
            sheet.btnPublishAnnouncement.isEnabled = enabled
        }

        fun evaluateButtonState() {
            val currentTitle = sheet.etAnnTitle.text.toString().trim()
            val currentMessage = sheet.etAnnMessage.text.toString().trim()

            if (!isEditMode) {
                setButtonEnabled(currentTitle.isNotEmpty() && currentMessage.isNotEmpty())
                return
            }

            val orig = existingItem!!
            val hasValidInputs = currentTitle.isNotEmpty() && currentMessage.isNotEmpty()
            val isModified =
                currentTitle != orig.title.trim() ||
                        currentMessage != orig.message.trim() ||
                        selectedCategory != orig.category ||
                        targetBranch != orig.targetBranch

            setButtonEnabled(hasValidInputs && isModified)
        }

        // Edit Mode vs Create Mode UI
        sheet.tvSheetAnnHeading.text = if (isEditMode) "Edit Announcement" else "Post Announcement"
        sheet.btnPublishAnnouncement.text = if (isEditMode) "Update Announcement" else "Publish Announcement"

        if (existingItem != null) {
            sheet.etAnnTitle.setText(existingItem.title)
            sheet.etAnnMessage.setText(existingItem.message)
        }

        sheet.tvAnnTargetBranch.text = targetBranch
        sheet.tvChangeAnnBranch.visibility = if (role == "BRANCH_MANAGER") View.GONE else View.VISIBLE

        val activeColor = ContextCompat.getColor(this, R.color.brand_primary)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_secondary)

        val categoryPills = listOf(
            sheet.pillCatGeneral to "GENERAL",
            sheet.pillCatUrgent to "URGENT",
            sheet.pillCatPolicy to "POLICY",
            sheet.pillCatEvent to "EVENT"
        )

        fun updateCategoryPills(selectedCode: String) {
            selectedCategory = selectedCode
            categoryPills.forEach { (pill, code) ->
                val isSelected = code == selectedCode
                pill.setBackgroundResource(
                    if (isSelected) R.drawable.bg_quick_action else R.drawable.bg_dashbord
                )
                pill.setTextColor(if (isSelected) activeColor else inactiveColor)
            }
            evaluateButtonState()
        }

        updateCategoryPills(selectedCategory)

        categoryPills.forEach { (pill, code) ->
            pill.setOnClickListener { updateCategoryPills(code) }
        }

        val textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                evaluateButtonState()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        sheet.etAnnTitle.addTextChangedListener(textWatcher)
        sheet.etAnnMessage.addTextChangedListener(textWatcher)

        sheet.cardAnnTargetBranch.setOnClickListener {
            if (role == "BRANCH_MANAGER") return@setOnClickListener
            val branchOptions = listOf(
                DialogOptionItem("All Branches"),
                DialogOptionItem("Main Branch"),
                DialogOptionItem("Branch 2")
            )
            HrmsDialogHelper.showOptionsDialog(
                context = this,
                title = "Select Target Audience",
                options = branchOptions
            ) { which ->
                targetBranch = branchOptions[which].label
                sheet.tvAnnTargetBranch.text = targetBranch
                evaluateButtonState()
            }
        }

        evaluateButtonState()

        sheet.btnPublishAnnouncement.setOnClickListener {
            val title = sheet.etAnnTitle.text.toString().trim()
            val message = sheet.etAnnMessage.text.toString().trim()

            if (title.isEmpty()) {
                sheet.tilAnnTitle.error = "Enter announcement title"
                return@setOnClickListener
            } else {
                sheet.tilAnnTitle.error = null
            }

            if (message.isEmpty()) {
                sheet.tilAnnMessage.error = "Enter notice message"
                return@setOnClickListener
            } else {
                sheet.tilAnnMessage.error = null
            }

            val now = System.currentTimeMillis()
            val announcementToSave = if (existingItem != null) {
                existingItem.copy(
                    title = title,
                    message = message,
                    category = selectedCategory,
                    targetBranch = targetBranch,
                    ispinned = false,
                    updatedAt = now
                )
            } else {
                AnnouncementEntity(
                    announcementId = "${companyId}_ANN_$now",
                    companyId = companyId,
                    title = title,
                    message = message,
                    category = selectedCategory,
                    targetBranch = targetBranch,
                    postedByName = sessionManager.getAdminName().ifEmpty { "Admin" },
                    postedByRole = role,
                    ispinned = false,
                    createdat = now,
                    updatedAt = 0L
                )
            }

            lifecycleScope.launch(Dispatchers.IO) {
                AdminDatabase.getInstance(this@AnnouncementsActivity)
                    .adminDataDao()
                    .upsertAnnouncement(announcementToSave)

                withContext(Dispatchers.Main) {
                    val toastMsg = if (isEditMode) "Announcement updated" else "Announcement published"
                    Toast.makeText(this@AnnouncementsActivity, toastMsg, Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    loadAnnouncements()
                }
            }
        }

        dialog.show()
    }
}