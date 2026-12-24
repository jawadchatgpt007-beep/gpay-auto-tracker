package com.gpaytracker.app

import com.gpaytracker.app.parser.NotificationSourceFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationSourceFilterTest {

    @Test
    fun blocksChatAndSocialAppsEvenWhenBankAndSmsEnabled() {
        assertNull(NotificationSourceFilter.classify("com.whatsapp", includeBankAndSms = true))
        assertNull(NotificationSourceFilter.classify("org.telegram.messenger", includeBankAndSms = true))
        assertNull(NotificationSourceFilter.classify("com.instagram.android", includeBankAndSms = true))
        assertNull(NotificationSourceFilter.classify("com.facebook.orca", includeBankAndSms = true))
        assertNull(NotificationSourceFilter.classify("com.example.randomchat", includeBankAndSms = true))
    }

    @Test
    fun allowsPaymentBankAndSmsApps() {
        val gpay = NotificationSourceFilter.classify("com.google.android.apps.nbu.paisa.user", includeBankAndSms = false)
        assertNotNull(gpay)
        assertEquals(NotificationSourceFilter.SourceKind.PAYMENT, gpay!!.kind)

        val hdfc = NotificationSourceFilter.classify("com.snapwork.hdfc", includeBankAndSms = true)
        assertNotNull(hdfc)
        assertEquals(NotificationSourceFilter.SourceKind.BANK, hdfc!!.kind)

        val sms = NotificationSourceFilter.classify("com.samsung.android.messaging", includeBankAndSms = true)
        assertNotNull(sms)
        assertEquals(NotificationSourceFilter.SourceKind.SMS, sms!!.kind)

        assertNull(NotificationSourceFilter.classify("com.samsung.android.messaging", includeBankAndSms = false))
    }

    @Test
    fun blocksPersonalChatStyleSmsText() {
        assertFalse(NotificationSourceFilter.looksLikeBankOrUpiAlert("I sent ₹500 to you bro"))
        assertTrue(NotificationSourceFilter.looksLikeBankOrUpiAlert("Rs.500.00 debited from A/c XX4821 via UPI"))
        assertTrue(NotificationSourceFilter.looksLikeBankOrUpiAlert("Rs500 debited from A/c XX4821 UTR 998877"))
    }
}
