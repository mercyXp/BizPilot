package com.inventra.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val code: String = "#000001",
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val tpin: String? = null,
    val address: String? = null,
    val notes: String? = null,
    val creditLimit: Double = 0.0,
    val outstandingBalance: Double = 0.0,
    val isDefault: Boolean = false,
    val isActive: Boolean = true,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val pendingAction: String? = null
)

@Entity(tableName = "shifts")
data class ShiftEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val branchId: String,
    val warehouseId: String,
    val cashierName: String,
    val status: String = "open", // open, closed
    val openingFloat: Double = 0.0,
    val cashSalesTotal: Double = 0.0,
    val cashInTotal: Double = 0.0,
    val cashOutTotal: Double = 0.0,
    val expectedCash: Double = 0.0,
    val closingCountedCash: Double? = null,
    val variance: Double? = null,
    val notes: String? = null,
    val openedAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val branchId: String? = null,
    val warehouseId: String? = null,
    val shiftId: String? = null,
    val customerId: String? = null,
    val customerName: String = "Walk-In Customer",
    val documentNumber: String? = null,
    val status: String = "completed", // draft, completed, voided, refunded
    val subtotal: Double = 0.0,
    val discountTotal: Double = 0.0,
    val taxTotal: Double = 0.0,
    val total: Double = 0.0,
    val currencyCode: String = "ZMW",
    val paymentMethod: String = "cash", // cash, mobile_money, card, bank_transfer, store_credit
    val paymentProvider: String? = null,
    val amountTendered: Double = 0.0,
    val changeGiven: Double = 0.0,
    val zraInvoiceNumber: String? = null,
    val notes: String? = null,
    val soldAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String? = null,
    val clientId: String = UUID.randomUUID().toString(),
    val isSynced: Boolean = false,
    val syncedAt: Long? = null
)

@Entity(tableName = "sale_items")
data class SaleItemEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val saleId: String,
    val productId: String,
    val productName: String,
    val quantity: Double,
    val unitPrice: Double,
    val costPrice: Double = 0.0,
    val discountAmount: Double = 0.0,
    val lineTotal: Double,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sale_returns")
data class SaleReturnEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val saleId: String,
    val saleDocumentNumber: String,
    val returnNumber: String,
    val customerName: String,
    val reason: String,
    val restock: Boolean = true,
    val totalRefund: Double,
    val refundMethod: String = "cash",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sale_return_items")
data class SaleReturnItemEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val saleReturnId: String,
    val productId: String,
    val productName: String,
    val quantity: Double,
    val refundAmount: Double
)
