package com.techquince.payrolladmin.activity

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.techquince.payrolladmin.R
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.AdminMemberEntity
import com.techquince.payrolladmin.databinding.ActivityRolesPermissionsBinding
import com.techquince.payrolladmin.databinding.BottomSheetAssignRoleBinding
import com.techquince.payrolladmin.utils.AdminSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RolesPermissionsActivity : BaseActivity() {

    private lateinit var binding: ActivityRolesPermissionsBinding
    private lateinit var sessionManager: AdminSessionManager

    private var selectedTargetRole = "HR_ADMIN"
    private var isBindingSwitches = false
    private var companyId = ""
    private var adminTeam: MutableList<AdminMemberEntity> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRolesPermissionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        sessionManager = AdminSessionManager(this)
        companyId = sessionManager.getCompanyId()

        if (companyId.isEmpty()) {
            Toast.makeText(this, "Please create your company profile first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupListeners()
        loadPermissionsForRole(selectedTargetRole)
        loadAdminTeamFromDb()
    }

    private fun setupListeners() {
        binding.btnBackRoles.setOnClickListener { finish() }

        binding.tabRoleHr.setOnClickListener {
            selectedTargetRole = "HR_ADMIN"
            loadPermissionsForRole(selectedTargetRole)
        }

        binding.tabRoleBm.setOnClickListener {
            selectedTargetRole = "BRANCH_MANAGER"
            loadPermissionsForRole(selectedTargetRole)
        }

        binding.switchAddStaff.setOnCheckedChangeListener { _, isChecked ->
            if (!isBindingSwitches) {
                sessionManager.setRolePermission(selectedTargetRole, "add_staff", isChecked)
                Toast.makeText(this, "Permission updated", Toast.LENGTH_SHORT).show()
            }
        }

        binding.switchFaceReg.setOnCheckedChangeListener { _, isChecked ->
            if (!isBindingSwitches) {
                sessionManager.setRolePermission(selectedTargetRole, "face_reg", isChecked)
                Toast.makeText(this, "Permission updated", Toast.LENGTH_SHORT).show()
            }
        }

        binding.switchManagePayroll.setOnCheckedChangeListener { _, isChecked ->
            if (!isBindingSwitches) {
                sessionManager.setRolePermission(selectedTargetRole, "payroll", isChecked)
                Toast.makeText(this, "Permission updated", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnAssignNewAdmin.setOnClickListener {
            showAssignRoleDialog()
        }
    }

    private fun loadPermissionsForRole(role: String) {
        val activeColor = ContextCompat.getColor(this, R.color.brand_primary)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_secondary)

        binding.tabRoleHr.setBackgroundResource(
            if (role == "HR_ADMIN") R.drawable.bg_quick_action else R.drawable.bg_dashbord
        )
        binding.tabRoleHr.setTextColor(if (role == "HR_ADMIN") activeColor else inactiveColor)

        binding.tabRoleBm.setBackgroundResource(
            if (role == "BRANCH_MANAGER") R.drawable.bg_quick_action else R.drawable.bg_dashbord
        )
        binding.tabRoleBm.setTextColor(if (role == "BRANCH_MANAGER") activeColor else inactiveColor)

        val prefs = getSharedPreferences("hrms_admin_prefs", MODE_PRIVATE)
        isBindingSwitches = true
        binding.switchAddStaff.isChecked = prefs.getBoolean("perm_${role}_add_staff", role == "HR_ADMIN")
        binding.switchFaceReg.isChecked = prefs.getBoolean("perm_${role}_face_reg", true)
        binding.switchManagePayroll.isChecked = prefs.getBoolean("perm_${role}_payroll", role == "HR_ADMIN")
        isBindingSwitches = false
    }

    private fun loadAdminTeamFromDb() {
        lifecycleScope.launch(Dispatchers.IO) {
            val list = AdminDatabase.getInstance(this@RolesPermissionsActivity)
                .adminDataDao()
                .getAdminsForCompany(companyId)

            withContext(Dispatchers.Main) {
                adminTeam = list.toMutableList()
                renderAdminTeam()
            }
        }
    }

    private fun renderAdminTeam() {
        binding.containerAssignedAdmins.removeAllViews()

        if (adminTeam.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No HR Admin or Branch Manager assigned yet."
                setTextAppearance(R.style.TextAppearance_HRMS_LabelSmall)
                setPadding(0, 12, 0, 12)
            }
            binding.containerAssignedAdmins.addView(emptyTv)
            return
        }

        adminTeam.forEach { member ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_dashbord)
                setPadding(36, 30, 36, 30)
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = 24
                layoutParams = lp
            }

            val tvName = TextView(this).apply {
                text = "${member.name} (+91 ${member.mobile})"
                setTextAppearance(R.style.TextAppearance_HRMS_InfoValue)
            }

            val roleLabel = if (member.role == "HR_ADMIN") "HR Admin" else "Branch Manager"
            val tvMeta = TextView(this).apply {
                text = "$roleLabel • ${member.branchName}"
                setTextAppearance(R.style.TextAppearance_HRMS_LabelSmall)
                setPadding(0, 6, 0, 0)
            }

            card.addView(tvName)
            card.addView(tvMeta)

            card.setOnClickListener {
                val options = arrayOf(
                    "Change to HR Admin",
                    "Change to Branch Manager",
                    "Remove Admin Access"
                )
                MaterialAlertDialogBuilder(this)
                    .setTitle(member.name)
                    .setItems(options) { _, which ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            val dao = AdminDatabase.getInstance(this@RolesPermissionsActivity).adminDataDao()
                            when (which) {
                                0 -> dao.upsertAdminMember(member.copy(role = "HR_ADMIN", branchName = "All Branches"))
                                1 -> dao.upsertAdminMember(member.copy(role = "BRANCH_MANAGER"))
                                2 -> dao.deleteAdminByMobile(member.mobile)
                            }
                            withContext(Dispatchers.Main) {
                                loadAdminTeamFromDb()
                            }
                        }
                    }
                    .show()
            }

            binding.containerAssignedAdmins.addView(card)
        }
    }

    private fun showAssignRoleDialog() {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = BottomSheetAssignRoleBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        var chosenRole = "HR_ADMIN"
        var chosenBranch = "Main Branch"

        val activeColor = ContextCompat.getColor(this, R.color.brand_primary)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_secondary)

        fun updateRolePills() {
            val isHr = chosenRole == "HR_ADMIN"
            sheetBinding.pillSelectHr.setBackgroundResource(
                if (isHr) R.drawable.bg_quick_action else R.drawable.bg_dashbord
            )
            sheetBinding.pillSelectHr.setTextColor(if (isHr) activeColor else inactiveColor)

            sheetBinding.pillSelectBm.setBackgroundResource(
                if (!isHr) R.drawable.bg_quick_action else R.drawable.bg_dashbord
            )
            sheetBinding.pillSelectBm.setTextColor(if (!isHr) activeColor else inactiveColor)

            sheetBinding.layoutSelectBranch.visibility = if (isHr) View.GONE else View.VISIBLE
        }

        sheetBinding.pillSelectHr.setOnClickListener {
            chosenRole = "HR_ADMIN"
            updateRolePills()
        }

        sheetBinding.pillSelectBm.setOnClickListener {
            chosenRole = "BRANCH_MANAGER"
            updateRolePills()
        }

        sheetBinding.cardPickBranch.setOnClickListener {
            val branches = arrayOf("Main Branch", "Branch 2", "Branch 3")
            MaterialAlertDialogBuilder(this)
                .setTitle("Select Branch")
                .setItems(branches) { _, which ->
                    chosenBranch = branches[which]
                    sheetBinding.tvPickedBranch.text = chosenBranch
                }
                .show()
        }

        sheetBinding.btnConfirmAssignRole.setOnClickListener {
            val name = sheetBinding.etAssignName.text.toString().trim()
            val mobile = sheetBinding.etAssignMobile.text.toString().trim()

            if (name.isEmpty()) {
                sheetBinding.tilAssignName.error = "Enter staff name"
                return@setOnClickListener
            } else {
                sheetBinding.tilAssignName.error = null
            }

            if (mobile.length != 10) {
                sheetBinding.tilAssignMobile.error = "Enter valid 10-digit mobile"
                return@setOnClickListener
            } else {
                sheetBinding.tilAssignMobile.error = null
            }

            val finalBranch = if (chosenRole == "HR_ADMIN") "All Branches" else chosenBranch
            val newMember = AdminMemberEntity(
                mobile = mobile,
                companyId = companyId,
                name = name,
                role = chosenRole,
                branchName = finalBranch
            )

            lifecycleScope.launch(Dispatchers.IO) {
                AdminDatabase.getInstance(this@RolesPermissionsActivity)
                    .adminDataDao()
                    .upsertAdminMember(newMember)

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RolesPermissionsActivity, "$name assigned successfully", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    loadAdminTeamFromDb()
                }
            }
        }

        dialog.show()
    }
}