package com.inventra.android.ui.pos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.SessionPreferences
import com.inventra.android.core.UserSessionPrefs
import com.inventra.android.data.local.InventraDatabase
import com.inventra.android.data.local.entity.CustomerEntity
import com.inventra.android.data.local.entity.ProductEntity
import com.inventra.android.data.local.entity.SaleEntity
import com.inventra.android.data.local.entity.ShiftEntity
import com.inventra.android.data.repository.CartItemRequest
import com.inventra.android.data.repository.InventraRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.max

data class PosCartLine(
    val product: ProductEntity,
    val availableStock: Double,
    val priceText: String,
    val qtyText: String,
    val discountText: String
) {
    val unitPrice: Double get() = priceText.toDoubleOrNull() ?: product.sellingPrice
    val qty: Double get() = qtyText.toDoubleOrNull() ?: 0.0
    val discount: Double get() = discountText.toDoubleOrNull() ?: 0.0
    val subtotal: Double get() = max(0.0, (unitPrice * qty) - discount)
}

data class PosUiState(
    val products: List<ProductEntity> = emptyList(),
    val stockByProduct: Map<String, Double> = emptyMap(),
    val customers: List<CustomerEntity> = emptyList(),
    val selectedCustomer: CustomerEntity? = null,
    val openShift: ShiftEntity? = null,
    val cart: List<PosCartLine> = emptyList(),
    val isSubmitting: Boolean = false,
    val completedSale: SaleEntity? = null,
    val message: String? = null
) {
    val grandTotal: Double get() = cart.sumOf { it.subtotal }
    val itemCount: Int get() = cart.size
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PosViewModel @Inject constructor(
    private val db: InventraDatabase,
    private val repository: InventraRepository,
    private val sessionPreferences: SessionPreferences
) : ViewModel() {

    private val _cart = MutableStateFlow<List<PosCartLine>>(emptyList())
    private val _selectedCustomerId = MutableStateFlow<String?>(null)
    private val _isSubmitting = MutableStateFlow(false)
    private val _completedSale = MutableStateFlow<SaleEntity?>(null)
    private val _message = MutableStateFlow<String?>(null)

    private var currentPrefs = UserSessionPrefs()

    val uiState: StateFlow<PosUiState> = sessionPreferences.prefs
        .flatMapLatest { p ->
            currentPrefs = p
            val orgId = p.activeOrgId
            combine(
                db.productDao().getProducts(orgId),
                db.stockDao().getBalances(orgId),
                db.customerDao().getCustomers(orgId),
                db.shiftDao().observeOpenShift(orgId),
                _cart,
                _selectedCustomerId,
                _isSubmitting,
                _completedSale,
                _message
            ) { vals ->
                @Suppress("UNCHECKED_CAST")
                val products = vals[0] as List<ProductEntity>
                @Suppress("UNCHECKED_CAST")
                val balances = vals[1] as List<com.inventra.android.data.local.entity.StockBalanceEntity>
                @Suppress("UNCHECKED_CAST")
                val customers = vals[2] as List<CustomerEntity>
                val shift = vals[3] as ShiftEntity?
                @Suppress("UNCHECKED_CAST")
                val cart = vals[4] as List<PosCartLine>
                val selectedCustId = vals[5] as String?
                val submitting = vals[6] as Boolean
                val completed = vals[7] as SaleEntity?
                val msg = vals[8] as String?

                val stockMap = balances.filter { it.warehouseId == p.activeWarehouseId }
                    .associate { it.productId to it.quantity }
                    .ifEmpty {
                        balances.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
                    }

                val selectedCustomer = customers.firstOrNull { it.id == selectedCustId }
                    ?: customers.firstOrNull { it.isDefault }
                    ?: customers.firstOrNull()

                PosUiState(
                    products = products,
                    stockByProduct = stockMap,
                    customers = customers,
                    selectedCustomer = selectedCustomer,
                    openShift = shift,
                    cart = cart,
                    isSubmitting = submitting,
                    completedSale = completed,
                    message = msg
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PosUiState())

    fun addProductToCart(product: ProductEntity) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val line = current[idx]
            val nextQty = (line.qty + 1).let { if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString() }
            current[idx] = line.copy(qtyText = nextQty)
        } else {
            val stock = uiState.value.stockByProduct[product.id] ?: 0.0
            val priceStr = if (product.sellingPrice == product.sellingPrice.toLong().toDouble()) {
                product.sellingPrice.toLong().toString()
            } else {
                "%.2f".format(product.sellingPrice)
            }
            current.add(
                PosCartLine(
                    product = product,
                    availableStock = stock,
                    priceText = priceStr,
                    qtyText = "1",
                    discountText = "0"
                )
            )
        }
        _cart.value = current
    }

    fun updateLine(productId: String, priceText: String? = null, qtyText: String? = null, discountText: String? = null) {
        _cart.value = _cart.value.map { line ->
            if (line.product.id == productId) {
                line.copy(
                    priceText = priceText ?: line.priceText,
                    qtyText = qtyText ?: line.qtyText,
                    discountText = discountText ?: line.discountText
                )
            } else line
        }
    }

    fun removeLine(productId: String) {
        _cart.value = _cart.value.filterNot { it.product.id == productId }
    }

    fun selectCustomer(customer: CustomerEntity) {
        _selectedCustomerId.value = customer.id
    }

    fun scanBarcodeOrSku(code: String, onFound: () -> Unit) {
        viewModelScope.launch {
            val found = db.productDao().getByBarcodeOrSku(currentPrefs.activeOrgId, code.trim())
            if (found != null) {
                addProductToCart(found)
                _message.value = "Added ${found.name}"
                onFound()
            } else {
                _message.value = "No product found for code '$code'"
            }
        }
    }

    fun checkout(
        paymentMethod: String,
        paymentProvider: String?,
        amountTendered: Double,
        notes: String?
    ) {
        val validLines = _cart.value.filter { it.qty > 0 }
        if (validLines.isEmpty()) {
            _message.value = "Add at least one item with quantity > 0"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val sale = repository.completeSale(
                    orgId = currentPrefs.activeOrgId,
                    branchId = currentPrefs.activeBranchId,
                    warehouseId = currentPrefs.activeWarehouseId,
                    customer = uiState.value.selectedCustomer,
                    items = validLines.map {
                        CartItemRequest(
                            product = it.product,
                            quantity = it.qty,
                            unitPrice = it.unitPrice,
                            discountAmount = it.discount
                        )
                    },
                    paymentMethod = paymentMethod,
                    paymentProvider = paymentProvider,
                    amountTendered = amountTendered,
                    notes = notes,
                    cashierName = currentPrefs.userName
                )
                _cart.value = emptyList()
                _completedSale.value = sale
            } catch (e: Exception) {
                _message.value = e.message ?: "Checkout failed"
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun dismissReceipt() {
        _completedSale.value = null
    }

    fun clearMessage() {
        _message.value = null
    }
}
