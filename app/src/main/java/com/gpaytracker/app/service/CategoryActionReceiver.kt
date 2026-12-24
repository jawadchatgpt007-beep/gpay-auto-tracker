package com.gpaytracker.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.gpaytracker.app.data.ExpenseCategory
import com.gpaytracker.app.data.ExpenseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles quick 1-tap category buttons (Food, Grocery, Dress) straight from the
 * instant expense notification pop-up, saving off the main thread.
 */
class CategoryActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SET_CATEGORY) return

        val expenseId = intent.getLongExtra(EXTRA_EXPENSE_ID, -1L)
        val categoryName = intent.getStringExtra(EXTRA_CATEGORY_NAME) ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (expenseId <= 0L) return

        val category = ExpenseCategory.fromName(categoryName)
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = ExpenseDatabase.getInstance(appContext)
                db.updateExpenseCategory(expenseId, category)
                if (notificationId >= 0) {
                    NotificationManagerCompat.from(appContext).cancel(notificationId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SET_CATEGORY = "com.gpaytracker.app.ACTION_SET_CATEGORY"
        const val EXTRA_EXPENSE_ID = "extra_expense_id"
        const val EXTRA_CATEGORY_NAME = "extra_category_name"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
