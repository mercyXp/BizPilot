package com.bizpilot.android.ui.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bizpilot.android.data.local.dao.SaleDao
import com.bizpilot.android.data.local.entity.SaleEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SalesViewModel @Inject constructor(
    private val saleDao: SaleDao
) : ViewModel() {

    private val currentOrgId = "demo-org" // temporary

    val sales: StateFlow<List<SaleEntity>> = saleDao
        .getSales(currentOrgId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
