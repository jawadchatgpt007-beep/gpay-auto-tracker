package com.gpaytracker.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.gpaytracker.app.MainActivity
import com.gpaytracker.app.R
import com.gpaytracker.app.data.AppSettings
import com.gpaytracker.app.data.ExpenseDatabase
import com.gpaytracker.app.data.MoneyUtils

class ExpenseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        try {
            for (appWidgetId in appWidgetIds) {
                updateWidget(context, appWidgetManager, appWidgetId)
            }
        } catch (_: Exception) {
            // Safe guard if launcher or DB is temporarily unavailable.
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val component = ComponentName(context, ExpenseWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids == null || ids.isEmpty()) return
                for (id in ids) {
                    updateWidget(context, manager, id)
                }
            } catch (_: Exception) {
                // Ignore safely if launcher/widget service is temporarily unavailable.
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val privacyMode = AppSettings.getInstance(context).isPrivacyModeEnabled()
            val todayText: String
            val monthText: String
            if (privacyMode) {
                todayText = "₹••••"
                monthText = "₹••••"
            } else {
                val db = ExpenseDatabase.getInstance(context)
                val (todayPaise, monthPaise) = db.getWidgetTotalsPaise()
                todayText = MoneyUtils.formatInr(todayPaise)
                monthText = MoneyUtils.formatInr(monthPaise)
            }

            val views = RemoteViews(context.packageName, R.layout.widget_expense_summary).apply {
                setTextViewText(R.id.widget_today_value, todayText)
                setTextViewText(R.id.widget_month_value, monthText)

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
