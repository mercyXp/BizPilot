package com.inventra.android.ui.store

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class StoreNavSection(val title: String) {
    DASHBOARD("Store Dashboard"),
    SALES("Sales & POS"),
    PURCHASES("Purchases"),
    INVENTORY("Inventory"),
    FINANCE("Expenses & Accounting"),
    TEAM("Store Assistants"),
    ANALYTICS("Reports & AI"),
    COMPLIANCE("Compliance & Settings")
}

enum class StoreModuleRoute(
    val label: String,
    val icon: ImageVector,
    val section: StoreNavSection
) {
    HOME("Home", Icons.Default.Home, StoreNavSection.DASHBOARD),

    POS("Point of Sale", Icons.Default.PointOfSale, StoreNavSection.SALES),
    SALES("Sales", Icons.Default.Payments, StoreNavSection.SALES),
    SALE_RETURNS("Sale Returns", Icons.Default.AssignmentReturn, StoreNavSection.SALES),
    CUSTOMERS("Customers", Icons.Default.Group, StoreNavSection.SALES),
    SHIFTS("Shifts", Icons.Default.Schedule, StoreNavSection.SALES),

    PURCHASES("Purchases", Icons.Default.ReceiptLong, StoreNavSection.PURCHASES),
    PURCHASE_RETURNS("Purchase Returns", Icons.Default.Undo, StoreNavSection.PURCHASES),
    SUPPLIERS("Suppliers", Icons.Default.LocalShipping, StoreNavSection.PURCHASES),

    PRODUCTS("Products", Icons.Default.Inventory2, StoreNavSection.INVENTORY),
    STOCK_LEVELS("Stock Levels", Icons.Default.Inventory, StoreNavSection.INVENTORY),
    STOCK_TRANSFER("Stock Transfer", Icons.Default.SwapHoriz, StoreNavSection.INVENTORY),
    STORAGE_CENTERS("Storage Centers", Icons.Default.Warehouse, StoreNavSection.INVENTORY),
    STORAGE_TRANSFERS("Storage Center Transfers", Icons.Default.CompareArrows, StoreNavSection.INVENTORY),
    SECTIONS("Sections", Icons.Default.Category, StoreNavSection.INVENTORY),

    EXPENSES("Expense Tracker", Icons.Default.AccountBalanceWallet, StoreNavSection.FINANCE),
    ACCOUNTING("Accounting", Icons.Default.AccountBalance, StoreNavSection.FINANCE),

    ASSISTANTS("Store Assistants", Icons.Default.Badge, StoreNavSection.TEAM),

    REPORTS("Reports", Icons.Default.Insights, StoreNavSection.ANALYTICS),
    AI_ASSISTANT("Inventra AI", Icons.Default.AutoAwesome, StoreNavSection.ANALYTICS),

    ZRA_INVOICE("ZRA Smart Invoice", Icons.Default.VerifiedUser, StoreNavSection.COMPLIANCE),
    INTEGRATIONS("Integrations", Icons.Default.Extension, StoreNavSection.COMPLIANCE),
    SETTINGS("Settings", Icons.Default.Settings, StoreNavSection.COMPLIANCE)
}
