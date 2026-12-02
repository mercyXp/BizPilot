package com.inventra.android.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrganizationDto(
    val id: String,
    val name: String,
    @SerialName("legal_name") val legalName: String? = null,
    @SerialName("country_code") val countryCode: String = "ZM",
    @SerialName("base_currency_code") val baseCurrencyCode: String = "ZMW",
    val timezone: String = "Africa/Lusaka",
    val industry: String? = null
)

@Serializable
data class BranchDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val name: String,
    val code: String? = null,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class WarehouseDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("branch_id") val branchId: String? = null,
    val name: String,
    val code: String? = null,
    @SerialName("is_default") val isDefault: Boolean = false,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class ProductDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val name: String,
    val description: String? = null,
    val sku: String? = null,
    val barcode: String? = null,
    val category: String? = null,
    val unit: String = "pcs",
    @SerialName("track_inventory") val trackInventory: Boolean = true,
    @SerialName("cost_price") val costPrice: Double = 0.0,
    @SerialName("selling_price") val sellingPrice: Double = 0.0,
    @SerialName("reorder_level") val reorderLevel: Double = 0.0,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class StockBalanceDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("warehouse_id") val warehouseId: String,
    @SerialName("product_id") val productId: String,
    val quantity: Double = 0.0,
    @SerialName("reserved_quantity") val reservedQuantity: Double = 0.0,
    @SerialName("average_cost") val averageCost: Double = 0.0
)

@Serializable
data class StockMovementDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("warehouse_id") val warehouseId: String,
    @SerialName("product_id") val productId: String,
    @SerialName("quantity_delta") val quantityDelta: Double,
    @SerialName("movement_type") val movementType: String,
    @SerialName("reference_type") val referenceType: String? = null,
    @SerialName("reference_id") val referenceId: String? = null,
    val notes: String? = null,
    @SerialName("unit_cost") val unitCost: Double? = null,
    @SerialName("client_id") val clientId: String? = null
)

@Serializable
data class CustomerDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val address: String? = null,
    val notes: String? = null,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class SaleDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("branch_id") val branchId: String? = null,
    @SerialName("warehouse_id") val warehouseId: String? = null,
    @SerialName("customer_id") val customerId: String? = null,
    @SerialName("document_number") val documentNumber: String? = null,
    val status: String = "completed",
    val subtotal: Double = 0.0,
    @SerialName("discount_total") val discountTotal: Double = 0.0,
    @SerialName("tax_total") val taxTotal: Double = 0.0,
    val total: Double = 0.0,
    @SerialName("currency_code") val currencyCode: String = "ZMW",
    @SerialName("payment_method") val paymentMethod: String? = null,
    val notes: String? = null,
    @SerialName("client_id") val clientId: String? = null
)

@Serializable
data class SaleItemDto(
    val id: String,
    @SerialName("organization_id") val organizationId: String,
    @SerialName("sale_id") val saleId: String,
    @SerialName("product_id") val productId: String,
    @SerialName("product_name") val productName: String,
    val quantity: Double,
    @SerialName("unit_price") val unitPrice: Double,
    @SerialName("discount_amount") val discountAmount: Double = 0.0,
    @SerialName("line_total") val lineTotal: Double
)
