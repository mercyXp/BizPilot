package com.inventra.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.inventra.android.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE organizationId = :orgId AND deletedAt IS NULL AND isActive = 1 ORDER BY name ASC")
    fun getProducts(orgId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE organizationId = :orgId AND deletedAt IS NULL AND isActive = 1 ORDER BY name ASC")
    suspend fun getProductsOnce(orgId: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE (barcode = :code OR sku = :code) AND organizationId = :orgId AND deletedAt IS NULL LIMIT 1")
    suspend fun getByBarcodeOrSku(orgId: String, code: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Query("SELECT * FROM products WHERE isSynced = 0")
    suspend fun getUnsynced(): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products WHERE organizationId = :orgId AND isSynced = 0")
    fun observeUnsyncedCount(orgId: String): Flow<Int>

    @Query("UPDATE products SET isSynced = 1, pendingAction = NULL WHERE id = :id")
    suspend fun markSynced(id: String)
}
