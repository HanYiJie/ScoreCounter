package com.local.scorecounter

import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView

class Stepper(
    root: View,
    private val min: Int = Int.MIN_VALUE,
    private val max: Int = Int.MAX_VALUE,
    private val onChanged: (() -> Unit)? = null,
) {
    private val minus: TextView = root.findViewById(R.id.btnStepMinus)
    private val plus: TextView = root.findViewById(R.id.btnStepPlus)
    private val value: EditText = root.findViewById(R.id.etStepValue)

    init {
        minus.setOnClickListener { set(get() - 1) }
        plus.setOnClickListener { set(get() + 1) }
        value.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                onChanged?.invoke()
            }
        })
    }

    fun get(): Int = value.text?.toString()?.trim()?.toIntOrNull() ?: 0

    fun set(v: Int) {
        val clamped = v.coerceIn(min, max)
        if (value.text?.toString() != clamped.toString()) {
            value.setText(clamped.toString())
            value.setSelection(value.text.length)
        }
        onChanged?.invoke()
    }
}
