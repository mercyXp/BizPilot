package com.inventra.android.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.inventra.android.data.local.dao.AiDao
import com.inventra.android.data.local.dao.CustomerDao
import com.inventra.android.data.local.dao.EmployeeDao
import com.inventra.android.data.local.dao.FinanceDao
import com.inventra.android.data.local.dao.ProductDao
import com.inventra.android.data.local.dao.PurchasingDao
import com.inventra.android.data.local.dao.SaleDao
import com.inventra.android.data.local.dao.ShiftDao
import com.inventra.android.data.local.dao.StockDao
import com.inventra.android.data.local.dao.StoreDao
import com.inventra.android.data.local.entity.*

@Database(
    entities = [
        OrganizationEntity::class,
        BranchEntity::class,
        WarehouseEntity::class,
        SectionEntity::class,
        ProductEntity::class,
        StockBalanceEntity::class,
        StockMovementEntity::class,
        StockTransferEntity::class,
        StockTransferItemEntity::class,
        CustomerEntity::class,
        ShiftEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        SaleReturnEntity::class,
        SaleReturnItemEntity::class,
        SupplierEntity::class,
        PurchaseOrderEntity::class,
        PurchaseOrderItemEntity::class,
        PurchaseReturnEntity::class,
        ExpenseEntity::class,
        AccountEntity::class,
        JournalEntryEntity::class,
        JournalLineEntity::class,
        EmployeeEntity::class,
        AiMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class InventraDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao
    abstract fun productDao(): ProductDao
    abstract fun stockDao(): StockDao
    abstract fun saleDao(): SaleDao
    abstract fun customerDao(): CustomerDao
    abstract fun shiftDao(): ShiftDao
    abstract fun purchasingDao(): PurchasingDao
    abstract fun financeDao(): FinanceDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun aiDao(): AiDao
}
