package com.rcw.budgettracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rcw.budgettracker.data.PlannedExpense
import com.rcw.budgettracker.data.TransactionItem
import com.rcw.budgettracker.data.TransactionType
import com.rcw.budgettracker.ui.BudgetViewModel
import com.rcw.budgettracker.ui.components.AddSavingsDialog
import com.rcw.budgettracker.ui.components.PlannedExpenseDialog
import com.rcw.budgettracker.ui.components.TransactionDialog
import com.rcw.budgettracker.ui.screens.DashboardScreen
import com.rcw.budgettracker.ui.screens.InsightsScreen
import com.rcw.budgettracker.ui.screens.PlansScreen
import com.rcw.budgettracker.ui.screens.TransactionsScreen
import com.rcw.budgettracker.ui.theme.RCWBudgetTheme
import kotlinx.coroutines.launch

enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    TRANSACTIONS("Activity", Icons.Outlined.ReceiptLong),
    PLANS("Plans", Icons.Outlined.EventNote),
    INSIGHTS("Insights", Icons.Outlined.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RCWBudgetTheme {
                RCWBudgetApp()
            }
        }
    }
}

@Composable
fun RCWBudgetApp(viewModel: BudgetViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Dialog states
    var showTxDialog by remember { mutableStateOf(false) }
    var txInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTx by remember { mutableStateOf<TransactionItem?>(null) }

    var showPlanDialog by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<PlannedExpense?>(null) }
    var savingsTargetPlan by remember { mutableStateOf<PlannedExpense?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentTab != AppTab.INSIGHTS) {
                FloatingActionButton(
                    onClick = {
                        if (currentTab == AppTab.PLANS) {
                            editingPlan = null
                            showPlanDialog = true
                        } else {
                            editingTx = null
                            txInitialType = TransactionType.EXPENSE
                            showTxDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = if (currentTab == AppTab.PLANS) "Add Plan" else "Add Transaction"
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                AppTab.HOME -> DashboardScreen(
                    uiState = uiState,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onQuickAddIncome = {
                        editingTx = null
                        txInitialType = TransactionType.INCOME
                        showTxDialog = true
                    },
                    onQuickAddExpense = {
                        editingTx = null
                        txInitialType = TransactionType.EXPENSE
                        showTxDialog = true
                    },
                    onQuickAddPlan = {
                        editingPlan = null
                        showPlanDialog = true
                    },
                    onViewAllTransactions = { currentTab = AppTab.TRANSACTIONS },
                    onViewAllPlans = { currentTab = AppTab.PLANS },
                    onEditTransaction = {
                        editingTx = it
                        txInitialType = it.type
                        showTxDialog = true
                    },
                    onEditPlan = {
                        editingPlan = it
                        showPlanDialog = true
                    }
                )

                AppTab.TRANSACTIONS -> TransactionsScreen(
                    uiState = uiState,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onEditTransaction = {
                        editingTx = it
                        txInitialType = it.type
                        showTxDialog = true
                    }
                )

                AppTab.PLANS -> PlansScreen(
                    uiState = uiState,
                    onAddPlan = {
                        editingPlan = null
                        showPlanDialog = true
                    },
                    onEditPlan = {
                        editingPlan = it
                        showPlanDialog = true
                    },
                    onAddSavings = { savingsTargetPlan = it },
                    onMarkPaid = { plan ->
                        viewModel.markPlanAsPaid(plan)
                        scope.launch {
                            snackbarHostState.showSnackbar("\"${plan.title}\" recorded as an expense!")
                        }
                    },
                    onReopenPlan = { viewModel.reopenPlan(it) }
                )

                AppTab.INSIGHTS -> InsightsScreen(
                    uiState = uiState,
                    onUpdateCurrency = viewModel::updateCurrency,
                    onUpdateMonthlyLimit = viewModel::updateMonthlyBudgetLimit,
                    onLoadDemoData = {
                        viewModel.loadDemoData()
                        scope.launch { snackbarHostState.showSnackbar("Demo data loaded") }
                    },
                    onClearAllData = {
                        viewModel.clearAllData()
                        scope.launch { snackbarHostState.showSnackbar("All data cleared") }
                    }
                )
            }
        }
    }

    if (showTxDialog) {
        TransactionDialog(
            initialType = txInitialType,
            existing = editingTx,
            currencyCode = uiState.settings.currencyCode,
            onDismiss = {
                showTxDialog = false
                editingTx = null
            },
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (editingTx == null) "${tx.type.label} saved" else "${tx.type.label} updated"
                    )
                }
            },
            onDelete = { id ->
                viewModel.deleteTransaction(id)
                scope.launch { snackbarHostState.showSnackbar("Transaction deleted") }
            }
        )
    }

    if (showPlanDialog) {
        PlannedExpenseDialog(
            existing = editingPlan,
            currencyCode = uiState.settings.currencyCode,
            onDismiss = {
                showPlanDialog = false
                editingPlan = null
            },
            onSave = { plan ->
                viewModel.savePlan(plan)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (editingPlan == null) "Future plan created" else "Future plan updated"
                    )
                }
            },
            onDelete = { id ->
                viewModel.deletePlan(id)
                scope.launch { snackbarHostState.showSnackbar("Plan deleted") }
            }
        )
    }

    savingsTargetPlan?.let { target ->
        AddSavingsDialog(
            plan = target,
            currencyCode = uiState.settings.currencyCode,
            onDismiss = { savingsTargetPlan = null },
            onConfirm = { amount ->
                viewModel.addSavingsToPlan(target, amount)
                scope.launch {
                    snackbarHostState.showSnackbar("Added savings to \"${target.title}\"")
                }
            }
        )
    }
}
