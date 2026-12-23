package com.lakshya.exam.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.lakshya.exam.App
import com.lakshya.exam.R
import com.lakshya.exam.data.Logic
import com.lakshya.exam.ui.MainActivity
import java.time.LocalDate

/** Home-screen widget: big "47", exam name, streak. */
class CountdownWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) = render(ctx, mgr, ids)

    companion object {
        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, CountdownWidget::class.java))
            if (ids.isNotEmpty()) render(ctx, mgr, ids)
        }

        private fun render(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            val store = App.store
            val exam = store.current()
            val today = LocalDate.now().toEpochDay()
            val v = RemoteViews(ctx.packageName, R.layout.widget_countdown)
            if (exam == null) {
                v.setTextViewText(R.id.w_days, "—")
                v.setTextViewText(R.id.w_label, ctx.getString(R.string.add_exam))
                v.setTextViewText(R.id.w_streak, "")
            } else {
                val left = Logic.daysLeft(exam.date, today)
                v.setTextViewText(R.id.w_days, if (left >= 0) left.toString() else "✓")
                v.setTextViewText(R.id.w_label, ctx.getString(R.string.days_to, exam.name))
                val s = Logic.streak(store.studied.value, today)
                v.setTextViewText(R.id.w_streak, if (s > 0) "🔥 $s" else if (today in store.studied.value) "✓" else "")
            }
            val open = PendingIntent.getActivity(
                ctx, 10, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            v.setOnClickPendingIntent(R.id.w_root, open)
            mgr.updateAppWidget(ids, v)
        }
    }
}
