package com.inventra.android.ui.reports

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.CurrencyFormatter
import com.inventra.android.core.GeneratedReportData
import com.inventra.android.core.ReportExporter
import com.inventra.android.core.SessionPreferences
import com.inventra.android.data.local.InventraDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject

enum class ReportPeriod(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom Range")
}

enum class ExportFormat(val label: String) {
    PDF("PDF"),
    EXCEL("Excel")
}

@HiltViewModel
class ReportsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: InventraDatabase,
    private val sessionPreferences: SessionPreferences
) : ViewModel() {

    private val _previewReport = MutableStateFlow<GeneratedReportData?>(null)
    val previewReport: StateFlow<GeneratedReportData?> = _previewReport.asStateFlow()

    private val _selectedFormat = MutableStateFlow(ExportFormat.PDF)
    val selectedFormat: StateFlow<ExportFormat> = _selectedFormat.asStateFlow()

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    fun generateReport(reportId: String, title: String, period: ReportPeriod, format: ExportFormat) {
        viewModelScope.launch {
            _selectedFormat.value = format
            val prefs = sessionPreferences.prefs.first()
            val orgId = prefs.activeOrgId
            val org = db.storeDao().getOrganizationById(orgId)
            val storeName = org?.name ?: "Inventra Store"
            val (fromMs, toMs) = timeBounds(period)

            val data = when (reportId) {
                "sales" -> buildSalesReport(orgId, storeName, period.label, fromMs, toMs)
                "profit" -> buildProfitReport(orgId, storeName, period.label, fromMs, toMs)
                "purchases" -> buildPurchasesReport(orgId, storeName, period.label)
                "inventory" -> buildInventoryReport(orgId, storeName, period.label)
                "expenses" -> buildExpensesReport(orgId, storeName, period.label, fromMs, toMs)
                "tax" -> buildTaxReport(orgId, storeName, period.label, fromMs, toMs)
                "debts" -> buildCustomerDebtsReport(orgId, storeName, period.label)
                else -> buildShiftsReport(orgId, storeName, period.label)
            }
            _previewReport.value = data
        }
    }

    fun exportAndShare(report: GeneratedReportData, format: ExportFormat) {
        try {
            val file = if (format == ExportFormat.PDF) {
                ReportExporter.exportPdf(context, report)
            } else {
                ReportExporter.exportCsv(context, report)
            }
            val mime = if (format == ExportFormat.PDF) "application/pdf" else "text/csv"
            ReportExporter.shareReportFile(context, file, mime)
            _status.value = "Exported ${file.name}"
        } catch (e: Exception) {
            _status.value = "Export failed: ${e.message}"
        }
    }

    fun dismissPreview() {
        _previewReport.value = null
    }

    fun clearStatus() {
        _status.value = null
    }

    private fun timeBounds(period: ReportPeriod): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val start = when (period) {
            ReportPeriod.TODAY -> cal.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis
            ReportPeriod.THIS_WEEK -> now - TimeUnit.DAYS.toMillis(7)
            ReportPeriod.THIS_MONTH -> cal.apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis
            ReportPeriod.CUSTOM -> now - TimeUnit.DAYS.toMillis(30)
        }
        return start to now
    }

    private suspend fun buildSalesReport(
        orgId: String,
        storeName: String,
        periodLabel: String,
        fromMs: Long,
        toMs: Long
    ): GeneratedReportData {
        val sales = db.saleDao().getSalesInRange(orgId, fromMs, toMs).filter { it.status == "completed" }
        val totalRev = sales.sumOf { it.total }
        val totalTax = sales.sumOf { it.taxTotal }
        return GeneratedReportData(
            id = "sales",
            title = "Sales Report",
            periodLabel = periodLabel,
            storeName = storeName,
            totals = listOf(
                "Sales Count" to "${sales.size}",
                "Total Revenue" to CurrencyFormatter.formatZmw(totalRev),
                "Output VAT" to CurrencyFormatter.formatZmw(totalTax)
            ),
            columns = listOf("Doc #", "Customer", "Method", "Total"),
            rows = sales.map {
                listOf(
                    it.documentNumber ?: "Sale",
                    it.customerName,
                    it.paymentMethod.uppercase(),
                    CurrencyFormatter.formatZmw(it.total)
                )
            }
        )
    }

    private suspend fun buildProfitReport(
        orgId: String,
        storeName: String,
        periodLabel: String,
        fromMs: Long,
        toMs: Long
    ): GeneratedReportData {
        val sales = db.saleDao().getSalesInRange(orgId, fromMs, toMs).filter { it.status == "completed" }
        val saleIds = sales.map { it.id }.toSet()
        val items = db.saleDao().observeAllSaleItems(orgId).first().filter { it.saleId in saleIds }
        val expenses = db.financeDao().getExpensesInRange(orgId, fromMs, toMs)
        val revenue = sales.sumOf { it.total }
        val cogs = items.sumOf { it.costPrice * it.quantity }
        val opExp = expenses.sumOf { it.amount }
        val grossProfit = revenue - cogs
        val netProfit = grossProfit - opExp
        return GeneratedReportData(
            id = "profit",
            title = "Profit Analysis Report",
            periodLabel = periodLabel,
            storeName = storeName,
            totals = listOf(
                "Revenue" to CurrencyFormatter.formatZmw(revenue),
                "Cost of Goods Sold" to CurrencyFormatter.formatZmw(cogs),
                "Gross Profit" to CurrencyFormatter.formatZmw(grossProfit),
                "Operating Expenses" to CurrencyFormatter.formatZmw(opExp),
                "Net Profit" to CurrencyFormatter.formatZmw(netProfit)
            ),
            columns = listOf("Product", "Qty", "Revenue", "Margin"),
            rows = items.groupBy { it.productName }.map { (name, list) ->
                val qty = list.sumOf { it.quantity }
                val rev = list.sumOf { it.lineTotal }
                val cost = list.sumOf { it.costPrice * it.quantity }
                listOf(name, "${qty.toInt()}", CurrencyFormatter.formatZmw(rev), CurrencyFormatter.formatZmw(rev - cost))
            }
        )
    }

    private suspend fun buildPurchasesReport(
        orgId: String,
        storeName: String,
        periodLabel: String
    ): GeneratedReportData {
        val pos = db.purchasingDao().getPurchaseOrders(orgId).first()
        val total = pos.sumOf { it.totalAmount }
        return GeneratedReportData(
            id = "purchases",
            title = "Purchases Report",
            periodLabel = periodLabel,
            storeName = storeName,
            totals = listOf(
                "Purchase Orders" to "${pos.size}",
                "Total Spend" to CurrencyFormatter.formatZmw(total)
            ),
            columns = listOf("PO #", "Supplier", "Status", "Total"),
            rows = pos.map {
                listOf(it.documentNumber, it.supplierName, it.status.uppercase(), CurrencyFormatter.formatZmw(it.totalAmount))
            }
        )
    }

    private suspend fun buildInventoryReport(
        orgId: String,
        storeName: String,
        periodLabel: String
    ): GeneratedReportData {
        val products = db.productDao().getProductsOnce(orgId)
        val balances = db.stockDao().getBalancesOnce(orgId)
        val qtyMap = balances.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        val stockValue = products.sumOf { p -> (qtyMap[p.id] ?: 0.0) * p.costPrice }
        val lowCount = products.count { it.trackInventory && (qtyMap[it.id] ?: 0.0) <= it.reorderLevel }
        return GeneratedReportData(
            id = "inventory",
            title = "Inventory Report",
            periodLabel = periodLabel,
            storeName = storeName,
            totals = listOf(
                "Active Products" to "${products.size}",
                "Low Stock Items" to "$lowCount",
                "Total Value (Cost)" to CurrencyFormatter.formatZmw(stockValue)
            ),
            columns = listOf("Product", "On Hand", "Unit Cost", "Stock Value"),
            rows = products.map { p ->
                val qty = qtyMap[p.id] ?: 0.0
                listOf(p.name, "${qty.toInt()} ${p.unit}", CurrencyFormatter.formatZmw(p.costPrice), CurrencyFormatter.formatZmw(qty * p.costPrice))
            }
        )
    }

    private suspend fun buildExpensesReport(
        orgId: String,
        storeName: String,
        periodLabel: String,
        fromMs: Long,
        toMs: Long
    ): GeneratedReportData {
        val expenses = db.financeDao().getExpensesInRange(orgId, fromMs, toMs)
        val total = expenses.sumOf { it.amount }
        return GeneratedReportData(
            id = "expenses",
            title = "Expenses Report",
            periodLabel = periodLabel,
            storeName = storeName,
            totals = listOf(
                "Expense Count" to "${expenses.size}",
                "Total Expenses" to CurrencyFormatter.formatZmw(total)
            ),
            columns = listOf("Doc #", "Vendor", "Category", "Amount"),
            rows = expenses.map {
                listOf(it.documentNumber, it.vendorName, it.category, CurrencyFormatter.formatZmw(it.amount))
            }
        )
    }

    private suspend fun buildTaxReport(
        orgId: String,
        storeName: String,
        periodLabel: String,
        fromMs: Long,
        toMs: Long
    ): GeneratedReportData {
        val sales = db.saleDao().getSalesInRange(orgId, fromMs, toMs).filter { it.status == "completed" }
        val totalRev = sales.sumOf { it.total }
        val totalTax = sales.sumOf { it.taxTotal }
        return GeneratedReportData(
            id = "tax",
            title = "Taxation Report",
            periodLabel = periodLabel,
            storeName = storeName,
            totals = listOf(
                "Taxable Sales Revenue" to CurrencyFormatter.formatZmw(totalRev),
                "Estimated Output VAT (16%)" to CurrencyFormatter.formatZmw(totalTax)
            ),
            columns = listOf("Invoice", "Net Sales", "Output VAT", "Gross Total"),
            rows = sales.map {
                listOf(
                    it.documentNumber ?: "Sale",
                    CurrencyFormatter.formatZmw(it.total - it.taxTotal),
                    CurrencyFormatter.formatZmw(it.taxTotal),
                    CurrencyFormatter.formatZmw(it.total)
                )
            },
            disclaimer = "Internal tax summary only. Verify with ZRA Smart Invoice before official filing."
        )
    }

    private suspend fun buildCustomerDebtsReport(
        orgId: String,
        storeName: String,
        periodLabel: String
    ): GeneratedReportData {
        val debtors = db.customerDao().getCustomers(orgId).first().filter { it.outstandingBalance > 0 }
        return GeneratedReportData(
            id = "debts",
            title = "Customer Debts Report",
            periodLabel = periodLabel,
            storeName = storeName,
            totals = listOf(
                "Debtors" to "${debtors.size}",
                "Total Owed" to CurrencyFormatter.formatZmw(debtors.sumOf { it.outstandingBalance })
            ),
            columns = listOf("Code", "Customer", "Owed", "Limit"),
            rows = debtors.map {
                listOf(it.code, it.name, CurrencyFormatter.formatZmw(it.outstandingBalance), CurrencyFormatter.formatZmw(it.creditLimit))
            }
        )
    }

    private suspend fun buildShiftsReport(
        orgId: String,
        storeName: String,
        periodLabel: String
    ): GeneratedReportData {
        val shifts = db.shiftDao().getShifts(orgId).first()
        return GeneratedReportData(
            id = "shifts",
            title = "Shifts & Cash Variance Report",
            periodLabel = periodLabel,
            storeName = storeName,
            totals = listOf(
                "Total Shifts" to "${shifts.size}",
                "With Variance" to "${shifts.count { (it.variance ?: 0.0) != 0.0 }}"
            ),
            columns = listOf("Cashier", "Status", "Expected", "Variance"),
            rows = shifts.map {
                listOf(
                    it.cashierName,
                    it.status.uppercase(),
                    CurrencyFormatter.formatZmw(it.expectedCash),
                    it.variance?.let { v -> CurrencyFormatter.formatZmw(v) } ?: "Open"
                )
            }
        )
    }
}
