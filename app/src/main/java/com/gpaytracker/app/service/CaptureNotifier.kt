package com.gpaytracker.app.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.gpaytracker.app.MainActivity
import com.gpaytracker.app.R
import com.gpaytracker.app.data.Expense
import com.gpaytracker.app.data.TransactionType
import java.text.NumberFormat
import java.util.Locale

object CaptureNotifier {

    const val CHANNEL_ID = "expense_captured"
    const val EXTRA_OPEN_EXPENSE_ID = "open_expense_id"

    private val indianFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Captured Expenses",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Quiet alert when a payment notification is automatically logged"
                setShowBadge(false)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showCaptured(context: Context, expense: Expense) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val managerCompat = NotificationManagerCompat.from(context)
        if (!managerCompat.areNotificationsEnabled()) return

        ensureChannel(context)

        val formattedAmount = "₹${indianFormat.format(expense.amount)}"
        val title = if (expense.type == TransactionType.CREDIT) {
            "Received $formattedAmount · ${expense.merchant}"
        } else {
            "Logged $formattedAmount → ${expense.merchant}"
        }
        val body = "Category: ${expense.category.displayName} · Tap to change"

        val editIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_EXPENSE_ID, expense.id)
        }
        val requestCode = (expense.id and 0x7FFFFFFFL).toInt()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .addAction(0, "Change", pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()

        try {
            managerCompat.notify(requestCode, notification)
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; ignore silently.
        }
    }
}
