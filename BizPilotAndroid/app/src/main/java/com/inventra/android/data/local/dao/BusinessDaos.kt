package com.inventra.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.inventra.android.data.local.entity.AccountEntity
import com.inventra.android.data.local.entity.AiMessageEntity
import com.inventra.android.data.local.entity.EmployeeEntity
import com.inventra.android.data.local.entity.ExpenseEntity
import com.inventra.android.data.local.entity.JournalEntryEntity
import com.inventra.android.data.local.entity.JournalLineEntity
import com.inventra.android.data.local.entity.PurchaseOrderEntity
import com.inventra.android.data.local.entity.PurchaseOrderItemEntity
import com.inventra.android.data.local.entity.PurchaseReturnEntity
import com.inventra.android.data.local.entity.SupplierEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PurchasingDao {
    @Query("SELECT * FROM suppliers WHERE organizationId = :orgId AND isActive = 1 ORDER BY name ASC")
    fun getSuppliers(orgId: String): Flow<List<SupplierEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuppliers(suppliers: List<SupplierEntity>)

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Query("SELECT * FROM purchase_orders WHERE organizationId = :orgId ORDER BY orderedAt DESC")
    fun getPurchaseOrders(orgId: String): Flow<List<PurchaseOrderEntity>>

    @Query("SELECT * FROM purchase_order_items WHERE purchaseOrderId = :poId")
    suspend fun getPurchaseOrderItems(poId: String): List<PurchaseOrderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseOrder(po: PurchaseOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseOrderItems(items: List<PurchaseOrderItemEntity>)

    @Transaction
    suspend fun insertPoWithItems(po: PurchaseOrderEntity, items: List<PurchaseOrderItemEntity>) {
        insertPurchaseOrder(po)
        insertPurchaseOrderItems(items)
    }

    @Update
    suspend fun updatePurchaseOrder(po: PurchaseOrderEntity)

    @Query("SELECT * FROM purchase_returns WHERE organizationId = :orgId ORDER BY createdAt DESC")
    fun getPurchaseReturns(orgId: String): Flow<List<PurchaseReturnEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseReturn(ret: PurchaseReturnEntity)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM expenses WHERE organizationId = :orgId ORDER BY incurredOn DESC")
    fun getExpenses(orgId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE organizationId = :orgId AND incurredOn >= :fromMillis AND incurredOn <= :toMillis")
    suspend fun getExpensesInRange(orgId: String, fromMillis: Long, toMillis: Long): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Query("SELECT * FROM accounts WHERE organizationId = :orgId ORDER BY code ASC")
    fun getAccounts(orgId: String): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE organizationId = :orgId AND code = :code LIMIT 1")
    suspend fun getAccountByCode(orgId: String, code: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Query("SELECT * FROM journal_entries WHERE organizationId = :orgId ORDER BY postedAt DESC")
    fun getJournalEntries(orgId: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_lines WHERE journalEntryId = :entryId")
    suspend fun getJournalLines(entryId: String): List<JournalLineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntry(entry: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalLines(lines: List<JournalLineEntity>)

    @Transaction
    suspend fun insertJournalWithLines(entry: JournalEntryEntity, lines: List<JournalLineEntity>) {
        insertJournalEntry(entry)
        insertJournalLines(lines)
    }
}

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees WHERE organizationId = :orgId ORDER BY createdAt ASC")
    fun getEmployees(orgId: String): Flow<List<EmployeeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployee(employee: EmployeeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployees(employees: List<EmployeeEntity>)

    @Update
    suspend fun updateEmployee(employee: EmployeeEntity)
}

@Dao
interface AiDao {
    @Query("SELECT * FROM ai_messages WHERE organizationId = :orgId ORDER BY createdAt ASC")
    fun getMessages(orgId: String): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: AiMessageEntity)

    @Query("DELETE FROM ai_messages WHERE organizationId = :orgId")
    suspend fun clearMessages(orgId: String)
}
