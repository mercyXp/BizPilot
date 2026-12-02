package com.bizpilot.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val branchId: String? = null,
    val warehouseId: String? = null,
    val customerId: String? = null,
    val documentNumber: String? = null,
    val status: String = "completed",
    val subtotal: Double = 0.0,
    val discountTotal: Double = 0.0,
    val taxTotal: Double = 0.0,
    val total: Double = 0.0,
    val currencyCode: String = "ZMW",
    val paymentMethod: String? = null,
    val notes: String? = null,
    val soldAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String? = null,
    val clientId: String = UUID.randomUUID().toString(),
    val isSynced: Boolean = false,
    val syncedAt: Long? = null
)
