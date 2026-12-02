package com.bizpilot.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "organizations")
data class OrganizationEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val legalName: String? = null,
    val countryCode: String = "ZM",
    val baseCurrencyCode: String = "ZMW",
    val timezone: String = "Africa/Lusaka",
    val industry: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
