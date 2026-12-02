package com.inventra.android.ui.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.inventra.android.core.CurrencyFormatter
import com.inventra.android.data.local.entity.OrganizationEntity
import com.inventra.android.data.sync.SyncState
import com.inventra.android.ui.theme.*

enum class HubTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    STORES("Stores", Icons.Default.Storefront),
    PLANS("Plans", Icons.Default.Payments),
    ACCOUNT("Account", Icons.Default.PersonOutline)
}

@Composable
fun HubShellScreen(
    onOpenStoreWorkspace: () -> Unit,
    onLogout: () -> Unit,
    viewModel: HubViewModel = hiltViewModel()
) {
    var activeTab by remember { mutableStateOf(HubTab.HOME) }
    var showCreateStoreDialog by remember { mutableStateOf(false) }

    val stores by viewModel.stores.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            FloatingHubBottomBar(
                activeTab = activeTab,
                onSelect = { activeTab = it }
            )
        }
    ) { padding ->
        GridBackground(modifier = Modifier.padding(padding)) {
            when (activeTab) {
                HubTab.HOME -> HubHomeTab(
                    userName = prefs.userName,
                    stores = stores,
                    onOpenStore = { org -> viewModel.openStore(org, onOpenStoreWorkspace) },
                    onCreateStore = { showCreateStoreDialog = true },
                    onViewAllStores = { activeTab = HubTab.STORES }
                )

                HubTab.STORES -> HubStoresTab(
                    stores = stores,
                    onOpenStore = { org -> viewModel.openStore(org, onOpenStoreWorkspace) },
                    onCreateStore = { showCreateStoreDialog = true }
                )

                HubTab.PLANS -> HubPlansTab(
                    activeOrg = stores.firstOrNull { it.id == prefs.activeOrgId } ?: stores.firstOrNull(),
                    onSelectPlan = { org, plan -> viewModel.updatePlan(org, plan) }
                )

                HubTab.ACCOUNT -> HubAccountTab(
                    userName = prefs.userName,
                    userEmail = prefs.userEmail,
                    userRole = prefs.userRole,
                    isDarkMode = prefs.isDarkMode,
                    isOnline = isOnline,
                    syncState = syncState,
                    lastSyncedAt = prefs.lastSyncedAt,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onSyncNow = viewModel::syncNow,
                    onLogout = onLogout
                )
            }
        }
    }

    if (showCreateStoreDialog) {
        CreateStoreDialog(
            onDismiss = { showCreateStoreDialog = false },
            onConfirm = { name, industry, branch, city, warehouse ->
                viewModel.createStore(name, industry, branch, city, warehouse) {
                    showCreateStoreDialog = false
                    onOpenStoreWorkspace()
                }
            }
        )
    }
}

@Composable
private fun FloatingHubBottomBar(
    activeTab: HubTab,
    onSelect: (HubTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LocalInventraColors.current.cardBorder),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HubTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val primary = MaterialTheme.colorScheme.primary
                    Surface(
                        onClick = { onSelect(tab) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        color = if (selected) LocalInventraColors.current.softAccentBg else Color.Transparent,
                        border = if (selected) BorderStroke(1.2.dp, primary) else null
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) primary else LocalInventraColors.current.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) primary else LocalInventraColors.current.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubHomeTab(
    userName: String,
    stores: List<OrganizationEntity>,
    onOpenStore: (OrganizationEntity) -> Unit,
    onCreateStore: () -> Unit,
    onViewAllStores: () -> Unit
) {
    val firstName = userName.trim().split(Regex("\\s+")).firstOrNull()?.ifBlank { "there" } ?: "there"
    val recentStore = stores.firstOrNull()
    val extras = LocalInventraColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Pastel Greeting Hero Card (matches Screenshot #2)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, if (extras.isDark) DarkBorder else Color(0xFFD6E0FA)),
                color = if (extras.isDark) Color(0xFF152238) else Color(0xFFEAF0FF)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = if (extras.isDark) Color(0x2260A5FA) else Color(0x66C7D8FF),
                            radius = size.height * 0.95f,
                            center = Offset(size.width * 0.16f, size.height * 0.45f)
                        )
                        drawCircle(
                            color = if (extras.isDark) Color(0x228B5CF6) else Color(0x55DDD6FE),
                            radius = size.height * 1.05f,
                            center = Offset(size.width * 0.88f, size.height * 0.52f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${CurrencyFormatter.greetingForHour()}, $firstName",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "What would you like to do today?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.mutedText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hub KPI Summary Row (from web screenshots #12/#13)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InventraCard(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(extras.softAccentBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Storefront, null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column {
                            Text("${stores.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Total stores", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                        }
                    }
                }
                InventraCard(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(extras.successBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Verified, null, tint = extras.successText)
                        }
                        Column {
                            Text("${stores.count { it.status.equals("Active", true) }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Active plans", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                        }
                    }
                }
            }
        }

        // Recently Opened Section (matches Screenshot #2)
        if (recentStore != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Recently Opened",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Your last opened store",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.mutedText
                        )
                    }
                    TextButton(onClick = onViewAllStores) {
                        Text("View all")
                    }
                }
                Spacer(Modifier.height(8.dp))
                StoreHubCard(store = recentStore, onClick = { onOpenStore(recentStore) })
            }
        }

        // All Stores section + New Store button (matches Web #12/#13)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All stores",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onCreateStore) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New store")
                }
            }
        }

        items(stores, key = { it.id }) { store ->
            StoreHubCard(store = store, onClick = { onOpenStore(store) })
        }
    }
}

@Composable
private fun StoreHubCard(
    store: OrganizationEntity,
    onClick: () -> Unit
) {
    val extras = LocalInventraColors.current
    InventraCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Storefront Awning Badge matching screenshot #2/#12
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (extras.isDark) Color(0xFF1F2937) else Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Store,
                    contentDescription = null,
                    tint = Color(0xFFEA580C),
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = store.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = store.industry,
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.mutedText
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = store.ownerRoleLabel,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        leadingIcon = Icons.Default.PersonOutline
                    )
                    StatusPill(
                        text = store.status,
                        textColor = extras.successText,
                        backgroundColor = extras.successBg,
                        leadingIcon = Icons.Default.CheckCircleOutline
                    )
                }
            }
            IconButton(onClick = onClick) {
                Icon(Icons.Default.MoreVert, contentDescription = "Open Store")
            }
        }
    }
}

@Composable
private fun HubStoresTab(
    stores: List<OrganizationEntity>,
    onOpenStore: (OrganizationEntity) -> Unit,
    onCreateStore: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(stores, search) {
        if (search.isBlank()) stores
        else stores.filter {
            it.name.contains(search, ignoreCase = true) ||
                it.industry.contains(search, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Stores", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Multi-industry workspaces in ZMW", style = MaterialTheme.typography.bodySmall, color = LocalInventraColors.current.mutedText)
                }
                Button(onClick = onCreateStore, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New store")
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search stores or industry…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.id }) { store ->
            StoreHubCard(store = store, onClick = { onOpenStore(store) })
        }
    }
}

@Composable
private fun HubPlansTab(
    activeOrg: OrganizationEntity?,
    onSelectPlan: (OrganizationEntity, String) -> Unit
) {
    val plans = listOf(
        Triple("Basic", "Free", listOf("POS & Receipts", "Sales Returns & Credit Notes", "Customer Debt Tracking", "Expense Tracker")),
        Triple("Premium", "ZMW 320 / mo", listOf("Everything in Basic", "Multi-Warehouse Stock & Transfers", "Purchases & Suppliers", "Shifts & Variance", "Reports (PDF & CSV)")),
        Triple("Enterprise", "ZMW 490 / mo", listOf("Everything in Premium", "Inventra AI Assistant", "ZRA Smart Invoice Ready", "Double-Entry Accounting & Payroll", "External Integrations"))
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Plans & Subscriptions", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "Billed in Zambian Kwacha (ZMW) · Active store: ${activeOrg?.name ?: "None"}",
                style = MaterialTheme.typography.bodySmall,
                color = LocalInventraColors.current.mutedText
            )
        }
        items(plans) { (name, price, features) ->
            val isCurrent = activeOrg?.subscriptionPlan.equals(name, ignoreCase = true)
            InventraCard(
                borderColor = if (isCurrent) MaterialTheme.colorScheme.primary else LocalInventraColors.current.cardBorder
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(price, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                        if (isCurrent) {
                            StatusPill(
                                text = "Current Plan",
                                textColor = LocalInventraColors.current.successText,
                                backgroundColor = LocalInventraColors.current.successBg
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    features.forEach { f ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            Icon(Icons.Default.CheckCircle, null, tint = InventraTeal, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(f, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (!isCurrent && activeOrg != null) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { onSelectPlan(activeOrg, name) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Switch to $name")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubAccountTab(
    userName: String,
    userEmail: String,
    userRole: String,
    isDarkMode: Boolean,
    isOnline: Boolean,
    syncState: SyncState,
    lastSyncedAt: Long,
    onToggleDarkMode: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onLogout: () -> Unit
) {
    val extras = LocalInventraColors.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Account & Sync", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item {
            InventraCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(extras.softAccentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = CurrencyFormatter.initials(userName),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(
                            text = userRole,
                            textColor = MaterialTheme.colorScheme.primary,
                            backgroundColor = extras.softAccentBg
                        )
                    }
                }
            }
        }
        item {
            InventraCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Cloud & Offline Sync", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (isOnline) "Connected to network" else "Offline — changes saved locally",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.mutedText
                            )
                        }
                        SyncStatusPill(syncState = syncState, onClick = onSyncNow)
                    }
                    if (lastSyncedAt > 0L) {
                        Text(
                            text = "Last synced: ${CurrencyFormatter.formatDateTime(lastSyncedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.mutedText
                        )
                    }
                    Button(
                        onClick = onSyncNow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sync Pending Changes Now")
                    }
                }
            }
        }
        item {
            InventraCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDarkMode(!isDarkMode) }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Dark mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Switch between light and dark workspace", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                        }
                    }
                    Switch(checked = isDarkMode, onCheckedChange = onToggleDarkMode)
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.dangerText),
                border = BorderStroke(1.dp, extras.dangerText.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CreateStoreDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, industry: String, branch: String, city: String, warehouse: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var industry by remember { mutableStateOf("Grocery Store") }
    var branch by remember { mutableStateOf("Main Branch") }
    var city by remember { mutableStateOf("Lusaka") }
    var warehouse by remember { mutableStateOf("Main Shop Floor") }
    val industries = listOf("Grocery Store", "Pharmacy", "Retail & Clothing", "Restaurant / Cafe", "Hardware & Auto", "Electronics")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Store", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Store Name") },
                    placeholder = { Text("e.g. Lusaka Fresh Mart") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Industry Pack", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    industries.take(3).forEach { item ->
                        FilterChip(
                            selected = industry == item,
                            onClick = { industry = item },
                            label = { Text(item.substringBefore(" "), fontSize = 11.sp) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    industries.drop(3).forEach { item ->
                        FilterChip(
                            selected = industry == item,
                            onClick = { industry = item },
                            label = { Text(item.substringBefore(" "), fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = branch,
                    onValueChange = { branch = it },
                    label = { Text("First Branch") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = warehouse,
                    onValueChange = { warehouse = it },
                    label = { Text("Primary Storage Center") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onConfirm(name, industry, branch, city, warehouse)
                },
                enabled = name.isNotBlank()
            ) {
                Text("Create Store (ZMW)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
