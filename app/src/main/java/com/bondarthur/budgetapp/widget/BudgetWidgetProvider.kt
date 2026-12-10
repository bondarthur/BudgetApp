package com.bondarthur.budgetapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.bondarthur.budgetapp.MainActivity
import com.bondarthur.budgetapp.R
import com.bondarthur.budgetapp.data.Repo
import com.bondarthur.budgetapp.ui.moneyShort
import java.util.Calendar

object WidgetUpdater {
    fun update(context: Context, monthTotalText: String) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, BudgetWidgetProvider::class.java))
        if (ids.isEmpty()) return
        manager.updateAppWidget(ids, BudgetWidgetProvider.remoteViews(context, monthTotalText))
    }
}

class BudgetWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        Repo.init(context)
        val total = monthTotal()
        for (id in appWidgetIds) {
            manager.updateAppWidget(id, remoteViews(context, moneyShort(total)))
        }
    }

    companion object {
        fun monthTotal(): Double {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val from = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            return Repo.expensesBetween(from, cal.timeInMillis).sumOf { it.amount }
        }

        fun remoteViews(context: Context, totalText: String): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_budget)
            rv.setTextViewText(R.id.widget_total, totalText)
            val intent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.widget_add_btn, pi)
            rv.setOnClickPendingIntent(R.id.widget_total, pi)
            return rv
        }
    }
}
