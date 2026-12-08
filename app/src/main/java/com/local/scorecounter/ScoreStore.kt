package com.local.scorecounter

import android.content.Context

data class ScoreConfig(
    val title: String = "计分器",
    val startScore: Int = 100,
    val plusStep: Int = 1,
    val minusStart: Int = 1,
    val minusMax: Int = 5,
    val resetStreakOnPlus: Boolean = true,
)

data class ScoreState(
    val score: Int,
    val streak: Int,
    val config: ScoreConfig,
) {
    fun nextDeduction(): Int {
        val raw = config.minusStart + streak
        return raw.coerceAtMost(config.minusMax).coerceAtLeast(1)
    }
}

object ScoreStore {
    private const val PREF = "score_counter_prefs"
    private const val KEY_SCORE = "score"
    private const val KEY_STREAK = "streak"
    private const val KEY_TITLE = "title"
    private const val KEY_START = "start_score"
    private const val KEY_PLUS = "plus_step"
    private const val KEY_MINUS_START = "minus_start"
    private const val KEY_MINUS_MAX = "minus_max"
    private const val KEY_RESET_STREAK = "reset_streak_on_plus"

    fun loadConfig(context: Context): ScoreConfig {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return ScoreConfig(
            title = p.getString(KEY_TITLE, "计分器") ?: "计分器",
            startScore = p.getInt(KEY_START, 100),
            plusStep = p.getInt(KEY_PLUS, 1).coerceAtLeast(1),
            minusStart = p.getInt(KEY_MINUS_START, 1).coerceAtLeast(1),
            minusMax = p.getInt(KEY_MINUS_MAX, 5).coerceAtLeast(1),
            resetStreakOnPlus = p.getBoolean(KEY_RESET_STREAK, true),
        ).let { cfg ->
            if (cfg.minusMax < cfg.minusStart) cfg.copy(minusMax = cfg.minusStart) else cfg
        }
    }

    fun saveConfig(context: Context, config: ScoreConfig, alsoSetScoreToStart: Boolean = false) {
        val fixed = config.copy(
            title = config.title.ifBlank { "计分器" },
            startScore = config.startScore,
            plusStep = config.plusStep.coerceAtLeast(1),
            minusStart = config.minusStart.coerceAtLeast(1),
            minusMax = maxOf(config.minusMax, config.minusStart).coerceAtLeast(1),
        )
        val ed = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, fixed.title)
            .putInt(KEY_START, fixed.startScore)
            .putInt(KEY_PLUS, fixed.plusStep)
            .putInt(KEY_MINUS_START, fixed.minusStart)
            .putInt(KEY_MINUS_MAX, fixed.minusMax)
            .putBoolean(KEY_RESET_STREAK, fixed.resetStreakOnPlus)
            .putInt(KEY_STREAK, 0)
        if (alsoSetScoreToStart) {
            ed.putInt(KEY_SCORE, fixed.startScore)
        }
        ed.apply()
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

    private fun saveState(context: Context, score: Int, streak: Int) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SCORE, score)
            .putInt(KEY_STREAK, streak.coerceAtLeast(0))
            .apply()
    }

    fun setScore(context: Context, score: Int, clearStreak: Boolean = true): ScoreState {
        val streak = if (clearStreak) 0 else load(context).streak
        saveState(context, score, streak)
        return load(context)
    }

    fun plus(context: Context): ScoreState {
        val cur = load(context)
        val streak = if (cur.config.resetStreakOnPlus) 0 else cur.streak
        saveState(context, cur.score + cur.config.plusStep, streak)
        return load(context)
    }

    fun minus(context: Context): ScoreState {
        val cur = load(context)
        val d = cur.nextDeduction()
        val nextStreak = cur.streak + 1
        saveState(context, cur.score - d, nextStreak)
        return load(context)
    }

    fun reset(context: Context): ScoreState {
        val cfg = loadConfig(context)
        saveState(context, cfg.startScore, 0)
        return load(context)
    }
}
