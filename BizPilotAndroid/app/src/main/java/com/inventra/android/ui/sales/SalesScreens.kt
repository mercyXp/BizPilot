package com.inventra.android.ui.sales

import androidx.compose.foundation.BorderStroke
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
import com.inventra.android.data.local.entity.CustomerEntity
import com.inventra.android.data.local.entity.SaleEntity
import com.inventra.android.data.local.entity.ShiftEntity
import com.inventra.android.ui.theme.*

// =========================================================================
// 1. SALES SCREEN (Mobile version of Web Screenshot #8)
// =========================================================================

@Composable
fun SalesScreen(
    onOpenDrawer: () -> Unit,
    onNewSale: () -> Unit,
    onOpenShifts: () -> Unit,
    viewModel: SalesOperationsViewModel = hiltViewModel()
) {
    val sales by viewModel.sales.collectAsState()
    val openShift by viewModel.openShift.collectAsState()
    val selectedItems by viewModel.selectedSaleItems.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var statusFilter by remember { mutableStateOf("All") }
    var inspectedSale by remember { mutableStateOf<SaleEntity?>(null) }
    var showOpenShiftDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val filtered = remember(sales, statusFilter) {
        when (statusFilter) {
            "Completed" -> sales.filter { it.status == "completed" }
            "Refunded" -> sales.filter { it.status == "refunded" }
            "Pending Sync" -> sales.filter { !it.isSynced }
            else -> sales
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewSale,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New sale") }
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
                title = "Sales",
                subtitle = "All sales recorded for this store",
                onOpenDrawer = onOpenDrawer,
                actions = {
                    IconButton(onClick = viewModel::refreshSync) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Shift Banner matching Web Screenshot #8
                item {
                    ShiftNoticeBanner(
                        openShift = openShift,
                        onOpenShiftClick = { showOpenShiftDialog = true },
                        onViewShiftClick = onOpenShifts
                    )
                }

                // Filter Chips
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Completed", "Refunded", "Pending Sync").forEach { filter ->
                            FilterChip(
                                selected = statusFilter == filter,
                                onClick = { statusFilter = filter },
                                label = { Text(filter, fontSize = 12.sp) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Payments,
                            title = "No sales yet",
                            description = "Record your first sale to start tracking revenue from this store.",
                            actionLabel = "+ Record your first sale",
                            onAction = onNewSale
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { sale ->
                        InventraCard(
                            onClick = {
                                viewModel.loadSaleItems(sale.id)
                                inspectedSale = sale
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = sale.documentNumber ?: "Sale",
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusPill(
                                            text = sale.status.replaceFirstChar { it.uppercase() },
                                            textColor = if (sale.status == "refunded") extras.warningText else extras.successText,
                                            backgroundColor = if (sale.status == "refunded") extras.warningBg else extras.successBg
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${sale.customerName} · ${sale.paymentProvider ?: sale.paymentMethod.uppercase()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.mutedText
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatDateTime(sale.soldAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.mutedText
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = CurrencyFormatter.formatZmw(sale.total),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (sale.isSynced) "Synced" else "Pending sync",
                                        fontSize = 11.sp,
                                        color = if (sale.isSynced) extras.successText else extras.warningText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showOpenShiftDialog) {
        OpenShiftDialog(
            onDismiss = { showOpenShiftDialog = false },
            onConfirm = { floatAmt ->
                viewModel.openShift(floatAmt)
                showOpenShiftDialog = false
            }
        )
    }

    inspectedSale?.let { sale ->
        AlertDialog(
            onDismissRequest = { inspectedSale = null },
            title = { Text("${sale.documentNumber ?: "Sale"} · ${CurrencyFormatter.formatZmw(sale.total)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Customer: ${sale.customerName}", style = MaterialTheme.typography.bodySmall)
                    Text("Date: ${CurrencyFormatter.formatDateTime(sale.soldAt)}", style = MaterialTheme.typography.bodySmall)
                    Text("Payment: ${sale.paymentProvider ?: sale.paymentMethod}", style = MaterialTheme.typography.bodySmall)
                    Text("ZRA Ref: ${sale.zraInvoiceNumber ?: "—"}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    selectedItems.forEach { item ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.quantity.toInt()}× ${item.productName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(CurrencyFormatter.formatZmw(item.lineTotal), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedSale = null }) { Text("Close") }
            }
        )
    }
}

// =========================================================================
// 2. SALE RETURNS SCREEN (Mobile version of Web Screenshot #9)
// =========================================================================

@Composable
fun SaleReturnsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: SalesOperationsViewModel = hiltViewModel()
) {
    val returns by viewModel.saleReturns.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val selectedSaleItems by viewModel.selectedSaleItems.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var showCreateReturn by remember { mutableStateOf(false) }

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
                onClick = { showCreateReturn = true },
                icon = { Icon(Icons.Default.AssignmentReturn, contentDescription = null) },
                text = { Text("New return") }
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
                title = "Sales Returns",
                subtitle = "Process customer refunds & returned items",
                onOpenDrawer = onOpenDrawer,
                actions = {
                    IconButton(onClick = viewModel::refreshSync) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (returns.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.AssignmentReturn,
                            title = "No returns yet",
                            description = "When you process a refund, it will appear here so you can keep track of every return.",
                            actionLabel = "+ New return",
                            onAction = { showCreateReturn = true }
                        )
                    }
                } else {
                    items(returns, key = { it.id }) { ret ->
                        InventraCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ret.returnNumber} · ${ret.saleDocumentNumber}", fontWeight = FontWeight.Bold)
                                    Text("${ret.customerName} · ${ret.reason}", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                    Text(
                                        text = "${if (ret.restock) "Restocked" else "Not restocked"} · ${CurrencyFormatter.formatDateTime(ret.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.mutedText
                                    )
                                }
                                Text(
                                    text = "-${CurrencyFormatter.formatZmw(ret.totalRefund)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = extras.dangerText
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreateReturn) {
        val eligibleSales = sales.filter { it.status == "completed" }
        var pickedSale by remember { mutableStateOf(eligibleSales.firstOrNull()) }
        var reason by remember { mutableStateOf("Customer changed mind") }
        var restock by remember { mutableStateOf(true) }

        LaunchedEffect(pickedSale?.id) {
            pickedSale?.let { viewModel.loadSaleItems(it.id) }
        }

        AlertDialog(
            onDismissRequest = { showCreateReturn = false },
            title = { Text("New Sale Return") },
            text = {
                if (eligibleSales.isEmpty()) {
                    Text("No completed sales available to return yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Select Sale", style = MaterialTheme.typography.labelMedium)
                        eligibleSales.take(4).forEach { s ->
                            FilterChip(
                                selected = pickedSale?.id == s.id,
                                onClick = { pickedSale = s },
                                label = { Text("${s.documentNumber} · ${CurrencyFormatter.formatZmw(s.total)}", fontSize = 11.sp) }
                            )
                        }
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Reason") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = restock, onCheckedChange = { restock = it })
                            Text("Return items back to inventory", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                if (eligibleSales.isNotEmpty() && pickedSale != null) {
                    Button(
                        onClick = {
                            val sale = pickedSale!!
                            viewModel.processReturn(
                                sale = sale,
                                itemsToReturn = selectedSaleItems.map { it to it.quantity },
                                reason = reason,
                                restock = restock,
                                refundMethod = sale.paymentMethod
                            )
                            showCreateReturn = false
                        }
                    ) {
                        Text("Process Refund")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateReturn = false }) { Text("Cancel") }
            }
        )
    }
}

// =========================================================================
// 3. CUSTOMERS SCREEN (Mobile version of Web Screenshot #10)
// =========================================================================

@Composable
fun CustomersScreen(
    onOpenDrawer: () -> Unit,
    viewModel: SalesOperationsViewModel = hiltViewModel()
) {
    val customers by viewModel.customers.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf(0) } // 0 = All, 1 = Owes money
    var showAddDialog by remember { mutableStateOf(false) }
    var paymentCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val debtorsCount = customers.count { it.outstandingBalance > 0 }
    val totalOwed = customers.sumOf { it.outstandingBalance }

    val filtered = remember(customers, search, filterTab) {
        customers.filter { c ->
            val matchesTab = filterTab == 0 || c.outstandingBalance > 0
            val matchesQuery = search.isBlank() ||
                c.name.contains(search, ignoreCase = true) ||
                (c.phone?.contains(search, ignoreCase = true) == true) ||
                (c.email?.contains(search, ignoreCase = true) == true) ||
                (c.tpin?.contains(search, ignoreCase = true) == true) ||
                c.code.contains(search, ignoreCase = true)
            matchesTab && matchesQuery
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Add customer") }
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
                title = "Customers",
                subtitle = "Keep a customer list and record who bought what",
                onOpenDrawer = onOpenDrawer,
                actions = {
                    IconButton(onClick = viewModel::refreshSync) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Search Bar matching Screenshot #10
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search by name, phone, email or TPIN") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Filter Tabs + Owed Total matching Screenshot #10
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = filterTab == 0,
                                onClick = { filterTab = 0 },
                                label = { Text("All customers (${customers.size})") }
                            )
                            FilterChip(
                                selected = filterTab == 1,
                                onClick = { filterTab = 1 },
                                label = { Text("Owes money ($debtorsCount)") }
                            )
                        }
                        Text(
                            text = "Owed to you in all: ${CurrencyFormatter.formatZmw(totalOwed)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (totalOwed > 0) extras.warningText else extras.successText
                        )
                    }
                }

                items(filtered, key = { it.id }) { customer ->
                    InventraCard(onClick = { if (customer.outstandingBalance > 0) paymentCustomer = customer }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(customer.code, fontSize = 12.sp, color = extras.mutedText, fontWeight = FontWeight.SemiBold)
                                    Text(customer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (customer.isDefault) {
                                        StatusPill(
                                            text = "Default",
                                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = if (customer.outstandingBalance > 0) CurrencyFormatter.formatZmw(customer.outstandingBalance) else "—",
                                    fontWeight = FontWeight.Bold,
                                    color = if (customer.outstandingBalance > 0) extras.warningText else extras.mutedText
                                )
                            }
                            if (!customer.phone.isNullOrBlank() || !customer.tpin.isNullOrBlank() || !customer.address.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = listOfNotNull(
                                        customer.phone,
                                        customer.tpin?.let { "TPIN: $it" },
                                        customer.address
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.mutedText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (customer.outstandingBalance > 0) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Tap to record debt payment (Limit: ${CurrencyFormatter.formatZmw(customer.creditLimit)})",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddCustomerDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, phone, email, tpin, address, limit ->
                viewModel.addCustomer(name, phone, email, tpin, address, limit)
                showAddDialog = false
            }
        )
    }

    paymentCustomer?.let { c ->
        var amountText by remember { mutableStateOf("%.2f".format(c.outstandingBalance)) }
        AlertDialog(
            onDismissRequest = { paymentCustomer = null },
            title = { Text("Record Payment · ${c.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Outstanding balance: ${CurrencyFormatter.formatZmw(c.outstandingBalance)}")
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount Paid (ZMW)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            viewModel.recordCustomerPayment(c, amt)
                            paymentCustomer = null
                        }
                    }
                ) { Text("Save Payment") }
            },
            dismissButton = {
                TextButton(onClick = { paymentCustomer = null }) { Text("Cancel") }
            }
        )
    }
}

// =========================================================================
// 4. SHIFTS SCREEN (Mobile version of Web Screenshot #11)
// =========================================================================

@Composable
fun ShiftsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: SalesOperationsViewModel = hiltViewModel()
) {
    val shifts by viewModel.shifts.collectAsState()
    val openShift by viewModel.openShift.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var statusFilter by remember { mutableStateOf("All") }
    var showOpenDialog by remember { mutableStateOf(false) }
    var showCloseDialog by remember { mutableStateOf(false) }
    var showCashMoveDialog by remember { mutableStateOf<Boolean?>(null) } // true=in, false=out

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val filtered = remember(shifts, statusFilter) {
        when (statusFilter) {
            "Open" -> shifts.filter { it.status == "open" }
            "Closed" -> shifts.filter { it.status == "closed" }
            else -> shifts
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        FloatingModuleTopBar(
            title = "Shifts",
            subtitle = "Every cashier's shifts, newest first",
            onOpenDrawer = onOpenDrawer,
            actions = {
                IconButton(onClick = viewModel::refreshSync) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                if (openShift == null) {
                    ShiftNoticeBanner(
                        openShift = null,
                        onOpenShiftClick = { showOpenDialog = true },
                        onViewShiftClick = {}
                    )
                } else {
                    val shift = openShift!!
                    InventraCard(borderColor = extras.successText.copy(alpha = 0.4f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Active Shift · ${shift.cashierName}", fontWeight = FontWeight.Bold)
                                StatusPill("Open", extras.successText, extras.successBg)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Opening Float: ${CurrencyFormatter.formatZmw(shift.openingFloat)}", style = MaterialTheme.typography.bodySmall)
                            Text("Cash Sales: ${CurrencyFormatter.formatZmw(shift.cashSalesTotal)}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Expected Cash in Drawer: ${CurrencyFormatter.formatZmw(shift.expectedCash)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { showCashMoveDialog = true }, modifier = Modifier.weight(1f)) {
                                    Text("Cash In", fontSize = 12.sp)
                                }
                                OutlinedButton(onClick = { showCashMoveDialog = false }, modifier = Modifier.weight(1f)) {
                                    Text("Cash Out", fontSize = 12.sp)
                                }
                                Button(onClick = { showCloseDialog = true }, modifier = Modifier.weight(1.2f)) {
                                    Text("Close Shift", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Open", "Closed").forEach { f ->
                        FilterChip(
                            selected = statusFilter == f,
                            onClick = { statusFilter = f },
                            label = { Text(f) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Schedule,
                        title = "No shifts yet",
                        description = "Open a shift with the cash in the drawer before selling, and close it with the cash counted at the end. The variance shows here.",
                        actionLabel = "Open shift",
                        onAction = { showOpenDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { s ->
                    InventraCard {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(s.cashierName, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    text = s.status.replaceFirstChar { it.uppercase() },
                                    textColor = if (s.status == "open") extras.successText else extras.mutedText,
                                    backgroundColor = if (s.status == "open") extras.successBg else MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Opened: ${CurrencyFormatter.formatDateTime(s.openedAt)}", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                            Text("Float: ${CurrencyFormatter.formatZmw(s.openingFloat)} · Expected: ${CurrencyFormatter.formatZmw(s.expectedCash)}", style = MaterialTheme.typography.bodySmall)
                            s.variance?.let { v ->
                                Text(
                                    text = "Counted: ${CurrencyFormatter.formatZmw(s.closingCountedCash ?: 0.0)} · Variance: ${CurrencyFormatter.formatZmw(v)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (kotlin.math.abs(v) < 0.01) extras.successText else extras.dangerText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOpenDialog) {
        OpenShiftDialog(
            onDismiss = { showOpenDialog = false },
            onConfirm = { floatAmt ->
                viewModel.openShift(floatAmt)
                showOpenDialog = false
            }
        )
    }

    if (showCloseDialog && openShift != null) {
        val shift = openShift!!
        var countedText by remember { mutableStateOf("%.2f".format(shift.expectedCash)) }
        var notes by remember { mutableStateOf("") }
        val counted = countedText.toDoubleOrNull() ?: 0.0
        val variance = counted - shift.expectedCash
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text("Close Shift") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Expected drawer cash: ${CurrencyFormatter.formatZmw(shift.expectedCash)}")
                    OutlinedTextField(
                        value = countedText,
                        onValueChange = { countedText = it },
                        label = { Text("Counted Cash (ZMW)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Variance: ${CurrencyFormatter.formatZmw(variance)}",
                        fontWeight = FontWeight.Bold,
                        color = if (kotlin.math.abs(variance) < 0.01) extras.successText else extras.dangerText
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Closing notes (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.closeShift(shift, counted, notes)
                    showCloseDialog = false
                }) { Text("Close Shift") }
            },
            dismissButton = { TextButton(onClick = { showCloseDialog = false }) { Text("Cancel") } }
        )
    }

    showCashMoveDialog?.let { isIn ->
        val shift = openShift ?: return@let
        var amtText by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCashMoveDialog = null },
            title = { Text(if (isIn) "Cash In to Drawer" else "Cash Out from Drawer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it },
                        label = { Text("Amount (ZMW)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amtText.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        viewModel.recordCashMovement(shift, isIn, amt, reason.ifBlank { "Drawer adjustment" })
                        showCashMoveDialog = null
                    }
                }) { Text("Record") }
            },
            dismissButton = { TextButton(onClick = { showCashMoveDialog = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ShiftNoticeBanner(
    openShift: ShiftEntity?,
    onOpenShiftClick: () -> Unit,
    onViewShiftClick: () -> Unit
) {
    val extras = LocalInventraColors.current
    InventraCard(
        borderColor = if (openShift == null) extras.warningText.copy(alpha = 0.35f) else extras.successText.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = if (openShift == null) extras.warningText else extras.successText
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (openShift == null) "No open shift" else "Shift Open · ${openShift.cashierName}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = if (openShift == null)
                        "Open a shift to count your sales and the cash in your drawer."
                    else
                        "Expected drawer cash: ${CurrencyFormatter.formatZmw(openShift.expectedCash)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.mutedText
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = if (openShift == null) onOpenShiftClick else onViewShiftClick,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (openShift == null) "Open shift" else "Manage", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun OpenShiftDialog(
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var floatText by remember { mutableStateOf("200") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open Cashier Shift") },
        text = {
            OutlinedTextField(
                value = floatText,
                onValueChange = { floatText = it },
                label = { Text("Opening Cash Float (ZMW)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(floatText.toDoubleOrNull() ?: 0.0) }) {
                Text("Open Shift")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String?, email: String?, tpin: String?, address: String?, limit: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var tpin by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("1000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+260...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tpin, onValueChange = { tpin = it }, label = { Text("ZRA TPIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it },
                    label = { Text("Credit Limit (ZMW)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name, phone, email, tpin, address, limit.toDoubleOrNull() ?: 0.0)
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Save Customer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
