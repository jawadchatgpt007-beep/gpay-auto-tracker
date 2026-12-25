package com.gpaytracker.app

import com.gpaytracker.app.data.CsvUtils
import com.gpaytracker.app.data.ExpenseCategory
import com.gpaytracker.app.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvUtilsTest {

    @Test
    fun parsesQuotedCsvWithCommasAndEscapedQuotes() {
        val csv = listOf(
            "Date,Merchant,Type,Amount,Category,Source,Note",
            "\"2026-12-24 14:30\",\"Pizza, \"\"Hut\"\"\",DEBIT,\"450.50\",\"Food\",\"GPay\",\"Lunch, extra cheese\"",
            "\"2026-12-23 09:15\",\"Rahul Sharma\",CREDIT,\"1500.00\",\"Income\",\"Cash\",\"Returned \"\"loan\"\"\"",
            "\"2026-12-22 18:00\",\"Invalid Row\",DEBIT,\"abc\",\"Other\",\"SMS\",\"Should be skipped\""
        ).joinToString("\n")

        val items = CsvUtils.parseExpenses(csv)
        assertEquals(2, items.size)

        val first = items[0]
        assertEquals("Pizza, \"Hut\"", first.merchant)
        assertEquals(45_050L, first.amountPaise)
        assertEquals(TransactionType.DEBIT, first.type)
        assertEquals(ExpenseCategory.FOOD, first.category)
        assertEquals("GPay", first.source)
        assertEquals("Lunch, extra cheese", first.note)

        val second = items[1]
        assertEquals("Rahul Sharma", second.merchant)
        assertEquals(150_000L, second.amountPaise)
        assertEquals(TransactionType.CREDIT, second.type)
        assertEquals(ExpenseCategory.INCOME, second.category)
        assertEquals("Cash", second.source)
        assertEquals("Returned \"loan\"", second.note)
    }

    @Test
    fun handlesUtf8BomAndMissingHeaderGracefully() {
        val csv = "\uFEFF2026-12-24 10:00,Chai Stall,DEBIT,20.00,Food,Cash,Tea"
        val items = CsvUtils.parseExpenses(csv)
        assertEquals(1, items.size)
        assertEquals(2_000L, items[0].amountPaise)
        assertEquals("Chai Stall", items[0].merchant)
    }
}
