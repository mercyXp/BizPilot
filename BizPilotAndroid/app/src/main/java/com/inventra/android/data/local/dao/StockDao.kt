package com.inventra.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.inventra.android.data.local.entity.StockBalanceEntity
import com.inventra.android.data.local.entity.StockMovementEntity
import com.inventra.android.data.local.entity.StockTransferEntity
import com.inventra.android.data.local.entity.StockTransferItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StockDao {
    @Query("SELECT * FROM stock_balances WHERE organizationId = :orgId")
    fun getBalances(orgId: String): Flow<List<StockBalanceEntity>>

    @Query("SELECT * FROM stock_balances WHERE organizationId = :orgId")
    suspend fun getBalancesOnce(orgId: String): List<StockBalanceEntity>

    @Query("SELECT * FROM stock_balances WHERE productId = :productId AND warehouseId = :warehouseId LIMIT 1")
    suspend fun getBalance(productId: String, warehouseId: String): StockBalanceEntity?

    @Query("SELECT * FROM stock_balances WHERE isSynced = 0")
    suspend fun getUnsyncedBalances(): List<StockBalanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalance(balance: StockBalanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalances(balances: List<StockBalanceEntity>)

    @Update
    suspend fun updateBalance(balance: StockBalanceEntity)

    @Query("UPDATE stock_balances SET isSynced = 1 WHERE id = :id")
    suspend fun markBalanceSynced(id: String)

    // Append-only movements
    @Query("SELECT * FROM stock_movements WHERE organizationId = :orgId ORDER BY occurredAt DESC LIMIT 200")
    fun getRecentMovements(orgId: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE isSynced = 0 ORDER BY createdAt ASC")
    suspend fun getUnsyncedMovements(): List<StockMovementEntity>

    @Query("SELECT COUNT(*) FROM stock_movements WHERE organizationId = :orgId AND isSynced = 0")
    fun observeUnsyncedMovementsCount(orgId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: StockMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovements(movements: List<StockMovementEntity>)

    @Query("UPDATE stock_movements SET isSynced = 1, syncedAt = :syncedAt WHERE id = :id")
    suspend fun markMovementSynced(id: String, syncedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun applyStockChange(balance: StockBalanceEntity, movement: StockMovementEntity) {
        insertBalance(balance)
        insertMovement(movement)
    }

    // Stock Transfers
    @Query("SELECT * FROM stock_transfers WHERE organizationId = :orgId ORDER BY createdAt DESC")
    fun getTransfers(orgId: String): Flow<List<StockTransferEntity>>

    @Query("SELECT * FROM stock_transfer_items WHERE transferId = :transferId")
    suspend fun getTransferItems(transferId: String): List<StockTransferItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransfer(transfer: StockTransferEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransferItems(items: List<StockTransferItemEntity>)
}
