package com.inventra.android.ui.compliance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventra.android.core.SessionPreferences
import com.inventra.android.core.UserSessionPrefs
import com.inventra.android.data.remote.SupabaseProvider
import com.inventra.android.data.sync.SyncCoordinator
import com.inventra.android.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ComplianceSettingsViewModel @Inject constructor(
    private val sessionPreferences: SessionPreferences,
    private val syncCoordinator: SyncCoordinator
) : ViewModel() {

    val prefs: StateFlow<UserSessionPrefs> = sessionPreferences.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSessionPrefs())

    val syncState = syncCoordinator.syncState

    fun saveCompliance(tpin: String, vatRate: Double, footer: String) {
        viewModelScope.launch {
            sessionPreferences.updateStoreCompliance(tpin.trim(), vatRate, footer.trim())
        }
    }

    fun setBarcodeAutoMode(enabled: Boolean) {
        viewModelScope.launch { sessionPreferences.setBarcodeAutoMode(enabled) }
    }

    fun setDarkMode(dark: Boolean) {
        viewModelScope.launch { sessionPreferences.setDarkMode(dark) }
    }

    fun syncNow() {
        viewModelScope.launch { syncCoordinator.syncAll() }
    }
}

@Composable
fun ZraSmartInvoiceScreen(
    onOpenDrawer: () -> Unit,
    viewModel: ComplianceSettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.prefs.collectAsState()
    val extras = LocalInventraColors.current
    var tpin by remember(prefs.zraTpin) { mutableStateOf(prefs.zraTpin) }
    var vat by remember(prefs.defaultVatRate) { mutableStateOf(prefs.defaultVatRate.toString()) }
    var footer by remember(prefs.receiptFooter) { mutableStateOf(prefs.receiptFooter) }
    var savedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        FloatingModuleTopBar(
            title = "ZRA Smart Invoice",
            subtitle = "Zambia Revenue Authority compliance & VAT settings",
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                InventraCard(borderColor = extras.warningText.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = extras.warningText)
                        Column {
                            Text("VSDC Fiscalization Ready", fontWeight = FontWeight.Bold)
                            Text(
                                "All POS sales generate local ZRA reference numbers while offline and queue for fiscal submission when connected.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.mutedText
                            )
                        }
                    }
                }
            }

            item {
                InventraCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Taxpayer & Receipt Config", fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = tpin, onValueChange = { tpin = it }, label = { Text("ZRA TPIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = vat,
                            onValueChange = { vat = it },
                            label = { Text("Standard VAT Rate (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Receipt Footer Message") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                viewModel.saveCompliance(tpin, vat.toDoubleOrNull() ?: 16.0, footer)
                                savedBanner = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save ZRA Settings")
                        }
                        if (savedBanner) {
                            Text("Saved ZRA configuration.", color = extras.successText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IntegrationsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: ComplianceSettingsViewModel = hiltViewModel()
) {
    val extras = LocalInventraColors.current
    val syncState by viewModel.syncState.collectAsState()

    val integrations = remember {
        listOf(
            Triple("MTN MoMo Business", "Accept mobile money till payments in ZMW", true),
            Triple("Airtel Money Merchant", "Reconcile Airtel merchant collections", true),
            Triple("Zamtel Kwacha", "Local mobile wallet acceptance", false),
            Triple("Bluetooth Thermal Printer", "58mm / 80mm ESC-POS receipt printing", true),
            Triple("Supabase Cloud Sync", if (SupabaseProvider.isConfigured) "Connected to project" else "Waiting for SUPABASE_ANON_KEY", SupabaseProvider.isConfigured)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        FloatingModuleTopBar(
            title = "Integrations",
            subtitle = "Mobile money, printers, scanners & cloud sync",
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                InventraCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Cloud Sync Engine", fontWeight = FontWeight.Bold)
                            Text("Offline Room → Supabase Postgrest", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                        }
                        SyncStatusPill(syncState = syncState, onClick = viewModel::syncNow)
                    }
                }
            }

            integrations.forEach { (name, desc, ready) ->
                item {
                    InventraCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, fontWeight = FontWeight.Bold)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                            }
                            StatusPill(
                                text = if (ready) "Ready" else "Setup",
                                textColor = if (ready) extras.successText else extras.warningText,
                                backgroundColor = if (ready) extras.successBg else extras.warningBg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: ComplianceSettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.prefs.collectAsState()
    val extras = LocalInventraColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        FloatingModuleTopBar(
            title = "Settings",
            subtitle = "Hardware, theme, currency & offline sync",
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                InventraCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Start New Sale in Barcode Mode", fontWeight = FontWeight.SemiBold)
                                Text("Keep scanner focus active at POS counter", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                            }
                            Switch(checked = prefs.barcodeAutoMode, onCheckedChange = viewModel::setBarcodeAutoMode)
                        }
                        HorizontalDivider(color = extras.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Dark Mode", fontWeight = FontWeight.SemiBold)
                                Text("Matches web dark workspace", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                            }
                            Switch(checked = prefs.isDarkMode, onCheckedChange = viewModel::setDarkMode)
                        }
                        HorizontalDivider(color = extras.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Default Currency", fontWeight = FontWeight.SemiBold)
                            StatusPill("ZMW · Zambian Kwacha", MaterialTheme.colorScheme.primary, extras.softAccentBg)
                        }
                    }
                }
            }
        }
    }
}
