package com.inventra.android.data.seed

import androidx.room.withTransaction
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.entity.*
import com.inventra.android.data.repository.InventraRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DemoDataSeeder @Inject constructor(
    private val db: InventraDatabase
) {
    suspend fun ensureSeededIfEmpty() {
        if (db.storeDao().countOrganizations() > 0) return

        val now = System.currentTimeMillis()
        val orgId = "org-moses-store"
        val branchId = "branch-chamboli"
        val mainWhId = "wh-main-shop"
        val backWhId = "wh-backroom"

        val org1 = OrganizationEntity(
            id = orgId,
            name = "Moses's Store",
            legalName = "Moses Retail Zambia Ltd",
            industry = "Grocery Store",
            subscriptionPlan = "Premium",
            status = "Active",
            ownerRoleLabel = "Store Owner",
            isSynced = true,
            updatedAt = now
        )
        val org2 = OrganizationEntity(
            id = "org-zenzi-pharmacy",
            name = "Zenzi Wellness Pharmacy",
            legalName = "Zenzi Health Ltd",
            industry = "Pharmacy",
            subscriptionPlan = "Enterprise",
            status = "Active",
            ownerRoleLabel = "Store Owner",
            isSynced = true,
            updatedAt = now - TimeUnit.HOURS.toMillis(4)
        )

        val branches = listOf(
            BranchEntity(id = branchId, organizationId = orgId, name = "Chamboli", code = "CHM", city = "Kitwe", isSynced = true),
            BranchEntity(id = "branch-lusaka", organizationId = orgId, name = "Lusaka Central", code = "LSK", city = "Lusaka", isSynced = true),
            BranchEntity(id = "branch-zenzi-main", organizationId = org2.id, name = "Cairo Road", code = "CAI", city = "Lusaka", isSynced = true)
        )

        val warehouses = listOf(
            WarehouseEntity(id = mainWhId, organizationId = orgId, branchId = branchId, name = "Main Shop Floor", code = "SHP-01", isDefault = true, isSynced = true),
            WarehouseEntity(id = backWhId, organizationId = orgId, branchId = branchId, name = "Chamboli Backroom", code = "BCK-02", isDefault = false, isSynced = true),
            WarehouseEntity(id = "wh-zenzi-1", organizationId = org2.id, branchId = "branch-zenzi-main", name = "Dispensary Store", code = "DSP-01", isDefault = true, isSynced = true)
        )

        val sections = listOf(
            SectionEntity(id = "sec-bakery", organizationId = orgId, name = "Bakery", description = "Fresh bread, buns and pastries"),
            SectionEntity(id = "sec-household", organizationId = orgId, name = "Household & Cleaning", description = "Detergents, pest control and soaps"),
            SectionEntity(id = "sec-groceries", organizationId = orgId, name = "Groceries", description = "Staples, mealie meal, oil and sugar"),
            SectionEntity(id = "sec-beverages", organizationId = orgId, name = "Beverages", description = "Water, juice and soft drinks")
        )

        val products = listOf(
            ProductEntity(id = "prod-bread", organizationId = orgId, name = "Bread", sku = "BAK-001", barcode = "6001001001", category = "Bakery", sectionId = "sec-bakery", unit = "pcs", costPrice = 12.50, sellingPrice = 17.00, reorderLevel = 15.0, isSynced = true),
            ProductEntity(id = "prod-boom", organizationId = orgId, name = "Boom detergent Paste", sku = "CLN-001", barcode = "6001001002", category = "Cleaning", sectionId = "sec-household", unit = "pcs", costPrice = 14.00, sellingPrice = 20.00, reorderLevel = 10.0, isSynced = true),
            ProductEntity(id = "prod-peaceful", organizationId = orgId, name = "Peaceful Sleep", sku = "CLN-002", barcode = "6001001003", category = "Household", sectionId = "sec-household", unit = "pcs", costPrice = 32.00, sellingPrice = 45.00, reorderLevel = 10.0, isSynced = true),
            ProductEntity(id = "prod-mealie", organizationId = orgId, name = "Breakfast Mealie Meal 25kg", sku = "GRC-001", barcode = "6001001004", category = "Groceries", sectionId = "sec-groceries", unit = "bags", costPrice = 240.00, sellingPrice = 285.00, reorderLevel = 12.0, isSynced = true),
            ProductEntity(id = "prod-oil", organizationId = orgId, name = "Cooking Oil 2L", sku = "GRC-002", barcode = "6001001005", category = "Groceries", sectionId = "sec-groceries", unit = "bottles", costPrice = 76.00, sellingPrice = 95.00, reorderLevel = 8.0, isSynced = true),
            ProductEntity(id = "prod-sugar", organizationId = orgId, name = "Zambia Sugar 2kg", sku = "GRC-003", barcode = "6001001006", category = "Groceries", sectionId = "sec-groceries", unit = "packs", costPrice = 44.00, sellingPrice = 56.00, reorderLevel = 10.0, isSynced = true),
            ProductEntity(id = "prod-water", organizationId = orgId, name = "Manzi Still Water 750ml", sku = "BEV-001", barcode = "6001001007", category = "Beverages", sectionId = "sec-beverages", unit = "bottles", costPrice = 4.50, sellingPrice = 8.00, reorderLevel = 24.0, isSynced = true),
            ProductEntity(id = "prod-maheu", organizationId = orgId, name = "Shake-It Maheu 500ml", sku = "BEV-002", barcode = "6001001008", category = "Beverages", sectionId = "sec-beverages", unit = "pcs", costPrice = 8.00, sellingPrice = 12.00, reorderLevel = 20.0, isSynced = true),
            ProductEntity(id = "prod-salt", organizationId = orgId, name = "Table Salt 500g", sku = "GRC-004", barcode = "6001001009", category = "Groceries", sectionId = "sec-groceries", unit = "packs", costPrice = 6.00, sellingPrice = 10.00, reorderLevel = 12.0, isSynced = true),
            ProductEntity(id = "prod-rice", organizationId = orgId, name = "Basmati Rice 5kg", sku = "GRC-005", barcode = "6001001010", category = "Groceries", sectionId = "sec-groceries", unit = "bags", costPrice = 115.00, sellingPrice = 145.00, reorderLevel = 10.0, isSynced = true),
            ProductEntity(id = "prod-zenzi-1", organizationId = org2.id, name = "Paracetamol 500mg Box", sku = "PHM-001", barcode = "6009001001", category = "OTC", unit = "boxes", costPrice = 18.00, sellingPrice = 28.00, reorderLevel = 15.0, isSynced = true),
            ProductEntity(id = "prod-zenzi-2", organizationId = org2.id, name = "Vitamin C Effervescent", sku = "PHM-002", barcode = "6009001002", category = "Supplements", unit = "tubes", costPrice = 42.00, sellingPrice = 65.00, reorderLevel = 8.0, isSynced = true)
        )

        val balances = listOf(
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-bread", quantity = 32.0, averageCost = 12.50),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-boom", quantity = 1.0, averageCost = 14.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-peaceful", quantity = 4.0, averageCost = 32.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-mealie", quantity = 10.0, averageCost = 240.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-oil", quantity = 6.0, averageCost = 76.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-sugar", quantity = 24.0, averageCost = 44.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-water", quantity = 48.0, averageCost = 4.50),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-maheu", quantity = 7.0, averageCost = 8.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-salt", quantity = 18.0, averageCost = 6.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = mainWhId, productId = "prod-rice", quantity = 14.0, averageCost = 115.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = backWhId, productId = "prod-mealie", quantity = 20.0, averageCost = 240.00),
            StockBalanceEntity(organizationId = orgId, warehouseId = backWhId, productId = "prod-sugar", quantity = 30.0, averageCost = 44.00),
            StockBalanceEntity(organizationId = org2.id, warehouseId = "wh-zenzi-1", productId = "prod-zenzi-1", quantity = 45.0, averageCost = 18.00),
            StockBalanceEntity(organizationId = org2.id, warehouseId = "wh-zenzi-1", productId = "prod-zenzi-2", quantity = 6.0, averageCost = 42.00)
        )

        val customers = listOf(
            CustomerEntity(id = "cust-walkin", organizationId = orgId, code = "#000363", name = "Walk-In Customer", isDefault = true, isSynced = true),
            CustomerEntity(id = "cust-mutale", organizationId = orgId, code = "#000364", name = "Mutale Banda", phone = "+260 977 451200", email = "mutale@example.zm", tpin = "1004521988", address = "Chamboli Plot 44, Kitwe", creditLimit = 1500.0, outstandingBalance = 320.0, isSynced = true),
            CustomerEntity(id = "cust-chanda", organizationId = orgId, code = "#000365", name = "Chanda Trading Ltd", phone = "+260 966 210884", email = "accounts@chandatrading.zm", tpin = "1009912340", address = "Riverside, Kitwe", creditLimit = 5000.0, outstandingBalance = 0.0, isSynced = true),
            CustomerEntity(id = "cust-zenzi-walkin", organizationId = org2.id, code = "#000001", name = "Walk-In Patient", isDefault = true, isSynced = true)
        )

        val suppliers = listOf(
            SupplierEntity(id = "sup-tradekings", organizationId = orgId, code = "SUP-001", name = "Trade Kings Zambia", phone = "+260 211 286120", email = "orders@tradekings.co.zm", paymentTermsDays = 30, balanceOwed = 1400.0),
            SupplierEntity(id = "sup-national", organizationId = orgId, code = "SUP-002", name = "National Milling Corp", phone = "+260 211 241090", email = "sales@nmc.co.zm", paymentTermsDays = 14, balanceOwed = 0.0)
        )

        val employees = listOf(
            EmployeeEntity(id = "emp-1", organizationId = orgId, branchId = branchId, employeeNumber = "EMP-001", fullName = "Aaron Mwamba", email = "aaron@inventra.zm", phone = "+260 977 100200", roleCode = "owner", jobTitle = "Store Owner", baseSalary = 12500.0),
            EmployeeEntity(id = "emp-2", organizationId = orgId, branchId = branchId, employeeNumber = "EMP-002", fullName = "Kabwe Zulu", email = "kabwe@mosesstore.zm", phone = "+260 966 300400", roleCode = "cashier", jobTitle = "Lead Cashier", baseSalary = 4500.0),
            EmployeeEntity(id = "emp-3", organizationId = orgId, branchId = branchId, employeeNumber = "EMP-003", fullName = "Thandiwe Phiri", email = "thandiwe@mosesstore.zm", phone = "+260 955 778899", roleCode = "stock", jobTitle = "Stock Controller", baseSalary = 5200.0)
        )

        val expenses = listOf(
            ExpenseEntity(id = "exp-1", organizationId = orgId, branchId = branchId, documentNumber = "EXP-1001", vendorName = "ZESCO", category = "Utilities & Electricity", amount = 450.0, paymentMethod = "mobile_money", status = "approved", incurredOn = now - TimeUnit.DAYS.toMillis(2)),
            ExpenseEntity(id = "exp-2", organizationId = orgId, branchId = branchId, documentNumber = "EXP-1002", vendorName = "Kitwe City Council", category = "Trading License", amount = 300.0, paymentMethod = "cash", status = "approved", incurredOn = now - TimeUnit.DAYS.toMillis(5))
        )

        val accounts = InventraRepository.defaultChartOfAccounts(orgId) + InventraRepository.defaultChartOfAccounts(org2.id)

        val sampleSale = SaleEntity(
            id = "sale-seed-1",
            organizationId = orgId,
            branchId = branchId,
            warehouseId = mainWhId,
            customerId = "cust-walkin",
            customerName = "Walk-In Customer",
            documentNumber = "INV-100041",
            status = "completed",
            subtotal = 37.0,
            discountTotal = 0.0,
            taxTotal = 5.10,
            total = 37.0,
            paymentMethod = "cash",
            amountTendered = 50.0,
            changeGiven = 13.0,
            zraInvoiceNumber = "ZRA-88412001",
            soldAt = now - TimeUnit.HOURS.toMillis(2),
            createdAt = now - TimeUnit.HOURS.toMillis(2),
            createdBy = "Aaron Mwamba",
            isSynced = true
        )
        val sampleSaleItems = listOf(
            SaleItemEntity(organizationId = orgId, saleId = sampleSale.id, productId = "prod-bread", productName = "Bread", quantity = 1.0, unitPrice = 17.0, costPrice = 12.5, lineTotal = 17.0),
            SaleItemEntity(organizationId = orgId, saleId = sampleSale.id, productId = "prod-boom", productName = "Boom detergent Paste", quantity = 1.0, unitPrice = 20.0, costPrice = 14.0, lineTotal = 20.0)
        )

        db.withTransaction {
            db.storeDao().insertOrganizations(listOf(org1, org2))
            db.storeDao().insertBranches(branches)
            db.storeDao().insertWarehouses(warehouses)
            db.storeDao().insertSections(sections)
            db.productDao().insertAll(products)
            db.stockDao().insertBalances(balances)
            db.customerDao().insertAll(customers)
            db.purchasingDao().insertSuppliers(suppliers)
            db.employeeDao().insertEmployees(employees)
            db.financeDao().insertExpenses(expenses)
            db.financeDao().insertAccounts(accounts)
            db.saleDao().insertSaleWithItems(sampleSale, sampleSaleItems)
        }
    }
}
