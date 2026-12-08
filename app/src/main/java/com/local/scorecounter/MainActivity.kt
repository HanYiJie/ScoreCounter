package com.local.scorecounter

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.local.scorecounter.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var lastClickAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }

        binding.btnPlus.setOnClickListener {
            if (!throttle()) return@setOnClickListener
            val state = ScoreStore.plus(this)
            render(state, animate = true)
            buzz()
            ScoreWidgetProvider.refreshAll(this)
        }
        binding.btnMinus.setOnClickListener {
            if (!throttle()) return@setOnClickListener
            val before = ScoreStore.load(this).nextDeduction()
            val state = ScoreStore.minus(this)
            render(state, animate = true)
            buzz()
            toast("−$before")
            ScoreWidgetProvider.refreshAll(this)
        }
        binding.btnUndo.setOnClickListener {
            val state = ScoreStore.undo(this)
            if (state == null) {
                toast("没有可撤销的操作")
            } else {
                render(state, animate = true)
                toast("已撤销")
                ScoreWidgetProvider.refreshAll(this)
            }
        }
        binding.btnReset.setOnClickListener {
            val start = ScoreStore.loadConfig(this).startScore
            AlertDialog.Builder(this)
                .setTitle("重置")
                .setMessage("重置为 $start 分，并清空连扣进度？")
                .setPositiveButton("重置") { _, _ ->
                    render(ScoreStore.reset(this), animate = true)
                    toast("已重置")
                    ScoreWidgetProvider.refreshAll(this)
                }
                .setNegativeButton("取消", null)
                .show()
        }
        binding.btnEdit.setOnClickListener {
            startActivity(Intent(this, EditActivity::class.java))
        }

        render(ScoreStore.load(this), animate = false)
    }

    override fun onResume() {
        super.onResume()
        render(ScoreStore.load(this), animate = false)
    }

    private fun render(state: ScoreState, animate: Boolean) {
        val cfg = state.config
        binding.tvDisplayTitle.text = cfg.title
        binding.tvDisplayTitle.gravity =
            if (cfg.isTitleCenter()) Gravity.CENTER_HORIZONTAL else Gravity.START
        binding.tvScore.text = state.score.toString()
        binding.tvNextMinus.text = "下次 −${state.nextDeduction()}"
        binding.tvMinusLabel.text = "本次 −${state.nextDeduction()}"
        binding.tvPlusLabel.text = "本次 +${cfg.plusStep}"
        binding.btnMinus.contentDescription = "扣分 ${state.nextDeduction()} 分"
        binding.btnPlus.contentDescription = "加分 ${cfg.plusStep} 分"
        binding.btnUndo.alpha = if (ScoreStore.canUndo(this)) 1f else 0.35f

        StreakDots.render(binding.streakDots, state.litStreakDots(), cfg.streakLevels())

        if (animate) {
            binding.tvScore.animate().cancel()
            binding.tvScore.scaleX = 0.92f
            binding.tvScore.scaleY = 0.92f
            binding.tvScore.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(160)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private fun throttle(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastClickAt < 140) return false
        lastClickAt = now
        return true
    }

    private fun buzz() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VibratorManager::class.java) ?: return
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(18)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
