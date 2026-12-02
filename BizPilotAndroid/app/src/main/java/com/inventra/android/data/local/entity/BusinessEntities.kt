package com.inventra.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val code: String,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val paymentTermsDays: Int = 30,
    val balanceOwed: Double = 0.0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "purchase_orders")
data class PurchaseOrderEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val supplierId: String,
    val supplierName: String,
    val warehouseId: String,
    val documentNumber: String,
    val status: String = "ordered", // draft, ordered, received, cancelled
    val totalAmount: Double = 0.0,
    val notes: String? = null,
    val orderedAt: Long = System.currentTimeMillis(),
    val receivedAt: Long? = null
)

@Entity(tableName = "purchase_order_items")
data class PurchaseOrderItemEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val purchaseOrderId: String,
    val productId: String,
    val productName: String,
    val quantity: Double,
    val unitCost: Double,
    val lineTotal: Double
)

@Entity(tableName = "purchase_returns")
data class PurchaseReturnEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val purchaseOrderId: String? = null,
    val supplierId: String,
    val supplierName: String,
    val documentNumber: String,
    val reason: String,
    val totalAmount: Double,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val branchId: String? = null,
    val documentNumber: String,
    val vendorName: String,
    val category: String,
    val amount: Double,
    val taxAmount: Double = 0.0,
    val paymentMethod: String = "cash",
    val status: String = "approved", // approved, pending
    val notes: String? = null,
    val incurredOn: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val code: String,
    val name: String,
    val type: String, // asset, liability, equity, revenue, expense
    val balance: Double = 0.0
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val entryNumber: String,
    val sourceType: String, // sale, purchase, expense, manual, return
    val description: String,
    val totalAmount: Double,
    val postedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "journal_lines")
data class JournalLineEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val journalEntryId: String,
    val accountId: String,
    val accountName: String,
    val debit: Double = 0.0,
    val credit: Double = 0.0
)

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val branchId: String? = null,
    val employeeNumber: String,
    val fullName: String,
    val email: String? = null,
    val phone: String? = null,
    val roleCode: String = "cashier", // owner, manager, cashier, stock, accountant
    val jobTitle: String = "Store Assistant",
    val baseSalary: Double = 0.0,
    val status: String = "active", // active, invited, suspended
    val hiredOn: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val role: String, // user, assistant
    val content: String,
    val insightTitle: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
