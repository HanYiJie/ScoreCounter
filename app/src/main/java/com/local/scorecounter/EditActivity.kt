package com.local.scorecounter

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.local.scorecounter.databinding.ActivityEditBinding

class EditActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditBinding
    private lateinit var stepCurrent: Stepper
    private lateinit var stepStart: Stepper
    private lateinit var stepPlus: Stepper
    private lateinit var stepMinusStart: Stepper
    private lateinit var stepMinusMax: Stepper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.editRoot) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }

        val state = ScoreStore.load(this)
        val cfg = state.config

        stepCurrent = Stepper(binding.stepCurrent.root, onChanged = ::updatePreview)
        stepStart = Stepper(binding.stepStart.root, onChanged = ::updatePreview)
        stepPlus = Stepper(binding.stepPlus.root, min = 1, max = 99, onChanged = ::updatePreview)
        stepMinusStart = Stepper(binding.stepMinusStart.root, min = 1, max = 99, onChanged = ::updatePreview)
        stepMinusMax = Stepper(binding.stepMinusMax.root, min = 1, max = 99, onChanged = ::updatePreview)

        binding.etTitle.setText(cfg.title)
        stepCurrent.set(state.score)
        stepStart.set(cfg.startScore)
        stepPlus.set(cfg.plusStep)
        stepMinusStart.set(cfg.minusStart)
        stepMinusMax.set(cfg.minusMax)
        binding.swResetStreak.isChecked = cfg.resetStreakOnPlus
        binding.swFloorZero.isChecked = cfg.preventBelowZero
        if (cfg.isTitleCenter()) binding.rbAlignCenter.isChecked = true
        else binding.rbAlignStart.isChecked = true

        binding.rgTitleAlign.setOnCheckedChangeListener { _, _ -> updatePreview() }
        binding.etTitle.setOnFocusChangeListener { _, _ -> updatePreview() }
        updatePreview()

        binding.btnCancel.setOnClickListener { finish() }
        binding.btnSave.setOnClickListener { save() }
        binding.btnExport.setOnClickListener { exportRules() }
        binding.btnRestore.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("恢复默认")
                .setMessage("恢复为标题「计分器」、初始 100、+1、扣分 1→5？当前分数也会回到 100。")
                .setPositiveButton("恢复") { _, _ ->
                    ScoreStore.restoreDefaults(this)
                    ScoreWidgetProvider.refreshAll(this)
                    Toast.makeText(this, "已恢复默认", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .setNegativeButton("取消", null)
                .show()
        }
    }

    private fun currentConfig(): ScoreConfig {
        val align = if (binding.rbAlignCenter.isChecked) "center" else "start"
        return ScoreConfig(
            title = binding.etTitle.text?.toString()?.trim().orEmpty().ifBlank { "计分器" },
            titleAlign = align,
            startScore = stepStart.get(),
            plusStep = stepPlus.get().coerceAtLeast(1),
            minusStart = stepMinusStart.get().coerceAtLeast(1),
            minusMax = stepMinusMax.get().coerceAtLeast(1),
            resetStreakOnPlus = binding.swResetStreak.isChecked,
            preventBelowZero = binding.swFloorZero.isChecked,
        ).let { if (it.minusMax < it.minusStart) it.copy(minusMax = it.minusStart) else it }
    }

    private fun updatePreview() {
        val cfg = currentConfig()
        val seq = (0 until cfg.streakLevels()).map { streak ->
            (cfg.minusStart + streak).coerceAtMost(cfg.minusMax)
        }.joinToString(" → ") { "−$it" }
        val alignLabel = if (cfg.isTitleCenter()) "居中" else "靠左"
        binding.tvPreview.text =
            "预览：${cfg.title}（$alignLabel）\n加分 +${cfg.plusStep} · 连扣 $seq\n当前草稿分 ${stepCurrent.get()}"
    }

    private fun save() {
        val cfg = currentConfig()
        ScoreStore.saveConfig(this, cfg, alsoSetScoreToStart = false)
        ScoreStore.setScore(this, stepCurrent.get(), clearStreak = true)
        ScoreWidgetProvider.refreshAll(this)
        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun exportRules() {
        // 先按当前草稿写入预览文本（不强制保存）
        val text = buildString {
            appendLine(ScoreStore.exportText(this@EditActivity))
            appendLine()
            appendLine("--- JSON ---")
            appendLine(ScoreStore.exportJson(this@EditActivity))
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "计分器规则")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(send, "导出规则"))
    }
}
