package com.techquince.payrolladmin.viewmodel

import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.techquince.payrolladmin.database.AdminDatabase
import com.techquince.payrolladmin.database.FaceAuditLogEntity
import com.techquince.payrolladmin.database.FaceRegistrationEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

typealias ZoneSignatureMap = Map<String, String>

class FaceRegistrationViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        val REQUIRED_ZONES = listOf("STRAIGHT", "LEFT", "RIGHT", "BLINK")
        const val REQUIRED_SAMPLES = 4
    }

    private val dao = AdminDatabase.getInstance(application).faceDao()
    var targetEmployeeId: String = ""

    private val _capturedZoneMap = MutableLiveData<ZoneSignatureMap>(emptyMap())
    val capturedZoneMap: LiveData<ZoneSignatureMap> = _capturedZoneMap

    private val _registrationSavedEvent = MutableLiveData<String?>()
    val registrationSavedEvent: LiveData<String?> = _registrationSavedEvent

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
        val empKey = targetEmployeeId.ifEmpty { "TEMP_EMP" }

        val entity = FaceRegistrationEntity(
            employeeId = empKey,
            encodedFaceSignature = encodedTemplate,
            sampleCount = samples.size,
            consentGiven = true,
            approvalStatus = "APPROVED",
            registeredAt = unixSeconds,
            updatedAt = unixSeconds,
            lastSyncedAt = 0L,
            deletedAt = 0L,
            syncStatus = "PENDING_SYNC"
        )

        viewModelScope.launch(Dispatchers.IO) {
            dao.saveFaceRegistration(entity)
            _registrationSavedEvent.postValue(encodedTemplate)
        }
    }

    fun logFailedAttempt(reason: String) {
        val unixSeconds = System.currentTimeMillis() / 1000L
        val empKey = targetEmployeeId.ifEmpty { "TEMP_EMP" }
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertAuditLog(
                FaceAuditLogEntity(
                    employeeId = empKey,
                    attemptType = "ADMIN_REGISTRATION",
                    failureReason = reason,
                    createdAt = unixSeconds
                )
            )
        }
    }
}