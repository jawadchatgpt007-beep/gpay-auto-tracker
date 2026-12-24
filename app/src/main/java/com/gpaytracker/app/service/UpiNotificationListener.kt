package com.gpaytracker.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.gpaytracker.app.data.AppSettings
import com.gpaytracker.app.data.ExpenseDatabase

class UpiNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val settings = AppSettings.getInstance(applicationContext)
        val listenAllApps = settings.isListenAllApps()
        val sourceLabel = SUPPORTED_PACKAGES[pkg]

        if (sourceLabel == null && !listenAllApps) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        val body = when {
            bigText.length >= text.length && bigText.isNotBlank() -> bigText
            else -> text
        }
        val combined = listOf(title, body).filter { it.isNotBlank() }.joinToString(" - ")
        if (combined.isBlank()) return

        // For non-listed apps (like Messages / bank apps), require a UPI/bank signal word to avoid noise
        if (sourceLabel == null && !looksLikePaymentNotification(combined)) {
            return
        }

        val label = sourceLabel ?: guessSourceLabel(pkg, title)
        val db = ExpenseDatabase.getInstance(applicationContext)
        val saved = db.parseAndSave(
            rawText = combined,
            source = label,
            timestampMillis = sbn.postTime
        )

        if (saved != null && settings.isCaptureAlertsEnabled()) {
            CaptureNotifier.showCaptured(applicationContext, saved)
        }
    }

    private fun looksLikePaymentNotification(text: String): Boolean {
        val lower = text.lowercase()
        val hasCurrency = lower.contains("₹") || lower.contains("rs.") || lower.contains("rs ") || lower.contains("inr ")
        val hasBankOrUpi = lower.contains("upi") || lower.contains("debited") || lower.contains("credited") ||
            lower.contains("a/c") || lower.contains("bank") || lower.contains("paid") || lower.contains("sent")
        return hasCurrency && hasBankOrUpi
    }

    private fun guessSourceLabel(pkg: String, title: String): String {
        val lowerPkg = pkg.lowercase()
        return when {
            lowerPkg.contains("messaging") || lowerPkg.contains("mms") || lowerPkg.contains("sms") -> "SMS"
            title.isNotBlank() && title.length <= 16 -> title
            else -> "Bank"
        }
    }

    companion object {
        val SUPPORTED_PACKAGES: Map<String, String> = mapOf(
            "com.google.android.apps.nbu.paisa.user" to "GPay",
            "com.phonepe.app" to "PhonePe",
            "net.one97.paytm" to "Paytm",
            "in.org.npci.upiapp" to "BHIM",
            "in.amazon.mShop.android.shopping" to "Amazon Pay",
            "com.dreamplug.androidapp" to "CRED",
            "com.fampay.in" to "FamPay",
            "com.mobikwik_new" to "MobiKwik",
            "com.freecharge.android" to "Freecharge",
            "money.jupiter" to "Jupiter",
            "com.epifi.paisa" to "Fi",
            "com.snapwork.hdfc" to "HDFC",
            "com.csam.icici.bank.imobile" to "ICICI",
            "com.sbi.lotusintouch" to "SBI",
            "com.axis.mobile" to "Axis",
            "com.msf.kbank.mobile" to "Kotak",
            "com.google.android.apps.messaging" to "SMS",
            "com.samsung.android.messaging" to "SMS"
        )

        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val componentName = ComponentName(context, UpiNotificationListener::class.java).flattenToString()
            return enabledListeners.contains(componentName)
        }
    }
}
