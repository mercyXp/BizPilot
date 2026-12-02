package com.inventra.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val name: String,
    val description: String? = null,
    val sku: String? = null,
    val barcode: String? = null,
    val category: String? = null,
    val sectionId: String? = null,
    val unit: String = "pcs",
    val trackInventory: Boolean = true,
    val costPrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val reorderLevel: Double = 10.0,
    val taxRate: Double = 16.0,
    val isActive: Boolean = true,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val createdBy: String? = null,
    val isSynced: Boolean = false,
    val pendingAction: String? = null
)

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

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val warehouseId: String,
    val productId: String,
    val quantityDelta: Double,
    val movementType: String, // sale, purchase, adjustment, transfer_in, transfer_out, return, damage, opening_balance, count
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

@Entity(tableName = "stock_transfers")
data class StockTransferEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val documentNumber: String,
    val sourceWarehouseId: String,
    val sourceWarehouseName: String,
    val destWarehouseId: String,
    val destWarehouseName: String,
    val status: String = "received", // draft, dispatched, received
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val receivedAt: Long? = System.currentTimeMillis()
)

@Entity(tableName = "stock_transfer_items")
data class StockTransferItemEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val transferId: String,
    val productId: String,
    val productName: String,
    val quantity: Double
)
