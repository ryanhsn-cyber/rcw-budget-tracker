package com.rcw.budgettracker.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rcw.budgettracker.data.BudgetCategories
import com.rcw.budgettracker.data.Currencies
import com.rcw.budgettracker.ui.BudgetUiState
import com.rcw.budgettracker.ui.theme.ExpenseRed
import com.rcw.budgettracker.ui.theme.IncomeGreen
import com.rcw.budgettracker.ui.theme.TealPrimary
import com.rcw.budgettracker.ui.theme.WarningAmber
import com.rcw.budgettracker.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    uiState: BudgetUiState,
    onUpdateCurrency: (String) -> Unit,
    onUpdateMonthlyLimit: (Double) -> Unit,
    onLoadDemoData: () -> Unit,
    onClearAllData: () -> Unit
) {
    val currency = uiState.settings.currencyCode
    val budgetLimit = uiState.settings.monthlyBudgetLimit
    val spentRatio = if (budgetLimit > 0) (uiState.monthExpense / budgetLimit).toFloat().coerceIn(0f, 1.2f) else 0f

    var showLimitDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Insights & Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = Formatters.formatMonthYear(
                        uiState.selectedMonth.year,
                        uiState.selectedMonth.monthZeroIndexed
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Monthly Budget Limit Card
        item {
            val barColor = when {
                spentRatio >= 1f -> ExpenseRed
                spentRatio >= 0.8f -> WarningAmber
                else -> TealPrimary
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Monthly Spending Cap", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${Formatters.formatMoney(uiState.monthExpense, currency)} of ${Formatters.formatMoney(budgetLimit, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showLimitDialog = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit budget limit")
                        }
                    }

                    LinearProgressIndicator(
                        progress = { spentRatio.coerceIn(0f, 1f) },
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    val remaining = budgetLimit - uiState.monthExpense
                    Text(
                        text = if (remaining >= 0) {
                            "${Formatters.formatMoney(remaining, currency)} remaining this month"
                        } else {
                            "Over budget by ${Formatters.formatMoney(-remaining, currency)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = barColor
                    )
                }
            }
        }

        // Income vs Expense Comparison
        item {
            val maxVal = maxOf(uiState.monthIncome, uiState.monthExpense, 1.0)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Income vs Expense", style = MaterialTheme.typography.titleMedium)
                    ComparisonBar(
                        label = "Income",
                        amount = Formatters.formatMoney(uiState.monthIncome, currency),
                        fraction = (uiState.monthIncome / maxVal).toFloat(),
                        color = IncomeGreen
                    )
                    ComparisonBar(
                        label = "Expense",
                        amount = Formatters.formatMoney(uiState.monthExpense, currency),
                        fraction = (uiState.monthExpense / maxVal).toFloat(),
                        color = ExpenseRed
                    )
                }
            }
        }

        // Donut Chart & Expense Breakdown
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Expense Breakdown", style = MaterialTheme.typography.titleMedium)
                    if (uiState.expenseByCategory.isEmpty()) {
                        Text(
                            "No expenses logged for this month.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(160.dp)) {
                                val strokeWidth = 28.dp.toPx()
                                var startAngle = -90f
                                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                                uiState.expenseByCategory.forEach { item ->
                                    val sweep = (item.fraction * 360f).coerceAtLeast(2f)
                                    drawArc(
                                        color = Color(BudgetCategories.colorFor(item.category)),
                                        startAngle = startAngle,
                                        sweepAngle = sweep - 1.5f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    Formatters.formatMoney(uiState.monthExpense, currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            uiState.expenseByCategory.forEach { entry ->
                                val dotColor = Color(BudgetCategories.colorFor(entry.category))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        entry.category,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${(entry.fraction * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        Formatters.formatMoney(entry.amount, currency),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Currency Settings
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Currency", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Currencies.list.forEach { opt ->
                            FilterChip(
                                selected = currency == opt.code,
                                onClick = { onUpdateCurrency(opt.code) },
                                label = { Text("${opt.symbol} ${opt.code}") }
                            )
                        }
                    }
                }
            }
        }

        // Data Management
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Data Management", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onLoadDemoData,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Load Demo")
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear All", color = ExpenseRed)
                        }
                    }
                    Text(
                        text = "Package: com.rcw.budgettracker • All data stored locally on device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showLimitDialog) {
        var text by remember {
            mutableStateOf(if (budgetLimit % 1.0 == 0.0) budgetLimit.toLong().toString() else budgetLimit.toString())
        }
        AlertDialog(
            onDismissRequest = { showLimitDialog = false },
            title = { Text("Monthly Spending Cap") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) text = it },
                    label = { Text("Limit (${Currencies.symbolFor(currency)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        text.toDoubleOrNull()?.let { onUpdateMonthlyLimit(it) }
                        showLimitDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showLimitDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all data?") },
            text = { Text("This will delete all saved transactions and future expense plans from this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    }
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ComparisonBar(label: String, amount: String, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(amount, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}
