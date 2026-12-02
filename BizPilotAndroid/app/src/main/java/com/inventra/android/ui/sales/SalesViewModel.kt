package com.inventra.android.ui.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.SessionPreferences
import com.inventra.android.core.UserSessionPrefs
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.entity.CustomerEntity
import com.inventra.android.data.local.entity.SaleEntity
import com.inventra.android.data.local.entity.SaleItemEntity
import com.inventra.android.data.local.entity.SaleReturnEntity
import com.inventra.android.data.local.entity.ShiftEntity
import com.inventra.android.data.repository.InventraRepository
import com.inventra.android.data.sync.SyncCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SalesOperationsViewModel @Inject constructor(
    private val db: InventraDatabase,
    private val repository: InventraRepository,
    private val sessionPreferences: SessionPreferences,
    private val syncCoordinator: SyncCoordinator
) : ViewModel() {

    private var currentPrefs = UserSessionPrefs()

    val sales: StateFlow<List<SaleEntity>> = sessionPreferences.prefs
        .flatMapLatest { p ->
            currentPrefs = p
            db.saleDao().getSales(p.activeOrgId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saleReturns: StateFlow<List<SaleReturnEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.saleDao().getSaleReturns(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.customerDao().getCustomers(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shifts: StateFlow<List<ShiftEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.shiftDao().getShifts(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openShift: StateFlow<ShiftEntity?> = sessionPreferences.prefs
        .flatMapLatest { p -> db.shiftDao().observeOpenShift(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _selectedSaleItems = MutableStateFlow<List<SaleItemEntity>>(emptyList())
    val selectedSaleItems: StateFlow<List<SaleItemEntity>> = _selectedSaleItems.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun loadSaleItems(saleId: String) {
        viewModelScope.launch {
            _selectedSaleItems.value = db.saleDao().getSaleItems(saleId)
        }
    }

    fun refreshSync() {
        viewModelScope.launch {
            syncCoordinator.syncAll()
            _feedback.value = "Refreshed & synced"
        }
    }

    fun openShift(openingFloat: Double) {
        viewModelScope.launch {
            repository.openShift(
                orgId = currentPrefs.activeOrgId,
                branchId = currentPrefs.activeBranchId,
                warehouseId = currentPrefs.activeWarehouseId,
                cashierName = currentPrefs.userName,
                openingFloat = openingFloat
            )
            _feedback.value = "Shift opened"
        }
    }

    fun recordCashMovement(shift: ShiftEntity, isIn: Boolean, amount: Double, note: String) {
        viewModelScope.launch {
            repository.recordShiftCashMovement(shift, isIn, amount, note)
            _feedback.value = if (isIn) "Recorded Cash In" else "Recorded Cash Out"
        }
    }

    fun closeShift(shift: ShiftEntity, countedCash: Double, notes: String?) {
        viewModelScope.launch {
            repository.closeShift(shift, countedCash, notes)
            _feedback.value = "Shift closed"
        }
    }

    fun addCustomer(
        name: String,
        phone: String?,
        email: String?,
        tpin: String?,
        address: String?,
        creditLimit: Double
    ) {
        viewModelScope.launch {
            repository.addCustomer(
                orgId = currentPrefs.activeOrgId,
                name = name,
                phone = phone,
                email = email,
                tpin = tpin,
                address = address,
                creditLimit = creditLimit
            )
            _feedback.value = "Customer added"
        }
    }

    fun recordCustomerPayment(customer: CustomerEntity, amount: Double) {
        viewModelScope.launch {
            repository.recordCustomerPayment(customer, amount)
            _feedback.value = "Payment recorded"
        }
    }

    fun processReturn(
        sale: SaleEntity,
        itemsToReturn: List<Pair<SaleItemEntity, Double>>,
        reason: String,
        restock: Boolean,
        refundMethod: String
    ) {
        viewModelScope.launch {
            repository.processSaleReturn(
                orgId = currentPrefs.activeOrgId,
                warehouseId = currentPrefs.activeWarehouseId,
                sale = sale,
                selectedItems = itemsToReturn,
                reason = reason,
                restock = restock,
                refundMethod = refundMethod
            )
            _feedback.value = "Sale return processed"
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
