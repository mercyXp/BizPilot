package com.inventra.android.ui.finance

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

// =========================================================================
// 1. EXPENSE TRACKER SCREEN
// =========================================================================

@Composable
fun ExpensesScreen(
    onOpenDrawer: () -> Unit,
    viewModel: FinanceViewModel = hiltViewModel()
) {
    val expenses by viewModel.expenses.collectAsState()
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

    val totalExpenses = expenses.sumOf { it.amount }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New expense") }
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
                title = "Expense Tracker",
                subtitle = "Total operating costs: ${CurrencyFormatter.formatZmw(totalExpenses)}",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (expenses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.AccountBalanceWallet,
                            title = "No expenses recorded",
                            description = "Log ZESCO, rent, transport or supplies to track accurate store profitability.",
                            actionLabel = "+ New expense",
                            onAction = { showAdd = true }
                        )
                    }
                } else {
                    items(expenses, key = { it.id }) { exp ->
                        InventraCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${exp.vendorName} · ${exp.documentNumber}", fontWeight = FontWeight.Bold)
                                    Text("${exp.category} · ${exp.paymentMethod.uppercase()}", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                    Text(CurrencyFormatter.formatDate(exp.incurredOn), style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(CurrencyFormatter.formatZmw(exp.amount), fontWeight = FontWeight.ExtraBold, color = extras.dangerText)
                                    Spacer(Modifier.height(4.dp))
                                    StatusPill(exp.status.replaceFirstChar { it.uppercase() }, extras.successText, extras.successBg)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showAdd) {
        var vendor by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Utilities & Electricity") }
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("cash") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Record Expense (ZMW)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = vendor, onValueChange = { vendor = it }, label = { Text("Vendor (e.g. ZESCO)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (ZMW)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("cash" to "Cash", "mobile_money" to "MoMo", "bank_transfer" to "Bank").forEach { (k, l) ->
                            FilterChip(selected = method == k, onClick = { method = k }, label = { Text(l, fontSize = 11.sp) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (vendor.isNotBlank() && amt > 0) {
                            viewModel.addExpense(vendor, category, amt, method, null)
                            showAdd = false
                        }
                    }
                ) { Text("Save Expense") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

// =========================================================================
// 2. ACCOUNTING SCREEN (P&L, Chart of Accounts, Double-Entry Journals)
// =========================================================================

@Composable
fun AccountingScreen(
    onOpenDrawer: () -> Unit,
    viewModel: FinanceViewModel = hiltViewModel()
) {
    val sales by viewModel.sales.collectAsState()
    val saleItems by viewModel.saleItems.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val journals by viewModel.journals.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val extras = LocalInventraColors.current

    var activeTab by remember { mutableStateOf(0) } // 0=Journals, 1=Accounts
    var showManualJournal by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val income = sales.filter { it.status == "completed" }.sumOf { it.total }
    val cogs = saleItems.sumOf { it.costPrice * it.quantity }
    val opExpenses = expenses.sumOf { it.amount }
    val totalOutflow = cogs + opExpenses
    val netProfit = income - totalOutflow

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (accounts.size >= 2) {
                ExtendedFloatingActionButton(
                    onClick = { showManualJournal = true },
                    icon = { Icon(Icons.Default.PostAdd, contentDescription = null) },
                    text = { Text("Manual journal") }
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
                title = "Accounting",
                subtitle = "Profit & Loss, Chart of Accounts & Ledger",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // P&L Summary Cards matching web /accounting
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        InventraCard(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Income", fontSize = 11.sp, color = extras.mutedText)
                                Spacer(Modifier.height(4.dp))
                                Text(CurrencyFormatter.formatCompactZmw(income), fontWeight = FontWeight.Bold, color = extras.successText)
                            }
                        }
                        InventraCard(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("COGS & Exp", fontSize = 11.sp, color = extras.mutedText)
                                Spacer(Modifier.height(4.dp))
                                Text(CurrencyFormatter.formatCompactZmw(totalOutflow), fontWeight = FontWeight.Bold, color = extras.warningText)
                            }
                        }
                        InventraCard(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Net Income", fontSize = 11.sp, color = extras.mutedText)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    CurrencyFormatter.formatCompactZmw(netProfit),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (netProfit >= 0) extras.successText else extras.dangerText
                                )
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = activeTab == 0, onClick = { activeTab = 0 }, label = { Text("Journal Ledger (${journals.size})") })
                        FilterChip(selected = activeTab == 1, onClick = { activeTab = 1 }, label = { Text("Chart of Accounts (${accounts.size})") })
                    }
                }

                if (activeTab == 0) {
                    if (journals.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.AccountBalance,
                                title = "No journal entries yet",
                                description = "Sales, purchases and expenses automatically post double-entry journals here."
                            )
                        }
                    } else {
                        items(journals, key = { it.id }) { je ->
                            InventraCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${je.entryNumber} · ${je.sourceType.uppercase()}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(je.description, style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                        Text(CurrencyFormatter.formatDateTime(je.postedAt), fontSize = 11.sp, color = extras.mutedText)
                                    }
                                    Text(CurrencyFormatter.formatZmw(je.totalAmount), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(accounts, key = { it.id }) { acc ->
                        InventraCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${acc.code} · ${acc.name}", fontWeight = FontWeight.Bold)
                                    Text(acc.type.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                }
                                StatusPill(acc.type.uppercase(), MaterialTheme.colorScheme.primary, extras.softAccentBg)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showManualJournal && accounts.size >= 2) {
        var desc by remember { mutableStateOf("") }
        var debit by remember { mutableStateOf(accounts.first()) }
        var credit by remember { mutableStateOf(accounts[1]) }
        var amtText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showManualJournal = false },
            title = { Text("Post Manual Journal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amtText, onValueChange = { amtText = it }, label = { Text("Amount (ZMW)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Debit: ${debit.code} ${debit.name}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Credit: ${credit.code} ${credit.name}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amtText.toDoubleOrNull() ?: 0.0
                    if (desc.isNotBlank() && amt > 0) {
                        viewModel.postManualJournal(desc, debit, credit, amt)
                        showManualJournal = false
                    }
                }) { Text("Post Entry") }
            },
            dismissButton = { TextButton(onClick = { showManualJournal = false }) { Text("Cancel") } }
        )
    }
}

// =========================================================================
// 3. STORE ASSISTANTS & EMPLOYEE MANAGEMENT SCREEN
// =========================================================================

@Composable
fun EmployeesScreen(
    onOpenDrawer: () -> Unit,
    viewModel: FinanceViewModel = hiltViewModel()
) {
    val employees by viewModel.employees.collectAsState()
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

    val totalPayroll = employees.filter { it.status == "active" }.sumOf { it.baseSalary }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Invite assistant") }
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
                title = "Store Assistants",
                subtitle = "Monthly payroll: ${CurrencyFormatter.formatZmw(totalPayroll)} · ${employees.size} staff",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(employees, key = { it.id }) { emp ->
                    val isActive = emp.status == "active"
                    InventraCard(onClick = { viewModel.toggleEmployeeStatus(emp) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonogramBadge(
                                initials = CurrencyFormatter.initials(emp.fullName),
                                backgroundColor = extras.softAccentBg,
                                textColor = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(emp.fullName, fontWeight = FontWeight.Bold)
                                Text("${emp.jobTitle} · ${emp.roleCode.uppercase()}", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                                Text(
                                    text = "${emp.employeeNumber} · Salary ${CurrencyFormatter.formatZmw(emp.baseSalary)}/mo",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            StatusPill(
                                text = emp.status.replaceFirstChar { it.uppercase() },
                                textColor = if (isActive) extras.successText else extras.warningText,
                                backgroundColor = if (isActive) extras.successBg else extras.warningBg
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("cashier") }
        var title by remember { mutableStateOf("Cashier") }
        var salary by remember { mutableStateOf("4500") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Store Assistant") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("cashier" to "Cashier", "manager" to "Manager", "stock" to "Stock", "accountant" to "Accountant").forEach { (r, l) ->
                            FilterChip(
                                selected = role == r,
                                onClick = {
                                    role = r
                                    title = l
                                },
                                label = { Text(l, fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = salary,
                        onValueChange = { salary = it },
                        label = { Text("Base Salary (ZMW / month)") },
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
                            viewModel.addEmployee(name, email, phone, role, title, salary.toDoubleOrNull() ?: 0.0)
                            showAdd = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Add Staff") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}
