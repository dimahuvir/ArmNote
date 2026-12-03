package com.tbbg.armynotepad

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val bg = Color.parseColor("#1C2016")
    private val panel = Color.parseColor("#2B3220")
    private val edge = Color.parseColor("#4A5636")
    private val rim = Color.parseColor("#6B7A4C")
    private val text = Color.parseColor("#D6DCB8")
    private val gold = Color.parseColor("#C9A227")
    private val red = Color.parseColor("#B3392B")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun box(fill: Int, stroke: Int): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(fill)
        d.cornerRadius = dp(6).toFloat()
        d.setStroke(dp(3), stroke)
        return d
    }

    private fun states(fill: Int): StateListDrawable {
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_pressed), box(fill, gold))
        s.addState(intArrayOf(), box(fill, rim))
        return s
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val prefs = getSharedPreferences("notes", MODE_PRIVATE)
        val match = LinearLayout.LayoutParams.MATCH_PARENT
        val wrap = LinearLayout.LayoutParams.WRAP_CONTENT

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)
        root.setPadding(dp(12), dp(12), dp(12), dp(12))

        val title = TextView(this)
        title.text = "★ БЛОКНОТ ★"
        title.setTextColor(gold)
        title.textSize = 20f
        title.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        title.gravity = Gravity.CENTER
        title.letterSpacing = 0.2f
        title.setPadding(0, dp(4), 0, dp(10))
        root.addView(title, LinearLayout.LayoutParams(match, wrap))

        val edit = EditText(this)
        edit.setText(prefs.getString("t", ""))
        edit.hint = "Пиши здесь…"
        edit.setHintTextColor(Color.parseColor("#7C8660"))
        edit.setTextColor(text)
        edit.textSize = 17f
        edit.typeface = Typeface.MONOSPACE
        edit.gravity = Gravity.TOP or Gravity.START
        edit.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        edit.background = box(panel, edge)
        edit.setPadding(dp(12), dp(12), dp(12), dp(12))
        root.addView(edit, LinearLayout.LayoutParams(match, 0, 1f))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(10), 0, 0)

        val cnt = TextView(this)
        cnt.setTextColor(text)
        cnt.textSize = 13f
        cnt.typeface = Typeface.MONOSPACE
        cnt.text = "${edit.text.length} симв."
        row.addView(cnt, LinearLayout.LayoutParams(0, wrap, 1f))

        val btn = Button(this)
        btn.text = "ОЧИСТИТЬ"
        btn.setTextColor(text)
        btn.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        btn.background = states(edge)
        row.addView(btn, LinearLayout.LayoutParams(wrap, wrap))
        root.addView(row, LinearLayout.LayoutParams(match, wrap))

        edit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val t = s?.toString() ?: ""
                cnt.text = "${t.length} симв."
                prefs.edit().putString("t", t).apply()
            }
        })

        val handler = Handler(Looper.getMainLooper())
        var armed = false
        val reset = Runnable {
            armed = false
            btn.text = "ОЧИСТИТЬ"
            btn.background = states(edge)
        }
        btn.setOnClickListener {
            if (!armed) {
                armed = true
                btn.text = "ТОЧНО?"
                btn.background = states(red)
                handler.postDelayed(reset, 3000)
            } else {
                handler.removeCallbacks(reset)
                reset.run()
                edit.setText("")
            }
        }

        setContentView(root)
    }
}
