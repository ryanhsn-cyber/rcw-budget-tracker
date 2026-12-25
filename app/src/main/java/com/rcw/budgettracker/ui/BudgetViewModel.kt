package com.rcw.budgettracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rcw.budgettracker.data.BudgetRepository
import com.rcw.budgettracker.data.BudgetSettings
import com.rcw.budgettracker.data.PlannedExpense
import com.rcw.budgettracker.data.TransactionItem
import com.rcw.budgettracker.data.TransactionType
import com.rcw.budgettracker.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class MonthSelection(val year: Int, val monthZeroIndexed: Int) {
    fun previous(): MonthSelection {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            add(Calendar.MONTH, -1)
        }
        return MonthSelection(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun next(): MonthSelection {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            add(Calendar.MONTH, 1)
        }
        return MonthSelection(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }
}

data class CategoryBreakdown(
    val category: String,
    val amount: Double,
    val fraction: Float
)

data class BudgetUiState(
    val selectedMonth: MonthSelection = currentMonth(),
    val allTransactions: List<TransactionItem> = emptyList(),
    val monthTransactions: List<TransactionItem> = emptyList(),
    val plans: List<PlannedExpense> = emptyList(),
    val settings: BudgetSettings = BudgetSettings(),
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val totalBalanceAllTime: Double = 0.0,
    val upcomingPlanTotal: Double = 0.0,
    val upcomingPlanSaved: Double = 0.0,
    val upcomingPlanRemaining: Double = 0.0,
    val projectedBalance: Double = 0.0,
    val expenseByCategory: List<CategoryBreakdown> = emptyList(),
    val dueSoonCount: Int = 0
) {
    val monthNet: Double get() = monthIncome - monthExpense
}

private fun currentMonth(): MonthSelection {
    val cal = Calendar.getInstance()
    return MonthSelection(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
}

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BudgetRepository(application)
    private val _selectedMonth = MutableStateFlow(currentMonth())

    val uiState: StateFlow<BudgetUiState> = combine(
        _selectedMonth,
        repository.transactions,
        repository.plans,
        repository.settings
    ) { month, transactions, plans, settings ->
        val monthTx = transactions.filter {
            Formatters.isInMonth(it.dateMillis, month.year, month.monthZeroIndexed)
        }
        val monthIncome = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val monthExpense = monthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        val allIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val allExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val totalBalance = allIncome - allExpense

        val upcomingPlans = plans.filter { !it.isCompleted }
        val upcomingTotal = upcomingPlans.sumOf { it.targetAmount }
        val upcomingSaved = upcomingPlans.sumOf { it.savedAmount }
        val upcomingRemaining = upcomingPlans.sumOf { it.remainingAmount }
        val dueSoonCount = upcomingPlans.count { Formatters.daysUntil(it.targetDateMillis) <= 7 }

        val categoryTotals = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                CategoryBreakdown(
                    category = cat,
                    amount = amt,
                    fraction = if (monthExpense > 0) (amt / monthExpense).toFloat() else 0f
                )
            }

        BudgetUiState(
            selectedMonth = month,
            allTransactions = transactions,
            monthTransactions = monthTx,
            plans = plans,
            settings = settings,
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            totalBalanceAllTime = totalBalance,
            upcomingPlanTotal = upcomingTotal,
            upcomingPlanSaved = upcomingSaved,
            upcomingPlanRemaining = upcomingRemaining,
            projectedBalance = totalBalance - upcomingRemaining,
            expenseByCategory = categoryTotals,
            dueSoonCount = dueSoonCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BudgetUiState()
    )

    init {
        viewModelScope.launch {
            repository.refreshAll()
        }
    }

    fun previousMonth() {
        _selectedMonth.value = _selectedMonth.value.previous()
    }

    fun nextMonth() {
        _selectedMonth.value = _selectedMonth.value.next()
    }

    fun saveTransaction(item: TransactionItem) {
        viewModelScope.launch {
            repository.saveTransaction(item)
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun savePlan(plan: PlannedExpense) {
        viewModelScope.launch {
            repository.savePlan(plan)
        }
    }

    fun deletePlan(id: String) {
        viewModelScope.launch {
            repository.deletePlan(id)
        }
    }

    fun addSavingsToPlan(plan: PlannedExpense, amount: Double) {
        viewModelScope.launch {
            repository.addSavingsToPlan(plan, amount)
        }
    }

    fun markPlanAsPaid(plan: PlannedExpense) {
        viewModelScope.launch {
            repository.markPlanAsPaid(plan)
        }
    }

    fun reopenPlan(plan: PlannedExpense) {
        viewModelScope.launch {
            repository.reopenPlan(plan)
        }
    }

    fun updateCurrency(code: String) {
        viewModelScope.launch {
            repository.updateCurrency(code)
        }
    }

    fun updateMonthlyBudgetLimit(limit: Double) {
        viewModelScope.launch {
            repository.updateMonthlyBudgetLimit(limit)
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            repository.loadDemoData()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
        }
    }
}
