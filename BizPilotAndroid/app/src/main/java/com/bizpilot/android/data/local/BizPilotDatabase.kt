package com.bizpilot.android.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.bizpilot.android.data.local.dao.ProductDao
import com.bizpilot.android.data.local.dao.SaleDao
import com.bizpilot.android.data.local.dao.StockDao
import com.bizpilot.android.data.local.entity.*

@Database(
    entities = [
        ProductEntity::class,
        StockBalanceEntity::class,
        StockMovementEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        OrganizationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BizPilotDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun stockDao(): StockDao
    abstract fun saleDao(): SaleDao
}
