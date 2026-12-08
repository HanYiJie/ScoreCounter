package com.local.scorecounter

import android.content.Context
import org.json.JSONObject

data class ScoreConfig(
    val title: String = "计分器",
    val titleAlign: String = "start",
    val startScore: Int = 100,
    val plusStep: Int = 1,
    val minusStart: Int = 1,
    val minusMax: Int = 5,
    val resetStreakOnPlus: Boolean = true,
    val preventBelowZero: Boolean = false,
) {
    fun isTitleCenter(): Boolean = titleAlign == "center"

    /** 连扣共有几档（用于进度灯） */
    fun streakLevels(): Int = (minusMax - minusStart + 1).coerceIn(1, 8)
}

data class ScoreState(
    val score: Int,
    val streak: Int,
    val config: ScoreConfig,
) {
    fun nextDeduction(): Int {
        val raw = config.minusStart + streak
        return raw.coerceAtMost(config.minusMax).coerceAtLeast(1)
    }

    /** 已点亮的连扣格数（0 = 尚未连扣） */
    fun litStreakDots(): Int = streak.coerceIn(0, config.streakLevels())
}

object ScoreStore {
    private const val PREF = "score_counter_prefs"
    private const val KEY_SCORE = "score"
    private const val KEY_STREAK = "streak"
    private const val KEY_TITLE = "title"
    private const val KEY_TITLE_ALIGN = "title_align"
    private const val KEY_START = "start_score"
    private const val KEY_PLUS = "plus_step"
    private const val KEY_MINUS_START = "minus_start"
    private const val KEY_MINUS_MAX = "minus_max"
    private const val KEY_RESET_STREAK = "reset_streak_on_plus"
    private const val KEY_FLOOR_ZERO = "prevent_below_zero"
    private const val KEY_UNDO_SCORE = "undo_score"
    private const val KEY_UNDO_STREAK = "undo_streak"
    private const val KEY_UNDO_VALID = "undo_valid"

    fun defaultConfig() = ScoreConfig()

    fun loadConfig(context: Context): ScoreConfig {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val align = p.getString(KEY_TITLE_ALIGN, "start") ?: "start"
        return ScoreConfig(
            title = p.getString(KEY_TITLE, "计分器") ?: "计分器",
            titleAlign = if (align == "center") "center" else "start",
            startScore = p.getInt(KEY_START, 100),
            plusStep = p.getInt(KEY_PLUS, 1).coerceAtLeast(1),
            minusStart = p.getInt(KEY_MINUS_START, 1).coerceAtLeast(1),
            minusMax = p.getInt(KEY_MINUS_MAX, 5).coerceAtLeast(1),
            resetStreakOnPlus = p.getBoolean(KEY_RESET_STREAK, true),
            preventBelowZero = p.getBoolean(KEY_FLOOR_ZERO, false),
        ).let { cfg ->
            if (cfg.minusMax < cfg.minusStart) cfg.copy(minusMax = cfg.minusStart) else cfg
        }
    }

    fun saveConfig(context: Context, config: ScoreConfig, alsoSetScoreToStart: Boolean = false) {
        val fixed = config.copy(
            title = config.title.ifBlank { "计分器" },
            titleAlign = if (config.titleAlign == "center") "center" else "start",
            startScore = config.startScore,
            plusStep = config.plusStep.coerceIn(1, 99),
            minusStart = config.minusStart.coerceIn(1, 99),
            minusMax = maxOf(config.minusMax, config.minusStart).coerceIn(1, 99),
        )
        val ed = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, fixed.title)
            .putString(KEY_TITLE_ALIGN, fixed.titleAlign)
            .putInt(KEY_START, fixed.startScore)
            .putInt(KEY_PLUS, fixed.plusStep)
            .putInt(KEY_MINUS_START, fixed.minusStart)
            .putInt(KEY_MINUS_MAX, fixed.minusMax)
            .putBoolean(KEY_RESET_STREAK, fixed.resetStreakOnPlus)
            .putBoolean(KEY_FLOOR_ZERO, fixed.preventBelowZero)
            .putInt(KEY_STREAK, 0)
            .putBoolean(KEY_UNDO_VALID, false)
        if (alsoSetScoreToStart) {
            ed.putInt(KEY_SCORE, fixed.startScore)
        }
        ed.apply()
    }

    fun restoreDefaults(context: Context): ScoreState {
        saveConfig(context, defaultConfig(), alsoSetScoreToStart = true)
        return load(context)
    }

    fun load(context: Context): ScoreState {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val cfg = loadConfig(context)
        return ScoreState(
            score = p.getInt(KEY_SCORE, cfg.startScore),
            streak = p.getInt(KEY_STREAK, 0).coerceAtLeast(0),
            config = cfg,
        )
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun pushUndo(context: Context, score: Int, streak: Int) {
        prefs(context).edit()
            .putInt(KEY_UNDO_SCORE, score)
            .putInt(KEY_UNDO_STREAK, streak)
            .putBoolean(KEY_UNDO_VALID, true)
            .apply()
    }

    fun canUndo(context: Context): Boolean =
        prefs(context).getBoolean(KEY_UNDO_VALID, false)

    fun undo(context: Context): ScoreState? {
        val p = prefs(context)
        if (!p.getBoolean(KEY_UNDO_VALID, false)) return null
        val score = p.getInt(KEY_UNDO_SCORE, load(context).score)
        val streak = p.getInt(KEY_UNDO_STREAK, 0)
        p.edit()
            .putInt(KEY_SCORE, score)
            .putInt(KEY_STREAK, streak)
            .putBoolean(KEY_UNDO_VALID, false)
            .apply()
        return load(context)
    }

    private fun saveState(context: Context, score: Int, streak: Int) {
        prefs(context).edit()
            .putInt(KEY_SCORE, score)
            .putInt(KEY_STREAK, streak.coerceAtLeast(0))
            .apply()
    }

    private fun clampScore(cfg: ScoreConfig, score: Int): Int =
        if (cfg.preventBelowZero) maxOf(0, score) else score

    fun setScore(context: Context, score: Int, clearStreak: Boolean = true): ScoreState {
        val cur = load(context)
        pushUndo(context, cur.score, cur.streak)
        val streak = if (clearStreak) 0 else cur.streak
        saveState(context, clampScore(cur.config, score), streak)
        return load(context)
    }

    fun plus(context: Context): ScoreState {
        val cur = load(context)
        pushUndo(context, cur.score, cur.streak)
        val streak = if (cur.config.resetStreakOnPlus) 0 else cur.streak
        saveState(context, clampScore(cur.config, cur.score + cur.config.plusStep), streak)
        return load(context)
    }

    fun minus(context: Context): ScoreState {
        val cur = load(context)
        pushUndo(context, cur.score, cur.streak)
        val d = cur.nextDeduction()
        val nextStreak = (cur.streak + 1).coerceAtMost(cur.config.streakLevels())
        saveState(context, clampScore(cur.config, cur.score - d), nextStreak)
        return load(context)
    }

    fun reset(context: Context): ScoreState {
        val cur = load(context)
        pushUndo(context, cur.score, cur.streak)
        saveState(context, cur.config.startScore, 0)
        return load(context)
    }

    fun exportText(context: Context): String {
        val s = load(context)
        val c = s.config
        return buildString {
            appendLine("【${c.title}】规则导出")
            appendLine("当前分数：${s.score}")
            appendLine("初始/重置分：${c.startScore}")
            appendLine("每次加分：+${c.plusStep}")
            appendLine("扣分：从 −${c.minusStart} 递增，最多 −${c.minusMax}")
            appendLine("加分后重置连扣：${if (c.resetStreakOnPlus) "是" else "否"}")
            appendLine("禁止低于 0：${if (c.preventBelowZero) "是" else "否"}")
            appendLine("标题对齐：${if (c.isTitleCenter()) "居中" else "靠左"}")
            appendLine("下次扣分：−${s.nextDeduction()}")
        }.trim()
    }

    fun exportJson(context: Context): String {
        val s = load(context)
        val c = s.config
        return JSONObject()
            .put("title", c.title)
            .put("titleAlign", c.titleAlign)
            .put("score", s.score)
            .put("startScore", c.startScore)
            .put("plusStep", c.plusStep)
            .put("minusStart", c.minusStart)
            .put("minusMax", c.minusMax)
            .put("resetStreakOnPlus", c.resetStreakOnPlus)
            .put("preventBelowZero", c.preventBelowZero)
            .put("streak", s.streak)
            .toString(2)
    }
}
