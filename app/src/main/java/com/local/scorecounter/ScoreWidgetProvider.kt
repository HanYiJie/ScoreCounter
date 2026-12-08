package com.local.scorecounter

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.Gravity
import android.widget.RemoteViews

class ScoreWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onEnabled(context: Context) {
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PLUS -> {
                ScoreStore.plus(context)
                refreshAll(context)
                return
            }
            ACTION_MINUS -> {
                ScoreStore.minus(context)
                refreshAll(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_PLUS = "com.local.scorecounter.ACTION_PLUS"
        const val ACTION_MINUS = "com.local.scorecounter.ACTION_MINUS"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, ScoreWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val state = ScoreStore.load(context)
            val cfg = state.config
            val views = RemoteViews(context.packageName, R.layout.widget_score)
            views.setTextViewText(R.id.widgetTitle, cfg.title)
            views.setTextViewText(R.id.widgetScore, state.score.toString())
            StreakDots.renderWidget(views, state.litStreakDots(), cfg.streakLevels())

            val titleGravity = if (cfg.isTitleCenter()) {
                Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL
            } else {
                Gravity.START or Gravity.CENTER_VERTICAL
            }
            views.setInt(R.id.widgetTitle, "setGravity", titleGravity)

            views.setContentDescription(
                R.id.widgetMinus,
                "扣分 ${state.nextDeduction()} 分",
            )
            views.setContentDescription(
                R.id.widgetPlus,
                "加分 ${cfg.plusStep} 分",
            )

            views.setOnClickPendingIntent(
                R.id.widgetPlus,
                pendingAction(context, ACTION_PLUS, 100 + appWidgetId),
            )
            views.setOnClickPendingIntent(
                R.id.widgetMinus,
                pendingAction(context, ACTION_MINUS, 200 + appWidgetId),
            )

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun pendingAction(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, ScoreWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
