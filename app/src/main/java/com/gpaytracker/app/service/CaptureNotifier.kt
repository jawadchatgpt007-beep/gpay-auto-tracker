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
import com.gpaytracker.app.data.ExpenseCategory
import com.gpaytracker.app.data.MoneyUtils
import com.gpaytracker.app.data.TransactionType

object CaptureNotifier {

    const val CHANNEL_ID = "expense_category_prompt"
    const val EXTRA_OPEN_EXPENSE_ID = "open_expense_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Expense Category Prompts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pop-up asking which category to assign to a newly logged payment"
                setShowBadge(true)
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

        val formattedAmount = MoneyUtils.formatInr(expense.amountPaise)
        val notificationId = (expense.id and 0x7FFFFFFFL).toInt()

        val editIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_EXPENSE_ID, expense.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isCredit = expense.type == TransactionType.CREDIT
        val title = if (isCredit) {
            "Received $formattedAmount · ${expense.merchant}"
        } else {
            "Which category for $formattedAmount?"
        }
        val body = if (isCredit) {
            "Saved as ${expense.category.displayName} · Tap to edit"
        } else {
            "${expense.merchant} (now ${expense.category.displayName}) · Tap a category or tap to see all"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_rupee)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)

        if (!isCredit) {
            val quickCategories = listOf(
                ExpenseCategory.FOOD,
                ExpenseCategory.GROCERIES,
                ExpenseCategory.DRESS
            )
            quickCategories.forEachIndexed { idx, cat ->
                val actionIntent = Intent(context, CategoryActionReceiver::class.java).apply {
                    action = CategoryActionReceiver.ACTION_SET_CATEGORY
                    putExtra(CategoryActionReceiver.EXTRA_EXPENSE_ID, expense.id)
                    putExtra(CategoryActionReceiver.EXTRA_CATEGORY_NAME, cat.name)
                    putExtra(CategoryActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                }
                val actionRequestCode = (notificationId * 31) + idx + 1
                val actionPendingIntent = PendingIntent.getBroadcast(
                    context,
                    actionRequestCode,
                    actionIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, cat.displayName, actionPendingIntent)
            }
        }

        try {
            managerCompat.notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; ignore silently.
        }
    }
}
