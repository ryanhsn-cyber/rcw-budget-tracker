package com.rcw.budgettracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rcw.budgettracker.data.BudgetCategories

fun categoryIcon(category: String): ImageVector {
    return when (category.lowercase()) {
        "salary" -> Icons.Outlined.AccountBalance
        "freelance" -> Icons.Outlined.LaptopMac
        "business" -> Icons.Outlined.Storefront
        "investment" -> Icons.Outlined.TrendingUp
        "gift" -> Icons.Outlined.CardGiftcard
        "other income" -> Icons.Outlined.WorkOutline
        "food" -> Icons.Outlined.Restaurant
        "transport" -> Icons.Outlined.DirectionsCar
        "rent & home" -> Icons.Outlined.Home
        "bills & utilities" -> Icons.Outlined.ReceiptLong
        "shopping" -> Icons.Outlined.ShoppingBag
        "health" -> Icons.Outlined.LocalHospital
        "education" -> Icons.Outlined.School
        "entertainment" -> Icons.Outlined.Movie
        "family" -> Icons.Outlined.FamilyRestroom
        else -> Icons.Outlined.Category
    }
}

@Composable
fun CategoryBadge(
    category: String,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val accent = Color(BudgetCategories.colorFor(category))
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = categoryIcon(category),
            contentDescription = category,
            tint = accent,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}
