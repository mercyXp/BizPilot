package com.inventra.android.ui.reports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.inventra.android.core.GeneratedReportData
import com.inventra.android.ui.theme.*

private data class ReportOption(
    val id: String,
    val title: String,
    val icon: ImageVector
)

@Composable
fun ReportsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val preview by viewModel.previewReport.collectAsState()
    val selectedExportFormat by viewModel.selectedFormat.collectAsState()
    val status by viewModel.status.collectAsState()
    val extras = LocalInventraColors.current

    val reports = remember {
        listOf(
            ReportOption("sales", "Sales Report", Icons.AutoMirrored.Filled.ShowChart),
            ReportOption("profit", "Profit Analysis Report", Icons.AutoMirrored.Filled.TrendingUp),
            ReportOption("purchases", "Purchases Report", Icons.Default.Assessment),
            ReportOption("inventory", "Inventory Report", Icons.Default.BarChart),
            ReportOption("expenses", "Expenses Report", Icons.Default.Leaderboard),
            ReportOption("tax", "Taxation Report", Icons.Default.Description),
            ReportOption("debts", "Customer Debts Report", Icons.Default.Group),
            ReportOption("shifts", "Shifts & Cash Variance Report", Icons.Default.Schedule)
        )
    }

    var expandedId by remember { mutableStateOf("inventory") }
    var period by remember { mutableStateOf(ReportPeriod.THIS_MONTH) }
    var format by remember { mutableStateOf(ExportFormat.PDF) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(status) {
        status?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatus()
        }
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
                title = "Reports",
                onOpenDrawer = onOpenDrawer
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Choose a report to generate",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extras.mutedText,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                // Expandable Accordion Report Cards matching Screenshot #7
                items(reports, key = { it.id }) { report ->
                    val expanded = expandedId == report.id
                    val primary = MaterialTheme.colorScheme.primary
                    InventraCard(
                        onClick = { expandedId = if (expanded) "" else report.id },
                        borderColor = if (expanded) primary else extras.cardBorder,
                        cornerRadius = 18.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(extras.softAccentBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(report.icon, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = report.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = extras.mutedText
                                )
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(modifier = Modifier.padding(top = 14.dp)) {
                                    HorizontalDivider(color = extras.cardBorder)
                                    Spacer(Modifier.height(12.dp))

                                    Text(
                                        text = "SELECT TIME",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = extras.mutedText
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(ReportPeriod.TODAY, ReportPeriod.THIS_WEEK, ReportPeriod.THIS_MONTH).forEach { p ->
                                            SelectableOptionPill(
                                                label = p.label,
                                                selected = period == p,
                                                onClick = { period = p }
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    SelectableOptionPill(
                                        label = ReportPeriod.CUSTOM.label,
                                        selected = period == ReportPeriod.CUSTOM,
                                        onClick = { period = ReportPeriod.CUSTOM }
                                    )

                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        text = "EXPORT FORMAT",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = extras.mutedText
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ExportFormat.entries.forEach { f ->
                                            SelectableOptionPill(
                                                label = f.label,
                                                selected = format == f,
                                                onClick = { format = f }
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(16.dp))
                                    OutlinedButton(
                                        onClick = { viewModel.generateReport(report.id, report.title, period, format) },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Generate Report", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    preview?.let { report ->
        ReportPreviewDialog(
            report = report,
            format = selectedExportFormat,
            onExportShare = { viewModel.exportAndShare(report, selectedExportFormat) },
            onDismiss = viewModel::dismissPreview
        )
    }
}

@Composable
private fun SelectableOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val extras = LocalInventraColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) extras.softAccentBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, if (selected) primary else extras.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = primary, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) primary else extras.mutedText
            )
        }
    }
}

@Composable
private fun ReportPreviewDialog(
    report: GeneratedReportData,
    format: ExportFormat,
    onExportShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val extras = LocalInventraColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(report.title, fontWeight = FontWeight.Bold)
                Text("${report.storeName} · ${report.periodLabel}", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    report.totals.forEach { (k, v) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(k, style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                            Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                }

                if (report.rows.isEmpty()) {
                    item {
                        Text("No rows recorded in this period.", style = MaterialTheme.typography.bodySmall, color = extras.mutedText)
                    }
                } else {
                    items(report.rows.take(25)) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(row.firstOrNull().orEmpty(), fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1.4f))
                            Text(row.lastOrNull().orEmpty(), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                report.disclaimer?.let { d ->
                    item {
                        Spacer(Modifier.height(6.dp))
                        Surface(shape = RoundedCornerShape(8.dp), color = extras.warningBg) {
                            Text(d, fontSize = 11.sp, color = extras.warningText, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onExportShare) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export ${format.label}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
