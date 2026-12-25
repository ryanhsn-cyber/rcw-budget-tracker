package com.rcw.budgettracker.util

import com.rcw.budgettracker.data.Currencies
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val dayHeaderFormat = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())

    fun formatMoney(amount: Double, currencyCode: String, showSign: Boolean = false): String {
        val symbol = Currencies.symbolFor(currencyCode)
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        val formatted = nf.format(abs(amount))
        return when {
            showSign && amount > 0 -> "+$symbol$formatted"
            showSign && amount < 0 -> "-$symbol$formatted"
            amount < 0 -> "-$symbol$formatted"
            else -> "$symbol$formatted"
        }
    }

    fun formatMonthYear(year: Int, monthZeroIndexed: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun formatDate(millis: Long): String {
        return shortDateFormat.format(Date(millis))
    }

    fun formatDayHeader(millis: Long): String {
        val today = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = millis }
        if (sameDay(today, target)) return "Today"
        today.add(Calendar.DAY_OF_YEAR, -1)
        if (sameDay(today, target)) return "Yesterday"
        return dayHeaderFormat.format(Date(millis))
    }

    fun daysUntil(targetMillis: Long): Int {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val end = Calendar.getInstance().apply {
            timeInMillis = targetMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val diffMs = end - start
        return (diffMs / (1000L * 60L * 60L * 24L)).toInt()
    }

    fun dueLabel(targetMillis: Long, isCompleted: Boolean): String {
        if (isCompleted) return "Completed"
        val days = daysUntil(targetMillis)
        return when {
            days < -1 -> "Overdue by ${abs(days)}d"
            days == -1 -> "Overdue by 1d"
            days == 0 -> "Due today"
            days == 1 -> "Due tomorrow"
            days <= 30 -> "In $days days"
            else -> "In ${days / 30} mo"
        }
    }

    fun isInMonth(millis: Long, year: Int, monthZeroIndexed: Int): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroIndexed
    }

    fun dayStartKey(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun sameDay(a: Calendar, b: Calendar): Boolean {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }
}
