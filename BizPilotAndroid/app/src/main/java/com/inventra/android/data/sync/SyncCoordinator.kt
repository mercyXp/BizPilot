package com.inventra.android.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.inventra.android.core.NetworkMonitor
import com.inventra.android.core.SessionPreferences
import com.inventra.android.data.local.dao.CustomerDao
import com.inventra.android.data.local.dao.ProductDao
import com.inventra.android.data.local.dao.SaleDao
import com.inventra.android.data.local.dao.StockDao
import com.inventra.android.data.local.dao.StoreDao
import com.inventra.android.data.local.entity.*
import com.inventra.android.data.remote.*
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SyncState {
    data object Synced : SyncState
    data object Syncing : SyncState
    data class Pending(val count: Int) : SyncState
    data class Offline(val pendingCount: Int) : SyncState
    data class Error(val message: String, val pendingCount: Int) : SyncState
}

@Singleton
class SyncCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val supabase: SupabaseClient,
    private val storeDao: StoreDao,
    private val productDao: ProductDao,
    private val stockDao: StockDao,
    private val customerDao: CustomerDao,
    private val saleDao: SaleDao,
    private val networkMonitor: NetworkMonitor,
    private val sessionPreferences: SessionPreferences
) {
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Synced)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    fun scheduleImmediateSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("inventra_immediate_sync", ExistingWorkPolicy.REPLACE, request)
    }

    fun schedulePeriodicSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork("inventra_periodic_sync", ExistingPeriodicWorkPolicy.KEEP, request)
    }

    suspend fun pendingCount(): Int {
        return storeDao.getUnsyncedOrganizations().size +
            storeDao.getUnsyncedBranches().size +
            storeDao.getUnsyncedWarehouses().size +
            productDao.getUnsynced().size +
            stockDao.getUnsyncedBalances().size +
            stockDao.getUnsyncedMovements().size +
            customerDao.getUnsyncedCustomers().size +
            saleDao.getUnsyncedSales().size
    }

    suspend fun refreshSyncBadge() {
        val pending = pendingCount()
        val online = networkMonitor.isOnline.value
        _syncState.value = when {
            !online -> SyncState.Offline(pending)
            pending > 0 -> SyncState.Pending(pending)
            else -> SyncState.Synced
        }
    }

    suspend fun syncAll(): Result<Int> {
        val pendingBefore = pendingCount()
        if (!networkMonitor.isOnline.value) {
            _syncState.value = SyncState.Offline(pendingBefore)
            return Result.success(0)
        }
        if (!SupabaseProvider.isConfigured || supabase.auth.sessionStatus.value !is SessionStatus.Authenticated) {
            _syncState.value = if (pendingBefore > 0) SyncState.Pending(pendingBefore) else SyncState.Synced
            return Result.success(0)
        }

        _syncState.value = SyncState.Syncing
        return try {
            var syncedCount = 0

            // 1. Push Organizations
            val unsyncedOrgs = storeDao.getUnsyncedOrganizations()
            for (org in unsyncedOrgs) {
                supabase.postgrest.from("organizations").upsert(
                    OrganizationDto(
                        id = org.id,
                        name = org.name,
                        legalName = org.legalName,
                        countryCode = org.countryCode,
                        baseCurrencyCode = org.baseCurrencyCode,
                        timezone = org.timezone,
                        industry = org.industry
                    )
                )
                storeDao.markOrganizationSynced(org.id)
                syncedCount++
            }

            // 2. Push Branches & Warehouses
            for (branch in storeDao.getUnsyncedBranches()) {
                supabase.postgrest.from("branches").upsert(
                    BranchDto(
                        id = branch.id,
                        organizationId = branch.organizationId,
                        name = branch.name,
                        code = branch.code,
                        isActive = branch.isActive
                    )
                )
                storeDao.markBranchSynced(branch.id)
                syncedCount++
            }
            for (wh in storeDao.getUnsyncedWarehouses()) {
                supabase.postgrest.from("warehouses").upsert(
                    WarehouseDto(
                        id = wh.id,
                        organizationId = wh.organizationId,
                        branchId = wh.branchId,
                        name = wh.name,
                        code = wh.code,
                        isDefault = wh.isDefault,
                        isActive = wh.isActive
                    )
                )
                storeDao.markWarehouseSynced(wh.id)
                syncedCount++
            }

            // 3. Push Products
            for (product in productDao.getUnsynced()) {
                supabase.postgrest.from("products").upsert(
                    ProductDto(
                        id = product.id,
                        organizationId = product.organizationId,
                        name = product.name,
                        description = product.description,
                        sku = product.sku,
                        barcode = product.barcode,
                        category = product.category,
                        unit = product.unit,
                        trackInventory = product.trackInventory,
                        costPrice = product.costPrice,
                        sellingPrice = product.sellingPrice,
                        reorderLevel = product.reorderLevel,
                        isActive = product.isActive
                    )
                )
                productDao.markSynced(product.id)
                syncedCount++
            }

            // 4. Push Customers
            for (customer in customerDao.getUnsyncedCustomers()) {
                supabase.postgrest.from("customers").upsert(
                    CustomerDto(
                        id = customer.id,
                        organizationId = customer.organizationId,
                        name = customer.name,
                        phone = customer.phone,
                        email = customer.email,
                        address = customer.address,
                        notes = customer.notes,
                        isActive = customer.isActive
                    )
                )
                customerDao.markSynced(customer.id)
                syncedCount++
            }

            // 5. Push Stock Balances & Append-Only Stock Movements
            for (balance in stockDao.getUnsyncedBalances()) {
                supabase.postgrest.from("stock_balances").upsert(
                    StockBalanceDto(
                        id = balance.id,
                        organizationId = balance.organizationId,
                        warehouseId = balance.warehouseId,
                        productId = balance.productId,
                        quantity = balance.quantity,
                        reservedQuantity = balance.reservedQuantity,
                        averageCost = balance.averageCost
                    )
                )
                stockDao.markBalanceSynced(balance.id)
                syncedCount++
            }
            for (movement in stockDao.getUnsyncedMovements()) {
                supabase.postgrest.from("stock_movements").insert(
                    StockMovementDto(
                        id = movement.id,
                        organizationId = movement.organizationId,
                        warehouseId = movement.warehouseId,
                        productId = movement.productId,
                        quantityDelta = movement.quantityDelta,
                        movementType = movement.movementType,
                        referenceType = movement.referenceType,
                        referenceId = movement.referenceId,
                        notes = movement.notes,
                        unitCost = movement.unitCost,
                        clientId = movement.clientId
                    )
                )
                stockDao.markMovementSynced(movement.id)
                syncedCount++
            }

            // 6. Push Sales & Sale Items
            for (sale in saleDao.getUnsyncedSales()) {
                supabase.postgrest.from("sales").upsert(
                    SaleDto(
                        id = sale.id,
                        organizationId = sale.organizationId,
                        branchId = sale.branchId,
                        warehouseId = sale.warehouseId,
                        customerId = sale.customerId,
                        documentNumber = sale.documentNumber,
                        status = sale.status,
                        subtotal = sale.subtotal,
                        discountTotal = sale.discountTotal,
                        taxTotal = sale.taxTotal,
                        total = sale.total,
                        currencyCode = sale.currencyCode,
                        paymentMethod = sale.paymentMethod,
                        notes = sale.notes,
                        clientId = sale.clientId
                    )
                )
                val items = saleDao.getSaleItems(sale.id)
                if (items.isNotEmpty()) {
                    supabase.postgrest.from("sale_items").upsert(
                        items.map {
                            SaleItemDto(
                                id = it.id,
                                organizationId = it.organizationId,
                                saleId = it.saleId,
                                productId = it.productId,
                                productName = it.productName,
                                quantity = it.quantity,
                                unitPrice = it.unitPrice,
                                discountAmount = it.discountAmount,
                                lineTotal = it.lineTotal
                            )
                        }
                    )
                }
                saleDao.markSynced(sale.id)
                syncedCount++
            }

            // 7. Pull remote organizations & active store catalogue
            val remoteOrgs = supabase.postgrest.from("organizations").select().decodeList<OrganizationDto>()
            if (remoteOrgs.isNotEmpty()) {
                val mapped = remoteOrgs.map {
                    OrganizationEntity(
                        id = it.id,
                        name = it.name,
                        legalName = it.legalName,
                        countryCode = it.countryCode,
                        baseCurrencyCode = it.baseCurrencyCode,
                        timezone = it.timezone,
                        industry = it.industry ?: "Retail Store",
                        isSynced = true
                    )
                }
                storeDao.insertOrganizations(mapped)
            }

            val orgId = sessionPreferences.prefs.first().activeOrgId
            val remoteProducts = supabase.postgrest.from("products").select {
                filter { eq("organization_id", orgId) }
            }.decodeList<ProductDto>()
            if (remoteProducts.isNotEmpty()) {
                val unsyncedIds = productDao.getUnsynced().map { it.id }.toSet()
                val toSave = remoteProducts.filter { it.id !in unsyncedIds }.map {
                    ProductEntity(
                        id = it.id,
                        organizationId = it.organizationId,
                        name = it.name,
                        description = it.description,
                        sku = it.sku,
                        barcode = it.barcode,
                        category = it.category,
                        unit = it.unit,
                        trackInventory = it.trackInventory,
                        costPrice = it.costPrice,
                        sellingPrice = it.sellingPrice,
                        reorderLevel = it.reorderLevel,
                        isActive = it.isActive,
                        isSynced = true
                    )
                }
                productDao.insertAll(toSave)
            }

            sessionPreferences.updateLastSyncedAt()
            refreshSyncBadge()
            Result.success(syncedCount)
        } catch (e: Exception) {
            val remaining = pendingCount()
            _syncState.value = SyncState.Error(e.message ?: "Sync failed", remaining)
            Result.failure(e)
        }
    }
}
