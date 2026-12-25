package com.rcw.budgettracker.data

import java.util.UUID

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense")
}

enum class PlanPriority(val label: String, val sortOrder: Int) {
    HIGH("High", 0),
    MEDIUM("Medium", 1),
    LOW("Low", 2)
}

enum class PlanRecurrence(val label: String) {
    ONE_TIME("One-time"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

data class CategoryOption(
    val name: String,
    val type: TransactionType,
    val colorHex: Long
)

object BudgetCategories {
    val incomeCategories = listOf(
        CategoryOption("Salary", TransactionType.INCOME, 0xFF0F766E),
        CategoryOption("Freelance", TransactionType.INCOME, 0xFF0284C7),
        CategoryOption("Business", TransactionType.INCOME, 0xFF2563EB),
        CategoryOption("Investment", TransactionType.INCOME, 0xFF7C3AED),
        CategoryOption("Gift", TransactionType.INCOME, 0xFFDB2777),
        CategoryOption("Other Income", TransactionType.INCOME, 0xFF475569)
    )

    val expenseCategories = listOf(
        CategoryOption("Food", TransactionType.EXPENSE, 0xFFEA580C),
        CategoryOption("Transport", TransactionType.EXPENSE, 0xFF0284C7),
        CategoryOption("Rent & Home", TransactionType.EXPENSE, 0xFF7C3AED),
        CategoryOption("Bills & Utilities", TransactionType.EXPENSE, 0xFFD97706),
        CategoryOption("Shopping", TransactionType.EXPENSE, 0xFFDB2777),
        CategoryOption("Health", TransactionType.EXPENSE, 0xFFDC2626),
        CategoryOption("Education", TransactionType.EXPENSE, 0xFF2563EB),
        CategoryOption("Entertainment", TransactionType.EXPENSE, 0xFF9333EA),
        CategoryOption("Family", TransactionType.EXPENSE, 0xFF0D9488),
        CategoryOption("Other", TransactionType.EXPENSE, 0xFF64748B)
    )

    val all = incomeCategories + expenseCategories

    fun colorFor(category: String): Long {
        return all.firstOrNull { it.name.equals(category, ignoreCase = true) }?.colorHex ?: 0xFF64748B
    }
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String
)

object Currencies {
    val list = listOf(
        CurrencyOption("BDT", "৳", "Bangladeshi Taka"),
        CurrencyOption("USD", "$", "US Dollar"),
        CurrencyOption("EUR", "€", "Euro"),
        CurrencyOption("GBP", "£", "British Pound"),
        CurrencyOption("INR", "₹", "Indian Rupee")
    )

    fun symbolFor(code: String): String {
        return list.firstOrNull { it.code == code }?.symbol ?: "৳"
    }
}

data class TransactionItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val dateMillis: Long,
    val note: String = ""
)

data class PlannedExpense(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val targetAmount: Double,
    val savedAmount: Double = 0.0,
    val category: String,
    val targetDateMillis: Long,
    val priority: PlanPriority = PlanPriority.MEDIUM,
    val recurrence: PlanRecurrence = PlanRecurrence.ONE_TIME,
    val note: String = "",
    val isCompleted: Boolean = false
) {
    val remainingAmount: Double
        get() = (targetAmount - savedAmount).coerceAtLeast(0.0)

    val progress: Float
        get() = if (targetAmount <= 0.0) 1f else (savedAmount / targetAmount).toFloat().coerceIn(0f, 1f)
}

data class BudgetSettings(
    val currencyCode: String = "BDT",
    val monthlyBudgetLimit: Double = 45000.0
)
