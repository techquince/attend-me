package com.techquince.payrollapplication.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.techquince.payrollapplication.database.AppDatabase
import com.techquince.payrollapplication.database.AttendancePunchEntity
import com.techquince.payrollapplication.database.FaceAuditLogEntity
import com.techquince.payrollapplication.database.FaceRegistrationEntity
import com.techquince.payrollapplication.utils.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PunchResultUiState(
    val isSuccess: Boolean,
    val title: String,
    val subtitle: String,
    val punchType: String,
    val formattedTime: String
)

class FaceAttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).attendanceDao()
    private val prefManager = PreferenceManager(application)
    private val employeeId = prefManager.getEmployeeId()

    val faceRegistration: LiveData<FaceRegistrationEntity?> =
        dao.observeFaceRegistration(employeeId)

    private val _nextPunchType = MutableLiveData("IN")
    val nextPunchType: LiveData<String> = _nextPunchType

    private val _geofenceStatus = MutableLiveData<Pair<Boolean, String>>()
    val geofenceStatus: LiveData<Pair<Boolean, String>> = _geofenceStatus

    private val _punchResult = MutableLiveData<PunchResultUiState?>()
    val punchResult: LiveData<PunchResultUiState?> = _punchResult

    private var currentLat: Double = 0.0
    private var currentLng: Double = 0.0
    private var currentAccuracy: Float = 0f
    private var isInsideGeofence: Boolean = false

    init {
        determineNextPunchType()
    }

    private fun determineNextPunchType() {
        val todayKey = getTodayDateKey()
        viewModelScope.launch(Dispatchers.IO) {
            val lastPunch = dao.getLastPunchForDate(employeeId, todayKey)
            val nextType = if (lastPunch?.punchType == "IN") "OUT" else "IN"
            _nextPunchType.postValue(nextType)
        }
    }

    fun updateCurrentLocation(location: Location) {
        currentLat = location.latitude
        currentLng = location.longitude
        currentAccuracy = location.accuracy

        val officeLat = prefManager.getOfficeLat()
        val officeLng = prefManager.getOfficeLng()
        val allowedRadius = prefManager.getGeofenceRadius()

        val results = FloatArray(1)
        Location.distanceBetween(currentLat, currentLng, officeLat, officeLng, results)
        val distanceMeters = results[0]

        isInsideGeofence = distanceMeters <= allowedRadius
        val statusText = if (isInsideGeofence) {
            "Inside Office Geofence (${distanceMeters.toInt()}m away)"
        } else {
            "Outside Permitted Location (${distanceMeters.toInt()}m from ${prefManager.getBranchName()})"
        }
        _geofenceStatus.value = Pair(isInsideGeofence, statusText)
    }

    fun markGpsUnavailable() {
        isInsideGeofence = false
        _geofenceStatus.value = Pair(false, "GPS location unavailable. Enable location services")
    }

    fun recordVerifiedPunch(verificationMethod: String, allowOutsideGeofenceDemo: Boolean = false) {
        if (!isInsideGeofence && !allowOutsideGeofenceDemo) {
            logFailedAttempt("OUTSIDE_PERMITTED_LOCATION")
            _punchResult.value = PunchResultUiState(
                isSuccess = false,
                title = "Outside Permitted Location",
                subtitle = _geofenceStatus.value?.second ?: "You are outside office geofence radius.",
                punchType = _nextPunchType.value ?: "IN",
                formattedTime = getCurrentFormattedTime()
            )
            return
        }

        val punchType = _nextPunchType.value ?: "IN"
        val nowMillis = System.currentTimeMillis()
        val unixSeconds = nowMillis / 1000L
        val formattedTime = getCurrentFormattedTime(nowMillis)
        val dateKey = getTodayDateKey(nowMillis)

        val punchEntity = AttendancePunchEntity(
            eventId = UUID.randomUUID().toString(),
            employeeId = employeeId,
            dateKey = dateKey,
            punchType = punchType,
            punchTimestamp = unixSeconds,
            formattedTime = formattedTime,
            latitude = currentLat,
            longitude = currentLng,
            locationAccuracyMeters = currentAccuracy,
            isWithinGeofence = isInsideGeofence,
            verificationMethod = verificationMethod,
            syncStatus = "PENDING_SYNC",
            updatedAt = unixSeconds,
            lastSyncedAt = 0L,
            deletedAt = 0L
        )

        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPunch(punchEntity)
            val label = if (punchType == "IN") "Punch-In Recorded" else "Punch-Out Recorded"
            _punchResult.postValue(
                PunchResultUiState(
                    isSuccess = true,
                    title = label,
                    subtitle = "Verified via $verificationMethod • Saved offline (Pending Sync)",
                    punchType = punchType,
                    formattedTime = formattedTime
                )
            )
        }
    }

    fun logFailedAttempt(reason: String) {
        val unixSeconds = System.currentTimeMillis() / 1000L
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertAuditLog(
                FaceAuditLogEntity(
                    employeeId = employeeId,
                    attemptType = "PUNCH",
                    failureReason = reason,
                    createdAt = unixSeconds
                )
            )
        }
    }

    private fun getTodayDateKey(millis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    private fun getCurrentFormattedTime(millis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
    }
}