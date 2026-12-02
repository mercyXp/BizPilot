package com.bizpilot.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "stock_balances")
data class StockBalanceEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val warehouseId: String,
    val productId: String,
    val quantity: Double = 0.0,
    val reservedQuantity: Double = 0.0,
    val averageCost: Double = 0.0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true
)
