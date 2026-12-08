package com.local.scorecounter

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.local.scorecounter.databinding.ActivityEditBinding

class EditActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val state = ScoreStore.load(this)
        val cfg = state.config
        binding.etTitle.setText(cfg.title)
        binding.etCurrentScore.setText(state.score.toString())
        binding.etStartScore.setText(cfg.startScore.toString())
        binding.etPlusStep.setText(cfg.plusStep.toString())
        binding.etMinusStart.setText(cfg.minusStart.toString())
        binding.etMinusMax.setText(cfg.minusMax.toString())
        binding.swResetStreak.isChecked = cfg.resetStreakOnPlus

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = updatePreview()
        }
        listOf(
            binding.etTitle,
            binding.etPlusStep,
            binding.etMinusStart,
            binding.etMinusMax,
        ).forEach { it.addTextChangedListener(watcher) }
        updatePreview()

        binding.btnCancel.setOnClickListener { finish() }
        binding.btnSave.setOnClickListener { save() }
    }

    private fun parseInt(text: String, fallback: Int): Int =
        text.trim().toIntOrNull() ?: fallback

    private fun currentConfig(): ScoreConfig {
        return ScoreConfig(
            title = binding.etTitle.text?.toString()?.trim().orEmpty().ifBlank { "计分器" },
            startScore = parseInt(binding.etStartScore.text?.toString().orEmpty(), 100),
            plusStep = parseInt(binding.etPlusStep.text?.toString().orEmpty(), 1).coerceAtLeast(1),
            minusStart = parseInt(binding.etMinusStart.text?.toString().orEmpty(), 1).coerceAtLeast(1),
            minusMax = parseInt(binding.etMinusMax.text?.toString().orEmpty(), 5).coerceAtLeast(1),
            resetStreakOnPlus = binding.swResetStreak.isChecked,
        ).let { if (it.minusMax < it.minusStart) it.copy(minusMax = it.minusStart) else it }
    }

    private fun updatePreview() {
        val cfg = currentConfig()
        val seq = (0 until 6).map { streak ->
            val raw = cfg.minusStart + streak
            raw.coerceAtMost(cfg.minusMax)
        }.distinct().joinToString(" → ") { "−$it" }
        binding.tvPreview.text =
            "预览：${cfg.title}\n加分每次 +${cfg.plusStep}\n连扣顺序：$seq"
    }

    private fun save() {
        val cfg = currentConfig()
        val current = parseInt(binding.etCurrentScore.text?.toString().orEmpty(), cfg.startScore)
        ScoreStore.saveConfig(this, cfg, alsoSetScoreToStart = false)
        ScoreStore.setScore(this, current, clearStreak = true)
        ScoreWidgetProvider.refreshAll(this)
        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show()
        finish()
    }
}
