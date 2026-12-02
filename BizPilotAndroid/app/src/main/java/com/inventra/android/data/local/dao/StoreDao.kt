package com.inventra.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.inventra.android.data.local.entity.BranchEntity
import com.inventra.android.data.local.entity.OrganizationEntity
import com.inventra.android.data.local.entity.SectionEntity
import com.inventra.android.data.local.entity.WarehouseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StoreDao {
    @Query("SELECT * FROM organizations ORDER BY updatedAt DESC")
    fun getOrganizations(): Flow<List<OrganizationEntity>>

    @Query("SELECT * FROM organizations WHERE id = :orgId LIMIT 1")
    fun observeOrganization(orgId: String): Flow<OrganizationEntity?>

    @Query("SELECT * FROM organizations WHERE id = :orgId LIMIT 1")
    suspend fun getOrganizationById(orgId: String): OrganizationEntity?

    @Query("SELECT COUNT(*) FROM organizations")
    suspend fun countOrganizations(): Int

    @Query("SELECT * FROM organizations WHERE isSynced = 0")
    suspend fun getUnsyncedOrganizations(): List<OrganizationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrganization(org: OrganizationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrganizations(orgs: List<OrganizationEntity>)

    @Update
    suspend fun updateOrganization(org: OrganizationEntity)

    @Query("UPDATE organizations SET isSynced = 1 WHERE id = :id")
    suspend fun markOrganizationSynced(id: String)

    // Branches
    @Query("SELECT * FROM branches WHERE organizationId = :orgId AND isActive = 1 ORDER BY createdAt ASC")
    fun getBranches(orgId: String): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches WHERE id = :branchId LIMIT 1")
    suspend fun getBranchById(branchId: String): BranchEntity?

    @Query("SELECT * FROM branches WHERE isSynced = 0")
    suspend fun getUnsyncedBranches(): List<BranchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranch(branch: BranchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranches(branches: List<BranchEntity>)

    @Query("UPDATE branches SET isSynced = 1 WHERE id = :id")
    suspend fun markBranchSynced(id: String)

    // Warehouses / Storage Centers
    @Query("SELECT * FROM warehouses WHERE organizationId = :orgId AND isActive = 1 ORDER BY isDefault DESC, name ASC")
    fun getWarehouses(orgId: String): Flow<List<WarehouseEntity>>

    @Query("SELECT * FROM warehouses WHERE organizationId = :orgId AND isActive = 1 ORDER BY isDefault DESC")
    suspend fun getWarehousesOnce(orgId: String): List<WarehouseEntity>

    @Query("SELECT * FROM warehouses WHERE isSynced = 0")
    suspend fun getUnsyncedWarehouses(): List<WarehouseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarehouse(warehouse: WarehouseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarehouses(warehouses: List<WarehouseEntity>)

    @Query("UPDATE warehouses SET isSynced = 1 WHERE id = :id")
    suspend fun markWarehouseSynced(id: String)

    // Sections
    @Query("SELECT * FROM sections WHERE organizationId = :orgId ORDER BY name ASC")
    fun getSections(orgId: String): Flow<List<SectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSection(section: SectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSections(sections: List<SectionEntity>)

    @Query("DELETE FROM sections WHERE id = :id")
    suspend fun deleteSection(id: String)
}
