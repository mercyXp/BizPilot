package com.inventra.android.data.repository

import androidx.room.withTransaction
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.entity.*
import com.inventra.android.data.sync.SyncCoordinator
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

data class CartItemRequest(
    val product: ProductEntity,
    val quantity: Double,
    val unitPrice: Double,
    val discountAmount: Double
)

@Singleton
class InventraRepository @Inject constructor(
    private val db: InventraDatabase,
    private val syncCoordinator: SyncCoordinator
) {
    private val storeDao = db.storeDao()
    private val productDao = db.productDao()
    private val stockDao = db.stockDao()
    private val saleDao = db.saleDao()
    private val customerDao = db.customerDao()
    private val shiftDao = db.shiftDao()
    private val purchasingDao = db.purchasingDao()
    private val financeDao = db.financeDao()
    private val employeeDao = db.employeeDao()
    private val aiDao = db.aiDao()

    suspend fun createStore(
        name: String,
        industry: String,
        branchName: String,
        city: String,
        warehouseName: String,
        plan: String = "Premium"
    ): Triple<OrganizationEntity, BranchEntity, WarehouseEntity> {
        val orgId = UUID.randomUUID().toString()
        val branchId = UUID.randomUUID().toString()
        val whId = UUID.randomUUID().toString()
        val org = OrganizationEntity(
            id = orgId,
            name = name.trim(),
            industry = industry,
            subscriptionPlan = plan,
            status = "Active",
            ownerRoleLabel = "Store Owner",
            isSynced = false
        )
        val branch = BranchEntity(
            id = branchId,
            organizationId = orgId,
            name = branchName.trim().ifBlank { "Main Branch" },
            code = branchName.take(3).uppercase().ifBlank { "MAIN" },
            city = city.trim().ifBlank { "Lusaka" },
            isSynced = false
        )
        val warehouse = WarehouseEntity(
            id = whId,
            organizationId = orgId,
            branchId = branchId,
            name = warehouseName.trim().ifBlank { "Main Shop Floor" },
            code = "WH-01",
            isDefault = true,
            isSynced = false
        )
        val walkIn = CustomerEntity(
            id = UUID.randomUUID().toString(),
            organizationId = orgId,
            code = "#000001",
            name = "Walk-In Customer",
            isDefault = true,
            isSynced = false,
            pendingAction = "create"
        )
        val defaultAccounts = defaultChartOfAccounts(orgId)

        db.withTransaction {
            storeDao.insertOrganization(org)
            storeDao.insertBranch(branch)
            storeDao.insertWarehouse(warehouse)
            customerDao.insert(walkIn)
            financeDao.insertAccounts(defaultAccounts)
        }
        syncCoordinator.scheduleImmediateSync()
        return Triple(org, branch, warehouse)
    }

    suspend fun addProductWithInitialStock(
        orgId: String,
        warehouseId: String,
        name: String,
        sku: String?,
        barcode: String?,
        category: String?,
        sectionId: String?,
        unit: String,
        costPrice: Double,
        sellingPrice: Double,
        reorderLevel: Double,
        initialStock: Double,
        taxRate: Double = 16.0
    ): ProductEntity {
        val productId = UUID.randomUUID().toString()
        val product = ProductEntity(
            id = productId,
            organizationId = orgId,
            name = name.trim(),
            sku = sku?.trim()?.ifBlank { null },
            barcode = barcode?.trim()?.ifBlank { null },
            category = category?.trim()?.ifBlank { null },
            sectionId = sectionId,
            unit = unit.trim().ifBlank { "pcs" },
            costPrice = costPrice,
            sellingPrice = sellingPrice,
            reorderLevel = reorderLevel,
            taxRate = taxRate,
            isSynced = false,
            pendingAction = "create"
        )
        db.withTransaction {
            productDao.insert(product)
            if (warehouseId.isNotBlank()) {
                val balance = StockBalanceEntity(
                    organizationId = orgId,
                    warehouseId = warehouseId,
                    productId = productId,
                    quantity = initialStock,
                    averageCost = costPrice,
                    isSynced = false
                )
                stockDao.insertBalance(balance)
                if (initialStock != 0.0) {
                    stockDao.insertMovement(
                        StockMovementEntity(
                            organizationId = orgId,
                            warehouseId = warehouseId,
                            productId = productId,
                            quantityDelta = initialStock,
                            movementType = "opening_balance",
                            notes = "Initial stock on product creation",
                            unitCost = costPrice,
                            isSynced = false
                        )
                    )
                }
            }
        }
        syncCoordinator.scheduleImmediateSync()
        return product
    }

    suspend fun adjustStock(
        orgId: String,
        warehouseId: String,
        productId: String,
        quantityDelta: Double,
        movementType: String,
        unitCost: Double,
        notes: String?
    ) {
        db.withTransaction {
            val existing = stockDao.getBalance(productId, warehouseId)
            val newQty = max(0.0, (existing?.quantity ?: 0.0) + quantityDelta)
            val balance = (existing ?: StockBalanceEntity(
                organizationId = orgId,
                warehouseId = warehouseId,
                productId = productId,
                averageCost = unitCost
            )).copy(
                quantity = newQty,
                averageCost = if (unitCost > 0 && quantityDelta > 0) unitCost else (existing?.averageCost ?: unitCost),
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )
            val movement = StockMovementEntity(
                organizationId = orgId,
                warehouseId = warehouseId,
                productId = productId,
                quantityDelta = quantityDelta,
                movementType = movementType,
                notes = notes?.trim()?.ifBlank { null },
                unitCost = unitCost,
                isSynced = false
            )
            stockDao.applyStockChange(balance, movement)
        }
        syncCoordinator.scheduleImmediateSync()
    }

    suspend fun transferStock(
        orgId: String,
        sourceWarehouse: WarehouseEntity,
        destWarehouse: WarehouseEntity,
        product: ProductEntity,
        quantity: Double,
        notes: String?
    ) {
        val transferId = UUID.randomUUID().toString()
        val docNum = "TRF-${System.currentTimeMillis().toString().takeLast(6)}"
        db.withTransaction {
            val srcExisting = stockDao.getBalance(product.id, sourceWarehouse.id)
            val srcNewQty = max(0.0, (srcExisting?.quantity ?: 0.0) - quantity)
            val srcBal = (srcExisting ?: StockBalanceEntity(
                organizationId = orgId,
                warehouseId = sourceWarehouse.id,
                productId = product.id,
                averageCost = product.costPrice
            )).copy(quantity = srcNewQty, updatedAt = System.currentTimeMillis(), isSynced = false)

            val dstExisting = stockDao.getBalance(product.id, destWarehouse.id)
            val dstNewQty = (dstExisting?.quantity ?: 0.0) + quantity
            val dstBal = (dstExisting ?: StockBalanceEntity(
                organizationId = orgId,
                warehouseId = destWarehouse.id,
                productId = product.id,
                averageCost = product.costPrice
            )).copy(quantity = dstNewQty, updatedAt = System.currentTimeMillis(), isSynced = false)

            stockDao.insertBalance(srcBal)
            stockDao.insertBalance(dstBal)
            stockDao.insertMovement(
                StockMovementEntity(
                    organizationId = orgId,
                    warehouseId = sourceWarehouse.id,
                    productId = product.id,
                    quantityDelta = -quantity,
                    movementType = "transfer_out",
                    referenceType = "stock_transfer",
                    referenceId = transferId,
                    notes = "Transfer to ${destWarehouse.name}: ${notes.orEmpty()}",
                    unitCost = product.costPrice,
                    isSynced = false
                )
            )
            stockDao.insertMovement(
                StockMovementEntity(
                    organizationId = orgId,
                    warehouseId = destWarehouse.id,
                    productId = product.id,
                    quantityDelta = quantity,
                    movementType = "transfer_in",
                    referenceType = "stock_transfer",
                    referenceId = transferId,
                    notes = "Received from ${sourceWarehouse.name}: ${notes.orEmpty()}",
                    unitCost = product.costPrice,
                    isSynced = false
                )
            )
            stockDao.insertTransfer(
                StockTransferEntity(
                    id = transferId,
                    organizationId = orgId,
                    documentNumber = docNum,
                    sourceWarehouseId = sourceWarehouse.id,
                    sourceWarehouseName = sourceWarehouse.name,
                    destWarehouseId = destWarehouse.id,
                    destWarehouseName = destWarehouse.name,
                    status = "received",
                    notes = notes
                )
            )
            stockDao.insertTransferItems(
                listOf(
                    StockTransferItemEntity(
                        transferId = transferId,
                        productId = product.id,
                        productName = product.name,
                        quantity = quantity
                    )
                )
            )
        }
        syncCoordinator.scheduleImmediateSync()
    }

    suspend fun completeSale(
        orgId: String,
        branchId: String,
        warehouseId: String,
        customer: CustomerEntity?,
        items: List<CartItemRequest>,
        paymentMethod: String,
        paymentProvider: String?,
        amountTendered: Double,
        notes: String?,
        cashierName: String
    ): SaleEntity {
        val saleId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val docNumber = "INV-${now.toString().takeLast(6)}"
        val zraNumber = "ZRA-${now.toString().takeLast(8)}"

        val subtotal = items.sumOf { it.unitPrice * it.quantity }
        val discountTotal = items.sumOf { it.discountAmount }
        val grandTotal = max(0.0, subtotal - discountTotal)
        val taxTotal = items.sumOf { line ->
            val lineNet = max(0.0, (line.unitPrice * line.quantity) - line.discountAmount)
            val rate = line.product.taxRate
            if (rate > 0) lineNet * (rate / (100.0 + rate)) else 0.0
        }
        val changeGiven = if (paymentMethod == "cash") max(0.0, amountTendered - grandTotal) else 0.0

        val openShift = shiftDao.getOpenShift(orgId)

        val sale = SaleEntity(
            id = saleId,
            organizationId = orgId,
            branchId = branchId,
            warehouseId = warehouseId,
            shiftId = openShift?.id,
            customerId = customer?.id,
            customerName = customer?.name ?: "Walk-In Customer",
            documentNumber = docNumber,
            status = "completed",
            subtotal = subtotal,
            discountTotal = discountTotal,
            taxTotal = taxTotal,
            total = grandTotal,
            currencyCode = "ZMW",
            paymentMethod = paymentMethod,
            paymentProvider = paymentProvider,
            amountTendered = if (amountTendered > 0) amountTendered else grandTotal,
            changeGiven = changeGiven,
            zraInvoiceNumber = zraNumber,
            notes = notes,
            soldAt = now,
            createdAt = now,
            createdBy = cashierName,
            isSynced = false
        )

        val saleItems = items.map { item ->
            val lineTotal = max(0.0, (item.unitPrice * item.quantity) - item.discountAmount)
            SaleItemEntity(
                organizationId = orgId,
                saleId = saleId,
                productId = item.product.id,
                productName = item.product.name,
                quantity = item.quantity,
                unitPrice = item.unitPrice,
                costPrice = item.product.costPrice,
                discountAmount = item.discountAmount,
                lineTotal = lineTotal
            )
        }

        db.withTransaction {
            saleDao.insertSaleWithItems(sale, saleItems)

            for (item in items) {
                if (item.product.trackInventory) {
                    val existingBal = stockDao.getBalance(item.product.id, warehouseId)
                    val newQty = max(0.0, (existingBal?.quantity ?: 0.0) - item.quantity)
                    val updatedBal = (existingBal ?: StockBalanceEntity(
                        organizationId = orgId,
                        warehouseId = warehouseId,
                        productId = item.product.id,
                        averageCost = item.product.costPrice
                    )).copy(quantity = newQty, updatedAt = now, isSynced = false)

                    val movement = StockMovementEntity(
                        organizationId = orgId,
                        warehouseId = warehouseId,
                        productId = item.product.id,
                        quantityDelta = -item.quantity,
                        movementType = "sale",
                        referenceType = "sale",
                        referenceId = saleId,
                        notes = "POS Sale $docNumber",
                        unitCost = item.product.costPrice,
                        occurredAt = now,
                        createdAt = now,
                        isSynced = false
                    )
                    stockDao.applyStockChange(updatedBal, movement)
                }
            }

            if (openShift != null && paymentMethod == "cash") {
                val newCashSales = openShift.cashSalesTotal + grandTotal
                val newExpected = openShift.openingFloat + newCashSales + openShift.cashInTotal - openShift.cashOutTotal
                shiftDao.updateShift(
                    openShift.copy(
                        cashSalesTotal = newCashSales,
                        expectedCash = newExpected
                    )
                )
            }

            if (customer != null && paymentMethod == "store_credit") {
                customerDao.update(
                    customer.copy(
                        outstandingBalance = customer.outstandingBalance + grandTotal,
                        updatedAt = now,
                        isSynced = false,
                        pendingAction = "update"
                    )
                )
            }

            postJournalForSale(orgId, sale, saleItems)
        }
        syncCoordinator.scheduleImmediateSync()
        return sale
    }

    suspend fun processSaleReturn(
        orgId: String,
        warehouseId: String,
        sale: SaleEntity,
        selectedItems: List<Pair<SaleItemEntity, Double>>,
        reason: String,
        restock: Boolean,
        refundMethod: String
    ): SaleReturnEntity {
        val now = System.currentTimeMillis()
        val returnId = UUID.randomUUID().toString()
        val returnNumber = "RET-${now.toString().takeLast(6)}"

        val returnItems = selectedItems.filter { it.second > 0 }.map { (saleItem, qty) ->
            val ratio = if (saleItem.quantity > 0) (qty / saleItem.quantity).coerceIn(0.0, 1.0) else 1.0
            SaleReturnItemEntity(
                saleReturnId = returnId,
                productId = saleItem.productId,
                productName = saleItem.productName,
                quantity = qty,
                refundAmount = saleItem.lineTotal * ratio
            )
        }
        val totalRefund = returnItems.sumOf { it.refundAmount }
        val saleReturn = SaleReturnEntity(
            id = returnId,
            organizationId = orgId,
            saleId = sale.id,
            saleDocumentNumber = sale.documentNumber ?: "Sale",
            returnNumber = returnNumber,
            customerName = sale.customerName,
            reason = reason.ifBlank { "Customer return" },
            restock = restock,
            totalRefund = totalRefund,
            refundMethod = refundMethod,
            createdAt = now
        )

        db.withTransaction {
            saleDao.insertSaleReturnWithItems(saleReturn, returnItems)
            if (totalRefund >= sale.total * 0.99) {
                saleDao.updateSaleStatus(sale.id, "refunded")
            }
            if (restock) {
                for (item in returnItems) {
                    val existing = stockDao.getBalance(item.productId, warehouseId)
                    val newQty = (existing?.quantity ?: 0.0) + item.quantity
                    val bal = (existing ?: StockBalanceEntity(
                        organizationId = orgId,
                        warehouseId = warehouseId,
                        productId = item.productId
                    )).copy(quantity = newQty, updatedAt = now, isSynced = false)
                    val mov = StockMovementEntity(
                        organizationId = orgId,
                        warehouseId = warehouseId,
                        productId = item.productId,
                        quantityDelta = item.quantity,
                        movementType = "return",
                        referenceType = "sale_return",
                        referenceId = returnId,
                        notes = "Return $returnNumber (${sale.documentNumber})",
                        occurredAt = now,
                        createdAt = now,
                        isSynced = false
                    )
                    stockDao.applyStockChange(bal, mov)
                }
            }
            val jeId = UUID.randomUUID().toString()
            financeDao.insertJournalWithLines(
                JournalEntryEntity(
                    id = jeId,
                    organizationId = orgId,
                    entryNumber = "JE-$returnNumber",
                    sourceType = "return",
                    description = "Sales return $returnNumber for ${sale.documentNumber}",
                    totalAmount = totalRefund,
                    postedAt = now
                ),
                listOf(
                    JournalLineEntity(journalEntryId = jeId, accountId = "acc-rev", accountName = "Sales Revenue", debit = totalRefund),
                    JournalLineEntity(journalEntryId = jeId, accountId = "acc-cash", accountName = "Cash & Till", credit = totalRefund)
                )
            )
        }
        syncCoordinator.scheduleImmediateSync()
        return saleReturn
    }

    suspend fun openShift(
        orgId: String,
        branchId: String,
        warehouseId: String,
        cashierName: String,
        openingFloat: Double
    ): ShiftEntity {
        val shift = ShiftEntity(
            organizationId = orgId,
            branchId = branchId,
            warehouseId = warehouseId,
            cashierName = cashierName,
            status = "open",
            openingFloat = openingFloat,
            expectedCash = openingFloat
        )
        shiftDao.insertShift(shift)
        return shift
    }

    suspend fun recordShiftCashMovement(shift: ShiftEntity, isIn: Boolean, amount: Double, note: String) {
        val cashIn = if (isIn) shift.cashInTotal + amount else shift.cashInTotal
        val cashOut = if (!isIn) shift.cashOutTotal + amount else shift.cashOutTotal
        val expected = shift.openingFloat + shift.cashSalesTotal + cashIn - cashOut
        shiftDao.updateShift(
            shift.copy(
                cashInTotal = cashIn,
                cashOutTotal = cashOut,
                expectedCash = expected,
                notes = listOfNotNull(shift.notes, "${if (isIn) "Cash In" else "Cash Out"} ZMW $amount: $note").joinToString(" | ")
            )
        )
    }

    suspend fun closeShift(shift: ShiftEntity, countedCash: Double, notes: String?) {
        val variance = countedCash - shift.expectedCash
        shiftDao.updateShift(
            shift.copy(
                status = "closed",
                closingCountedCash = countedCash,
                variance = variance,
                notes = notes?.ifBlank { shift.notes } ?: shift.notes,
                closedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addCustomer(
        orgId: String,
        name: String,
        phone: String?,
        email: String?,
        tpin: String?,
        address: String?,
        creditLimit: Double
    ): CustomerEntity {
        val codeNum = (100..999999).random().toString().padStart(6, '0')
        val customer = CustomerEntity(
            organizationId = orgId,
            code = "#$codeNum",
            name = name.trim(),
            phone = phone?.trim()?.ifBlank { null },
            email = email?.trim()?.ifBlank { null },
            tpin = tpin?.trim()?.ifBlank { null },
            address = address?.trim()?.ifBlank { null },
            creditLimit = creditLimit,
            isSynced = false,
            pendingAction = "create"
        )
        customerDao.insert(customer)
        syncCoordinator.scheduleImmediateSync()
        return customer
    }

    suspend fun recordCustomerPayment(customer: CustomerEntity, amount: Double) {
        val updated = customer.copy(
            outstandingBalance = max(0.0, customer.outstandingBalance - amount),
            updatedAt = System.currentTimeMillis(),
            isSynced = false,
            pendingAction = "update"
        )
        customerDao.update(updated)
        syncCoordinator.scheduleImmediateSync()
    }

    suspend fun createPurchaseOrder(
        orgId: String,
        supplier: SupplierEntity,
        warehouseId: String,
        items: List<Triple<ProductEntity, Double, Double>>,
        receiveImmediately: Boolean,
        notes: String?
    ): PurchaseOrderEntity {
        val poId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val docNum = "PO-${now.toString().takeLast(6)}"
        val poItems = items.map { (product, qty, unitCost) ->
            PurchaseOrderItemEntity(
                purchaseOrderId = poId,
                productId = product.id,
                productName = product.name,
                quantity = qty,
                unitCost = unitCost,
                lineTotal = qty * unitCost
            )
        }
        val total = poItems.sumOf { it.lineTotal }
        val po = PurchaseOrderEntity(
            id = poId,
            organizationId = orgId,
            supplierId = supplier.id,
            supplierName = supplier.name,
            warehouseId = warehouseId,
            documentNumber = docNum,
            status = if (receiveImmediately) "received" else "ordered",
            totalAmount = total,
            notes = notes,
            orderedAt = now,
            receivedAt = if (receiveImmediately) now else null
        )

        db.withTransaction {
            purchasingDao.insertPoWithItems(po, poItems)
            if (receiveImmediately) {
                applyPurchaseReceipt(orgId, po, poItems)
            }
        }
        syncCoordinator.scheduleImmediateSync()
        return po
    }

    suspend fun receivePurchaseOrder(orgId: String, po: PurchaseOrderEntity) {
        if (po.status == "received") return
        val items = purchasingDao.getPurchaseOrderItems(po.id)
        db.withTransaction {
            val updated = po.copy(status = "received", receivedAt = System.currentTimeMillis())
            purchasingDao.updatePurchaseOrder(updated)
            applyPurchaseReceipt(orgId, updated, items)
        }
        syncCoordinator.scheduleImmediateSync()
    }

    private suspend fun applyPurchaseReceipt(
        orgId: String,
        po: PurchaseOrderEntity,
        items: List<PurchaseOrderItemEntity>
    ) {
        val now = System.currentTimeMillis()
        for (item in items) {
            val existing = stockDao.getBalance(item.productId, po.warehouseId)
            val newQty = (existing?.quantity ?: 0.0) + item.quantity
            val bal = (existing ?: StockBalanceEntity(
                organizationId = orgId,
                warehouseId = po.warehouseId,
                productId = item.productId,
                averageCost = item.unitCost
            )).copy(
                quantity = newQty,
                averageCost = item.unitCost,
                updatedAt = now,
                isSynced = false
            )
            val mov = StockMovementEntity(
                organizationId = orgId,
                warehouseId = po.warehouseId,
                productId = item.productId,
                quantityDelta = item.quantity,
                movementType = "purchase",
                referenceType = "purchase_order",
                referenceId = po.id,
                notes = "GRN ${po.documentNumber} from ${po.supplierName}",
                unitCost = item.unitCost,
                occurredAt = now,
                createdAt = now,
                isSynced = false
            )
            stockDao.applyStockChange(bal, mov)
        }
        val jeId = UUID.randomUUID().toString()
        financeDao.insertJournalWithLines(
            JournalEntryEntity(
                id = jeId,
                organizationId = orgId,
                entryNumber = "JE-${po.documentNumber}",
                sourceType = "purchase",
                description = "Goods received ${po.documentNumber} (${po.supplierName})",
                totalAmount = po.totalAmount,
                postedAt = now
            ),
            listOf(
                JournalLineEntity(journalEntryId = jeId, accountId = "acc-inv", accountName = "Inventory Asset", debit = po.totalAmount),
                JournalLineEntity(journalEntryId = jeId, accountId = "acc-ap", accountName = "Accounts Payable", credit = po.totalAmount)
            )
        )
    }

    suspend fun recordPurchaseReturn(
        orgId: String,
        supplier: SupplierEntity,
        warehouseId: String,
        product: ProductEntity,
        quantity: Double,
        unitCost: Double,
        reason: String
    ) {
        val now = System.currentTimeMillis()
        val docNum = "PR-${now.toString().takeLast(6)}"
        val total = quantity * unitCost
        db.withTransaction {
            purchasingDao.insertPurchaseReturn(
                PurchaseReturnEntity(
                    organizationId = orgId,
                    supplierId = supplier.id,
                    supplierName = supplier.name,
                    documentNumber = docNum,
                    reason = reason.ifBlank { "Damaged / returned to supplier" },
                    totalAmount = total,
                    createdAt = now
                )
            )
            val existing = stockDao.getBalance(product.id, warehouseId)
            val newQty = max(0.0, (existing?.quantity ?: 0.0) - quantity)
            val bal = (existing ?: StockBalanceEntity(
                organizationId = orgId,
                warehouseId = warehouseId,
                productId = product.id,
                averageCost = unitCost
            )).copy(quantity = newQty, updatedAt = now, isSynced = false)
            val mov = StockMovementEntity(
                organizationId = orgId,
                warehouseId = warehouseId,
                productId = product.id,
                quantityDelta = -quantity,
                movementType = "return",
                notes = "Purchase Return $docNum to ${supplier.name}",
                unitCost = unitCost,
                occurredAt = now,
                createdAt = now,
                isSynced = false
            )
            stockDao.applyStockChange(bal, mov)
        }
        syncCoordinator.scheduleImmediateSync()
    }

    suspend fun recordExpense(
        orgId: String,
        branchId: String?,
        vendorName: String,
        category: String,
        amount: Double,
        paymentMethod: String,
        notes: String?
    ) {
        val now = System.currentTimeMillis()
        val docNum = "EXP-${now.toString().takeLast(6)}"
        val expense = ExpenseEntity(
            organizationId = orgId,
            branchId = branchId,
            documentNumber = docNum,
            vendorName = vendorName.trim(),
            category = category.trim().ifBlank { "Operating Expense" },
            amount = amount,
            paymentMethod = paymentMethod,
            status = "approved",
            notes = notes,
            incurredOn = now,
            createdAt = now
        )
        db.withTransaction {
            financeDao.insertExpense(expense)
            val jeId = UUID.randomUUID().toString()
            financeDao.insertJournalWithLines(
                JournalEntryEntity(
                    id = jeId,
                    organizationId = orgId,
                    entryNumber = "JE-$docNum",
                    sourceType = "expense",
                    description = "$category - $vendorName",
                    totalAmount = amount,
                    postedAt = now
                ),
                listOf(
                    JournalLineEntity(journalEntryId = jeId, accountId = "acc-exp", accountName = "Operating Expenses", debit = amount),
                    JournalLineEntity(journalEntryId = jeId, accountId = "acc-cash", accountName = "Cash & Bank", credit = amount)
                )
            )
        }
    }

    suspend fun postManualJournal(
        orgId: String,
        description: String,
        debitAccount: AccountEntity,
        creditAccount: AccountEntity,
        amount: Double
    ) {
        val now = System.currentTimeMillis()
        val jeId = UUID.randomUUID().toString()
        val doc = "JNL-${now.toString().takeLast(6)}"
        db.withTransaction {
            financeDao.insertJournalWithLines(
                JournalEntryEntity(
                    id = jeId,
                    organizationId = orgId,
                    entryNumber = doc,
                    sourceType = "manual",
                    description = description.trim(),
                    totalAmount = amount,
                    postedAt = now
                ),
                listOf(
                    JournalLineEntity(journalEntryId = jeId, accountId = debitAccount.id, accountName = debitAccount.name, debit = amount),
                    JournalLineEntity(journalEntryId = jeId, accountId = creditAccount.id, accountName = creditAccount.name, credit = amount)
                )
            )
            financeDao.updateAccount(debitAccount.copy(balance = debitAccount.balance + amount))
            financeDao.updateAccount(creditAccount.copy(balance = creditAccount.balance - amount))
        }
    }

    private suspend fun postJournalForSale(
        orgId: String,
        sale: SaleEntity,
        items: List<SaleItemEntity>
    ) {
        val jeId = UUID.randomUUID().toString()
        val cogs = items.sumOf { it.costPrice * it.quantity }
        val debitAccountName = if (sale.paymentMethod == "store_credit") "Accounts Receivable" else "Cash & Mobile Money"
        val netRevenue = max(0.0, sale.total - sale.taxTotal)

        val lines = mutableListOf(
            JournalLineEntity(journalEntryId = jeId, accountId = "acc-cash", accountName = debitAccountName, debit = sale.total),
            JournalLineEntity(journalEntryId = jeId, accountId = "acc-rev", accountName = "Sales Revenue", credit = netRevenue)
        )
        if (sale.taxTotal > 0.01) {
            lines.add(JournalLineEntity(journalEntryId = jeId, accountId = "acc-vat", accountName = "Output VAT (16%)", credit = sale.taxTotal))
        }
        if (cogs > 0.01) {
            lines.add(JournalLineEntity(journalEntryId = jeId, accountId = "acc-cogs", accountName = "Cost of Goods Sold", debit = cogs))
            lines.add(JournalLineEntity(journalEntryId = jeId, accountId = "acc-inv", accountName = "Inventory Asset", credit = cogs))
        }
        financeDao.insertJournalWithLines(
            JournalEntryEntity(
                id = jeId,
                organizationId = orgId,
                entryNumber = "JE-${sale.documentNumber}",
                sourceType = "sale",
                description = "POS Sale ${sale.documentNumber} (${sale.customerName})",
                totalAmount = sale.total,
                postedAt = sale.soldAt
            ),
            lines
        )
    }

    companion object {
        fun defaultChartOfAccounts(orgId: String): List<AccountEntity> = listOf(
            AccountEntity(id = "$orgId-1000", organizationId = orgId, code = "1000", name = "Cash & Till Drawer", type = "asset"),
            AccountEntity(id = "$orgId-1020", organizationId = orgId, code = "1020", name = "Mobile Money Clearing", type = "asset"),
            AccountEntity(id = "$orgId-1100", organizationId = orgId, code = "1100", name = "Accounts Receivable", type = "asset"),
            AccountEntity(id = "$orgId-1200", organizationId = orgId, code = "1200", name = "Inventory Asset", type = "asset"),
            AccountEntity(id = "$orgId-2000", organizationId = orgId, code = "2000", name = "Accounts Payable", type = "liability"),
            AccountEntity(id = "$orgId-2200", organizationId = orgId, code = "2200", name = "Output VAT Payable (16%)", type = "liability"),
            AccountEntity(id = "$orgId-3000", organizationId = orgId, code = "3000", name = "Owner Equity", type = "equity"),
            AccountEntity(id = "$orgId-4000", organizationId = orgId, code = "4000", name = "Sales Revenue", type = "revenue"),
            AccountEntity(id = "$orgId-5000", organizationId = orgId, code = "5000", name = "Cost of Goods Sold", type = "expense"),
            AccountEntity(id = "$orgId-6000", organizationId = orgId, code = "6000", name = "Operating Expenses", type = "expense")
        )
    }
}
