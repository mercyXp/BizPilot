package com.inventra.android.ui.store

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inventra.android.core.CurrencyFormatter
import com.inventra.android.data.local.entity.ProductEntity
import com.inventra.android.ui.theme.*

@Composable
fun StoreDashboardScreen(
    state: StoreDashboardUiState,
    onOpenDrawer: () -> Unit,
    onSwitchStore: () -> Unit,
    onNavigateModule: (StoreModuleRoute) -> Unit,
    onDismissBanner: () -> Unit,
    onQuickRestock: (ProductEntity, Double) -> Unit,
    onSyncNow: () -> Unit
) {
    val extras = LocalInventraColors.current
    var restockTarget by remember { mutableStateOf<LowStockProductUi?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Store Top Header Bar (matches Screenshot #5)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onOpenDrawer,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extras.cardBorder),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu")
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.store?.name ?: "Moses's Store",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(extras.successText)
                    )
                    Text(
                        text = "${state.activeBranch?.name ?: "Main"} · ${if (state.openShift != null) "Shift Open" else "Open"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.mutedText
                    )
                }
            }

            Surface(
                onClick = onSwitchStore,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extras.cardBorder),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Switch Store")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Dismissible Monthly Goal Banner (matches Screenshot #5)
            if (state.showMonthBanner) {
                item {
                    InventraCard(cornerRadius = 18.dp) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "A new month has begun! Let's aim for higher sales and tighter stock control.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = onDismissBanner) {
                                    Text("Got it", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Dark Slate Hero Sales Card (matches Screenshot #5)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = extras.heroCard,
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SALES · ${state.activeMonthLabel}",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            SyncStatusPill(syncState = state.syncState, onClick = onSyncNow)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = CurrencyFormatter.formatCompactZmw(state.monthRevenue),
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${state.monthSalesCount} sales this month · Today ${CurrencyFormatter.formatCompactZmw(state.todayRevenue)}",
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // 2 Quick Action Cards: Make sale & Add stock (matches Screenshot #5)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Make sale",
                        icon = Icons.Default.AddCard,
                        onClick = { onNavigateModule(StoreModuleRoute.POS) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Add stock",
                        icon = Icons.Default.Inventory,
                        onClick = { onNavigateModule(StoreModuleRoute.STOCK_LEVELS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3 KPI Mini Cards: SALES, LOW STOCK, PRODUCTS (matches Screenshot #5)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiMiniCard(
                        label = "SALES",
                        value = "${state.monthSalesCount}",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconBg = extras.softAccentBg,
                        onClick = { onNavigateModule(StoreModuleRoute.SALES) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiMiniCard(
                        label = "LOW STOCK",
                        value = "${state.lowStockItems.size}",
                        icon = Icons.Default.WarningAmber,
                        iconTint = extras.dangerText,
                        iconBg = extras.dangerBg,
                        onClick = { onNavigateModule(StoreModuleRoute.STOCK_LEVELS) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiMiniCard(
                        label = "PRODUCTS",
                        value = "${state.totalProductsCount}",
                        icon = Icons.Default.Inventory2,
                        iconTint = extras.aiText,
                        iconBg = extras.aiBg,
                        onClick = { onNavigateModule(StoreModuleRoute.PRODUCTS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // AI Quick Card
            item {
                InventraCard(
                    onClick = { onNavigateModule(StoreModuleRoute.AI_ASSISTANT) },
                    borderColor = extras.aiText.copy(alpha = 0.25f),
                    containerColor = extras.aiBg.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(extras.aiText.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = extras.aiText)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Inventra AI Insights", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = extras.aiText)
                            Text(
                                text = if (state.lowStockItems.isNotEmpty())
                                    "${state.lowStockItems.size} items need restocking · Tap for AI profit & stock plan"
                                else
                                    "Ask AI about margins, customer debts, or restock plan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = extras.aiText)
                    }
                }
            }

            // Needs Restocking Section (matches Screenshot #5)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Needs restocking",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onNavigateModule(StoreModuleRoute.STOCK_LEVELS) }) {
                        Text("Inventory ›", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (state.lowStockItems.isEmpty()) {
                item {
                    InventraCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = extras.successText)
                            Spacer(Modifier.width(10.dp))
                            Text("All inventory items are well stocked.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                items(state.lowStockItems, key = { it.product.id }) { item ->
                    LowStockRowCard(
                        item = item,
                        onClick = { restockTarget = item }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    restockTarget?.let { target ->
        QuickRestockDialog(
            item = target,
            onDismiss = { restockTarget = null },
            onConfirm = { qty ->
                onQuickRestock(target.product, qty)
                restockTarget = null
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalInventraColors.current
    InventraCard(onClick = onClick, modifier = modifier, cornerRadius = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extras.softAccentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DashboardKpiMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    InventraCard(onClick = onClick, modifier = modifier, cornerRadius = 16.dp) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalInventraColors.current.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun LowStockRowCard(
    item: LowStockProductUi,
    onClick: () -> Unit
) {
    val extras = LocalInventraColors.current
    val badgeBg = if (item.onHandQty <= 1.0) extras.warningBg else extras.softAccentBg
    val badgeText = if (item.onHandQty <= 1.0) extras.warningText else MaterialTheme.colorScheme.primary

    InventraCard(onClick = onClick, cornerRadius = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonogramBadge(
                initials = CurrencyFormatter.initials(item.product.name),
                backgroundColor = badgeBg,
                textColor = badgeText
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.product.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.onHandQty.toInt()} ${item.product.unit} in stock",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.mutedText
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(
                    text = "Low",
                    textColor = extras.dangerText,
                    backgroundColor = extras.dangerBg,
                    borderColor = extras.dangerText.copy(alpha = 0.25f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "reorder ≤ ${item.product.reorderLevel.toInt()}",
                    fontSize = 11.sp,
                    color = extras.mutedText
                )
            }
        }
    }
}

@Composable
private fun QuickRestockDialog(
    item: LowStockProductUi,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var qtyText by remember { mutableStateOf("20") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Restock · ${item.product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Current stock: ${item.onHandQty.toInt()} ${item.product.unit} (Reorder level: ${item.product.reorderLevel.toInt()})",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Quantity received (${item.product.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toDoubleOrNull() ?: 0.0
                    if (qty > 0) onConfirm(qty)
                }
            ) {
                Text("Add Stock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
