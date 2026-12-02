package com.bizpilot.android.data.local.dao

import androidx.room.*
import com.bizpilot.android.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE organizationId = :orgId AND deletedAt IS NULL AND isActive = 1 ORDER BY name")
    fun getProducts(orgId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode AND organizationId = :orgId AND deletedAt IS NULL LIMIT 1")
    suspend fun getByBarcode(orgId: String, barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Query("SELECT * FROM products WHERE isSynced = 0")
    suspend fun getUnsynced(): List<ProductEntity>

    @Query("UPDATE products SET isSynced = 1, pendingAction = NULL WHERE id = :id")
    suspend fun markSynced(id: String)
}
