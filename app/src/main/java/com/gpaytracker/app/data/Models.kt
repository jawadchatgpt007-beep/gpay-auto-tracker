package com.gpaytracker.app.data

import androidx.compose.ui.graphics.Color

enum class TransactionType {
    DEBIT,
    CREDIT
}

enum class ExpenseCategory(
    val displayName: String,
    val color: Color
) {
    FOOD("Food", Color(0xFFEA580C)),
    GROCERIES("Grocery", Color(0xFF16A34A)),
    DRESS("Dress", Color(0xFFE11D48)),
    TRANSPORT("Transport", Color(0xFF2563EB)),
    BILLS("Bills", Color(0xFF7C3AED)),
    SHOPPING("Shopping", Color(0xFFDB2777)),
    ENTERTAINMENT("Fun", Color(0xFFCA8A04)),
    HEALTH("Health", Color(0xFF0D9488)),
    TRANSFERS("Transfers", Color(0xFF4F46E5)),
    INCOME("Income", Color(0xFF059669)),
    OTHER("Other", Color(0xFF64748B));

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull {
                it.name.equals(name, ignoreCase = true) ||
                    it.displayName.equals(name, ignoreCase = true) ||
                    (it == GROCERIES && name.equals("Groceries", ignoreCase = true))
            } ?: OTHER
    }
}

data class Expense(
    val id: Long = 0L,
    val amountPaise: Long,
    val merchant: String,
    val category: ExpenseCategory,
    val type: TransactionType,
    val source: String,
    val rawText: String,
    val timestampMillis: Long,
    val note: String = ""
)

data class CategoryRule(
    val id: Long = 0L,
    val keyword: String,
    val category: ExpenseCategory
)

object DefaultRules {
    val items: List<Pair<String, ExpenseCategory>> = listOf(
        // Food
        "zomato" to ExpenseCategory.FOOD,
        "swiggy" to ExpenseCategory.FOOD,
        "dominos" to ExpenseCategory.FOOD,
        "pizza" to ExpenseCategory.FOOD,
        "mcdonald" to ExpenseCategory.FOOD,
        "kfc" to ExpenseCategory.FOOD,
        "starbucks" to ExpenseCategory.FOOD,
        "cafe" to ExpenseCategory.FOOD,
        "coffee" to ExpenseCategory.FOOD,
        "chai" to ExpenseCategory.FOOD,
        "tea" to ExpenseCategory.FOOD,
        "bakery" to ExpenseCategory.FOOD,
        "restaurant" to ExpenseCategory.FOOD,
        "biryani" to ExpenseCategory.FOOD,
        "burger" to ExpenseCategory.FOOD,
        // Grocery
        "blinkit" to ExpenseCategory.GROCERIES,
        "zepto" to ExpenseCategory.GROCERIES,
        "instamart" to ExpenseCategory.GROCERIES,
        "bigbasket" to ExpenseCategory.GROCERIES,
        "dmart" to ExpenseCategory.GROCERIES,
        "reliance fresh" to ExpenseCategory.GROCERIES,
        "grocery" to ExpenseCategory.GROCERIES,
        "supermarket" to ExpenseCategory.GROCERIES,
        "dairy" to ExpenseCategory.GROCERIES,
        "milk" to ExpenseCategory.GROCERIES,
        // Dress & Apparel
        "myntra" to ExpenseCategory.DRESS,
        "ajio" to ExpenseCategory.DRESS,
        "zudio" to ExpenseCategory.DRESS,
        "westside" to ExpenseCategory.DRESS,
        "h&m" to ExpenseCategory.DRESS,
        "zara" to ExpenseCategory.DRESS,
        "uniqlo" to ExpenseCategory.DRESS,
        "pantaloons" to ExpenseCategory.DRESS,
        "max fashion" to ExpenseCategory.DRESS,
        "dress" to ExpenseCategory.DRESS,
        "clothing" to ExpenseCategory.DRESS,
        "apparel" to ExpenseCategory.DRESS,
        "garment" to ExpenseCategory.DRESS,
        // Transport
        "uber" to ExpenseCategory.TRANSPORT,
        "ola" to ExpenseCategory.TRANSPORT,
        "rapido" to ExpenseCategory.TRANSPORT,
        "namma yatri" to ExpenseCategory.TRANSPORT,
        "metro" to ExpenseCategory.TRANSPORT,
        "irctc" to ExpenseCategory.TRANSPORT,
        "redbus" to ExpenseCategory.TRANSPORT,
        "petrol" to ExpenseCategory.TRANSPORT,
        "fuel" to ExpenseCategory.TRANSPORT,
        "shell" to ExpenseCategory.TRANSPORT,
        "hpcl" to ExpenseCategory.TRANSPORT,
        "bpcl" to ExpenseCategory.TRANSPORT,
        "iocl" to ExpenseCategory.TRANSPORT,
        "fastag" to ExpenseCategory.TRANSPORT,
        "parking" to ExpenseCategory.TRANSPORT,
        // Bills & Recharges
        "jio" to ExpenseCategory.BILLS,
        "airtel" to ExpenseCategory.BILLS,
        "vi " to ExpenseCategory.BILLS,
        "vodafone" to ExpenseCategory.BILLS,
        "bsnl" to ExpenseCategory.BILLS,
        "recharge" to ExpenseCategory.BILLS,
        "electricity" to ExpenseCategory.BILLS,
        "bescom" to ExpenseCategory.BILLS,
        "tata power" to ExpenseCategory.BILLS,
        "broadband" to ExpenseCategory.BILLS,
        "act fibernet" to ExpenseCategory.BILLS,
        "gas" to ExpenseCategory.BILLS,
        "water bill" to ExpenseCategory.BILLS,
        "rent" to ExpenseCategory.BILLS,
        "emi" to ExpenseCategory.BILLS,
        "insurance" to ExpenseCategory.BILLS,
        // Shopping
        "amazon" to ExpenseCategory.SHOPPING,
        "flipkart" to ExpenseCategory.SHOPPING,
        "nykaa" to ExpenseCategory.SHOPPING,
        "meesho" to ExpenseCategory.SHOPPING,
        "croma" to ExpenseCategory.SHOPPING,
        "decathlon" to ExpenseCategory.SHOPPING,
        "ikea" to ExpenseCategory.SHOPPING,
        // Entertainment
        "netflix" to ExpenseCategory.ENTERTAINMENT,
        "spotify" to ExpenseCategory.ENTERTAINMENT,
        "hotstar" to ExpenseCategory.ENTERTAINMENT,
        "prime video" to ExpenseCategory.ENTERTAINMENT,
        "youtube" to ExpenseCategory.ENTERTAINMENT,
        "bookmyshow" to ExpenseCategory.ENTERTAINMENT,
        "pvr" to ExpenseCategory.ENTERTAINMENT,
        "inox" to ExpenseCategory.ENTERTAINMENT,
        "playstation" to ExpenseCategory.ENTERTAINMENT,
        "steam" to ExpenseCategory.ENTERTAINMENT,
        // Health
        "apollo" to ExpenseCategory.HEALTH,
        "pharmeasy" to ExpenseCategory.HEALTH,
        "1mg" to ExpenseCategory.HEALTH,
        "medplus" to ExpenseCategory.HEALTH,
        "pharmacy" to ExpenseCategory.HEALTH,
        "medical" to ExpenseCategory.HEALTH,
        "hospital" to ExpenseCategory.HEALTH,
        "clinic" to ExpenseCategory.HEALTH,
        "diagnostic" to ExpenseCategory.HEALTH,
        "gym" to ExpenseCategory.HEALTH,
        "cult.fit" to ExpenseCategory.HEALTH
    )
}
