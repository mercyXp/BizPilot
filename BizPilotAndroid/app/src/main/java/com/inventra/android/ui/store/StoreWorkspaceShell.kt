package com.inventra.android.ui.store

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.inventra.android.ui.ai.AiAssistantScreen
import com.inventra.android.ui.compliance.IntegrationsScreen
import com.inventra.android.ui.compliance.SettingsScreen
import com.inventra.android.ui.compliance.ZraSmartInvoiceScreen
import com.inventra.android.ui.finance.AccountingScreen
import com.inventra.android.ui.finance.EmployeesScreen
import com.inventra.android.ui.finance.ExpensesScreen
import com.inventra.android.ui.inventory.ProductsScreen
import com.inventra.android.ui.inventory.SectionsScreen
import com.inventra.android.ui.inventory.StockLevelsScreen
import com.inventra.android.ui.inventory.StorageCentersScreen
import com.inventra.android.ui.inventory.TransfersScreen
import com.inventra.android.ui.pos.PosScreen
import com.inventra.android.ui.purchasing.PurchaseReturnsScreen
import com.inventra.android.ui.purchasing.PurchasesScreen
import com.inventra.android.ui.purchasing.SuppliersScreen
import com.inventra.android.ui.reports.ReportsScreen
import com.inventra.android.ui.sales.CustomersScreen
import com.inventra.android.ui.sales.SaleReturnsScreen
import com.inventra.android.ui.sales.SalesScreen
import com.inventra.android.ui.sales.ShiftsScreen
import com.inventra.android.ui.theme.GridBackground
import com.inventra.android.ui.theme.InventraBlue
import com.inventra.android.ui.theme.LocalInventraColors
import com.inventra.android.ui.theme.StatusPill
import kotlinx.coroutines.launch

@Composable
fun StoreWorkspaceShell(
    onExitToHub: () -> Unit,
    dashboardViewModel: StoreDashboardViewModel = hiltViewModel()
) {
    val state by dashboardViewModel.uiState.collectAsState()
    var activeRoute by remember { mutableStateOf(StoreModuleRoute.HOME) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val navigateTo: (StoreModuleRoute) -> Unit = { route ->
        activeRoute = route
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            StoreDrawerContent(
                state = state,
                activeRoute = activeRoute,
                onSelectRoute = navigateTo,
                onToggleLightMode = { light -> dashboardViewModel.toggleDarkMode(!light) },
                onSelectBranch = dashboardViewModel::selectBranch,
                onExitToHub = {
                    scope.launch { drawerState.close() }
                    onExitToHub()
                }
            )
        }
    ) {
        GridBackground {
            when (activeRoute) {
                StoreModuleRoute.HOME -> StoreDashboardScreen(
                    state = state,
                    onOpenDrawer = openDrawer,
                    onSwitchStore = onExitToHub,
                    onNavigateModule = navigateTo,
                    onDismissBanner = dashboardViewModel::dismissMonthBanner,
                    onQuickRestock = dashboardViewModel::quickRestock,
                    onSyncNow = dashboardViewModel::triggerSync
                )

                StoreModuleRoute.POS -> PosScreen(
                    onBack = { activeRoute = StoreModuleRoute.HOME },
                    onNavigateToShifts = { activeRoute = StoreModuleRoute.SHIFTS }
                )

                StoreModuleRoute.SALES -> SalesScreen(
                    onOpenDrawer = openDrawer,
                    onNewSale = { activeRoute = StoreModuleRoute.POS },
                    onOpenShifts = { activeRoute = StoreModuleRoute.SHIFTS }
                )

                StoreModuleRoute.SALE_RETURNS -> SaleReturnsScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.CUSTOMERS -> CustomersScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.SHIFTS -> ShiftsScreen(onOpenDrawer = openDrawer)

                StoreModuleRoute.PURCHASES -> PurchasesScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.PURCHASE_RETURNS -> PurchaseReturnsScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.SUPPLIERS -> SuppliersScreen(onOpenDrawer = openDrawer)

                StoreModuleRoute.PRODUCTS -> ProductsScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.STOCK_LEVELS -> StockLevelsScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.STOCK_TRANSFER -> TransfersScreen(onOpenDrawer = openDrawer, title = "Stock Transfer")
                StoreModuleRoute.STORAGE_CENTERS -> StorageCentersScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.STORAGE_TRANSFERS -> TransfersScreen(onOpenDrawer = openDrawer, title = "Storage Center Transfers")
                StoreModuleRoute.SECTIONS -> SectionsScreen(onOpenDrawer = openDrawer)

                StoreModuleRoute.EXPENSES -> ExpensesScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.ACCOUNTING -> AccountingScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.ASSISTANTS -> EmployeesScreen(onOpenDrawer = openDrawer)

                StoreModuleRoute.REPORTS -> ReportsScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.AI_ASSISTANT -> AiAssistantScreen(onOpenDrawer = openDrawer)

                StoreModuleRoute.ZRA_INVOICE -> ZraSmartInvoiceScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.INTEGRATIONS -> IntegrationsScreen(onOpenDrawer = openDrawer)
                StoreModuleRoute.SETTINGS -> SettingsScreen(onOpenDrawer = openDrawer)
            }
        }
    }
}

@Composable
private fun StoreDrawerContent(
    state: StoreDashboardUiState,
    activeRoute: StoreModuleRoute,
    onSelectRoute: (StoreModuleRoute) -> Unit,
    onToggleLightMode: (Boolean) -> Unit,
    onSelectBranch: (com.inventra.android.data.local.entity.BranchEntity) -> Unit,
    onExitToHub: () -> Unit
) {
    val extras = LocalInventraColors.current
    val grouped = remember { StoreModuleRoute.entries.groupBy { it.section } }

    ModalDrawerSheet(
        modifier = Modifier.width(300.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Store Header matching Screenshot #4
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InventraBlue,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = Color.White)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.store?.name ?: "Moses's Store",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusPill(
                        text = state.store?.ownerRoleLabel ?: "Store Owner",
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        leadingIcon = Icons.Default.PersonOutline
                    )
                }
            }

            if (state.branches.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.branches.take(3).forEach { branch ->
                        val selected = branch.id == state.activeBranch?.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectBranch(branch) },
                            label = { Text(branch.name, fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }
            }

            HorizontalDivider(color = extras.cardBorder)

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                StoreNavSection.entries.forEach { section ->
                    val itemsForSection = grouped[section].orEmpty()
                    if (section != StoreNavSection.DASHBOARD) {
                        item {
                            Text(
                                text = section.title.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = extras.mutedText,
                                modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                    }
                    items(itemsForSection, key = { it.name }) { route ->
                        val selected = route == activeRoute
                        val primary = MaterialTheme.colorScheme.primary
                        Surface(
                            onClick = { onSelectRoute(route) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) extras.softAccentBg else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, primary.copy(alpha = 0.2f)) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(primary)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) primary.copy(alpha = 0.14f) else extras.softAccentBg.copy(alpha = 0.7f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = route.icon,
                                        contentDescription = null,
                                        tint = if (selected) primary else extras.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = route.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = extras.cardBorder)

            // Drawer Footer: Light/Dark mode toggle + Switch Store + Version (matches Screenshot #4)
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleLightMode(state.isDarkMode) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (state.isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = extras.mutedText
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Light mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    Switch(
                        checked = !state.isDarkMode,
                        onCheckedChange = { onToggleLightMode(it) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inventra · v1.0.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.mutedText
                    )
                    TextButton(onClick = onExitToHub) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stores", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
