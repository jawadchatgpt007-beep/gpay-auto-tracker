package com.gpaytracker.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.gpaytracker.app.data.ExpenseCategory

/** Crisp Material icon mapping and muted aesthetic tones for each spending category. */
object CategoryVisuals {

    fun icon(category: ExpenseCategory): ImageVector = when (category) {
        ExpenseCategory.FOOD -> Icons.Outlined.Restaurant
        ExpenseCategory.GROCERIES -> Icons.Outlined.ShoppingCart
        ExpenseCategory.DRESS -> Icons.Outlined.Checkroom
        ExpenseCategory.TRANSPORT -> Icons.Outlined.DirectionsCar
        ExpenseCategory.BILLS -> Icons.Outlined.ReceiptLong
        ExpenseCategory.SHOPPING -> Icons.Outlined.ShoppingBag
        ExpenseCategory.ENTERTAINMENT -> Icons.Outlined.ConfirmationNumber
        ExpenseCategory.HEALTH -> Icons.Outlined.FavoriteBorder
        ExpenseCategory.TRANSFERS -> Icons.Outlined.SwapHoriz
        ExpenseCategory.INCOME -> Icons.Outlined.AccountBalanceWallet
        ExpenseCategory.OTHER -> Icons.Outlined.MoreHoriz
    }

    /** Soft, harmonious muted hues inspired by minimalist editorial finance apps. */
    fun accent(category: ExpenseCategory): Color = when (category) {
        ExpenseCategory.FOOD -> Color(0xFFD96B3A)
        ExpenseCategory.GROCERIES -> Color(0xFF2E8B67)
        ExpenseCategory.DRESS -> Color(0xFFC45577)
        ExpenseCategory.TRANSPORT -> Color(0xFF3E6FBF)
        ExpenseCategory.BILLS -> Color(0xFF6F56B8)
        ExpenseCategory.SHOPPING -> Color(0xFFB85B92)
        ExpenseCategory.ENTERTAINMENT -> Color(0xFFC2912B)
        ExpenseCategory.HEALTH -> Color(0xFF288E8C)
        ExpenseCategory.TRANSFERS -> Color(0xFF5563A8)
        ExpenseCategory.INCOME -> Color(0xFF1F8766)
        ExpenseCategory.OTHER -> Color(0xFF717680)
    }
}
