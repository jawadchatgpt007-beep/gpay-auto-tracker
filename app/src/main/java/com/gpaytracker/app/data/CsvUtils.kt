package com.gpaytracker.app.data

import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Pure Kotlin CSV export/import helpers (RFC-4180 quote handling).
 * Column layout: Date,Merchant,Type,Amount,Category,Source,Note
 */
object CsvUtils {

    const val HEADER = "Date,Merchant,Type,Amount,Category,Source,Note"

    private val dateFormats = listOf(
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd"
    )

    fun escapeField(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                ch == '"' -> {
                    inQuotes = !inQuotes
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    fun parseExpenses(csvContent: String, fallbackTimeMillis: Long = System.currentTimeMillis()): List<Expense> {
        val lines = csvContent
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val startIdx = if (lines[0].trimStart('\uFEFF').startsWith("Date,", ignoreCase = true)) 1 else 0
        val out = mutableListOf<Expense>()
        for (idx in startIdx until lines.size) {
            val cols = parseCsvLine(lines[idx])
            if (cols.size < 5) continue

            val dateStr = cols[0].trim()
            val merchant = cols[1].trim().ifEmpty { "Imported" }
            val typeStr = cols[2].trim().uppercase(Locale.ROOT)
            val amountStr = cols[3].trim()
            val categoryStr = cols[4].trim()
            val source = cols.getOrNull(5)?.trim().orEmpty().ifEmpty { "Import" }
            val note = cols.getOrNull(6)?.trim().orEmpty()

            val amountPaise = MoneyUtils.parseToPaise(amountStr) ?: continue
            if (amountPaise <= 0L) continue

            val type = if (typeStr == TransactionType.CREDIT.name) {
                TransactionType.CREDIT
            } else {
                TransactionType.DEBIT
            }
            val category = ExpenseCategory.fromName(categoryStr)
            val timestamp = parseTimestamp(dateStr) ?: fallbackTimeMillis

            out.add(
                Expense(
                    amountPaise = amountPaise,
                    merchant = merchant,
                    category = category,
                    type = type,
                    source = source,
                    rawText = note.ifEmpty { merchant },
                    timestampMillis = timestamp,
                    note = note
                )
            )
        }
        return out
    }

    private fun parseTimestamp(raw: String): Long? {
        if (raw.isBlank()) return null
        for (pattern in dateFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val parsed = sdf.parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return null
    }
}
