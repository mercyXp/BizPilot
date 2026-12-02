package com.inventra.android.ui.purchasing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.SessionPreferences
import com.inventra.android.core.UserSessionPrefs
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.entity.ProductEntity
import com.inventra.android.data.local.entity.PurchaseOrderEntity
import com.inventra.android.data.local.entity.PurchaseReturnEntity
import com.inventra.android.data.local.entity.SupplierEntity
import com.inventra.android.data.repository.InventraRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PurchasingViewModel @Inject constructor(
    private val db: InventraDatabase,
    private val repository: InventraRepository,
    sessionPreferences: SessionPreferences
) : ViewModel() {

    private var currentPrefs = UserSessionPrefs()

    val suppliers: StateFlow<List<SupplierEntity>> = sessionPreferences.prefs
        .flatMapLatest { p ->
            currentPrefs = p
            db.purchasingDao().getSuppliers(p.activeOrgId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchaseOrders: StateFlow<List<PurchaseOrderEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.purchasingDao().getPurchaseOrders(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchaseReturns: StateFlow<List<PurchaseReturnEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.purchasingDao().getPurchaseReturns(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.productDao().getProducts(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun addSupplier(name: String, phone: String?, email: String?, termsDays: Int) {
        viewModelScope.launch {
            val code = "SUP-${(100..999).random()}"
            db.purchasingDao().insertSupplier(
                SupplierEntity(
                    organizationId = currentPrefs.activeOrgId,
                    code = code,
                    name = name.trim(),
                    phone = phone?.trim()?.ifBlank { null },
                    email = email?.trim()?.ifBlank { null },
                    paymentTermsDays = termsDays
                )
            )
            _feedback.value = "Added supplier $name"
        }
    }

    fun createPurchaseOrder(
        supplier: SupplierEntity,
        product: ProductEntity,
        qty: Double,
        unitCost: Double,
        receiveNow: Boolean,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.createPurchaseOrder(
                orgId = currentPrefs.activeOrgId,
                supplier = supplier,
                warehouseId = currentPrefs.activeWarehouseId,
                items = listOf(Triple(product, qty, unitCost)),
                receiveImmediately = receiveNow,
                notes = notes
            )
            _feedback.value = if (receiveNow) "Stock received from ${supplier.name}" else "Created Purchase Order"
        }
    }

    fun receivePo(po: PurchaseOrderEntity) {
        viewModelScope.launch {
            repository.receivePurchaseOrder(currentPrefs.activeOrgId, po)
            _feedback.value = "Received ${po.documentNumber}"
        }
    }

    fun createPurchaseReturn(
        supplier: SupplierEntity,
        product: ProductEntity,
        qty: Double,
        unitCost: Double,
        reason: String
    ) {
        viewModelScope.launch {
            repository.recordPurchaseReturn(
                orgId = currentPrefs.activeOrgId,
                supplier = supplier,
                warehouseId = currentPrefs.activeWarehouseId,
                product = product,
                quantity = qty,
                unitCost = unitCost,
                reason = reason
            )
            _feedback.value = "Purchase return recorded"
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
