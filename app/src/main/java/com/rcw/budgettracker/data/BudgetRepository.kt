package com.rcw.budgettracker.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

class BudgetRepository(context: Context) {

    private val dbHelper = BudgetDatabaseHelper(context.applicationContext)
    private val prefs = context.applicationContext.getSharedPreferences("rcw_budget_prefs", Context.MODE_PRIVATE)

    private val _transactions = MutableStateFlow<List<TransactionItem>>(emptyList())
    val transactions: StateFlow<List<TransactionItem>> = _transactions.asStateFlow()

    private val _plans = MutableStateFlow<List<PlannedExpense>>(emptyList())
    val plans: StateFlow<List<PlannedExpense>> = _plans.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<BudgetSettings> = _settings.asStateFlow()

    suspend fun refreshAll() = withContext(Dispatchers.IO) {
        _transactions.value = dbHelper.getAllTransactions()
        _plans.value = dbHelper.getAllPlans()
        _settings.value = loadSettings()
    }

    suspend fun saveTransaction(item: TransactionItem) = withContext(Dispatchers.IO) {
        dbHelper.upsertTransaction(item)
        _transactions.value = dbHelper.getAllTransactions()
    }

    suspend fun deleteTransaction(id: String) = withContext(Dispatchers.IO) {
        dbHelper.deleteTransaction(id)
        _transactions.value = dbHelper.getAllTransactions()
    }

    suspend fun savePlan(plan: PlannedExpense) = withContext(Dispatchers.IO) {
        dbHelper.upsertPlan(plan)
        _plans.value = dbHelper.getAllPlans()
    }

    suspend fun deletePlan(id: String) = withContext(Dispatchers.IO) {
        dbHelper.deletePlan(id)
        _plans.value = dbHelper.getAllPlans()
    }

    suspend fun addSavingsToPlan(plan: PlannedExpense, amountToAdd: Double) = withContext(Dispatchers.IO) {
        if (amountToAdd <= 0.0) return@withContext
        val updatedSaved = (plan.savedAmount + amountToAdd).coerceAtMost(plan.targetAmount)
        dbHelper.upsertPlan(plan.copy(savedAmount = updatedSaved))
        _plans.value = dbHelper.getAllPlans()
    }

    suspend fun markPlanAsPaid(plan: PlannedExpense, paymentDateMillis: Long = System.currentTimeMillis()) =
        withContext(Dispatchers.IO) {
            // Convert the planned expense into a real expense transaction.
            val transaction = TransactionItem(
                id = UUID.randomUUID().toString(),
                title = plan.title,
                amount = plan.targetAmount,
                type = TransactionType.EXPENSE,
                category = plan.category,
                dateMillis = paymentDateMillis,
                note = if (plan.note.isBlank()) "Paid from future plan" else "${plan.note} (from plan)"
            )
            dbHelper.upsertTransaction(transaction)

            if (plan.recurrence == PlanRecurrence.ONE_TIME) {
                dbHelper.upsertPlan(
                    plan.copy(
                        savedAmount = plan.targetAmount,
                        isCompleted = true
                    )
                )
            } else {
                // Mark current cycle completed in history and schedule the next occurrence.
                dbHelper.upsertPlan(
                    plan.copy(
                        id = UUID.randomUUID().toString(),
                        savedAmount = plan.targetAmount,
                        isCompleted = true
                    )
                )
                val nextDate = nextOccurrenceDate(plan.targetDateMillis, plan.recurrence)
                dbHelper.upsertPlan(
                    plan.copy(
                        savedAmount = 0.0,
                        targetDateMillis = nextDate,
                        isCompleted = false
                    )
                )
            }

            _transactions.value = dbHelper.getAllTransactions()
            _plans.value = dbHelper.getAllPlans()
        }

    suspend fun reopenPlan(plan: PlannedExpense) = withContext(Dispatchers.IO) {
        dbHelper.upsertPlan(plan.copy(isCompleted = false))
        _plans.value = dbHelper.getAllPlans()
    }

    suspend fun updateCurrency(currencyCode: String) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY_CURRENCY, currencyCode).apply()
        _settings.value = loadSettings()
    }

    suspend fun updateMonthlyBudgetLimit(limit: Double) = withContext(Dispatchers.IO) {
        prefs.edit().putFloat(KEY_MONTHLY_LIMIT, limit.toFloat().coerceAtLeast(0f)).apply()
        _settings.value = loadSettings()
    }

    suspend fun loadDemoData() = withContext(Dispatchers.IO) {
        dbHelper.seedDemoDataIfEmpty()
        _transactions.value = dbHelper.getAllTransactions()
        _plans.value = dbHelper.getAllPlans()
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        dbHelper.clearAllData()
        _transactions.value = emptyList()
        _plans.value = emptyList()
    }

    private fun loadSettings(): BudgetSettings {
        val code = prefs.getString(KEY_CURRENCY, "BDT") ?: "BDT"
        val limit = prefs.getFloat(KEY_MONTHLY_LIMIT, 45000f).toDouble()
        return BudgetSettings(currencyCode = code, monthlyBudgetLimit = limit)
    }

    private fun nextOccurrenceDate(currentMillis: Long, recurrence: PlanRecurrence): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        when (recurrence) {
            PlanRecurrence.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            PlanRecurrence.MONTHLY -> cal.add(Calendar.MONTH, 1)
            PlanRecurrence.YEARLY -> cal.add(Calendar.YEAR, 1)
            PlanRecurrence.ONE_TIME -> Unit
        }
        return cal.timeInMillis
    }

    companion object {
        private const val KEY_CURRENCY = "currency_code"
        private const val KEY_MONTHLY_LIMIT = "monthly_budget_limit"
    }
}
