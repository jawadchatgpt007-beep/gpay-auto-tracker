package com.gpaytracker.app

import com.gpaytracker.app.data.CategoryRule
import com.gpaytracker.app.data.DefaultRules
import com.gpaytracker.app.data.ExpenseCategory
import com.gpaytracker.app.data.TransactionType
import com.gpaytracker.app.parser.ExpenseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseParserTest {

    private val defaultRules: List<CategoryRule> = DefaultRules.items.mapIndexed { idx, pair ->
        CategoryRule(id = idx.toLong(), keyword = pair.first, category = pair.second)
    }

    @Test
    fun parsesGPayFoodPayment() {
        val parsed = ExpenseParser.parse("Paid ₹340.00 to Zomato via Google Pay UPI", defaultRules, "GPay")
        assertNotNull(parsed)
        assertEquals(340.0, parsed!!.amount, 0.001)
        assertEquals("Zomato", parsed.merchant)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(ExpenseCategory.FOOD, parsed.category)
    }

    @Test
    fun parsesBankSmsUpiDebit() {
        val sms = "Rs.499.00 debited from A/c **4821 on 24-12-26 to VPA airtelprepaid@paytm (UPI Ref No 123456)"
        val parsed = ExpenseParser.parse(sms, defaultRules, "SMS")
        assertNotNull(parsed)
        assertEquals(499.0, parsed!!.amount, 0.001)
        assertEquals("Airtelprepaid", parsed.merchant)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(ExpenseCategory.BILLS, parsed.category)
    }

    @Test
    fun parsesCommaFormattedAmountAndGroceries() {
        val parsed = ExpenseParser.parse("Sent ₹1,685.50 to Blinkit Commerce Pvt Ltd", defaultRules, "GPay")
        assertNotNull(parsed)
        assertEquals(1685.50, parsed!!.amount, 0.001)
        assertEquals(ExpenseCategory.GROCERIES, parsed.category)
        assertEquals(TransactionType.DEBIT, parsed.type)
    }

    @Test
    fun parsesPaidYouAsCreditIncome() {
        val parsed = ExpenseParser.parse("Rahul Sharma paid you ₹2,500.00", defaultRules, "GPay")
        assertNotNull(parsed)
        assertEquals(2500.0, parsed!!.amount, 0.001)
        assertEquals("Rahul Sharma", parsed.merchant)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals(ExpenseCategory.INCOME, parsed.category)
    }

    @Test
    fun ignoresPromosOtpsAndFailedPayments() {
        assertNull(ExpenseParser.parse("Your OTP for UPI is 482910. Amount ₹500", defaultRules))
        assertNull(ExpenseParser.parse("Get up to ₹500 cashback on your next payment!", defaultRules))
        assertNull(ExpenseParser.parse("Payment of ₹200 to Swiggy failed", defaultRules))
        assertNull(ExpenseParser.parse("Priya has requested ₹300 via Google Pay", defaultRules))
    }

    @Test
    fun respectsCustomCategoryRule() {
        val custom = listOf(CategoryRule(id = 1, keyword = "raju chai", category = ExpenseCategory.FOOD)) + defaultRules
        val parsed = ExpenseParser.parse("Paid ₹45 to Raju Chai Stall", custom, "GPay")
        assertNotNull(parsed)
        assertEquals(ExpenseCategory.FOOD, parsed!!.category)
    }
}
