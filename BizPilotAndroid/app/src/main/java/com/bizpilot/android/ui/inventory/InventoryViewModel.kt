package com.bizpilot.android.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bizpilot.android.data.local.dao.ProductDao
import com.bizpilot.android.data.local.entity.ProductEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val productDao: ProductDao
) : ViewModel() {

    // TODO: Get current organization ID from a session/preferences store
    private val currentOrgId = "demo-org" // temporary

    val products: StateFlow<List<ProductEntity>> = productDao
        .getProducts(currentOrgId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    fun addProduct(name: String, sku: String, sellingPrice: Double) {
        viewModelScope.launch {
            val product = ProductEntity(
                id = UUID.randomUUID().toString(),
                organizationId = currentOrgId,
                name = name,
                sku = sku.ifBlank { null },
                sellingPrice = sellingPrice,
                isSynced = false,
                pendingAction = "create"
            )
            productDao.insert(product)
            // Later: trigger sync worker
        }
    }
}
