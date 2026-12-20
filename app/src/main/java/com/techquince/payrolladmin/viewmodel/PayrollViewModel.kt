package com.techquince.payrolladmin.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.techquince.payrolladmin.model.PayrollRecordModel
import com.techquince.payrolladmin.repository.PayrollRepository
import kotlinx.coroutines.launch

data class PayrollUiState(
    val monthYear: String = "Dec 2026",
    val branchId: String = "ALL",
    val branchName: String = "All Branches",
    val statusFilter: String = "ALL", // "ALL", "DRAFT", "PAID"
    val searchQuery: String = "",
    val records: List<PayrollRecordModel> = emptyList(),
    val totalNetPayout: Int = 0,
    val totalDeductions: Int = 0,
    val draftCount: Int = 0,
    val paidCount: Int = 0,
    val isLoading: Boolean = false
)

class PayrollViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PayrollRepository(application.applicationContext)

    private val _uiState = MutableLiveData(PayrollUiState())
    val uiState: LiveData<PayrollUiState> = _uiState

    private var allMonthRecords: List<PayrollRecordModel> = emptyList()

    fun loadPayroll(monthYear: String = _uiState.value?.monthYear ?: "Dec 2026") {
        val current = _uiState.value ?: PayrollUiState()
        _uiState.value = current.copy(monthYear = monthYear, isLoading = true)

        viewModelScope.launch {
            allMonthRecords = repository.getPayrollForMonth(monthYear)
            applyFiltersAndComputeStats()
        }
    }

    fun setBranch(branchId: String, branchName: String) {
        val current = _uiState.value ?: PayrollUiState()
        _uiState.value = current.copy(branchId = branchId, branchName = branchName)
        applyFiltersAndComputeStats()
    }

    fun setStatusFilter(status: String) {
        val current = _uiState.value ?: PayrollUiState()
        _uiState.value = current.copy(statusFilter = status)
        applyFiltersAndComputeStats()
    }

    fun setSearchQuery(query: String) {
        val current = _uiState.value ?: PayrollUiState()
        _uiState.value = current.copy(searchQuery = query)
        applyFiltersAndComputeStats()
    }

    fun saveSalaryAdjustment(
        payrollId: String,
        bonus: Int,
        deduction: Int,
        lopDays: Float,
        note: String
    ) {
        val month = _uiState.value?.monthYear ?: return
        viewModelScope.launch {
            repository.updateAdjustment(payrollId, bonus, deduction, lopDays, note)
            loadPayroll(month)
        }
    }

    fun runAndMarkPaid() {
        val current = _uiState.value ?: return
        viewModelScope.launch {
            repository.markBranchPayrollAsPaid(current.monthYear, current.branchId)
            loadPayroll(current.monthYear)
        }
    }


    private fun applyFiltersAndComputeStats() {
        val current = _uiState.value ?: PayrollUiState()

        val branchFiltered = allMonthRecords.filter {
            current.branchId == "ALL" || it.branchId == current.branchId
        }

        val totalNet = branchFiltered.filter { it.status == "DRAFT" }.sumOf { it.netPayable }
        val totalDed = branchFiltered.sumOf { it.lopDeduction + it.deductionAmount }
        val drafts = branchFiltered.count { it.status == "DRAFT" }
        val paids = branchFiltered.count { it.status == "PAID" }

        val finalFiltered = branchFiltered.filter { item ->
            val matchesStatus = current.statusFilter == "ALL" || item.status == current.statusFilter
            val matchesSearch = current.searchQuery.isEmpty() ||
                    item.empName.contains(current.searchQuery, ignoreCase = true) ||
                    item.empId.contains(current.searchQuery, ignoreCase = true)
            matchesStatus && matchesSearch
        }

        _uiState.value = current.copy(
            records = finalFiltered,
            totalNetPayout = totalNet,
            totalDeductions = totalDed,
            draftCount = drafts,
            paidCount = paids,
            isLoading = false
        )
    }

    fun reopenAsDraft(payrollId: String) {
        val month = _uiState.value?.monthYear ?: return
        viewModelScope.launch {
            repository.reopenPayrollAsDraft(payrollId)
            loadPayroll(month)
        }
    }
}