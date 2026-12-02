package com.bizpilot.android.data.local.dao

import androidx.room.*
import com.bizpilot.android.data.local.entity.StockBalanceEntity
import com.bizpilot.android.data.local.entity.StockMovementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StockDao {

    // ---- Balances ----
    @Query("SELECT * FROM stock_balances WHERE organizationId = :orgId")
    fun getBalances(orgId: String): Flow<List<StockBalanceEntity>>

    @Query("SELECT * FROM stock_balances WHERE productId = :productId AND warehouseId = :warehouseId LIMIT 1")
    suspend fun getBalance(productId: String, warehouseId: String): StockBalanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalance(balance: StockBalanceEntity)

    @Update
    suspend fun updateBalance(balance: StockBalanceEntity)

    // ---- Movements ----
    @Query("SELECT * FROM stock_movements WHERE organizationId = :orgId ORDER BY occurredAt DESC LIMIT 100")
    fun getRecentMovements(orgId: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE isSynced = 0 ORDER BY createdAt ASC")
    suspend fun getUnsyncedMovements(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: StockMovementEntity)

    @Query("UPDATE stock_movements SET isSynced = 1, syncedAt = :syncedAt WHERE id = :id")
    suspend fun markMovementSynced(id: String, syncedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun applyStockChange(
        balance: StockBalanceEntity,
        movement: StockMovementEntity
    ) {
        insertBalance(balance)
        insertMovement(movement)
    }
}
