package com.bizpilot.android.data.local.entity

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
    val unit: String = "pcs",
    val trackInventory: Boolean = true,
    val costPrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val reorderLevel: Double = 0.0,
    val isActive: Boolean = true,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val createdBy: String? = null,
    // Offline sync fields
    val isSynced: Boolean = false,
    val pendingAction: String? = null // "create", "update", "delete"
)
