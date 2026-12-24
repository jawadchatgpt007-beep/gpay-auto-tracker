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
    fun parsesGPayFoodPaymentAsExactPaise() {
        val parsed = ExpenseParser.parse("Paid ₹340.00 to Zomato via Google Pay UPI", defaultRules, "GPay")
        assertNotNull(parsed)
        assertEquals(34_000L, parsed!!.amountPaise)
        assertEquals("Zomato", parsed.merchant)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(ExpenseCategory.FOOD, parsed.category)
    }

    @Test
    fun parsesBankSmsUpiDebit() {
        val sms = "Rs.499.00 debited from A/c **4821 on 24-12-26 to VPA airtelprepaid@paytm (UPI Ref No 123456)"
        val parsed = ExpenseParser.parse(sms, defaultRules, "SMS")
        assertNotNull(parsed)
        assertEquals(49_900L, parsed!!.amountPaise)
        assertEquals("Airtelprepaid", parsed.merchant)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals(ExpenseCategory.BILLS, parsed.category)
    }

    @Test
    fun parsesCommaFormattedAmountAndGrocery() {
        val parsed = ExpenseParser.parse("Sent ₹1,685.50 to Blinkit Commerce Pvt Ltd", defaultRules, "GPay")
        assertNotNull(parsed)
        assertEquals(168_550L, parsed!!.amountPaise)
        assertEquals(ExpenseCategory.GROCERIES, parsed.category)
        assertEquals(TransactionType.DEBIT, parsed.type)
    }

    @Test
    fun parsesDressMerchant() {
        val parsed = ExpenseParser.parse("Paid ₹1,299.00 to Myntra Designs via UPI", defaultRules, "GPay")
        assertNotNull(parsed)
        assertEquals(129_900L, parsed!!.amountPaise)
        assertEquals(ExpenseCategory.DRESS, parsed.category)
    }

    @Test
    fun keepsRealPaymentMentioningDiscount() {
        val parsed = ExpenseParser.parse("Paid ₹999.00 to Zudio (₹100 discount applied)", defaultRules, "GPay")
        assertNotNull(parsed)
        assertEquals(99_900L, parsed!!.amountPaise)
        assertEquals(ExpenseCategory.DRESS, parsed.category)

        val sms = "Rs.800.00 debited from A/c XX1234 for UPI/swiggy after 10% discount"
        val parsedSms = ExpenseParser.parse(sms, defaultRules, "SMS")
        assertNotNull(parsedSms)
        assertEquals(80_000L, parsedSms!!.amountPaise)
        assertEquals(ExpenseCategory.FOOD, parsedSms.category)
    }

    @Test
    fun parsesPaidYouAsCreditIncome() {
        val parsed = ExpenseParser.parse("Rahul Sharma paid you ₹2,500.00", defaultRules, "GPay")
        assertNotNull(parsed)
        assertEquals(250_000L, parsed!!.amountPaise)
        assertEquals("Rahul Sharma", parsed.merchant)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals(ExpenseCategory.INCOME, parsed.category)
    }

    @Test
    fun ignoresPromosOtpsAndFailedPayments() {
        assertNull(ExpenseParser.parse("Your OTP for UPI is 482910. Amount ₹500", defaultRules))
        assertNull(ExpenseParser.parse("Get up to ₹500 cashback on your next payment!", defaultRules))
        assertNull(ExpenseParser.parse("Flat ₹150 off with discount coupon on orders above ₹499", defaultRules))
        assertNull(ExpenseParser.parse("Payment of ₹200 to Swiggy failed", defaultRules))
        assertNull(ExpenseParser.parse("Priya has requested ₹300 via Google Pay", defaultRules))
    }

    @Test
    fun shortKeywordWordBoundaryPreventsFalseMatches() {
        val ravi = ExpenseParser.parse("Paid ₹150 to Ravi Stores", defaultRules, "GPay")
        assertNotNull(ravi)
        assertEquals(ExpenseCategory.TRANSFERS, ravi!!.category)

        val chemist = ExpenseParser.parse("Paid ₹240 to Apollo Chemist", defaultRules, "GPay")
        assertNotNull(chemist)
        assertEquals(ExpenseCategory.HEALTH, chemist!!.category)

        val chocolate = ExpenseParser.parse("Paid ₹180 to Chocolate Room India", defaultRules, "GPay")
        assertNotNull(chocolate)
        assertEquals(ExpenseCategory.OTHER, chocolate!!.category)

        val movie = ExpenseParser.parse("Paid ₹350 to Movie Tickets Online", defaultRules, "GPay")
        assertNotNull(movie)
        assertEquals("Movie Tickets Online", movie!!.merchant)
        assertEquals(ExpenseCategory.OTHER, movie.category)

        val viBill = ExpenseParser.parse("Paid ₹299 to Vi Prepaid", defaultRules, "GPay")
        assertNotNull(viBill)
        assertEquals(ExpenseCategory.BILLS, viBill!!.category)

        val rent = ExpenseParser.parse("Paid ₹12,000 to House Rent", defaultRules, "GPay")
        assertNotNull(rent)
        assertEquals(ExpenseCategory.BILLS, rent!!.category)
    }
}
