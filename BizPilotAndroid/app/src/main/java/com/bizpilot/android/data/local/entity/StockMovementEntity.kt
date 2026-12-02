package com.bizpilot.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val warehouseId: String,
    val productId: String,
    val quantityDelta: Double,
    val movementType: String, // sale, purchase, adjustment, etc.
    val referenceType: String? = null,
    val referenceId: String? = null,
    val notes: String? = null,
    val unitCost: Double? = null,
    val occurredAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String? = null,
    val clientId: String = UUID.randomUUID().toString(),
    val isSynced: Boolean = false,
    val syncedAt: Long? = null
)
