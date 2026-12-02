package com.inventra.android.ui.pos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.inventra.android.data.local.entity.SaleEntity
import com.inventra.android.ui.theme.*
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    onBack: () -> Unit,
    onNavigateToShifts: () -> Unit,
    viewModel: PosViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val extras = LocalInventraColors.current

    var showItemPicker by remember { mutableStateOf(false) }
    var showBarcodeDialog by remember { mutableStateOf(false) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Sticky POS Bottom Bar matching Screenshot #6
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extras.cardBorder),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ITEMS · ${state.itemCount}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = extras.mutedText
                        )
                        Text(
                            text = CurrencyFormatter.formatZmw(state.grandTotal),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showItemPicker = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, extras.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Item", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showBarcodeDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, extras.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Scan", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        Surface(
                            onClick = { if (state.cart.isNotEmpty()) showCheckoutSheet = true },
                            enabled = state.cart.isNotEmpty() && !state.isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            color = if (state.cart.isNotEmpty()) extras.softAccentBg else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.2.dp,
                                if (state.cart.isNotEmpty()) MaterialTheme.colorScheme.primary else extras.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = if (state.cart.isNotEmpty()) MaterialTheme.colorScheme.primary else extras.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Finish",
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.cart.isNotEmpty()) MaterialTheme.colorScheme.primary else extras.mutedText
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
        ) {
            // Top Floating Header Pill matching Screenshot #6 ("← New Sale")
            FloatingModuleTopBar(
                title = "New Sale",
                subtitle = state.selectedCustomer?.name ?: "Walk-In Customer",
                onBack = onBack,
                actions = {
                    TextButton(onClick = { showCustomerPicker = true }) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Customer", fontSize = 12.sp)
                    }
                }
            )

            if (state.openShift == null) {
                Surface(
                    onClick = onNavigateToShifts,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = extras.warningBg,
                    border = BorderStroke(1.dp, extras.warningText.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "No open shift · Cash drawer tracking off",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.warningText,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Open shift ›",
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.warningText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (state.cart.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Default.ShoppingCartCheckout,
                        title = "Ready for a new sale",
                        description = "Tap + Item to pick from your catalogue or Scan a barcode. Works online and offline in ZMW.",
                        actionLabel = "+ Add Item",
                        onAction = { showItemPicker = true }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(state.cart, key = { _, line -> line.product.id }) { index, line ->
                        PosItemCard(
                            index = index + 1,
                            line = line,
                            onPriceChange = { viewModel.updateLine(line.product.id, priceText = it) },
                            onQtyChange = { viewModel.updateLine(line.product.id, qtyText = it) },
                            onDiscountChange = { viewModel.updateLine(line.product.id, discountText = it) },
                            onRemove = { viewModel.removeLine(line.product.id) }
                        )
                    }
                }
            }
        }
    }

    if (showItemPicker) {
        ProductPickerBottomSheet(
            products = state.products,
            stockByProduct = state.stockByProduct,
            onDismiss = { showItemPicker = false },
            onSelect = { product ->
                viewModel.addProductToCart(product)
                showItemPicker = false
            }
        )
    }

    if (showBarcodeDialog) {
        BarcodeLookupDialog(
            onDismiss = { showBarcodeDialog = false },
            onLookup = { code ->
                viewModel.scanBarcodeOrSku(code) { showBarcodeDialog = false }
            }
        )
    }

    if (showCustomerPicker) {
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text("Select Customer") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(state.customers, key = { it.id }) { customer ->
                        Surface(
                            onClick = {
                                viewModel.selectCustomer(customer)
                                showCustomerPicker = false
                            },
                            color = androidx.compose.ui.graphics.Color.Transparent
                        ) {
                            ListItem(
                                headlineContent = { Text(customer.name, fontWeight = FontWeight.SemiBold) },
                                supportingContent = {
                                    Text("${customer.code} · Owes ${CurrencyFormatter.formatZmw(customer.outstandingBalance)}")
                                },
                                trailingContent = {
                                    if (customer.id == state.selectedCustomer?.id) {
                                        Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                                tonalElevation = 0.dp
                            )
                        }
                        HorizontalDivider(color = extras.cardBorder)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) { Text("Close") }
            }
        )
    }

    if (showCheckoutSheet) {
        PaymentCheckoutDialog(
            total = state.grandTotal,
            customerName = state.selectedCustomer?.name ?: "Walk-In Customer",
            onDismiss = { showCheckoutSheet = false },
            onConfirm = { method, provider, tendered, notes ->
                viewModel.checkout(method, provider, tendered, notes)
                showCheckoutSheet = false
            }
        )
    }

    state.completedSale?.let { sale ->
        SaleReceiptDialog(
            sale = sale,
            onDismiss = { viewModel.dismissReceipt() }
        )
    }
}

/**
 * Matches Screenshot #6 Item Card:
 * ITEM · N  |  [🗑 Remove]
 * Bold Product Name
 * [Price: ZMW ...] [Qty: ...] [Discount: ...]
 * SUBTOTAL          ZMW XX.XX
 */
@Composable
private fun PosItemCard(
    index: Int,
    line: PosCartLine,
    onPriceChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    val extras = LocalInventraColors.current
    InventraCard(cornerRadius = 18.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ITEM · $index",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = extras.mutedText
                )
                Surface(
                    onClick = onRemove,
                    shape = RoundedCornerShape(10.dp),
                    color = extras.dangerBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Remove",
                            tint = extras.dangerText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Remove",
                            color = extras.dangerText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = line.product.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${line.availableStock.toInt()} ${line.product.unit} on hand",
                style = MaterialTheme.typography.bodySmall,
                color = extras.mutedText
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = line.priceText,
                    onValueChange = onPriceChange,
                    label = { Text("Price", fontSize = 11.sp) },
                    prefix = { Text("ZMW ", fontSize = 12.sp, color = extras.mutedText) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.35f)
                )
                OutlinedTextField(
                    value = line.qtyText,
                    onValueChange = onQtyChange,
                    label = { Text("Qty", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(0.85f)
                )
                OutlinedTextField(
                    value = line.discountText,
                    onValueChange = onDiscountChange,
                    label = { Text("Discount", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(0.9f)
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = extras.cardBorder)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SUBTOTAL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = extras.mutedText
                )
                Text(
                    text = CurrencyFormatter.formatZmw(line.subtotal),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductPickerBottomSheet(
    products: List<com.inventra.android.data.local.entity.ProductEntity>,
    stockByProduct: Map<String, Double>,
    onDismiss: () -> Unit,
    onSelect: (com.inventra.android.data.local.entity.ProductEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(products, query) {
        if (query.isBlank()) products
        else products.filter {
            it.name.contains(query, ignoreCase = true) ||
                (it.sku?.contains(query, ignoreCase = true) == true) ||
                (it.barcode?.contains(query, ignoreCase = true) == true)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Add Product to Sale", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search name, SKU or barcode…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { product ->
                    val qty = stockByProduct[product.id] ?: 0.0
                    InventraCard(onClick = { onSelect(product) }, cornerRadius = 14.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${qty.toInt()} ${product.unit} in stock · ${product.sku ?: product.category ?: "Item"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalInventraColors.current.mutedText
                                )
                            }
                            Text(
                                text = CurrencyFormatter.formatZmw(product.sellingPrice),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarcodeLookupDialog(
    onDismiss: () -> Unit,
    onLookup: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Scan Barcode or Enter SKU") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Use a Bluetooth/USB barcode scanner or enter barcode (e.g. 6001001001 for Bread, 6001001002 for Boom).",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalInventraColors.current.mutedText
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Barcode / SKU") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (code.isNotBlank()) onLookup(code) },
                enabled = code.isNotBlank()
            ) {
                Text("Add Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PaymentCheckoutDialog(
    total: Double,
    customerName: String,
    onDismiss: () -> Unit,
    onConfirm: (method: String, provider: String?, tendered: Double, notes: String?) -> Unit
) {
    var method by remember { mutableStateOf("cash") }
    var provider by remember { mutableStateOf("MTN MoMo") }
    var tenderedText by remember { mutableStateOf("%.2f".format(total)) }
    var notes by remember { mutableStateOf("") }

    val tendered = tenderedText.toDoubleOrNull() ?: total
    val change = if (method == "cash") max(0.0, tendered - total) else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete Sale · ${CurrencyFormatter.formatZmw(total)}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Customer: $customerName", style = MaterialTheme.typography.bodySmall)
                Text("Payment Method", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("cash" to "Cash", "mobile_money" to "MoMo", "card" to "Card", "store_credit" to "Credit").forEach { (key, label) ->
                        FilterChip(
                            selected = method == key,
                            onClick = { method = key },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                if (method == "mobile_money") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MTN MoMo", "Airtel Money", "Zamtel").forEach { p ->
                            FilterChip(
                                selected = provider == p,
                                onClick = { provider = p },
                                label = { Text(p, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                if (method == "cash") {
                    OutlinedTextField(
                        value = tenderedText,
                        onValueChange = { tenderedText = it },
                        label = { Text("Cash Tendered (ZMW)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Change due: ${CurrencyFormatter.formatZmw(change)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = LocalInventraColors.current.successText
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Receipt note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        method,
                        if (method == "mobile_money") provider else null,
                        tendered,
                        notes.ifBlank { null }
                    )
                }
            ) {
                Text("Confirm & Print Receipt")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Back") }
        }
    )
}

@Composable
private fun SaleReceiptDialog(
    sale: SaleEntity,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LocalInventraColors.current.successText, modifier = Modifier.size(40.dp)) },
        title = { Text("Sale Completed", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Receipt: ${sale.documentNumber ?: sale.id.take(8)}", fontWeight = FontWeight.SemiBold)
                Text("ZRA Ref: ${sale.zraInvoiceNumber ?: "Queued"}", style = MaterialTheme.typography.bodySmall)
                Text("Customer: ${sale.customerName}", style = MaterialTheme.typography.bodySmall)
                Text("Method: ${sale.paymentProvider ?: sale.paymentMethod.replace("_", " ").uppercase()}", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("VAT (incl.)", style = MaterialTheme.typography.bodySmall)
                    Text(CurrencyFormatter.formatZmw(sale.taxTotal), style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Paid", fontWeight = FontWeight.Bold)
                    Text(CurrencyFormatter.formatZmw(sale.total), fontWeight = FontWeight.ExtraBold)
                }
                if (sale.changeGiven > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Change", style = MaterialTheme.typography.bodySmall)
                        Text(CurrencyFormatter.formatZmw(sale.changeGiven), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}
