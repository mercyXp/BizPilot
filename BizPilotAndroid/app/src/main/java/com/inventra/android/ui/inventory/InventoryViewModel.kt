package com.inventra.android.ui.inventory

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
class InventoryViewModel @Inject constructor(
    private val db: InventraDatabase,
    private val repository: InventraRepository,
    sessionPreferences: SessionPreferences
) : ViewModel() {

    private var currentPrefs = UserSessionPrefs()

    val products: StateFlow<List<ProductEntity>> = sessionPreferences.prefs
        .flatMapLatest { p ->
            currentPrefs = p
            db.productDao().getProducts(p.activeOrgId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val balances: StateFlow<List<StockBalanceEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.stockDao().getBalances(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movements: StateFlow<List<StockMovementEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.stockDao().getRecentMovements(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val warehouses: StateFlow<List<WarehouseEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.storeDao().getWarehouses(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transfers: StateFlow<List<StockTransferEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.stockDao().getTransfers(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sections: StateFlow<List<SectionEntity>> = sessionPreferences.prefs
        .flatMapLatest { p -> db.storeDao().getSections(p.activeOrgId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun addProduct(
        name: String,
        sku: String,
        barcode: String,
        category: String,
        sectionId: String?,
        unit: String,
        costPrice: Double,
        sellingPrice: Double,
        reorderLevel: Double,
        initialStock: Double
    ) {
        viewModelScope.launch {
            val whId = warehouses.value.firstOrNull { it.id == currentPrefs.activeWarehouseId }?.id
                ?: warehouses.value.firstOrNull()?.id
                ?: currentPrefs.activeWarehouseId
            repository.addProductWithInitialStock(
                orgId = currentPrefs.activeOrgId,
                warehouseId = whId,
                name = name,
                sku = sku,
                barcode = barcode,
                category = category,
                sectionId = sectionId,
                unit = unit,
                costPrice = costPrice,
                sellingPrice = sellingPrice,
                reorderLevel = reorderLevel,
                initialStock = initialStock
            )
            _feedback.value = "Saved $name"
        }
    }

    fun adjustStock(
        warehouseId: String,
        product: ProductEntity,
        delta: Double,
        movementType: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.adjustStock(
                orgId = currentPrefs.activeOrgId,
                warehouseId = warehouseId,
                productId = product.id,
                quantityDelta = delta,
                movementType = movementType,
                unitCost = product.costPrice,
                notes = notes
            )
            _feedback.value = "Updated stock for ${product.name}"
        }
    }

    fun transferStock(
        source: WarehouseEntity,
        dest: WarehouseEntity,
        product: ProductEntity,
        quantity: Double,
        notes: String
    ) {
        viewModelScope.launch {
            repository.transferStock(
                orgId = currentPrefs.activeOrgId,
                sourceWarehouse = source,
                destWarehouse = dest,
                product = product,
                quantity = quantity,
                notes = notes
            )
            _feedback.value = "Transferred ${quantity.toInt()} ${product.unit} to ${dest.name}"
        }
    }

    fun addStorageCenter(name: String, code: String) {
        viewModelScope.launch {
            db.storeDao().insertWarehouse(
                WarehouseEntity(
                    organizationId = currentPrefs.activeOrgId,
                    branchId = currentPrefs.activeBranchId,
                    name = name.trim(),
                    code = code.trim().ifBlank { null },
                    isDefault = warehouses.value.isEmpty(),
                    isSynced = false
                )
            )
            _feedback.value = "Added storage center $name"
        }
    }

    fun addSection(name: String, description: String) {
        viewModelScope.launch {
            db.storeDao().insertSection(
                SectionEntity(
                    organizationId = currentPrefs.activeOrgId,
                    name = name.trim(),
                    description = description.trim()
                )
            )
            _feedback.value = "Added section $name"
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
