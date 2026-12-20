package com.techquince.payrollapplication.utils

import android.content.Context
import android.content.SharedPreferences

class PreferenceManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("HRMS_PREFS", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LANG_SELECTED = "is_language_selected"
        private const val KEY_LANG_CODE = "selected_language_code"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_EMPLOYEE_ID = "employee_id"
        private const val KEY_EMPLOYEE_NAME = "employee_name"
        private const val KEY_BRANCH_NAME = "branch_name"
        private const val KEY_OFFICE_LAT = "office_lat"
        private const val KEY_OFFICE_LNG = "office_lng"
        private const val KEY_GEOFENCE_RADIUS = "geofence_radius_meters"
    }

    fun setLanguageSelected(langCode: String) {
        prefs.edit()
            .putBoolean(KEY_LANG_SELECTED, true)
            .putString(KEY_LANG_CODE, langCode)
            .apply()
    }

    fun isLanguageSelected(): Boolean = prefs.getBoolean(KEY_LANG_SELECTED, false)

    fun getLanguageCode(): String = prefs.getString(KEY_LANG_CODE, "en") ?: "en"

    fun setLoggedIn(loggedIn: Boolean) {
        prefs.edit().putBoolean(KEY_IS_LOGGED_IN, loggedIn).apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun saveUserSession(
        employeeId: String,
        employeeName: String,
        branchName: String,
        officeLat: Double = 23.0225,
        officeLng: Double = 72.5714,
        geofenceRadiusMeters: Float = 150f
    ) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_EMPLOYEE_ID, employeeId)
            .putString(KEY_EMPLOYEE_NAME, employeeName)
            .putString(KEY_BRANCH_NAME, branchName)
            .putString(KEY_OFFICE_LAT, officeLat.toString())
            .putString(KEY_OFFICE_LNG, officeLng.toString())
            .putFloat(KEY_GEOFENCE_RADIUS, geofenceRadiusMeters)
            .apply()
    }

    fun getEmployeeId(): String = prefs.getString(KEY_EMPLOYEE_ID, "IU-0047") ?: "IU-0047"
    fun getEmployeeName(): String = prefs.getString(KEY_EMPLOYEE_NAME, "Shah Samarth") ?: "Shah Samarth"
    fun getBranchName(): String = prefs.getString(KEY_BRANCH_NAME, "Ahmedabad HQ") ?: "Vadodra HQ"
    fun getOfficeLat(): Double = prefs.getString(KEY_OFFICE_LAT, "23.0225")?.toDoubleOrNull() ?: 23.0225
    fun getOfficeLng(): Double = prefs.getString(KEY_OFFICE_LNG, "72.5714")?.toDoubleOrNull() ?: 72.5714
    fun getGeofenceRadius(): Float = prefs.getFloat(KEY_GEOFENCE_RADIUS, 150f)

    fun clearSession() {
        val langCode = getLanguageCode()
        val langSelected = isLanguageSelected()
        prefs.edit().clear()
            .putBoolean(KEY_LANG_SELECTED, langSelected)
            .putString(KEY_LANG_CODE, langCode)
            .apply()
    }
}