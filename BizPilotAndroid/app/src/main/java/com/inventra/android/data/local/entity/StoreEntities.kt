package com.inventra.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "organizations")
data class OrganizationEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val legalName: String? = null,
    val countryCode: String = "ZM",
    val baseCurrencyCode: String = "ZMW",
    val timezone: String = "Africa/Lusaka",
    val industry: String = "Grocery Store",
    val subscriptionPlan: String = "Premium",
    val status: String = "Active",
    val ownerRoleLabel: String = "Store Owner",
    val isSynced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "branches")
data class BranchEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val name: String,
    val code: String? = null,
    val city: String = "Lusaka",
    val isActive: Boolean = true,
    val isSynced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "warehouses")
data class WarehouseEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val branchId: String? = null,
    val name: String,
    val code: String? = null,
    val isDefault: Boolean = false,
    val isActive: Boolean = true,
    val isSynced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sections")
data class SectionEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
