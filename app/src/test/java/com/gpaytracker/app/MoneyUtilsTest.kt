package com.gpaytracker.app

import com.gpaytracker.app.data.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyUtilsTest {

    @Test
    fun parsesExactPaiseWithoutRoundingErrors() {
        assertEquals(1999L, MoneyUtils.parseToPaise("19.99"))
        assertEquals(168550L, MoneyUtils.parseToPaise("1,685.50"))
        assertEquals(34000L, MoneyUtils.parseToPaise("340"))
        assertEquals(9950L, MoneyUtils.parseToPaise("99.5"))
        assertNull(MoneyUtils.parseToPaise("abc"))
        assertNull(MoneyUtils.parseToPaise("12.345"))
    }

    @Test
    fun formatsPaiseInIndianStyle() {
        assertEquals("₹340", MoneyUtils.formatInr(34_000L))
        assertEquals("₹1,685.50", MoneyUtils.formatInr(168_550L))
        assertEquals("₹1,00,000", MoneyUtils.formatInr(10_000_000L))
        assertEquals("1685.50", MoneyUtils.toPlainDecimal(168_550L))
    }
}
