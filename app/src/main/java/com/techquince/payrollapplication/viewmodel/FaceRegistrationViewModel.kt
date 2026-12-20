package com.techquince.payrollapplication.viewmodel

import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.techquince.payrollapplication.database.AppDatabase
import com.techquince.payrollapplication.database.FaceAuditLogEntity
import com.techquince.payrollapplication.database.FaceRegistrationEntity
import com.techquince.payrollapplication.utils.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

typealias ZoneSignatureMap = Map<String, String>

class FaceRegistrationViewModel(application: Application) : AndroidViewModel(application) {

    companion object {

        val REQUIRED_ZONES = listOf("STRAIGHT", "LEFT", "RIGHT", "BLINK")
        const val REQUIRED_SAMPLES = 4
    }

    private val dao = AppDatabase.getInstance(application).attendanceDao()
    private val prefManager = PreferenceManager(application)
    private val employeeId = prefManager.getEmployeeId()

    val existingRegistration: LiveData<FaceRegistrationEntity?> =
        dao.observeFaceRegistration(employeeId)

    private val _capturedZoneMap = MutableLiveData<ZoneSignatureMap>(emptyMap())
    val capturedZoneMap: LiveData<ZoneSignatureMap> = _capturedZoneMap

    private val _registrationSavedEvent = MutableLiveData<Boolean>()
    val registrationSavedEvent: LiveData<Boolean> = _registrationSavedEvent

    fun addCapturedZone(zone: String, signatureChunk: String) {
        if (zone !in REQUIRED_ZONES) return
        val currentMap = _capturedZoneMap.value.orEmpty().toMutableMap()
        if (currentMap.containsKey(zone)) return

        currentMap[zone] = signatureChunk
        _capturedZoneMap.value = currentMap

        if (currentMap.size == REQUIRED_SAMPLES) {
            val orderedSamples = REQUIRED_ZONES.mapNotNull { currentMap[it] }
            saveRegistrationToDb(orderedSamples)
        }
    }

    private fun saveRegistrationToDb(samples: List<String>) {
        val rawTemplate = samples.joinToString("|")
        val encodedTemplate = Base64.encodeToString(
            rawTemplate.toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP
        )
        val unixSeconds = System.currentTimeMillis() / 1000L

        val entity = FaceRegistrationEntity(
            employeeId = employeeId,
            encodedFaceSignature = encodedTemplate,
            sampleCount = samples.size,
            consentGiven = true,
            approvalStatus = "PENDING_APPROVAL",
            registeredAt = unixSeconds,
            updatedAt = unixSeconds,
            lastSyncedAt = 0L,
            deletedAt = 0L,
            syncStatus = "PENDING_SYNC"
        )

        viewModelScope.launch(Dispatchers.IO) {
            dao.saveFaceRegistration(entity)
            _registrationSavedEvent.postValue(true)
        }
    }

    fun logFailedAttempt(reason: String) {
        val unixSeconds = System.currentTimeMillis() / 1000L
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertAuditLog(
                FaceAuditLogEntity(
                    employeeId = employeeId,
                    attemptType = "REGISTRATION",
                    failureReason = reason,
                    createdAt = unixSeconds
                )
            )
        }
    }
}