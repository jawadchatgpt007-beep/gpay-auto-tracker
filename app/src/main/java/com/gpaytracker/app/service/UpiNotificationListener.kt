package com.gpaytracker.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.gpaytracker.app.data.AppSettings
import com.gpaytracker.app.data.ExpenseDatabase
import com.gpaytracker.app.parser.NotificationSourceFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class UpiNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val notification = sbn.notification ?: return
        // Skip Android group summary notifications ("2 new messages") and ongoing service alerts.
        val flags = notification.flags
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val settings = AppSettings.getInstance(applicationContext)
        val allowed = NotificationSourceFilter.classify(
            packageName = pkg,
            includeBankAndSms = settings.isListenAllApps()
        ) ?: return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        val body = when {
            bigText.length >= text.length && bigText.isNotBlank() -> bigText
            else -> text
        }
        val combined = listOf(title, body).filter { it.isNotBlank() }.joinToString(" - ")
        if (combined.isBlank()) return

        // SMS apps can hold personal texts like "I sent ₹500" — require bank/UPI alert wording.
        if (allowed.kind == NotificationSourceFilter.SourceKind.SMS &&
            !NotificationSourceFilter.looksLikeBankOrUpiAlert(combined)
        ) {
            return
        }

        val postTime = sbn.postTime
        val appContext = applicationContext
        serviceScope.launch {
            val db = ExpenseDatabase.getInstance(appContext)
            val saved = db.parseAndSave(
                rawText = combined,
                source = allowed.label,
                timestampMillis = postTime
            )
            if (saved != null && settings.isCaptureAlertsEnabled()) {
                CaptureNotifier.showCaptured(appContext, saved)
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, UpiNotificationListener::class.java)
            return enabledListeners.split(':').any { entry ->
                val cn = ComponentName.unflattenFromString(entry.trim())
                cn == target
            }
        }
    }
}
