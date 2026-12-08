package com.local.scorecounter

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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

        private fun openAppIntent(context: Context, requestCode: Int): PendingIntent {
            return PendingIntent.getActivity(
                context,
                requestCode,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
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
            views.setTextViewText(R.id.widgetHint, "下次 −${state.nextDeduction()} · 点分数打开 App")
            views.setTextViewText(R.id.widgetMinus, "−${state.nextDeduction()}")
            views.setTextViewText(R.id.widgetPlus, "+${cfg.plusStep}")

            // 标题/分数进 App（重置、编辑只在 App）
            val openApp = openAppIntent(context, 10 + appWidgetId)
            views.setOnClickPendingIntent(R.id.widgetTitle, openApp)
            views.setOnClickPendingIntent(R.id.widgetScore, openApp)
            views.setOnClickPendingIntent(R.id.widgetHint, openApp)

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
