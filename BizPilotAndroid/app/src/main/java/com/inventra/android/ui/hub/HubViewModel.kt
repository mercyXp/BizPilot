package com.inventra.android.ui.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.NetworkMonitor
import com.inventra.android.core.SessionPreferences
import com.inventra.android.core.UserSessionPrefs
import com.inventra.android.data.local.dao.StoreDao
import com.inventra.android.data.local.entity.OrganizationEntity
import com.inventra.android.data.repository.InventraRepository
import com.inventra.android.data.seed.DemoDataSeeder
import com.inventra.android.data.sync.SyncCoordinator
import com.inventra.android.data.sync.SyncState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HubViewModel @Inject constructor(
    private val storeDao: StoreDao,
    private val repository: InventraRepository,
    private val sessionPreferences: SessionPreferences,
    private val syncCoordinator: SyncCoordinator,
    private val demoDataSeeder: DemoDataSeeder,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    val stores: StateFlow<List<OrganizationEntity>> = storeDao.getOrganizations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prefs: StateFlow<UserSessionPrefs> = sessionPreferences.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSessionPrefs())

    val syncState: StateFlow<SyncState> = syncCoordinator.syncState
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            demoDataSeeder.ensureSeededIfEmpty()
            syncCoordinator.refreshSyncBadge()
        }
    }

    fun openStore(org: OrganizationEntity, onOpened: () -> Unit) {
        viewModelScope.launch {
            val branches = storeDao.getBranches(org.id).first()
            val warehouses = storeDao.getWarehousesOnce(org.id)
            val branchId = branches.firstOrNull()?.id ?: ""
            val warehouseId = warehouses.firstOrNull()?.id ?: ""
            sessionPreferences.setActiveStore(org.id, branchId, warehouseId)
            storeDao.updateOrganization(org.copy(updatedAt = System.currentTimeMillis()))
            onOpened()
        }
    }

    fun createStore(
        name: String,
        industry: String,
        branchName: String,
        city: String,
        warehouseName: String,
        onCreated: () -> Unit
    ) {
        viewModelScope.launch {
            val (org, branch, wh) = repository.createStore(
                name = name,
                industry = industry,
                branchName = branchName,
                city = city,
                warehouseName = warehouseName
            )
            sessionPreferences.setActiveStore(org.id, branch.id, wh.id)
            _statusMessage.value = "Created ${org.name}"
            onCreated()
        }
    }

    fun updatePlan(org: OrganizationEntity, planName: String) {
        viewModelScope.launch {
            storeDao.updateOrganization(org.copy(subscriptionPlan = planName, updatedAt = System.currentTimeMillis()))
            _statusMessage.value = "${org.name} updated to $planName plan"
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val res = syncCoordinator.syncAll()
            _statusMessage.value = if (res.isSuccess) {
                "Synced ${res.getOrDefault(0)} pending item(s)"
            } else {
                res.exceptionOrNull()?.message ?: "Offline — changes safely queued"
            }
        }
    }

    fun toggleDarkMode(dark: Boolean) {
        viewModelScope.launch {
            sessionPreferences.setDarkMode(dark)
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }
}
