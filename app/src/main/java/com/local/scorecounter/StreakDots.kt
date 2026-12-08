package com.local.scorecounter

import android.content.Context
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RemoteViews

object StreakDots {
    fun render(container: LinearLayout, lit: Int, levels: Int) {
        container.removeAllViews()
        val ctx = container.context
        val size = dp(ctx, 10)
        val gap = dp(ctx, 8)
        repeat(levels) { i ->
            val dot = ImageView(ctx)
            val lp = LinearLayout.LayoutParams(size, size)
            if (i > 0) lp.marginStart = gap
            dot.layoutParams = lp
            dot.setImageResource(if (i < lit) R.drawable.dot_on else R.drawable.dot_off)
            container.addView(dot)
        }
    }

    fun renderWidget(views: RemoteViews, lit: Int, levels: Int) {
        val ids = listOf(
            R.id.dot1, R.id.dot2, R.id.dot3, R.id.dot4,
            R.id.dot5, R.id.dot6, R.id.dot7, R.id.dot8,
        )
        ids.forEachIndexed { i, id ->
            if (i < levels) {
                views.setViewVisibility(id, View.VISIBLE)
                views.setImageViewResource(id, if (i < lit) R.drawable.dot_on else R.drawable.dot_off)
            } else {
                views.setViewVisibility(id, View.GONE)
            }
        }
    }

    private fun dp(ctx: Context, v: Int): Int =
        (v * ctx.resources.displayMetrics.density).toInt()
}
