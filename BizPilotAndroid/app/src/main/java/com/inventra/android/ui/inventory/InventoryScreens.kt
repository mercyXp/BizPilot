package com.inventra.android.ui.inventory

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.inventra.android.core.CurrencyFormatter
import com.inventra.android.data.local.entity.ProductEntity
import com.inventra.android.data.local.entity.SectionEntity
import com.inventra.android.data.local.entity.WarehouseEntity
import com.inventra.android.ui.theme.*

// =========================================================================
// 1. PRODUCTS CATALOGUE SCREEN
// =========================================================================

@Composable
fun ProductsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val products by viewModel.products.collectAsState()
    val balances by viewModel.balances.collectAsState()
    val sections by viewModel.sections.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var query by remember { mutableStateOf("") }
    var selectedSectionId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val stockByProduct = remember(balances) {
        balances.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }

    val filtered = remember(products, query, selectedSectionId) {
        products.filter { p ->
            val matchesSec = selectedSectionId == null || p.sectionId == selectedSectionId
            val matchesQuery = query.isBlank() ||
                p.name.contains(query, ignoreCase = true) ||
                (p.sku?.contains(query, ignoreCase = true) == true) ||
                (p.barcode?.contains(query, ignoreCase = true) == true)
            matchesSec && matchesQuery
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New product") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
        ) {
            FloatingModuleTopBar(
                title = "Products",
                subtitle = "${products.size} items in catalogue · ZMW",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search name, SKU or barcode…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (sections.isNotEmpty()) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedSectionId == null,
                                onClick = { selectedSectionId = null },
                                label = { Text("All", fontSize = 11.sp) }
                            )
                            sections.take(4).forEach { sec ->
                                FilterChip(
                                    selected = selectedSectionId == sec.id,
                                    onClick = { selectedSectionId = sec.id },
                                    label = { Text(sec.name, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Inventory2,
                            title = "No products yet",
                            description = "Add items before you can sell, count stock or transfer between centres.",
                            actionLabel = "+ New product",
                            onAction = { showAddDialog = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { p ->
                        val qty = stockByProduct[p.id] ?: 0.0
                        val low = p.trackInventory && qty <= p.reorderLevel
                        InventraCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MonogramBadge(
                                    initials = CurrencyFormatter.initials(p.name),
                                    backgroundColor = if (low) extras.warningBg else extras.softAccentBg,
                                    textColor = if (low) extras.warningText else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = listOfNotNull(p.sku, p.category, "${p.unit}").joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.mutedText
                                    )
                                    Text(
                                        text = "Sell ${CurrencyFormatter.formatZmw(p.sellingPrice)} · Cost ${CurrencyFormatter.formatZmw(p.costPrice)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    StatusPill(
                                        text = "${qty.toInt()} ${p.unit}",
                                        textColor = if (low) extras.dangerText else extras.successText,
                                        backgroundColor = if (low) extras.dangerBg else extras.successBg
                                    )
                                    if (!p.isSynced) {
                                        Spacer(Modifier.height(4.dp))
                                        Text("Pending sync", fontSize = 10.sp, color = extras.warningText)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddProductModal(
            sections = sections,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, sku, barcode, cat, secId, unit, cost, sell, reorder, stock ->
                viewModel.addProduct(name, sku, barcode, cat, secId, unit, cost, sell, reorder, stock)
                showAddDialog = false
            }
        )
    }
}

// =========================================================================
// 2. STOCK LEVELS & ADJUSTMENTS SCREEN
// =========================================================================

@Composable
fun StockLevelsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val products by viewModel.products.collectAsState()
    val balances by viewModel.balances.collectAsState()
    val movements by viewModel.movements.collectAsState()
    val warehouses by viewModel.warehouses.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var selectedWarehouse by remember(warehouses) { mutableStateOf(warehouses.firstOrNull()) }
    var filterLowOnly by remember { mutableStateOf(false) }
    var adjustTarget by remember { mutableStateOf<ProductEntity?>(null) }

    LaunchedEffect(warehouses) {
        if (selectedWarehouse == null && warehouses.isNotEmpty()) {
            selectedWarehouse = warehouses.first()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val whId = selectedWarehouse?.id
    val qtyMap = remember(balances, whId) {
        if (whId == null) {
            balances.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        } else {
            balances.filter { it.warehouseId == whId }.associate { it.productId to it.quantity }
        }
    }

    val stockValue = products.sumOf { p -> (qtyMap[p.id] ?: 0.0) * p.costPrice }
    val filtered = products.filter { p ->
        !filterLowOnly || (qtyMap[p.id] ?: 0.0) <= p.reorderLevel
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
        ) {
            FloatingModuleTopBar(
                title = "Stock Levels",
                subtitle = "On-hand valuation: ${CurrencyFormatter.formatZmw(stockValue)}",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (warehouses.isNotEmpty()) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            warehouses.forEach { wh ->
                                FilterChip(
                                    selected = selectedWarehouse?.id == wh.id,
                                    onClick = { selectedWarehouse = wh },
                                    label = { Text(wh.name, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !filterLowOnly,
                            onClick = { filterLowOnly = false },
                            label = { Text("All (${products.size})") }
                        )
                        FilterChip(
                            selected = filterLowOnly,
                            onClick = { filterLowOnly = true },
                            label = { Text("Low Stock (${products.count { (qtyMap[it.id] ?: 0.0) <= it.reorderLevel }})") }
                        )
                    }
                }

                items(filtered, key = { it.id }) { p ->
                    val qty = qtyMap[p.id] ?: 0.0
                    val low = qty <= p.reorderLevel
                    InventraCard(onClick = { adjustTarget = p }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "Value: ${CurrencyFormatter.formatZmw(qty * p.costPrice)} · Reorder ≤ ${p.reorderLevel.toInt()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.mutedText
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    text = "${qty.toInt()} ${p.unit}",
                                    textColor = if (low) extras.dangerText else extras.successText,
                                    backgroundColor = if (low) extras.dangerBg else extras.successBg
                                )
                                Icon(Icons.Default.Edit, contentDescription = "Adjust", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (movements.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Recent Stock Movements (Append-Only Audit)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(movements.take(15), key = { it.id }) { mov ->
                        val prodName = products.firstOrNull { it.id == mov.productId }?.name ?: "Product"
                        InventraCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$prodName · ${mov.movementType.uppercase()}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(mov.notes ?: CurrencyFormatter.formatDateTime(mov.occurredAt), style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                }
                                Text(
                                    text = if (mov.quantityDelta >= 0) "+${mov.quantityDelta.toInt()}" else "${mov.quantityDelta.toInt()}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (mov.quantityDelta >= 0) extras.successText else extras.dangerText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    adjustTarget?.let { product ->
        val activeWh = selectedWarehouse ?: warehouses.firstOrNull()
        var deltaText by remember { mutableStateOf("10") }
        var type by remember { mutableStateOf("purchase") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { adjustTarget = null },
            title = { Text("Adjust Stock · ${product.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Storage center: ${activeWh?.name ?: "Default"}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("purchase" to "Receive (+)", "adjustment" to "Adjust", "damage" to "Damage (-)").forEach { (k, label) ->
                            FilterChip(selected = type == k, onClick = { type = k }, label = { Text(label, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(
                        value = deltaText,
                        onValueChange = { deltaText = it },
                        label = { Text(if (type == "damage") "Damaged Qty" else "Quantity Change (+/-)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Reason / Reference") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val raw = deltaText.toDoubleOrNull() ?: 0.0
                    val delta = if (type == "damage" && raw > 0) -raw else raw
                    if (delta != 0.0 && activeWh != null) {
                        viewModel.adjustStock(activeWh.id, product, delta, type, notes)
                        adjustTarget = null
                    }
                }) { Text("Save Movement") }
            },
            dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text("Cancel") } }
        )
    }
}

// =========================================================================
// 3. STOCK TRANSFERS & STORAGE CENTER TRANSFERS SCREEN
// =========================================================================

@Composable
fun TransfersScreen(
    onOpenDrawer: () -> Unit,
    title: String = "Stock Transfer",
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val transfers by viewModel.transfers.collectAsState()
    val warehouses by viewModel.warehouses.collectAsState()
    val products by viewModel.products.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var showNewTransfer by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (warehouses.size >= 2 && products.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showNewTransfer = true },
                    icon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
                    text = { Text("New transfer") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
        ) {
            FloatingModuleTopBar(
                title = title,
                subtitle = "Move stock between storage centers",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (warehouses.size < 2) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Warehouse,
                            title = "Add a second storage centre",
                            description = "Add at least two storage centres to transfer stock between locations."
                        )
                    }
                } else if (transfers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.SwapHoriz,
                            title = "No transfers yet",
                            description = "Move quantities between your main shop floor and backroom or branches.",
                            actionLabel = "+ New transfer",
                            onAction = { showNewTransfer = true }
                        )
                    }
                } else {
                    items(transfers, key = { it.id }) { t ->
                        InventraCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(t.documentNumber, fontWeight = FontWeight.Bold)
                                    Text("${t.sourceWarehouseName} → ${t.destWarehouseName}", style = MaterialTheme.typography.bodySmall)
                                    Text(CurrencyFormatter.formatDateTime(t.createdAt), style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                }
                                StatusPill(t.status.uppercase(), extras.successText, extras.successBg)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewTransfer && warehouses.size >= 2 && products.isNotEmpty()) {
        var source by remember { mutableStateOf(warehouses[0]) }
        var dest by remember { mutableStateOf(warehouses[1]) }
        var product by remember { mutableStateOf(products[0]) }
        var qtyText by remember { mutableStateOf("5") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNewTransfer = false },
            title = { Text("Transfer Stock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("From: ${source.name} → To: ${dest.name}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        warehouses.forEach { w ->
                            FilterChip(
                                selected = source.id == w.id,
                                onClick = {
                                    source = w
                                    if (dest.id == w.id) dest = warehouses.first { it.id != w.id }
                                },
                                label = { Text("From: ${w.name}", fontSize = 10.sp) }
                            )
                        }
                    }
                    Text("Product", style = MaterialTheme.typography.labelMedium)
                    products.take(4).forEach { p ->
                        FilterChip(selected = product.id == p.id, onClick = { product = p }, label = { Text(p.name, fontSize = 11.sp) })
                    }
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Quantity (${product.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Transfer note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val qty = qtyText.toDoubleOrNull() ?: 0.0
                    if (qty > 0 && source.id != dest.id) {
                        viewModel.transferStock(source, dest, product, qty, notes)
                        showNewTransfer = false
                    }
                }) { Text("Transfer Now") }
            },
            dismissButton = { TextButton(onClick = { showNewTransfer = false }) { Text("Cancel") } }
        )
    }
}

// =========================================================================
// 4. STORAGE CENTERS & SECTIONS SCREENS
// =========================================================================

@Composable
fun StorageCentersScreen(
    onOpenDrawer: () -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val warehouses by viewModel.warehouses.collectAsState()
    val balances by viewModel.balances.collectAsState()
    val products by viewModel.products.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var showAdd by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New centre") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
        ) {
            FloatingModuleTopBar(
                title = "Storage Centers",
                subtitle = "Warehouses, back rooms and stock locations",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(warehouses, key = { it.id }) { wh ->
                    val whBals = balances.filter { it.warehouseId == wh.id }
                    val units = whBals.sumOf { it.quantity }
                    val valZmw = whBals.sumOf { b ->
                        val p = products.firstOrNull { it.id == b.productId }
                        b.quantity * (p?.costPrice ?: b.averageCost)
                    }
                    InventraCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(wh.name, fontWeight = FontWeight.Bold)
                                    if (wh.isDefault) {
                                        StatusPill("Default", MaterialTheme.colorScheme.primary, extras.softAccentBg)
                                    }
                                }
                                Text(
                                    text = "${wh.code ?: "WH"} · ${units.toInt()} total units",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.mutedText
                                )
                            }
                            Text(CurrencyFormatter.formatZmw(valZmw), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Storage Center") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. WH-03)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addStorageCenter(name, code)
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SectionsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val sections by viewModel.sections.collectAsState()
    val products by viewModel.products.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var showAdd by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New section") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
        ) {
            FloatingModuleTopBar(
                title = "Sections",
                subtitle = "Departments like Bakery, Groceries, Pharmacy",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sections, key = { it.id }) { sec ->
                    val count = products.count { it.sectionId == sec.id }
                    InventraCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sec.name, fontWeight = FontWeight.Bold)
                                if (sec.description.isNotBlank()) {
                                    Text(sec.description, style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                }
                            }
                            StatusPill("$count items", MaterialTheme.colorScheme.primary, extras.softAccentBg)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Shop Section") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Section Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addSection(name, desc)
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AddProductModal(
    sections: List<SectionEntity>,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String, sku: String, barcode: String, category: String,
        sectionId: String?, unit: String, cost: Double, sell: Double, reorder: Double, initialStock: Double
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var sectionId by remember { mutableStateOf(sections.firstOrNull()?.id) }
    var unit by remember { mutableStateOf("pcs") }
    var cost by remember { mutableStateOf("10") }
    var sell by remember { mutableStateOf("15") }
    var reorder by remember { mutableStateOf("10") }
    var initialStock by remember { mutableStateOf("20") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Product (ZMW)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("Barcode") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost (ZMW)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sell, onValueChange = { sell = it }, label = { Text("Price (ZMW)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = initialStock, onValueChange = { initialStock = it }, label = { Text("Opening Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = reorder, onValueChange = { reorder = it }, label = { Text("Reorder Level") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(
                            name, sku, barcode, category, sectionId, unit,
                            cost.toDoubleOrNull() ?: 0.0,
                            sell.toDoubleOrNull() ?: 0.0,
                            reorder.toDoubleOrNull() ?: 10.0,
                            initialStock.toDoubleOrNull() ?: 0.0
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Save Product") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
