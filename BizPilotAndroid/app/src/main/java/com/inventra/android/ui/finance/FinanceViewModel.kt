package com.inventra.android.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.SessionPreferences
import com.inventra.android.core.UserSessionPrefs
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.entity.*
import com.inventra.android.data.repository.InventraRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val db: InventraDatabase,
    private val repository: InventraRepository,
    sessionPreferences: SessionPreferences
) : ViewModel() {

    private var currentPrefs = UserSessionPrefs()

    val expenses: StateFlow<List<ExpenseEntity>> = sessionPreferences.prefs
        .flatMapLatest { p ->
            currentPrefs = p
            db.financeDao().getExpenses(p.activeOrgId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<AccountEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.financeDao().getAccounts(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journals: StateFlow<List<JournalEntryEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.financeDao().getJournalEntries(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sales: StateFlow<List<SaleEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.saleDao().getSales(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saleItems: StateFlow<List<SaleItemEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.saleDao().observeAllSaleItems(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val employees: StateFlow<List<EmployeeEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.employeeDao().getEmployees(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun addExpense(vendor: String, category: String, amount: Double, method: String, notes: String?) {
        viewModelScope.launch {
            repository.recordExpense(
                orgId = currentPrefs.activeOrgId,
                branchId = currentPrefs.activeBranchId,
                vendorName = vendor,
                category = category,
                amount = amount,
                paymentMethod = method,
                notes = notes
            )
            _feedback.value = "Expense recorded"
        }
    }

    fun postManualJournal(description: String, debitAcc: AccountEntity, creditAcc: AccountEntity, amount: Double) {
        viewModelScope.launch {
            repository.postManualJournal(
                orgId = currentPrefs.activeOrgId,
                description = description,
                debitAccount = debitAcc,
                creditAccount = creditAcc,
                amount = amount
            )
            _feedback.value = "Journal posted"
        }
    }

    fun addEmployee(fullName: String, email: String?, phone: String?, roleCode: String, jobTitle: String, salary: Double) {
        viewModelScope.launch {
            val empNo = "EMP-${(100..999).random()}"
            db.employeeDao().insertEmployee(
                EmployeeEntity(
                    organizationId = currentPrefs.activeOrgId,
                    branchId = currentPrefs.activeBranchId,
                    employeeNumber = empNo,
                    fullName = fullName.trim(),
                    email = email?.trim()?.ifBlank { null },
                    phone = phone?.trim()?.ifBlank { null },
                    roleCode = roleCode,
                    jobTitle = jobTitle.trim().ifBlank { "Store Assistant" },
                    baseSalary = salary,
                    status = "active"
                )
            )
            _feedback.value = "Added assistant $fullName"
        }
    }

    fun toggleEmployeeStatus(emp: EmployeeEntity) {
        viewModelScope.launch {
            val next = if (emp.status == "active") "suspended" else "active"
            db.employeeDao().updateEmployee(emp.copy(status = next))
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
