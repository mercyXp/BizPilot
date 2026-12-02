package com.inventra.android.ui.purchasing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.inventra.android.core.CurrencyFormatter
import com.inventra.android.ui.theme.*

@Composable
fun PurchasesScreen(
    onOpenDrawer: () -> Unit,
    viewModel: PurchasingViewModel = hiltViewModel()
) {
    val orders by viewModel.purchaseOrders.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val products by viewModel.products.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var showCreatePo by remember { mutableStateOf(false) }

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
                onClick = { showCreatePo = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New purchase") }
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
                title = "Purchases",
                subtitle = "Supplier orders & stock receiving (ZMW)",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (orders.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.ReceiptLong,
                            title = "No purchases yet",
                            description = "Create a purchase order when stock arrives so inventory and accounts stay in sync.",
                            actionLabel = "+ New purchase",
                            onAction = { showCreatePo = true }
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { po ->
                        val isReceived = po.status == "received"
                        InventraCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${po.documentNumber} · ${po.supplierName}", fontWeight = FontWeight.Bold)
                                        Text(CurrencyFormatter.formatDateTime(po.orderedAt), style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                    }
                                    StatusPill(
                                        text = po.status.uppercase(),
                                        textColor = if (isReceived) extras.successText else extras.warningText,
                                        backgroundColor = if (isReceived) extras.successBg else extras.warningBg
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(CurrencyFormatter.formatZmw(po.totalAmount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (!isReceived) {
                                        FilledTonalButton(onClick = { viewModel.receivePo(po) }) {
                                            Text("Receive Stock", fontSize = 12.sp)
                                        }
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

    if (showCreatePo) {
        if (suppliers.isEmpty() || products.isEmpty()) {
            AlertDialog(
                onDismissRequest = { showCreatePo = false },
                title = { Text("Setup Needed") },
                text = { Text("Ensure at least one supplier and one product exist before creating a purchase.") },
                confirmButton = { TextButton(onClick = { showCreatePo = false }) { Text("OK") } }
            )
        } else {
            var supplier by remember { mutableStateOf(suppliers.first()) }
            var product by remember { mutableStateOf(products.first()) }
            var qtyText by remember { mutableStateOf("20") }
            var costText by remember { mutableStateOf("%.2f".format(products.first().costPrice)) }
            var receiveNow by remember { mutableStateOf(true) }

            AlertDialog(
                onDismissRequest = { showCreatePo = false },
                title = { Text("New Purchase Order") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Supplier", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            suppliers.take(3).forEach { s ->
                                FilterChip(selected = supplier.id == s.id, onClick = { supplier = s }, label = { Text(s.name, fontSize = 11.sp) })
                            }
                        }
                        Text("Product", style = MaterialTheme.typography.labelMedium)
                        products.take(4).forEach { p ->
                            FilterChip(
                                selected = product.id == p.id,
                                onClick = {
                                    product = p
                                    costText = "%.2f".format(p.costPrice)
                                },
                                label = { Text(p.name, fontSize = 11.sp) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("Unit Cost") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = receiveNow, onCheckedChange = { receiveNow = it })
                            Text("Receive into stock immediately", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val qty = qtyText.toDoubleOrNull() ?: 0.0
                        val cost = costText.toDoubleOrNull() ?: 0.0
                        if (qty > 0) {
                            viewModel.createPurchaseOrder(supplier, product, qty, cost, receiveNow, null)
                            showCreatePo = false
                        }
                    }) { Text("Save Purchase") }
                },
                dismissButton = { TextButton(onClick = { showCreatePo = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
fun PurchaseReturnsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: PurchasingViewModel = hiltViewModel()
) {
    val returns by viewModel.purchaseReturns.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val products by viewModel.products.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var showCreate by remember { mutableStateOf(false) }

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
            if (suppliers.isNotEmpty() && products.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    icon = { Icon(Icons.Default.Undo, contentDescription = null) },
                    text = { Text("New return") }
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
                title = "Purchase Returns",
                subtitle = "Return goods to suppliers and reverse stock",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (returns.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Undo,
                            title = "No purchase returns yet",
                            description = "Returns to suppliers deduct stock and record supplier credit notes.",
                            actionLabel = "+ New purchase return",
                            onAction = { showCreate = true }
                        )
                    }
                } else {
                    items(returns, key = { it.id }) { r ->
                        InventraCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${r.documentNumber} · ${r.supplierName}", fontWeight = FontWeight.Bold)
                                    Text(r.reason, style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                }
                                Text(CurrencyFormatter.formatZmw(r.totalAmount), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate && suppliers.isNotEmpty() && products.isNotEmpty()) {
        var supplier by remember { mutableStateOf(suppliers.first()) }
        var product by remember { mutableStateOf(products.first()) }
        var qtyText by remember { mutableStateOf("2") }
        var reason by remember { mutableStateOf("Damaged in transit") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Purchase Return") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    suppliers.take(3).forEach { s ->
                        FilterChip(selected = supplier.id == s.id, onClick = { supplier = s }, label = { Text(s.name, fontSize = 11.sp) })
                    }
                    products.take(3).forEach { p ->
                        FilterChip(selected = product.id == p.id, onClick = { product = p }, label = { Text(p.name, fontSize = 11.sp) })
                    }
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val qty = qtyText.toDoubleOrNull() ?: 0.0
                    if (qty > 0) {
                        viewModel.createPurchaseReturn(supplier, product, qty, product.costPrice, reason)
                        showCreate = false
                    }
                }) { Text("Confirm Return") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SuppliersScreen(
    onOpenDrawer: () -> Unit,
    viewModel: PurchasingViewModel = hiltViewModel()
) {
    val suppliers by viewModel.suppliers.collectAsState()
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
                text = { Text("Add supplier") }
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
                title = "Suppliers",
                subtitle = "Vendors you purchase stock from",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (suppliers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.LocalShipping,
                            title = "No suppliers yet",
                            description = "Add a supplier to raise purchase orders and track payables.",
                            actionLabel = "+ Add supplier",
                            onAction = { showAdd = true }
                        )
                    }
                } else {
                    items(suppliers, key = { it.id }) { sup ->
                        InventraCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sup.code} · ${sup.name}", fontWeight = FontWeight.Bold)
                                    Text(
                                        text = listOfNotNull(sup.phone, sup.email, "${sup.paymentTermsDays}d terms").joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.mutedText
                                    )
                                }
                                Text(CurrencyFormatter.formatZmw(sup.balanceOwed), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var terms by remember { mutableStateOf("30") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Supplier") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Supplier Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Payment Terms (days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addSupplier(name, phone, email, terms.toIntOrNull() ?: 30)
                            showAdd = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}
