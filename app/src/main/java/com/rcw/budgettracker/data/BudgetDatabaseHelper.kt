package com.rcw.budgettracker.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Calendar

class BudgetDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "rcw_budget_tracker.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_TRANSACTIONS = "transactions"
        const val COL_TX_ID = "id"
        const val COL_TX_TITLE = "title"
        const val COL_TX_AMOUNT = "amount"
        const val COL_TX_TYPE = "type"
        const val COL_TX_CATEGORY = "category"
        const val COL_TX_DATE = "date_millis"
        const val COL_TX_NOTE = "note"

        const val TABLE_PLANS = "planned_expenses"
        const val COL_PLAN_ID = "id"
        const val COL_PLAN_TITLE = "title"
        const val COL_PLAN_TARGET = "target_amount"
        const val COL_PLAN_SAVED = "saved_amount"
        const val COL_PLAN_CATEGORY = "category"
        const val COL_PLAN_DATE = "target_date_millis"
        const val COL_PLAN_PRIORITY = "priority"
        const val COL_PLAN_RECURRENCE = "recurrence"
        const val COL_PLAN_NOTE = "note"
        const val COL_PLAN_COMPLETED = "is_completed"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_TRANSACTIONS (
                $COL_TX_ID TEXT PRIMARY KEY,
                $COL_TX_TITLE TEXT NOT NULL,
                $COL_TX_AMOUNT REAL NOT NULL,
                $COL_TX_TYPE TEXT NOT NULL,
                $COL_TX_CATEGORY TEXT NOT NULL,
                $COL_TX_DATE INTEGER NOT NULL,
                $COL_TX_NOTE TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_tx_date ON $TABLE_TRANSACTIONS($COL_TX_DATE DESC)")

        db.execSQL(
            """
            CREATE TABLE $TABLE_PLANS (
                $COL_PLAN_ID TEXT PRIMARY KEY,
                $COL_PLAN_TITLE TEXT NOT NULL,
                $COL_PLAN_TARGET REAL NOT NULL,
                $COL_PLAN_SAVED REAL NOT NULL DEFAULT 0,
                $COL_PLAN_CATEGORY TEXT NOT NULL,
                $COL_PLAN_DATE INTEGER NOT NULL,
                $COL_PLAN_PRIORITY TEXT NOT NULL,
                $COL_PLAN_RECURRENCE TEXT NOT NULL,
                $COL_PLAN_NOTE TEXT NOT NULL DEFAULT '',
                $COL_PLAN_COMPLETED INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_plan_date ON $TABLE_PLANS($COL_PLAN_DATE ASC)")

        seedInitialData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PLANS")
        onCreate(db)
    }

    private fun seedInitialData(db: SQLiteDatabase) {
        val sampleTransactions = buildSampleTransactions()
        sampleTransactions.forEach { tx ->
            db.insertWithOnConflict(TABLE_TRANSACTIONS, null, tx.toContentValues(), SQLiteDatabase.CONFLICT_REPLACE)
        }
        val samplePlans = buildSamplePlans()
        samplePlans.forEach { plan ->
            db.insertWithOnConflict(TABLE_PLANS, null, plan.toContentValues(), SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun seedDemoDataIfEmpty() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            buildSampleTransactions().forEach {
                db.insertWithOnConflict(TABLE_TRANSACTIONS, null, it.toContentValues(), SQLiteDatabase.CONFLICT_REPLACE)
            }
            buildSamplePlans().forEach {
                db.insertWithOnConflict(TABLE_PLANS, null, it.toContentValues(), SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearAllData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_TRANSACTIONS, null, null)
            db.delete(TABLE_PLANS, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllTransactions(): List<TransactionItem> {
        val result = mutableListOf<TransactionItem>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_TRANSACTIONS,
            null,
            null,
            null,
            null,
            null,
            "$COL_TX_DATE DESC"
        )
        cursor.use {
            while (it.moveToNext()) {
                val typeStr = it.getString(it.getColumnIndexOrThrow(COL_TX_TYPE))
                result.add(
                    TransactionItem(
                        id = it.getString(it.getColumnIndexOrThrow(COL_TX_ID)),
                        title = it.getString(it.getColumnIndexOrThrow(COL_TX_TITLE)),
                        amount = it.getDouble(it.getColumnIndexOrThrow(COL_TX_AMOUNT)),
                        type = runCatching { TransactionType.valueOf(typeStr) }.getOrDefault(TransactionType.EXPENSE),
                        category = it.getString(it.getColumnIndexOrThrow(COL_TX_CATEGORY)),
                        dateMillis = it.getLong(it.getColumnIndexOrThrow(COL_TX_DATE)),
                        note = it.getString(it.getColumnIndexOrThrow(COL_TX_NOTE))
                    )
                )
            }
        }
        return result
    }

    fun upsertTransaction(item: TransactionItem) {
        writableDatabase.insertWithOnConflict(
            TABLE_TRANSACTIONS,
            null,
            item.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteTransaction(id: String) {
        writableDatabase.delete(TABLE_TRANSACTIONS, "$COL_TX_ID = ?", arrayOf(id))
    }

    fun getAllPlans(): List<PlannedExpense> {
        val result = mutableListOf<PlannedExpense>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PLANS,
            null,
            null,
            null,
            null,
            null,
            "$COL_PLAN_COMPLETED ASC, $COL_PLAN_DATE ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                val priorityStr = it.getString(it.getColumnIndexOrThrow(COL_PLAN_PRIORITY))
                val recurrenceStr = it.getString(it.getColumnIndexOrThrow(COL_PLAN_RECURRENCE))
                result.add(
                    PlannedExpense(
                        id = it.getString(it.getColumnIndexOrThrow(COL_PLAN_ID)),
                        title = it.getString(it.getColumnIndexOrThrow(COL_PLAN_TITLE)),
                        targetAmount = it.getDouble(it.getColumnIndexOrThrow(COL_PLAN_TARGET)),
                        savedAmount = it.getDouble(it.getColumnIndexOrThrow(COL_PLAN_SAVED)),
                        category = it.getString(it.getColumnIndexOrThrow(COL_PLAN_CATEGORY)),
                        targetDateMillis = it.getLong(it.getColumnIndexOrThrow(COL_PLAN_DATE)),
                        priority = runCatching { PlanPriority.valueOf(priorityStr) }.getOrDefault(PlanPriority.MEDIUM),
                        recurrence = runCatching { PlanRecurrence.valueOf(recurrenceStr) }.getOrDefault(PlanRecurrence.ONE_TIME),
                        note = it.getString(it.getColumnIndexOrThrow(COL_PLAN_NOTE)),
                        isCompleted = it.getInt(it.getColumnIndexOrThrow(COL_PLAN_COMPLETED)) == 1
                    )
                )
            }
        }
        return result
    }

    fun upsertPlan(plan: PlannedExpense) {
        writableDatabase.insertWithOnConflict(
            TABLE_PLANS,
            null,
            plan.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deletePlan(id: String) {
        writableDatabase.delete(TABLE_PLANS, "$COL_PLAN_ID = ?", arrayOf(id))
    }

    private fun TransactionItem.toContentValues() = ContentValues().apply {
        put(COL_TX_ID, id)
        put(COL_TX_TITLE, title)
        put(COL_TX_AMOUNT, amount)
        put(COL_TX_TYPE, type.name)
        put(COL_TX_CATEGORY, category)
        put(COL_TX_DATE, dateMillis)
        put(COL_TX_NOTE, note)
    }

    private fun PlannedExpense.toContentValues() = ContentValues().apply {
        put(COL_PLAN_ID, id)
        put(COL_PLAN_TITLE, title)
        put(COL_PLAN_TARGET, targetAmount)
        put(COL_PLAN_SAVED, savedAmount)
        put(COL_PLAN_CATEGORY, category)
        put(COL_PLAN_DATE, targetDateMillis)
        put(COL_PLAN_PRIORITY, priority.name)
        put(COL_PLAN_RECURRENCE, recurrence.name)
        put(COL_PLAN_NOTE, note)
        put(COL_PLAN_COMPLETED, if (isCompleted) 1 else 0)
    }

    private fun daysOffset(days: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun buildSampleTransactions(): List<TransactionItem> = listOf(
        TransactionItem(
            id = "sample_tx_1",
            title = "Monthly Salary",
            amount = 55000.0,
            type = TransactionType.INCOME,
            category = "Salary",
            dateMillis = daysOffset(-18),
            note = "Primary income deposit"
        ),
        TransactionItem(
            id = "sample_tx_2",
            title = "UI Freelance Project",
            amount = 14500.0,
            type = TransactionType.INCOME,
            category = "Freelance",
            dateMillis = daysOffset(-8),
            note = "Client milestone payment"
        ),
        TransactionItem(
            id = "sample_tx_3",
            title = "House Rent",
            amount = 16000.0,
            type = TransactionType.EXPENSE,
            category = "Rent & Home",
            dateMillis = daysOffset(-16),
            note = "Apartment monthly rent"
        ),
        TransactionItem(
            id = "sample_tx_4",
            title = "Monthly Groceries",
            amount = 6400.0,
            type = TransactionType.EXPENSE,
            category = "Food",
            dateMillis = daysOffset(-10),
            note = "Rice, vegetables, cooking essentials"
        ),
        TransactionItem(
            id = "sample_tx_5",
            title = "Electricity & Internet",
            amount = 2950.0,
            type = TransactionType.EXPENSE,
            category = "Bills & Utilities",
            dateMillis = daysOffset(-5),
            note = "DESCO + broadband bill"
        ),
        TransactionItem(
            id = "sample_tx_6",
            title = "Office Commute",
            amount = 1850.0,
            type = TransactionType.EXPENSE,
            category = "Transport",
            dateMillis = daysOffset(-2),
            note = "Metro & ride share"
        ),
        TransactionItem(
            id = "sample_tx_7",
            title = "Family Dinner",
            amount = 2200.0,
            type = TransactionType.EXPENSE,
            category = "Food",
            dateMillis = daysOffset(0),
            note = "Weekend dinner outing"
        )
    )

    private fun buildSamplePlans(): List<PlannedExpense> = listOf(
        PlannedExpense(
            id = "sample_plan_1",
            title = "Next Month Rent",
            targetAmount = 16000.0,
            savedAmount = 12000.0,
            category = "Rent & Home",
            targetDateMillis = daysOffset(10),
            priority = PlanPriority.HIGH,
            recurrence = PlanRecurrence.MONTHLY,
            note = "Keep reserved before the 5th"
        ),
        PlannedExpense(
            id = "sample_plan_2",
            title = "Health Checkup",
            targetAmount = 5000.0,
            savedAmount = 2500.0,
            category = "Health",
            targetDateMillis = daysOffset(18),
            priority = PlanPriority.MEDIUM,
            recurrence = PlanRecurrence.YEARLY,
            note = "Routine annual checkup"
        ),
        PlannedExpense(
            id = "sample_plan_3",
            title = "New Headphones",
            targetAmount = 8500.0,
            savedAmount = 3200.0,
            category = "Shopping",
            targetDateMillis = daysOffset(35),
            priority = PlanPriority.LOW,
            recurrence = PlanRecurrence.ONE_TIME,
            note = "Wireless noise-canceling"
        ),
        PlannedExpense(
            id = "sample_plan_4",
            title = "Internet Renewal",
            targetAmount = 1200.0,
            savedAmount = 1200.0,
            category = "Bills & Utilities",
            targetDateMillis = daysOffset(4),
            priority = PlanPriority.HIGH,
            recurrence = PlanRecurrence.MONTHLY,
            note = "Ready to pay"
        )
    )
}
