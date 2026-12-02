package com.inventra.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.inventra.android.data.local.entity.CustomerEntity
import com.inventra.android.data.local.entity.SaleEntity
import com.inventra.android.data.local.entity.SaleItemEntity
import com.inventra.android.data.local.entity.SaleReturnEntity
import com.inventra.android.data.local.entity.SaleReturnItemEntity
import com.inventra.android.data.local.entity.ShiftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales WHERE organizationId = :orgId ORDER BY soldAt DESC")
    fun getSales(orgId: String): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE organizationId = :orgId AND soldAt >= :fromMillis AND soldAt <= :toMillis ORDER BY soldAt DESC")
    suspend fun getSalesInRange(orgId: String, fromMillis: Long, toMillis: Long): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getSaleById(id: String): SaleEntity?

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getSaleItems(saleId: String): List<SaleItemEntity>

    @Query("SELECT * FROM sale_items WHERE organizationId = :orgId")
    fun observeAllSaleItems(orgId: String): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sales WHERE isSynced = 0 ORDER BY createdAt ASC")
    suspend fun getUnsyncedSales(): List<SaleEntity>

    @Query("SELECT COUNT(*) FROM sales WHERE organizationId = :orgId AND isSynced = 0")
    fun observeUnsyncedSalesCount(orgId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(sales: List<SaleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Query("UPDATE sales SET status = :status WHERE id = :saleId")
    suspend fun updateSaleStatus(saleId: String, status: String)

    @Query("UPDATE sales SET isSynced = 1, syncedAt = :syncedAt WHERE id = :id")
    suspend fun markSynced(id: String, syncedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun insertSaleWithItems(sale: SaleEntity, items: List<SaleItemEntity>) {
        insertSale(sale)
        insertSaleItems(items)
    }

    // Sale Returns
    @Query("SELECT * FROM sale_returns WHERE organizationId = :orgId ORDER BY createdAt DESC")
    fun getSaleReturns(orgId: String): Flow<List<SaleReturnEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleReturn(saleReturn: SaleReturnEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleReturnItems(items: List<SaleReturnItemEntity>)

    @Transaction
    suspend fun insertSaleReturnWithItems(
        saleReturn: SaleReturnEntity,
        items: List<SaleReturnItemEntity>
    ) {
        insertSaleReturn(saleReturn)
        insertSaleReturnItems(items)
    }
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE organizationId = :orgId AND deletedAt IS NULL AND isActive = 1 ORDER BY isDefault DESC, name ASC")
    fun getCustomers(orgId: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE isSynced = 0")
    suspend fun getUnsyncedCustomers(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<CustomerEntity>)

    @Update
    suspend fun update(customer: CustomerEntity)

    @Query("UPDATE customers SET isSynced = 1, pendingAction = NULL WHERE id = :id")
    suspend fun markSynced(id: String)
}

@Dao
interface ShiftDao {
    @Query("SELECT * FROM shifts WHERE organizationId = :orgId ORDER BY openedAt DESC")
    fun getShifts(orgId: String): Flow<List<ShiftEntity>>

    @Query("SELECT * FROM shifts WHERE organizationId = :orgId AND status = 'open' ORDER BY openedAt DESC LIMIT 1")
    fun observeOpenShift(orgId: String): Flow<ShiftEntity?>

    @Query("SELECT * FROM shifts WHERE organizationId = :orgId AND status = 'open' ORDER BY openedAt DESC LIMIT 1")
    suspend fun getOpenShift(orgId: String): ShiftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShift(shift: ShiftEntity)

    @Update
    suspend fun updateShift(shift: ShiftEntity)
}
