package com.local.scorecounter

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.local.scorecounter.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var lastClickAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnPlus.setOnClickListener {
            if (!throttle()) return@setOnClickListener
            val state = ScoreStore.plus(this)
            render(state)
            buzz()
            ScoreWidgetProvider.refreshAll(this)
        }
        binding.btnMinus.setOnClickListener {
            if (!throttle()) return@setOnClickListener
            val before = ScoreStore.load(this).nextDeduction()
            val state = ScoreStore.minus(this)
            render(state)
            buzz()
            toast("−$before")
            ScoreWidgetProvider.refreshAll(this)
        }
        binding.btnReset.setOnClickListener {
            val start = ScoreStore.loadConfig(this).startScore
            AlertDialog.Builder(this)
                .setTitle("重置")
                .setMessage("重置为 $start 分，并清空连扣进度？\n\n小部件上不能重置，只能在这里操作。")
                .setPositiveButton("重置") { _, _ ->
                    render(ScoreStore.reset(this))
                    toast("已重置")
                    ScoreWidgetProvider.refreshAll(this)
                }
                .setNegativeButton("取消", null)
                .show()
        }
        binding.btnEdit.setOnClickListener {
            startActivity(Intent(this, EditActivity::class.java))
        }
        binding.btnAddWidget.setOnClickListener { showWidgetHelp() }
        binding.tvScore.setOnLongClickListener {
            startActivity(Intent(this, EditActivity::class.java))
            true
        }

        render(ScoreStore.load(this))
    }

    override fun onResume() {
        super.onResume()
        render(ScoreStore.load(this))
    }

    private fun showWidgetHelp() {
        AlertDialog.Builder(this)
            .setTitle("添加桌面小部件")
            .setMessage(
                "小米请手动添加（系统通常不会弹确认框）：\n\n" +
                    "1. 回到桌面，长按空白处\n" +
                    "2. 点「小部件」\n" +
                    "3. 搜索「计分器」\n" +
                    "4. 拖「计分器加减」到桌面\n\n" +
                    "小部件只能加减；重置和编辑请打开 App。"
            )
            .setPositiveButton("知道了", null)
            .show()
    }

    private fun render(state: ScoreState) {
        val cfg = state.config
        binding.tvTitle.text = "${cfg.title} · 初始 ${cfg.startScore}"
        binding.tvScore.text = state.score.toString()
        val d = state.nextDeduction()
        binding.tvPlusRule.text = "加分每次 +${cfg.plusStep}"
        binding.tvNextMinus.text = "−$d"
        binding.tvMinusRule.text = "（连扣递增，最多 −${cfg.minusMax}）"
        binding.tvMinusLabel.text = "本次 −$d"
        binding.tvPlusLabel.text = "本次 +${cfg.plusStep}"
    }

    private fun throttle(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastClickAt < 120) return false
        lastClickAt = now
        return true
    }

    private fun buzz() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VibratorManager::class.java) ?: return
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(20)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
