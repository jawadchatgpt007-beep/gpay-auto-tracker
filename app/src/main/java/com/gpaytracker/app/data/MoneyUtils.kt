package com.gpaytracker.app.data

import java.text.NumberFormat
import java.util.Locale

/**
 * Exact integer-paise money helpers to avoid floating-point rounding errors.
 * ₹1.00 = 100 paise.
 */
object MoneyUtils {

    private val indianIntFormat = NumberFormat.getIntegerInstance(Locale("en", "IN"))

    /** Parses strings like "1,685.50", "340", or "99.5" into exact paise without Double rounding. */
    fun parseToPaise(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace("₹", "").trim()
        if (cleaned.isEmpty()) return null
        if (!Regex("""^\d+(?:\.\d{1,2})?$""").matches(cleaned)) return null

        val parts = cleaned.split('.')
        val rupees = parts[0].toLongOrNull() ?: return null
        val paisePart = when {
            parts.size == 1 -> 0L
            parts[1].length == 1 -> (parts[1].toLongOrNull() ?: return null) * 10L
            else -> parts[1].toLongOrNull() ?: return null
        }

        return try {
            Math.addExact(Math.multiplyExact(rupees, 100L), paisePart)
        } catch (_: ArithmeticException) {
            null
        }
    }

    /** Formats paise in Indian grouping, e.g. 168550L -> "₹1,685.50", 34000L -> "₹340". */
    fun formatInr(paise: Long, alwaysShowPaise: Boolean = false): String {
        val isNegative = paise < 0L
        val absPaise = if (isNegative) -paise else paise
        val rupees = absPaise / 100L
        val remPaise = absPaise % 100L
        val rupeeStr = indianIntFormat.format(rupees)
        val prefix = if (isNegative) "-₹" else "₹"
        return if (remPaise == 0L && !alwaysShowPaise) {
            "$prefix$rupeeStr"
        } else {
            "$prefix$rupeeStr.${remPaise.toString().padStart(2, '0')}"
        }
    }

    /** Formats paise as plain decimal string for CSV export, e.g. 168550L -> "1685.50". */
    fun toPlainDecimal(paise: Long): String {
        val isNegative = paise < 0L
        val absPaise = if (isNegative) -paise else paise
        val rupees = absPaise / 100L
        val remPaise = absPaise % 100L
        val sign = if (isNegative) "-" else ""
        return "$sign$rupees.${remPaise.toString().padStart(2, '0')}"
    }
}
