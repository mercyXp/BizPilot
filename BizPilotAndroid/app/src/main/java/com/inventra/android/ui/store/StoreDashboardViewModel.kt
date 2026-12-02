package com.inventra.android.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.CurrencyFormatter
import com.inventra.android.core.SessionPreferences
import com.inventra.android.core.UserSessionPrefs
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.entity.BranchEntity
import com.inventra.android.data.local.entity.OrganizationEntity
import com.inventra.android.data.local.entity.ProductEntity
import com.inventra.android.data.local.entity.ShiftEntity
import com.inventra.android.data.local.entity.WarehouseEntity
import com.inventra.android.data.repository.InventraRepository
import com.inventra.android.data.sync.SyncCoordinator
import com.inventra.android.data.sync.SyncState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class LowStockProductUi(
    val product: ProductEntity,
    val onHandQty: Double
)

data class StoreDashboardUiState(
    val store: OrganizationEntity? = null,
    val branches: List<BranchEntity> = emptyList(),
    val activeBranch: BranchEntity? = null,
    val warehouses: List<WarehouseEntity> = emptyList(),
    val activeWarehouse: WarehouseEntity? = null,
    val monthRevenue: Double = 0.0,
    val monthSalesCount: Int = 0,
    val todayRevenue: Double = 0.0,
    val totalProductsCount: Int = 0,
    val lowStockItems: List<LowStockProductUi> = emptyList(),
    val openShift: ShiftEntity? = null,
    val showMonthBanner: Boolean = true,
    val isDarkMode: Boolean = false,
    val syncState: SyncState = SyncState.Synced,
    val activeMonthLabel: String = CurrencyFormatter.currentMonthYear()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StoreDashboardViewModel @Inject constructor(
    private val db: InventraDatabase,
    private val sessionPreferences: SessionPreferences,
    private val syncCoordinator: SyncCoordinator,
    private val repository: InventraRepository
) : ViewModel() {

    val prefs: StateFlow<UserSessionPrefs> = sessionPreferences.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSessionPrefs())

    val uiState: StateFlow<StoreDashboardUiState> = sessionPreferences.prefs
        .flatMapLatest { p ->
            val orgId = p.activeOrgId
            combine(
                db.storeDao().observeOrganization(orgId),
                db.storeDao().getBranches(orgId),
                db.storeDao().getWarehouses(orgId),
                db.productDao().getProducts(orgId),
                db.stockDao().getBalances(orgId),
                db.saleDao().getSales(orgId),
                db.shiftDao().observeOpenShift(orgId),
                syncCoordinator.syncState
            ) { values ->
                val org = values[0] as OrganizationEntity?
                @Suppress("UNCHECKED_CAST")
                val branches = values[1] as List<BranchEntity>
                @Suppress("UNCHECKED_CAST")
                val warehouses = values[2] as List<WarehouseEntity>
                @Suppress("UNCHECKED_CAST")
                val products = values[3] as List<ProductEntity>
                @Suppress("UNCHECKED_CAST")
                val balances = values[4] as List<com.inventra.android.data.local.entity.StockBalanceEntity>
                @Suppress("UNCHECKED_CAST")
                val sales = values[5] as List<com.inventra.android.data.local.entity.SaleEntity>
                val openShift = values[6] as ShiftEntity?
                val syncState = values[7] as SyncState

                val activeBranch = branches.firstOrNull { it.id == p.activeBranchId } ?: branches.firstOrNull()
                val activeWh = warehouses.firstOrNull { it.id == p.activeWarehouseId } ?: warehouses.firstOrNull()

                val qtyMap = balances
                    .groupBy { it.productId }
                    .mapValues { (_, list) -> list.sumOf { it.quantity } }

                val lowStock = products.mapNotNull { prod ->
                    if (!prod.trackInventory) return@mapNotNull null
                    val qty = qtyMap[prod.id] ?: 0.0
                    if (qty <= prod.reorderLevel) LowStockProductUi(prod, qty) else null
                }.sortedBy { it.onHandQty }

                val monthStart = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }.timeInMillis

                val todayStart = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }.timeInMillis

                val completed = sales.filter { it.status == "completed" }
                val monthSales = completed.filter { it.soldAt >= monthStart }
                val todaySales = completed.filter { it.soldAt >= todayStart }

                StoreDashboardUiState(
                    store = org,
                    branches = branches,
                    activeBranch = activeBranch,
                    warehouses = warehouses,
                    activeWarehouse = activeWh,
                    monthRevenue = monthSales.sumOf { it.total },
                    monthSalesCount = monthSales.size,
                    todayRevenue = todaySales.sumOf { it.total },
                    totalProductsCount = products.size,
                    lowStockItems = lowStock,
                    openShift = openShift,
                    showMonthBanner = p.dismissedMonthBannerKey != CurrencyFormatter.currentMonthKey(),
                    isDarkMode = p.isDarkMode,
                    syncState = syncState,
                    activeMonthLabel = CurrencyFormatter.currentMonthYear()
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreDashboardUiState())

    fun dismissMonthBanner() {
        viewModelScope.launch {
            sessionPreferences.dismissMonthBanner(CurrencyFormatter.currentMonthKey())
        }
    }

    fun toggleDarkMode(dark: Boolean) {
        viewModelScope.launch {
            sessionPreferences.setDarkMode(dark)
        }
    }

    fun selectBranch(branch: BranchEntity) {
        viewModelScope.launch {
            val current = uiState.value
            val matchingWh = current.warehouses.firstOrNull { it.branchId == branch.id }
                ?: current.warehouses.firstOrNull()
            sessionPreferences.setActiveStore(
                orgId = current.store?.id ?: prefs.value.activeOrgId,
                branchId = branch.id,
                warehouseId = matchingWh?.id ?: prefs.value.activeWarehouseId
            )
        }
    }

    fun quickRestock(product: ProductEntity, qtyToAdd: Double) {
        viewModelScope.launch {
            val state = uiState.value
            val orgId = state.store?.id ?: prefs.value.activeOrgId
            val whId = state.activeWarehouse?.id ?: prefs.value.activeWarehouseId
            repository.adjustStock(
                orgId = orgId,
                warehouseId = whId,
                productId = product.id,
                quantityDelta = qtyToAdd,
                movementType = "purchase",
                unitCost = product.costPrice,
                notes = "Quick restock from dashboard"
            )
        }
    }

    fun triggerSync() {
        viewModelScope.launch {
            syncCoordinator.syncAll()
        }
    }
}
