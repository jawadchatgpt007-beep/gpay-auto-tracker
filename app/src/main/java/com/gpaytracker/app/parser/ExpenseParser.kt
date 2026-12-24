package com.gpaytracker.app.parser

import com.gpaytracker.app.data.CategoryRule
import com.gpaytracker.app.data.ExpenseCategory
import com.gpaytracker.app.data.TransactionType
import java.util.Locale

data class ParsedTransaction(
    val amount: Double,
    val merchant: String,
    val type: TransactionType,
    val category: ExpenseCategory
)

object ExpenseParser {

    private val amountRegex = Regex(
        """(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val ignoreKeywords = listOf(
        "otp", "one time password", "verification code", "secret code",
        "get up to", "win up to", "flat ₹", "flat rs", "cashback offer",
        "scratch card", "reward unlocked", "offer ends", "discount",
        "failed", "declined", "unsuccessful", "not completed",
        "requesting ₹", "requesting rs", "requested ₹", "requested rs",
        "has requested", "collect request", "bill is due", "due on",
        "minimum due", "reminder:"
    )

    private val debitSignals = Regex(
        """\b(paid|sent|debited|spent|withdrawn|deducted|purchase|payment of|txn of)\b""",
        RegexOption.IGNORE_CASE
    )

    private val creditSignals = Regex(
        """\b(received|credited|deposited|refund|refunded|cashback received|paid you)\b""",
        RegexOption.IGNORE_CASE
    )

    private val merchantPatterns = listOf(
        // "Rahul Sharma paid you ₹500"
        Regex("""^([A-Za-z0-9&._' -]+?)\s+paid\s+you\b""", RegexOption.IGNORE_CASE),
        // "to VPA airtelprepaid@paytm", "to Swiggy via Google Pay"
        Regex("""\b(?:to|from)\s+(?:vpa\s+|upi/)?([A-Za-z0-9@&._' -]+?)(?:\s+(?:via|on|for|using|ref|upi|avl|with|info|a/c|\(|$)|[.,;]|$)""", RegexOption.IGNORE_CASE),
        // "at MYNTRA DESIGNS on 24-12-26"
        Regex("""\bat\s+([A-Za-z0-9@&._' -]+?)(?:\s+(?:on|via|ref|for|using|\(|$)|[.,;]|$)""", RegexOption.IGNORE_CASE),
        // "for UPI/zomato@okaxis"
        Regex("""\bfor\s+(?:vpa\s+|upi/)([A-Za-z0-9@&._' -]+?)(?:\s+(?:on|via|ref|avl|\(|$)|[.,;]|$)""", RegexOption.IGNORE_CASE),
        // "by UPI/RAHUL SHARMA"
        Regex("""\bby\s+(?:upi/)([A-Za-z0-9@&._' -]+?)(?:\s+(?:on|via|ref|avl|\(|$)|[.,;]|$)""", RegexOption.IGNORE_CASE)
    )

    fun parse(
        rawText: String,
        rules: List<CategoryRule>,
        sourceLabel: String = "UPI"
    ): ParsedTransaction? {
        val text = rawText.replace('\n', ' ').replace(Regex("""\s+"""), " ").trim()
        if (text.length < 6) return null

        val lower = text.lowercase(Locale.ROOT)
        if (ignoreKeywords.any { lower.contains(it) }) return null

        val hasDebit = debitSignals.containsMatchIn(text)
        val hasCredit = creditSignals.containsMatchIn(text)
        if (!hasDebit && !hasCredit) return null

        // Special case: "X paid you ₹500" contains "paid", so credit check takes priority.
        val type = when {
            lower.contains("paid you") -> TransactionType.CREDIT
            hasCredit && !hasDebit -> TransactionType.CREDIT
            lower.contains("credited") && !lower.contains("debited") -> TransactionType.CREDIT
            lower.contains("received") && !lower.contains("sent") -> TransactionType.CREDIT
            else -> TransactionType.DEBIT
        }

        val amountMatch = amountRegex.find(text) ?: return null
        val amountStr = amountMatch.groupValues[1].replace(",", "")
        val amount = amountStr.toDoubleOrNull() ?: return null
        if (amount <= 0.0 || amount > 10_000_000.0) return null

        var merchant = extractMerchant(text)
        if (merchant.isBlank()) {
            merchant = if (type == TransactionType.CREDIT) "Received ($sourceLabel)" else "Payment ($sourceLabel)"
        }

        val category = categorize(merchant, text, type, rules)
        return ParsedTransaction(
            amount = amount,
            merchant = merchant,
            type = type,
            category = category
        )
    }

    private fun extractMerchant(text: String): String {
        for (pattern in merchantPatterns) {
            for (match in pattern.findAll(text)) {
                var candidate = match.groupValues[1].trim()
                if (candidate.startsWith("A/c", ignoreCase = true) ||
                    candidate.startsWith("AC ", ignoreCase = true) ||
                    candidate.startsWith("Account", ignoreCase = true) ||
                    candidate.equals("you", ignoreCase = true) ||
                    candidate.equals("your", ignoreCase = true)
                ) {
                    continue
                }

                // Strip trailing noise like "UPI Ref..."
                candidate = candidate.replace(Regex("""\b(ref|txn|utr)\b.*$""", RegexOption.IGNORE_CASE), "").trim()

                // Friendly cleanup for UPI handles like "airtelprepaid@paytm"
                if (candidate.contains("@")) {
                    candidate = candidate.substringBefore("@")
                        .replace(Regex("""[._-]+"""), " ")
                        .trim()
                }

                candidate = candidate.trim('.', ',', ';', '-', ':', ' ')
                if (candidate.length >= 2) {
                    return toCleanTitle(candidate).take(40)
                }
            }
        }
        return ""
    }

    private fun toCleanTitle(raw: String): String {
        // Keep mixed-case merchant names (e.g. "Zomato", "PhonePe") as-is; format all-caps or all-lower nicely.
        val isAllUpper = raw == raw.uppercase(Locale.ROOT) && raw.any { it.isLetter() }
        val isAllLower = raw == raw.lowercase(Locale.ROOT) && raw.any { it.isLetter() }
        if (!isAllUpper && !isAllLower) return raw
        return raw.lowercase(Locale.ROOT)
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { ch -> ch.titlecase(Locale.ROOT) }
            }
    }

    fun categorize(
        merchant: String,
        rawText: String,
        type: TransactionType,
        rules: List<CategoryRule>
    ): ExpenseCategory {
        if (type == TransactionType.CREDIT) return ExpenseCategory.INCOME

        val haystack = "$merchant $rawText".lowercase(Locale.ROOT)
        for (rule in rules) {
            val kw = rule.keyword.trim().lowercase(Locale.ROOT)
            if (kw.isNotEmpty() && haystack.contains(kw)) {
                return rule.category
            }
        }

        // Fallback: if it looks like a person-to-person transfer
        val looksLikePerson = Regex("""^[A-Z][a-z]+ [A-Z][a-z]+$""").matches(merchant.trim())
        if (looksLikePerson) return ExpenseCategory.TRANSFERS

        return ExpenseCategory.OTHER
    }
}
