package com.rcw.budgettracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rcw.budgettracker.data.PlanPriority
import com.rcw.budgettracker.data.PlanRecurrence
import com.rcw.budgettracker.data.PlannedExpense
import com.rcw.budgettracker.ui.BudgetUiState
import com.rcw.budgettracker.ui.components.CategoryBadge
import com.rcw.budgettracker.ui.theme.ExpenseRed
import com.rcw.budgettracker.ui.theme.IncomeGreen
import com.rcw.budgettracker.ui.theme.PlanBlue
import com.rcw.budgettracker.ui.theme.TealDeep
import com.rcw.budgettracker.ui.theme.TealPrimary
import com.rcw.budgettracker.ui.theme.WarningAmber
import com.rcw.budgettracker.util.Formatters

private enum class PlanFilter(val label: String) {
    UPCOMING("Upcoming"),
    HIGH_PRIORITY("High Priority"),
    ALL("All"),
    COMPLETED("Completed")
}

@Composable
fun PlansScreen(
    uiState: BudgetUiState,
    onAddPlan: () -> Unit,
    onEditPlan: (PlannedExpense) -> Unit,
    onAddSavings: (PlannedExpense) -> Unit,
    onMarkPaid: (PlannedExpense) -> Unit,
    onReopenPlan: (PlannedExpense) -> Unit
) {
    var filter by remember { mutableStateOf(PlanFilter.UPCOMING) }
    val currency = uiState.settings.currencyCode

    val filteredPlans = remember(uiState.plans, filter) {
        when (filter) {
            PlanFilter.UPCOMING -> uiState.plans.filter { !it.isCompleted }
            PlanFilter.HIGH_PRIORITY -> uiState.plans.filter { !it.isCompleted && it.priority == PlanPriority.HIGH }
            PlanFilter.COMPLETED -> uiState.plans.filter { it.isCompleted }
            PlanFilter.ALL -> uiState.plans
        }.sortedWith(compareBy<PlannedExpense> { it.isCompleted }.thenBy { it.targetDateMillis })
    }

    val overallProgress = if (uiState.upcomingPlanTotal > 0.0) {
        (uiState.upcomingPlanSaved / uiState.upcomingPlanTotal).toFloat().coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Future Plans",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Plan upcoming expenses & save ahead",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onAddPlan,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Plan")
                }
            }
        }

        // Summary Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(TealDeep, TealPrimary)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "UPCOMING COMMITMENTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        if (uiState.dueSoonCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = WarningAmber.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "${uiState.dueSoonCount} due within 7d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = Formatters.formatMoney(uiState.upcomingPlanTotal, currency),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )

                    LinearProgressIndicator(
                        progress = { overallProgress },
                        color = Color(0xFF5EEAD4),
                        trackColor = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Saved / Allocated", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.75f))
                            Text(
                                Formatters.formatMoney(uiState.upcomingPlanSaved, currency),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF99F6E4)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Still Needed", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.75f))
                            Text(
                                Formatters.formatMoney(uiState.upcomingPlanRemaining, currency),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PlanFilter.entries) { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option.label) }
                    )
                }
            }
        }

        if (filteredPlans.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EventNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("No plans here yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Create a future expense plan to reserve money before bills or goals arrive.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredPlans, key = { it.id }) { plan ->
                PlannedExpenseCard(
                    plan = plan,
                    currencyCode = currency,
                    onClick = { onEditPlan(plan) },
                    onAddSavings = { onAddSavings(plan) },
                    onMarkPaid = { onMarkPaid(plan) },
                    onReopen = { onReopenPlan(plan) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun PlannedExpenseCard(
    plan: PlannedExpense,
    currencyCode: String,
    onClick: () -> Unit,
    onAddSavings: () -> Unit,
    onMarkPaid: () -> Unit,
    onReopen: () -> Unit
) {
    val days = Formatters.daysUntil(plan.targetDateMillis)
    val dueColor = when {
        plan.isCompleted -> IncomeGreen
        days < 0 -> ExpenseRed
        days <= 7 -> WarningAmber
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val priorityColor = when (plan.priority) {
        PlanPriority.HIGH -> ExpenseRed
        PlanPriority.MEDIUM -> WarningAmber
        PlanPriority.LOW -> PlanBlue
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(category = plan.category, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = plan.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = priorityColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = plan.priority.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = priorityColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${Formatters.formatDate(plan.targetDateMillis)} • ${Formatters.dueLabel(plan.targetDateMillis, plan.isCompleted)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = dueColor
                        )
                    }
                }
            }

            if (plan.recurrence != PlanRecurrence.ONE_TIME || plan.note.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (plan.recurrence != PlanRecurrence.ONE_TIME) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Repeat, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(plan.recurrence.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (plan.note.isNotBlank()) {
                        Text(
                            text = plan.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Progress section
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Saved ${Formatters.formatMoney(plan.savedAmount, currencyCode)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(plan.progress * 100).toInt()}% of ${Formatters.formatMoney(plan.targetAmount, currencyCode)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (plan.isCompleted) IncomeGreen else MaterialTheme.colorScheme.onSurface
                    )
                }
                LinearProgressIndicator(
                    progress = { plan.progress },
                    color = if (plan.isCompleted || plan.progress >= 1f) IncomeGreen else TealPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            // Actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!plan.isCompleted) {
                    if (plan.remainingAmount > 0.0) {
                        OutlinedButton(
                            onClick = onAddSavings,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save")
                        }
                    }
                    Button(
                        onClick = onMarkPaid,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Mark Paid")
                    }
                } else {
                    OutlinedButton(
                        onClick = onReopen,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Move to Upcoming")
                    }
                }
            }
        }
    }
}
