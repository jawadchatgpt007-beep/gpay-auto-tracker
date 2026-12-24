package com.gpaytracker.app.parser

import com.gpaytracker.app.data.TransactionType
import java.util.Locale

/**
 * Smarter duplicate detection for UPI notifications using exact integer paise:
 * - Cross-source (e.g., GPay + bank SMS) within 90s with same type & amountPaise -> duplicate.
 * - Same source with identical normalized text within 15s (re-posted alert) -> duplicate.
 * - Back-to-back identical payments from the same app spaced >15s apart -> NOT duplicate.
 */
object DuplicateMatcher {

    const val CROSS_SOURCE_WINDOW_MS = 90_000L
    const val SAME_SOURCE_REPOST_WINDOW_MS = 15_000L

    data class Candidate(
        val amountPaise: Long,
        val type: TransactionType,
        val source: String,
        val rawText: String,
        val timestampMillis: Long
    )

    fun isDuplicate(incoming: Candidate, existing: Candidate): Boolean {
        if (incoming.type != existing.type) return false
        if (incoming.amountPaise != existing.amountPaise) return false

        val timeDiff = kotlin.math.abs(incoming.timestampMillis - existing.timestampMillis)
        val sameSource = incoming.source.equals(existing.source, ignoreCase = true)

        return if (!sameSource) {
            timeDiff <= CROSS_SOURCE_WINDOW_MS
        } else {
            val a = normalize(incoming.rawText)
            val b = normalize(existing.rawText)
            a == b && timeDiff <= SAME_SOURCE_REPOST_WINDOW_MS
        }
    }

    private fun normalize(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ")
}
