package com.techquince.payrolladmin.utils

import android.content.Context

class AdminSessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("hrms_admin_prefs", Context.MODE_PRIVATE)

    fun isLanguageSelected(): Boolean = prefs.getBoolean("is_lang_selected", false)

    fun setLanguageSelected(langCode: String) {
        prefs.edit()
            .putBoolean("is_lang_selected", true)
            .putString("selected_lang", langCode)
            .apply()
    }

    fun getSelectedLanguage(): String = prefs.getString("selected_lang", "en") ?: "en"

    fun saveAdminSession(
        token: String,
        mobile: String,
        role: String,
        name: String,
        companyId: String,
        branchId: String = "ALL",
        branchName: String = "All Branches"
    ) {
        prefs.edit()
            .putString("auth_token", token)
            .putString("admin_mobile", mobile)
            .putString("admin_role", role)
            .putString("admin_name", name)
            .putString("company_id", companyId)
            .putString("branch_id", branchId)
            .putString("branch_name", branchName)
            .apply()
    }

    fun getAdminRole(): String = prefs.getString("admin_role", "COMPANY_OWNER") ?: "COMPANY_OWNER"

    fun getAdminName(): String = prefs.getString("admin_name", "") ?: ""

    fun getAdminMobile(): String = prefs.getString("admin_mobile", "") ?: ""

    // Empty string until Owner creates a company
    fun getCompanyId(): String = prefs.getString("company_id", "") ?: ""

    fun hasActiveCompany(): Boolean = getCompanyId().isNotEmpty()

    fun getBranchId(): String = prefs.getString("branch_id", "ALL") ?: "ALL"

    fun getBranchName(): String = prefs.getString("branch_name", "All Branches") ?: "All Branches"


    fun canAddStaff(): Boolean {
        val role = getAdminRole()
        if (role == "COMPANY_OWNER") return true
        return prefs.getBoolean("perm_${role}_add_staff", role == "HR_ADMIN")
    }

    fun canRegisterFace(): Boolean {
        val role = getAdminRole()
        if (role == "COMPANY_OWNER") return true
        return prefs.getBoolean("perm_${role}_face_reg", true)
    }

    fun canManagePayroll(): Boolean {
        val role = getAdminRole()
        if (role == "COMPANY_OWNER") return true
        return prefs.getBoolean("perm_${role}_payroll", role == "HR_ADMIN")
    }

    fun setRolePermission(targetRole: String, key: String, allowed: Boolean) {
        prefs.edit().putBoolean("perm_${targetRole}_$key", allowed).apply()
    }

    fun isLoggedIn(): Boolean = !prefs.getString("auth_token", null).isNullOrEmpty()


    fun logout() {
        prefs.edit()
            .remove("auth_token")
            .remove("admin_mobile")
            .remove("admin_role")
            .remove("admin_name")
            .remove("branch_id")
            .remove("branch_name")
            .apply()
    }

    fun isCompanySetupDone(): Boolean = prefs.getBoolean("is_company_setup_done", false)

    fun setCompanySetupDone(done: Boolean) {
        prefs.edit().putBoolean("is_company_setup_done", done).apply()
    }

    fun setActiveCompany(companyId: String, companyName: String) {
        prefs.edit()
            .putString("company_id", companyId)
            .putString("active_company_name", companyName)
            .apply()
    }

    fun getActiveCompanyName(): String =
        prefs.getString("active_company_name", "") ?: ""

    fun getSaturdayOffRule(companyId: String): String =
        prefs.getString("sat_rule_$companyId", "UNSET") ?: "UNSET"

    fun setSaturdayOffRule(companyId: String, rule: String) {
        prefs.edit().putString("sat_rule_$companyId", rule).apply()
    }

    // --- ATTENDANCE & PUNCH-IN POLICY ---
    fun getLateMarkRule(companyId: String): String =
        prefs.getString("late_rule_$companyId", "WARNING_ONLY") ?: "WARNING_ONLY"

    fun setLateMarkRule(companyId: String, rule: String) {
        prefs.edit().putString("late_rule_$companyId", rule).apply()
    }

    fun isSelfieRequired(companyId: String): Boolean =
        prefs.getBoolean("req_selfie_$companyId", true)

    fun setSelfieRequired(companyId: String, required: Boolean) {
        prefs.edit().putBoolean("req_selfie_$companyId", required).apply()
    }

    fun isGpsFenceRequired(companyId: String): Boolean =
        prefs.getBoolean("req_gps_$companyId", true)

    fun setGpsFenceRequired(companyId: String, required: Boolean) {
        prefs.edit().putBoolean("req_gps_$companyId", required).apply()
    }

    fun isOvertimeEnabled(companyId: String): Boolean =
        prefs.getBoolean("enable_ot_$companyId", false)

    fun setOvertimeEnabled(companyId: String, enabled: Boolean) {
        prefs.edit().putBoolean("enable_ot_$companyId", enabled).apply()
    }
}