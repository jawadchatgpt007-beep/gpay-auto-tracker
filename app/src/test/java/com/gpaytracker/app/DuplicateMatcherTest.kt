package com.gpaytracker.app

import com.gpaytracker.app.data.TransactionType
import com.gpaytracker.app.parser.DuplicateMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateMatcherTest {

    @Test
    fun deduplicatesCrossSourceWithin90Seconds() {
        val gpay = DuplicateMatcher.Candidate(
            amount = 340.0,
            type = TransactionType.DEBIT,
            source = "GPay",
            rawText = "Paid ₹340.00 to Zomato",
            timestampMillis = 1_000_000L
        )
        val bankSms = DuplicateMatcher.Candidate(
            amount = 340.0,
            type = TransactionType.DEBIT,
            source = "SMS",
            rawText = "Rs.340 debited from A/c XX1234 for UPI/zomato",
            timestampMillis = 1_045_000L
        )
        assertTrue(DuplicateMatcher.isDuplicate(bankSms, gpay))
    }

    @Test
    fun keepsBackToBackSameAppPaymentsOver15SecondsApart() {
        val firstTea = DuplicateMatcher.Candidate(
            amount = 20.0,
            type = TransactionType.DEBIT,
            source = "GPay",
            rawText = "Paid ₹20 to Raju Chai Stall",
            timestampMillis = 1_000_000L
        )
        val secondTea = DuplicateMatcher.Candidate(
            amount = 20.0,
            type = TransactionType.DEBIT,
            source = "GPay",
            rawText = "Paid ₹20 to Raju Chai Stall",
            timestampMillis = 1_040_000L
        )
        assertFalse(DuplicateMatcher.isDuplicate(secondTea, firstTea))
    }

    @Test
    fun deduplicatesIdenticalSameSourceRepostWithin15Seconds() {
        val first = DuplicateMatcher.Candidate(
            amount = 150.0,
            type = TransactionType.DEBIT,
            source = "GPay",
            rawText = "Paid ₹150 to Swiggy",
            timestampMillis = 1_000_000L
        )
        val repost = DuplicateMatcher.Candidate(
            amount = 150.0,
            type = TransactionType.DEBIT,
            source = "GPay",
            rawText = "paid  ₹150 to swiggy",
            timestampMillis = 1_008_000L
        )
        assertTrue(DuplicateMatcher.isDuplicate(repost, first))
    }

    @Test
    fun doesNotDeduplicateCrossSourceAfter90Seconds() {
        val gpay = DuplicateMatcher.Candidate(
            amount = 100.0,
            type = TransactionType.DEBIT,
            source = "GPay",
            rawText = "Paid ₹100 to Cafe",
            timestampMillis = 1_000_000L
        )
        val sms = DuplicateMatcher.Candidate(
            amount = 100.0,
            type = TransactionType.DEBIT,
            source = "SMS",
            rawText = "Rs.100 debited for UPI/cafe",
            timestampMillis = 1_120_000L
        )
        assertFalse(DuplicateMatcher.isDuplicate(sms, gpay))
    }
}
