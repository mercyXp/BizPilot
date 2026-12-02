package com.inventra.android.domain.ai

import com.inventra.android.core.CurrencyFormatter
import com.inventra.android.data.local.InventraDatabase
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class AiInsightResponse(
    val title: String,
    val body: String
)

@Singleton
class InventraAiEngine @Inject constructor(
    private val db: InventraDatabase
) {
    suspend fun analyzeQuestion(orgId: String, question: String): AiInsightResponse {
        val q = question.lowercase()
        val org = db.storeDao().getOrganizationById(orgId)
        val storeName = org?.name ?: "your store"
        val products = db.productDao().getProductsOnce(orgId)
        val balances = db.stockDao().getBalancesOnce(orgId)
        val sales = db.saleDao().getSales(orgId).first()
        val saleItems = db.saleDao().observeAllSaleItems(orgId).first()
        val customers = db.customerDao().getCustomers(orgId).first()
        val expenses = db.financeDao().getExpenses(orgId).first()
        val shifts = db.shiftDao().getShifts(orgId).first()

        val qtyByProduct = balances.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }

        return when {
            q.contains("restock") || q.contains("low") || q.contains("stock") -> {
                val low = products.filter {
                    it.trackInventory && (qtyByProduct[it.id] ?: 0.0) <= it.reorderLevel
                }.sortedBy { qtyByProduct[it.id] ?: 0.0 }
                if (low.isEmpty()) {
                    AiInsightResponse(
                        title = "Inventory Health · $storeName",
                        body = "All ${products.size} active products are above their reorder thresholds. Total stock value at cost is ${
                            CurrencyFormatter.formatZmw(
                                products.sumOf { p -> (qtyByProduct[p.id] ?: 0.0) * p.costPrice }
                            )
                        }."
                    )
                } else {
                    val lines = low.take(6).joinToString("\n") { p ->
                        val onHand = qtyByProduct[p.id] ?: 0.0
                        val suggestedQty = (p.reorderLevel * 2 - onHand).coerceAtLeast(10.0).toInt()
                        val estCost = suggestedQty * p.costPrice
                        "• ${p.name}: ${onHand.toInt()} ${p.unit} left (reorder ≤ ${p.reorderLevel.toInt()}) — suggest ordering $suggestedQty (${CurrencyFormatter.formatZmw(estCost)})"
                    }
                    AiInsightResponse(
                        title = "Restock Priority (${low.size} items)",
                        body = "Immediate reorder items at $storeName:\n\n$lines"
                    )
                }
            }

            q.contains("margin") || q.contains("profit") || q.contains("best") || q.contains("top") -> {
                val topMargin = products
                    .filter { it.sellingPrice > 0 }
                    .sortedByDescending { it.sellingPrice - it.costPrice }
                    .take(5)
                val totalRev = sales.filter { it.status == "completed" }.sumOf { it.total }
                val totalCost = saleItems.sumOf { it.costPrice * it.quantity }
                val totalExpenses = expenses.sumOf { it.amount }
                val netProfit = totalRev - totalCost - totalExpenses
                val marginLines = topMargin.joinToString("\n") { p ->
                    val profit = p.sellingPrice - p.costPrice
                    val pct = if (p.sellingPrice > 0) (profit / p.sellingPrice) * 100 else 0.0
                    "• ${p.name}: +${CurrencyFormatter.formatZmw(profit)}/unit (${pct.toInt()}% margin)"
                }
                AiInsightResponse(
                    title = "Profit & Margin Analysis",
                    body = "Revenue: ${CurrencyFormatter.formatZmw(totalRev)}\n" +
                        "COGS: ${CurrencyFormatter.formatZmw(totalCost)}\n" +
                        "Operating Expenses: ${CurrencyFormatter.formatZmw(totalExpenses)}\n" +
                        "Estimated Net Profit: ${CurrencyFormatter.formatZmw(netProfit)}\n\n" +
                        "Highest margin products:\n$marginLines"
                )
            }

            q.contains("owe") || q.contains("debt") || q.contains("customer") || q.contains("credit") -> {
                val debtors = customers.filter { it.outstandingBalance > 0 }.sortedByDescending { it.outstandingBalance }
                val totalOwed = debtors.sumOf { it.outstandingBalance }
                if (debtors.isEmpty()) {
                    AiInsightResponse(
                        title = "Customer Receivables",
                        body = "Zero outstanding credit balances across ${customers.size} customers at $storeName."
                    )
                } else {
                    val lines = debtors.take(6).joinToString("\n") {
                        "• ${it.name} (${it.code}): owes ${CurrencyFormatter.formatZmw(it.outstandingBalance)} / limit ${CurrencyFormatter.formatZmw(it.creditLimit)}"
                    }
                    AiInsightResponse(
                        title = "Receivables Alert · ${CurrencyFormatter.formatZmw(totalOwed)}",
                        body = "${debtors.size} customer(s) currently have unpaid balances:\n\n$lines"
                    )
                }
            }

            q.contains("shift") || q.contains("cash") || q.contains("variance") -> {
                val open = shifts.firstOrNull { it.status == "open" }
                val closedWithVariance = shifts.filter { it.status == "closed" && (it.variance ?: 0.0) != 0.0 }
                val openSummary = if (open != null) {
                    "Current open shift (${open.cashierName}): Expected cash ${CurrencyFormatter.formatZmw(open.expectedCash)}."
                } else {
                    "No cashier shift is currently open."
                }
                AiInsightResponse(
                    title = "Cash Drawer & Shift Audit",
                    body = "$openSummary\nTotal shifts recorded: ${shifts.size} (${closedWithVariance.size} closed with cash variance)."
                )
            }

            else -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                }
                val monthStart = cal.timeInMillis
                val monthSales = sales.filter { it.soldAt >= monthStart && it.status == "completed" }
                val monthRev = monthSales.sumOf { it.total }
                val monthExp = expenses.filter { it.incurredOn >= monthStart }.sumOf { it.amount }
                val lowCount = products.count { it.trackInventory && (qtyByProduct[it.id] ?: 0.0) <= it.reorderLevel }
                val owed = customers.sumOf { it.outstandingBalance }
                AiInsightResponse(
                    title = "Store Snapshot · $storeName",
                    body = "Here is your live business summary (ZMW):\n\n" +
                        "• This month's sales: ${CurrencyFormatter.formatZmw(monthRev)} across ${monthSales.size} sale(s)\n" +
                        "• Monthly expenses: ${CurrencyFormatter.formatZmw(monthExp)}\n" +
                        "• Catalogue: ${products.size} products ($lowCount low stock)\n" +
                        "• Customer credit owed: ${CurrencyFormatter.formatZmw(owed)}\n\n" +
                        "Ask me about restock priorities, profit margins, customer debts, or cash shifts for deeper insights."
                )
            }
        }
    }
}
