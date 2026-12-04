package com.tbbg.armynotepad

import android.app.Activity
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Editable
import android.text.Html
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Item(var t: String, var b: String, var f: Boolean = false, var a: Boolean = false)

class Project(var name: String) {
    private val s = HashMap<String, MutableList<Item>>()
    fun list(k: String): MutableList<Item> = s.getOrPut(k) { mutableListOf() }
}

class DBtn(val label: String, val kind: Int, val onClick: () -> Unit)

class MaxHeightScrollView(ctx: Context, private val maxPx: Int) : ScrollView(ctx) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(
            widthMeasureSpec,
            View.MeasureSpec.makeMeasureSpec(maxPx, View.MeasureSpec.AT_MOST)
        )
    }
}

// ---------- рисованные детали интерфейса ----------

class CamoDrawable : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#141A0E")
        canvas.drawRect(0f, 0f, w, h, p)
        val cols = intArrayOf(
            Color.parseColor("#1E2615"),
            Color.parseColor("#262F1B"),
            Color.parseColor("#2D3721"),
            Color.parseColor("#0F140A")
        )
        val rnd = java.util.Random(7)
        for (n in 0 until 46) {
            p.color = cols[rnd.nextInt(cols.size)]
            val cx = rnd.nextFloat() * w
            val cy = rnd.nextFloat() * h
            val rx = w * (0.10f + rnd.nextFloat() * 0.22f)
            val ry = rx * (0.35f + rnd.nextFloat() * 0.5f)
            canvas.save()
            canvas.rotate(rnd.nextFloat() * 180f, cx, cy)
            canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), p)
            canvas.restore()
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1f
        for (n in 0 until 40) {
            p.color = Color.argb(18 + rnd.nextInt(22), 200, 200, 170)
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * h
            canvas.drawLine(x, y, x + rnd.nextFloat() * 60f - 20f, y + rnd.nextFloat() * 14f - 7f, p)
        }
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Suppress("DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}

class PanelDrawable(
    private val d: Float,
    private val top: Int,
    private val bottom: Int,
    private val stroke: Int,
    private val rivets: Boolean
) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val r = RectF(b.left + d, b.top + d, b.right - d, b.bottom - d)
        val rad = 7f * d
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(r, rad, rad, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f * d
        p.color = stroke
        canvas.drawRoundRect(r, rad, rad, p)
        val r2 = RectF(r.left + 3f * d, r.top + 3f * d, r.right - 3f * d, r.bottom - 3f * d)
        p.strokeWidth = 1f * d
        p.color = Color.argb(60, 255, 255, 255)
        canvas.drawRoundRect(r2, rad - 2f * d, rad - 2f * d, p)
        if (rivets) {
            val xs = floatArrayOf(r.left + 8f * d, r.right - 8f * d)
            val ys = floatArrayOf(r.top + 8f * d, r.bottom - 8f * d)
            for (x in xs) {
                for (y in ys) {
                    p.style = Paint.Style.FILL
                    p.color = Color.parseColor("#0A0D07")
                    canvas.drawCircle(x, y, 3.4f * d, p)
                    p.color = Color.parseColor("#8E9474")
                    canvas.drawCircle(x, y, 2.2f * d, p)
                    p.color = Color.parseColor("#D0D4B8")
                    canvas.drawCircle(x - 0.6f * d, y - 0.6f * d, 0.9f * d, p)
                }
            }
        }
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Suppress("DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

class ScreenDrawable(private val d: Float) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val r = RectF(b.left + d, b.top + d, b.right - d, b.bottom - d)
        val rad = 5f * d
        val rr = maxOf(r.width(), r.height()) * 0.75f
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(
            r.centerX(), r.centerY(), rr,
            intArrayOf(Color.parseColor("#3F6238"), Color.parseColor("#223A20"), Color.parseColor("#0C160C")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(r, rad, rad, p)
        p.shader = null
        p.strokeWidth = 1f
        p.color = Color.argb(34, 0, 0, 0)
        var y = r.top + 3f * d
        while (y < r.bottom - 2f * d) {
            canvas.drawLine(r.left + 2f * d, y, r.right - 2f * d, y, p)
            y += 4f * d
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f * d
        p.color = Color.parseColor("#070A06")
        canvas.drawRoundRect(r, rad, rad, p)
        p.strokeWidth = 1f * d
        p.color = Color.parseColor("#3E5230")
        canvas.drawRoundRect(
            RectF(r.left + 3f * d, r.top + 3f * d, r.right - 3f * d, r.bottom - 3f * d),
            rad, rad, p
        )
        val m = 8f * d
        val l = 16f * d
        p.strokeWidth = 2f * d
        p.color = Color.parseColor("#E8A23A")
        val x1 = r.left + m
        val x2 = r.right - m
        val y1 = r.top + m
        val y2 = r.bottom - m
        canvas.drawLine(x1, y1, x1 + l, y1, p)
        canvas.drawLine(x1, y1, x1, y1 + l, p)
        canvas.drawLine(x2, y1, x2 - l, y1, p)
        canvas.drawLine(x2, y1, x2, y1 + l, p)
        canvas.drawLine(x1, y2, x1 + l, y2, p)
        canvas.drawLine(x1, y2, x1, y2 - l, p)
        canvas.drawLine(x2, y2, x2 - l, y2, p)
        canvas.drawLine(x2, y2, x2, y2 - l, p)
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Suppress("DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

class HazardDrawable(private val d: Float, private val pressed: Boolean) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val r = RectF(b.left + d, b.top + d, b.right - d, b.bottom - d)
        val rad = 6f * d
        val c1 = Color.parseColor(if (pressed) "#9A7C12" else "#E0B93A")
        val c2 = Color.parseColor(if (pressed) "#6F580C" else "#9E7F16")
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, c1, c2, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(r, rad, rad, p)
        p.shader = null

        canvas.save()
        val clip = Path()
        clip.addRoundRect(r, rad, rad, Path.Direction.CW)
        canvas.clipPath(clip)
        val band = 26f * d
        val s = 16f * d
        val hh = r.height()
        for (side in 0..1) {
            val x0 = if (side == 0) r.left else r.right - band
            canvas.save()
            canvas.clipRect(x0, r.top, x0 + band, r.bottom)
            p.color = Color.parseColor("#1A1C10")
            canvas.drawRect(x0, r.top, x0 + band, r.bottom, p)
            p.color = Color.parseColor("#D9B23A")
            var k = x0 - hh
            while (k < x0 + band) {
                val path = Path()
                path.moveTo(k, r.bottom)
                path.lineTo(k + s / 2f, r.bottom)
                path.lineTo(k + s / 2f + hh, r.top)
                path.lineTo(k + hh, r.top)
                path.close()
                canvas.drawPath(path, p)
                k += s
            }
            canvas.restore()
        }
        canvas.restore()

        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f * d
        p.color = Color.parseColor("#3A2E06")
        canvas.drawRoundRect(r, rad, rad, p)
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Suppress("DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

// ---------- само приложение ----------

class MainActivity : Activity() {

    private val fg = Color.parseColor("#D6DCB8")
    private val dim = Color.parseColor("#8E9873")
    private val amber = Color.parseColor("#E8A23A")
    private val gold = Color.parseColor("#C9A227")
    private val green = Color.parseColor("#3CFF5A")
    private val redLed = Color.parseColor("#FF4A3A")

    private val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
    private val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT

    private val keys = listOf("notes", "code", "tasks", "data", "html")
    private val tabNames = listOf("ЗАМЕТКИ", "КОД", "ЗАДАЧИ", "ДАННЫЕ", "HTML")
    private val addLabels = listOf(
        "＋ ЗАМЕТКА", "＋ СНИППЕТ", "＋ ЗАДАЧА", "＋ ДАННЫЕ", "＋ HTML"
    )

    private val template = """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Тест</title>
<style>
body { background: #1c2016; color: #d6dcb8; font-family: monospace; padding: 16px; }
button { padding: 12px 20px; font-size: 16px; }
</style>
</head>
<body>
<h1>Привет!</h1>
<button onclick="document.title = 'Нажато'; this.textContent = 'Работает'">Нажми</button>
</body>
</html>
""".trimIndent()

    private val gitWorkflow = """
name: Build APK
on:
  push:
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: 8.7
      - run: gradle assembleDebug --no-daemon
      - uses: actions/upload-artifact@v4
        with:
          name: App
          path: app/build/outputs/apk/debug/*.apk
""".trimIndent()

    private val gitIgnore = """
.gradle/
build/
local.properties
.idea/
*.iml
*.keystore
*.jks
""".trimIndent()

    private val gitCommit = """
feat: что добавлено
fix: что исправлено
chore: служебное
""".trimIndent()

    private val projects = ArrayList<Project>()
    private val sel = IntArray(5)
    private val undoStack = ArrayList<String>()
    private val redoStack = ArrayList<String>()
    private val hideViews = ArrayList<View>()
    private val writeOnlyViews = ArrayList<View>()
    private val handler = Handler(Looper.getMainLooper())
    private val commitRun = Runnable { commitTyping() }
    private var lastSnap = "[]"
    private var pending = false
    private var suppress = false
    private var writing = false
    private var searching = false
    private var cur = 0
    private var tab = 0
    private var mode = 0
    private var query = ""
    private var encOn = true
    private var fs = 15
    private var dbSize = 0
    private var previewing = false
    private var webView: WebView? = null

    private lateinit var prefs: SharedPreferences
    private lateinit var root: LinearLayout
    private lateinit var titleTv: TextView
    private lateinit var undoBtn: Button
    private lateinit var redoBtn: Button
    private lateinit var projTv: TextView
    private lateinit var saveTv: TextView
    private lateinit var itemsTv: TextView
    private lateinit var sizeTv: TextView
    private lateinit var tabsRow: LinearLayout
    private lateinit var searchEt: EditText
    private lateinit var encBtn: Button
    private lateinit var headTv: TextView
    private lateinit var infoTv: TextView
    private lateinit var screenEt: EditText
    private lateinit var screenTv: TextView
    private lateinit var modeRow: LinearLayout
    private val modeBtns = ArrayList<TextView>()
    private lateinit var led: View
    private lateinit var statusTv: TextView
    private lateinit var act1: Button
    private lateinit var addBtn: Button

    private val den: Float get() = resources.displayMetrics.density

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun lp(w: Int, h: Int, wt: Float = 0f) = LinearLayout.LayoutParams(w, h, wt)

    private fun gap(p: LinearLayout.LayoutParams, top: Int): LinearLayout.LayoutParams {
        p.topMargin = dp(top)
        return p
    }

    private fun proj() = projects[cur]

    private fun toast(m: String) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    }

    private fun mono(bold: Boolean): Typeface =
        Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)

    private fun status(msg: String, ok: Boolean) {
        statusTv.text = "[ STATUS: " + (if (ok) "ACTIVE" else "WARN") + " // " + msg + " ]"
        val g = GradientDrawable()
        g.shape = GradientDrawable.OVAL
        g.setColor(if (ok) green else redLed)
        led.background = g
    }

    // ---------- кнопки ----------

    private fun skin(kind: Int): StateListDrawable {
        val top: Int
        val bot: Int
        val st: Int
        when (kind) {
            1 -> {
                top = Color.parseColor("#F2B53C")
                bot = Color.parseColor("#B8720E")
                st = Color.parseColor("#3A2406")
            }
            2 -> {
                top = Color.parseColor("#D4483B")
                bot = Color.parseColor("#85211A")
                st = Color.parseColor("#3B0B07")
            }
            else -> {
                top = Color.parseColor("#4B563A")
                bot = Color.parseColor("#2A3120")
                st = Color.parseColor("#10130B")
            }
        }
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_pressed), PanelDrawable(den, bot, top, gold, false))
        s.addState(intArrayOf(), PanelDrawable(den, top, bot, st, false))
        return s
    }

    private fun hazardSkin(): StateListDrawable {
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_pressed), HazardDrawable(den, true))
        s.addState(intArrayOf(), HazardDrawable(den, false))
        return s
    }

    private fun mkBtn(label: String, kind: Int, size: Float, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.textSize = size
        b.isAllCaps = false
        b.setTextColor(if (kind == 1) Color.parseColor("#1A1204") else fg)
        b.typeface = mono(true)
        b.background = skin(kind)
        b.stateListAnimator = null
        b.minHeight = 0
        b.minimumHeight = 0
        b.minWidth = 0
        b.minimumWidth = 0
        b.setPadding(dp(6), dp(4), dp(6), dp(4))
        b.setOnClickListener { onClick() }
        return b
    }

    // ---------- окна в армейском стиле ----------

    private fun openDialog(title: String, body: View, btns: List<DBtn>, keyboard: Boolean = false): Dialog {
        val d = Dialog(this)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.background = PanelDrawable(
            den, Color.parseColor("#3A4430"), Color.parseColor("#1E2515"), Color.parseColor("#0C0F08"), true
        )
        box.setPadding(dp(20), dp(18), dp(20), dp(16))
        val t = TextView(this)
        t.text = title
        t.setTextColor(amber)
        t.textSize = 20f
        t.typeface = mono(true)
        box.addView(t, lp(MATCH, WRAP))
        box.addView(body, gap(lp(MATCH, WRAP), 10))
        if (btns.isNotEmpty()) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            for (n in btns.indices) {
                val db = btns[n]
                val b = mkBtn(db.label, db.kind, 13f) {
                    d.dismiss()
                    db.onClick()
                }
                val bp = lp(0, dp(44), 1f)
                if (n < btns.size - 1) bp.rightMargin = dp(6)
                row.addView(b, bp)
            }
            box.addView(row, gap(lp(MATCH, WRAP), 14))
        }
        d.setContentView(box)
        val w = d.window
        if (w != null) {
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            w.setSoftInputMode(
                if (keyboard) {
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                } else {
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                }
            )
        }
        d.show()
        d.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        return d
    }

    private fun listDialog(title: String, names: List<String>, kinds: List<Int>, onPick: (Int) -> Unit) {
        val holder = arrayOfNulls<Dialog>(1)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        for (n in names.indices) {
            val b = mkBtn(names[n], kinds[n], 14f) {
                holder[0]?.dismiss()
                onPick(n)
            }
            b.maxLines = 1
            b.ellipsize = TextUtils.TruncateAt.END
            col.addView(b, gap(lp(MATCH, dp(46)), if (n == 0) 0 else 6))
        }
        val sv = MaxHeightScrollView(this, (resources.displayMetrics.heightPixels * 0.5f).toInt())
        sv.addView(col)
        holder[0] = openDialog(title, sv, listOf(DBtn("ОТМЕНА", 0) {}))
    }

    private fun msgDialog(title: String, msg: String) {
        val tv = TextView(this)
        tv.text = msg
        tv.setTextColor(fg)
        tv.textSize = 14f
        tv.typeface = mono(false)
        val sv = MaxHeightScrollView(this, (resources.displayMetrics.heightPixels * 0.55f).toInt())
        sv.addView(tv)
        openDialog(title, sv, listOf(DBtn("OK", 1) {}))
    }

    private fun confirm(msg: String, onYes: () -> Unit) {
        val tv = TextView(this)
        tv.text = msg
        tv.setTextColor(fg)
        tv.textSize = 15f
        tv.typeface = mono(false)
        openDialog("ПОДТВЕРДИТЬ", tv, listOf(DBtn("НЕТ", 0) {}, DBtn("ДА", 2) { onYes() }))
    }

    private fun mkInput(hint: String, initial: String, multi: Boolean): EditText {
        val e = EditText(this)
        e.setText(initial)
        e.hint = hint
        e.setHintTextColor(dim)
        e.setTextColor(fg)
        e.typeface = mono(false)
        e.textSize = 14f
        e.background = PanelDrawable(
            den, Color.parseColor("#151A10"), Color.parseColor("#0E120A"), Color.parseColor("#060804"), false
        )
        e.setPadding(dp(12), dp(10), dp(12), dp(10))
        if (multi) {
            e.minLines = 6
            e.gravity = Gravity.TOP or Gravity.START
            e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        } else {
            e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        return e
    }

    private fun nameDialog(title: String, initial: String, onOk: (String) -> Unit) {
        val e = mkInput("", initial, false)
        e.isSingleLine = true
        openDialog(
            title, e,
            listOf(
                DBtn("ОТМЕНА", 0) {},
                DBtn("ОК", 1) {
                    val s = e.text.toString().trim()
                    if (s.isNotEmpty()) onOk(s)
                }
            ),
            true
        )
    }

    // ---------- хранение и история ----------

    private fun snap(): String {
        val arr = JSONArray()
        for (p in projects) {
            val o = JSONObject()
            o.put("name", p.name)
            val so = JSONObject()
            for (k in keys) {
                val ia = JSONArray()
                for (i in p.list(k)) {
                    val io = JSONObject()
                    io.put("t", i.t)
                    io.put("b", i.b)
                    io.put("f", i.f)
                    io.put("a", i.a)
                    ia.put(io)
                }
                so.put(k, ia)
            }
            o.put("s", so)
            arr.put(o)
        }
        return arr.toString()
    }

    private fun parseProjects(arr: JSONArray) {
        for (n in 0 until arr.length()) {
            val o = arr.getJSONObject(n)
            val p = Project(o.getString("name"))
            val so = o.optJSONObject("s")
            if (so != null) {
                for (k in keys) {
                    val ia = so.optJSONArray(k) ?: continue
                    for (m in 0 until ia.length()) {
                        val io = ia.getJSONObject(m)
                        p.list(k).add(
                            Item(
                                io.optString("t"),
                                io.optString("b"),
                                io.optBoolean("f"),
                                io.optBoolean("a")
                            )
                        )
                    }
                }
            }
            projects.add(p)
        }
    }

    private fun persist(label: String) {
        val r = JSONObject()
        r.put("cur", cur)
        r.put("projects", JSONArray(lastSnap))
        val out = r.toString()
        dbSize = out.length
        prefs.edit().putString("db", out).apply()
        saveTv.text = "● " + label + " " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    private fun save() {
        val now = snap()
        if (now != lastSnap) {
            undoStack.add(lastSnap)
            if (undoStack.size > 60) undoStack.removeAt(0)
            redoStack.clear()
            lastSnap = now
        }
        persist("SAVED")
    }

    private fun applySnap() {
        projects.clear()
        try {
            parseProjects(JSONArray(lastSnap))
        } catch (e: Exception) {
            projects.clear()
        }
        if (projects.isEmpty()) projects.add(Project("01"))
        if (cur !in projects.indices) cur = 0
        persist("SAVED")
        render()
    }

    private fun undo() {
        commitTyping()
        if (undoStack.isEmpty()) {
            status("НЕЧЕГО ОТМЕНЯТЬ", false)
            return
        }
        redoStack.add(lastSnap)
        lastSnap = undoStack.removeAt(undoStack.size - 1)
        applySnap()
        status("UNDO // ШАГОВ НАЗАД: " + undoStack.size, true)
    }

    private fun redo() {
        commitTyping()
        if (redoStack.isEmpty()) {
            status("НЕЧЕГО ВОЗВРАЩАТЬ", false)
            return
        }
        undoStack.add(lastSnap)
        lastSnap = redoStack.removeAt(redoStack.size - 1)
        applySnap()
        status("REDO // ШАГОВ ВПЕРЁД: " + redoStack.size, true)
    }

    private fun load() {
        val str = prefs.getString("db", null)
        dbSize = str?.length ?: 0
        if (str != null) {
            try {
                val r = JSONObject(str)
                cur = r.optInt("cur", 0)
                parseProjects(r.getJSONArray("projects"))
            } catch (e: Exception) {
                projects.clear()
            }
        }
        if (projects.isEmpty()) {
            val p = Project("01")
            val old = getSharedPreferences("notes", MODE_PRIVATE).getString("t", "") ?: ""
            if (old.isNotBlank()) p.list("notes").add(Item("Старая заметка", old))
            projects.add(p)
        }
        if (cur !in projects.indices) cur = 0
        lastSnap = snap()
    }

    // ---------- набор текста прямо на экране ----------

    private fun autoTitle(txt: String): String {
        for (line in txt.split("\n")) {
            val l = line.trim()
            if (l.isNotEmpty()) return if (l.length > 28) l.substring(0, 28) + "…" else l
        }
        return "Новая заметка"
    }

    private fun headInfo(item: Item) {
        headTv.text = item.t + "  ▼"
        infoTv.text = "L:" + item.b.split("\n").size + "  C:" + item.b.length
    }

    private fun onTyped(txt: String) {
        val key = keys[tab]
        val items = proj().list(key)
        var idx = curIdx()
        if (idx < 0) {
            if (txt.isEmpty()) return
            val created = when (key) {
                "notes" -> Item(autoTitle(txt), txt, false, true)
                "code" -> Item("Сниппет 1", txt)
                else -> Item("Страница 1", txt)
            }
            items.add(created)
            sel[tab] = items.size - 1
            idx = items.size - 1
        }
        val item = items[idx]
        item.b = txt
        if (item.a) item.t = autoTitle(txt)
        headInfo(item)
        pending = true
        handler.removeCallbacks(commitRun)
        handler.postDelayed(commitRun, 800)
    }

    private fun commitTyping() {
        handler.removeCallbacks(commitRun)
        if (!pending) return
        pending = false
        save()
        render()
    }

    private fun hideKb() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(root.windowToken, 0)
    }

    private fun finishWriting() {
        commitTyping()
        hideKb()
        root.requestFocus()
    }

    private fun focusScreen() {
        if (screenEt.visibility != View.VISIBLE) return
        screenEt.requestFocus()
        screenEt.setSelection(screenEt.text.length)
        screenEt.post {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(screenEt, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun applyFocusMode() {
        val focusMode = writing || searching
        for (x in hideViews) x.visibility = if (focusMode) View.GONE else View.VISIBLE
        for (x in writeOnlyViews) x.visibility = if (writing) View.GONE else View.VISIBLE
        addBtn.text = if (focusMode) "✓ ГОТОВО" else addLabels[tab]
    }

    // ---------- выбор записи ----------

    private fun visible(): List<Int> {
        val items = proj().list(keys[tab])
        val res = ArrayList<Int>()
        for (i in items.indices) {
            val it0 = items[i]
            if (query.isEmpty() || it0.t.lowercase().contains(query) || it0.b.lowercase().contains(query)) {
                res.add(i)
            }
        }
        return res
    }

    private fun curIdx(): Int {
        val n = proj().list(keys[tab]).size
        if (n == 0) return -1
        if (sel[tab] >= n) sel[tab] = n - 1
        if (sel[tab] < 0) sel[tab] = 0
        return sel[tab]
    }

    private fun step(d: Int) {
        commitTyping()
        val vis = visible()
        if (vis.isEmpty()) {
            status("NO DATA", false)
            return
        }
        var pos = vis.indexOf(curIdx())
        pos = if (pos < 0) 0 else (pos + d + vis.size) % vis.size
        sel[tab] = vis[pos]
        mode = 0
        render()
        status("" + (pos + 1) + " / " + vis.size, true)
    }

    private fun pickDialog() {
        val key = keys[tab]
        val items = proj().list(key)
        val vis = visible()
        if (vis.isEmpty()) {
            status("NO DATA", false)
            return
        }
        val names = ArrayList<String>()
        val kinds = ArrayList<Int>()
        val now = curIdx()
        for (i in vis) {
            val mark = if (key == "tasks") (if (items[i].f) "☑ " else "☐ ") else ""
            names.add(mark + items[i].t)
            kinds.add(if (i == now) 1 else 0)
        }
        if (key != "tasks") {
            names.add("✎ Переименовать текущую")
            kinds.add(0)
        }
        listDialog(if (query.isEmpty()) tabNames[tab] else "ПОИСК: " + query, names, kinds) { w ->
            commitTyping()
            if (w < vis.size) {
                sel[tab] = vis[w]
                mode = 0
                render()
            } else {
                renameCurrent()
            }
        }
    }

    private fun renameCurrent() {
        val idx = curIdx()
        if (idx < 0 || keys[tab] == "tasks") return
        val item = proj().list(keys[tab])[idx]
        nameDialog("Название", item.t) {
            item.t = it
            item.a = false
            save()
            render()
        }
    }

    // ---------- вид экрана ----------

    private fun md(src: String): CharSequence {
        val sb = StringBuilder()
        for (line in src.split("\n")) {
            var l = TextUtils.htmlEncode(line)
            if (l.startsWith("### ")) {
                l = "<b>" + l.substring(4) + "</b>"
            } else if (l.startsWith("## ")) {
                l = "<big><b>" + l.substring(3) + "</b></big>"
            } else if (l.startsWith("# ")) {
                l = "<big><big><b>" + l.substring(2) + "</b></big></big>"
            } else if (l.startsWith("- ") || l.startsWith("* ")) {
                l = "&#8226; " + l.substring(2)
            }
            l = Regex("\\*\\*(.+?)\\*\\*").replace(l, "<b>\$1</b>")
            l = Regex("`(.+?)`").replace(l, "<tt>\$1</tt>")
            sb.append(l).append("<br>")
        }
        return Html.fromHtml(sb.toString(), Html.FROM_HTML_MODE_LEGACY)
    }

    private fun pretty(src: String): String {
        val s = src.trim()
        return try {
            if (s.startsWith("[")) JSONArray(s).toString(2) else JSONObject(s).toString(2)
        } catch (e: Exception) {
            "// JSON ERROR: " + (e.message ?: "") + "\n\n" + src
        }
    }

    private fun numbered(src: String): String {
        val sb = StringBuilder()
        val lines = src.split("\n")
        for (i in lines.indices) {
            sb.append(String.format("%3d | %s\n", i + 1, lines[i]))
        }
        return sb.toString()
    }

    private fun renderBody(key: String, item: Item): CharSequence {
        if (key == "data" && encOn) {
            val n = minOf(maxOf(item.b.length, 6), 24)
            return "•".repeat(n) + "\n\n// ENC: ON, значение скрыто\n// КОПИР. копирует настоящее значение"
        }
        return when (mode) {
            1 -> md(item.b)
            2 -> pretty(item.b)
            3 -> numbered(item.b)
            else -> item.b
        }
    }

    private fun render() {
        val key = keys[tab]
        val p = proj()
        projTv.text = "▼  " + p.name
        var total = 0
        for (k in keys) total += p.list(k).size
        itemsTv.text = "ITEMS: " + total
        sizeTv.text = "SIZE: " + (dbSize / 1024 + 1) + " KB"
        encBtn.text = if (encOn) "🛡 ENC: ON" else "🛡 ENC: OFF"
        undoBtn.alpha = if (undoStack.isEmpty()) 0.35f else 1f
        redoBtn.alpha = if (redoStack.isEmpty()) 0.35f else 1f

        tabsRow.removeAllViews()
        for (n in keys.indices) {
            val b = mkBtn(tabNames[n], if (n == tab) 1 else 0, 13f) {
                commitTyping()
                tab = n
                mode = 0
                render()
            }
            val bp = lp(WRAP, dp(48))
            bp.rightMargin = dp(6)
            tabsRow.addView(b, bp)
        }
        addBtn.text = if (writing || searching) "✓ ГОТОВО" else addLabels[tab]

        val items = p.list(key)
        val vis = visible()
        val idx = curIdx()
        val inlineKey = key == "notes" || key == "code" || key == "html"
        val editable = mode == 0 && (inlineKey || (key == "data" && !encOn && idx >= 0))

        if (editable) {
            val want = if (idx >= 0) items[idx].b else ""
            if (screenEt.text.toString() != want) {
                suppress = true
                screenEt.setText(want)
                suppress = false
            }
            val wantType = if (key == "notes") {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            } else {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            }
            if (screenEt.inputType != wantType) screenEt.inputType = wantType
        }
        screenEt.visibility = if (editable) View.VISIBLE else View.GONE
        screenTv.visibility = if (editable) View.GONE else View.VISIBLE

        if (idx < 0) {
            headTv.text = tabNames[tab]
            infoTv.text = "EMPTY"
            if (!editable) screenTv.text = "// ПУСТО\n// Нажми кнопку внизу"
            act1.text = "КОПИР."
        } else if (key == "tasks") {
            headTv.text = tabNames[tab] + "  ▼"
            var done = 0
            val sb = StringBuilder()
            for (i in vis) {
                val ti = items[i]
                if (ti.f) done++
                sb.append(if (i == idx) "▶ " else "  ")
                sb.append(if (ti.f) "[x] " else "[ ] ")
                if (ti.b == "bug") sb.append("BUG: ")
                sb.append(ti.t).append("\n")
            }
            infoTv.text = "DONE " + done + "/" + vis.size
            screenTv.text = sb.toString()
            act1.text = if (items[idx].f) "ВЕРНУТЬ" else "✓ ГОТОВО"
        } else {
            val item = items[idx]
            headInfo(item)
            if (!editable) screenTv.text = renderBody(key, item)
            act1.text = "КОПИР."
        }
        if (query.isNotEmpty()) infoTv.text = "FOUND " + vis.size

        screenEt.textSize = fs.toFloat()
        screenTv.textSize = fs.toFloat()
        modeRow.visibility = if (key == "tasks") View.GONE else View.VISIBLE
        for (n in 0..3) {
            modeBtns[n].setTextColor(if (n == mode) amber else dim)
        }
        modeBtns[4].setTextColor(fg)
    }

    // ---------- действия ----------

    private fun copy(s: String) {
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("dev", s))
    }

    private fun onAct1() {
        val idx = curIdx()
        if (idx < 0) {
            status("NO DATA", false)
            return
        }
        val key = keys[tab]
        val item = proj().list(key)[idx]
        if (key == "tasks") {
            item.f = !item.f
            save()
            render()
            status("TASK UPDATED", true)
        } else {
            copy(item.b)
            status("COPIED " + item.b.length + " CHARS", true)
        }
    }

    private fun onAdd() {
        val key = keys[tab]
        if (key == "tasks" || key == "data") editor(key, -1) else newInline(key)
    }

    private fun newInline(key: String) {
        commitTyping()
        val items = proj().list(key)
        val item = when (key) {
            "notes" -> Item("Новая заметка", "", false, true)
            "code" -> Item("Сниппет " + (items.size + 1), "")
            else -> Item("Страница " + (items.size + 1), template)
        }
        items.add(item)
        sel[tab] = items.size - 1
        mode = 0
        save()
        render()
        focusScreen()
    }

    private fun onEdit() {
        val key = keys[tab]
        if (key == "tasks" || key == "data") {
            val idx = curIdx()
            if (idx < 0) {
                status("NO DATA", false)
            } else {
                editor(key, idx)
            }
        } else {
            if (mode != 0) {
                mode = 0
                render()
            }
            focusScreen()
        }
    }

    private fun onDelete() {
        commitTyping()
        val idx = curIdx()
        if (idx < 0) {
            status("NO DATA", false)
            return
        }
        val key = keys[tab]
        val item = proj().list(key)[idx]
        confirm("Удалить «" + item.t + "»?") {
            proj().list(key).removeAt(idx)
            sel[tab] = maxOf(0, idx - 1)
            save()
            render()
            status("DELETED // МОЖНО ОТМЕНИТЬ ↩", true)
        }
    }

    private fun pasteClip() {
        val key = keys[tab]
        if (key == "tasks") return
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip
        val txt = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(this).toString() else ""
        if (txt.isEmpty()) {
            status("CLIPBOARD EMPTY", false)
            return
        }
        val inline = key == "notes" || key == "code" || key == "html" || (key == "data" && !encOn)
        if (!inline || (key == "data" && curIdx() < 0)) {
            status("ДЛЯ ВСТАВКИ ВЫКЛЮЧИ ENC", false)
            return
        }
        if (mode != 0) {
            mode = 0
            render()
        }
        val pos = if (screenEt.hasFocus()) screenEt.selectionStart else screenEt.text.length
        screenEt.text.insert(maxOf(pos, 0), txt)
        status("PASTED " + txt.length + " CHARS", true)
    }

    private fun projectsDialog() {
        commitTyping()
        val names = ArrayList<String>()
        val kinds = ArrayList<Int>()
        for (i in projects.indices) {
            names.add(projects[i].name)
            kinds.add(if (i == cur) 1 else 0)
        }
        names.add("＋ Новый проект")
        kinds.add(0)
        names.add("✎ Переименовать текущий")
        kinds.add(0)
        names.add("✕ Удалить текущий")
        kinds.add(2)
        listDialog("ПРОЕКТЫ", names, kinds) { w ->
            val n = projects.size
            if (w < n) {
                cur = w
                mode = 0
                save()
                render()
            } else if (w == n) {
                nameDialog("Новый проект", "") {
                    projects.add(Project(it))
                    cur = projects.size - 1
                    mode = 0
                    save()
                    render()
                }
            } else if (w == n + 1) {
                nameDialog("Переименовать проект", proj().name) {
                    proj().name = it
                    save()
                    render()
                }
            } else {
                if (projects.size > 1) {
                    confirm("Удалить проект «" + proj().name + "» со всем содержимым?") {
                        projects.removeAt(cur)
                        cur = 0
                        mode = 0
                        save()
                        render()
                    }
                } else {
                    toast("Нельзя удалить единственный проект")
                }
            }
        }
    }

    private fun confDialog() {
        val names = listOf(
            "Текст экрана крупнее (A+)",
            "Текст экрана мельче (A−)",
            "Экспорт всех данных в .json",
            "О приложении"
        )
        listDialog("CONF", names, List(names.size) { 0 }) { w ->
            if (w == 0) {
                fs = minOf(fs + 2, 30)
                prefs.edit().putInt("fs", fs).apply()
                render()
            } else if (w == 1) {
                fs = maxOf(fs - 2, 10)
                prefs.edit().putInt("fs", fs).apply()
                render()
            } else if (w == 2) {
                saveFile("dev-notepad-backup.json", "application/json", prefs.getString("db", "{}") ?: "{}")
            } else {
                msgDialog(
                    "Dev-блокнот",
                    "Заметки, код, задачи, данные и HTML по проектам. Всё хранится на телефоне.\n\n" +
                        "Пиши прямо на зелёном экране, сохраняется само.\n\n" +
                        "◀ и ▶ листают записи.\n\n" +
                        "ENC скрывает значения во вкладке ДАННЫЕ, это маскировка, а не шифрование.\n\n" +
                        "↩ и ↪ отменяют и возвращают изменения, пока приложение открыто."
                )
            }
        }
    }

    private fun gitDialog() {
        val names = listOf("build.yml (GitHub Actions)", ".gitignore (Android)", "Шаблон коммита")
        listDialog("GIT: СКОПИРОВАТЬ ШАБЛОН", names, List(names.size) { 0 }) { w ->
            val txt = when (w) {
                0 -> gitWorkflow
                1 -> gitIgnore
                else -> gitCommit
            }
            copy(txt)
            status("GIT COPIED: " + names[w], true)
        }
    }

    private fun debugDialog() {
        val idx = curIdx()
        if (idx < 0) {
            status("NO DATA", false)
            return
        }
        val item = proj().list(keys[tab])[idx]
        val s = item.b
        val sb = StringBuilder()
        sb.append("Запись: ").append(item.t).append("\n")
        sb.append("Строк: ").append(s.split("\n").size).append("\n")
        sb.append("Символов: ").append(s.length).append("\n")
        sb.append("Слов: ").append(s.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size).append("\n\n")
        var jsonMsg = "DEBUG DONE"
        val t = s.trim()
        if (t.startsWith("{") || t.startsWith("[")) {
            jsonMsg = try {
                if (t.startsWith("[")) JSONArray(t) else JSONObject(t)
                "JSON OK"
            } catch (e: Exception) {
                "JSON ERROR"
            }
            sb.append("JSON: ").append(jsonMsg).append("\n")
        }
        sb.append("Скобки { }: ").append(s.count { it == '{' }).append(" / ").append(s.count { it == '}' }).append("\n")
        sb.append("Скобки ( ): ").append(s.count { it == '(' }).append(" / ").append(s.count { it == ')' }).append("\n")
        sb.append("Скобки [ ]: ").append(s.count { it == '[' }).append(" / ").append(s.count { it == ']' }).append("\n")
        val voidTags = setOf("meta", "br", "img", "input", "hr", "link", "area", "base", "col", "source", "wbr")
        val opens = Regex("<([a-zA-Z][a-zA-Z0-9]*)[^>]*>").findAll(s).count { m ->
            m.groupValues[1].lowercase() !in voidTags && !m.value.endsWith("/>")
        }
        val closes = Regex("</[a-zA-Z]").findAll(s).count()
        if (opens > 0 || closes > 0) {
            sb.append("HTML-теги: открыто ").append(opens).append(", закрыто ").append(closes)
            sb.append(if (opens == closes) "  OK" else "  НЕ СХОДИТСЯ").append("\n")
        }
        msgDialog("DEBUG", sb.toString())
        status(jsonMsg, true)
    }

    private fun runCurrent() {
        val idx = curIdx()
        if (idx < 0) {
            status("NO DATA", false)
            return
        }
        val key = keys[tab]
        if (key == "tasks") {
            status("RUN: НЕТ КОДА В ЗАДАЧАХ", false)
            return
        }
        val item = proj().list(key)[idx]
        val html = if (key == "html") {
            item.b
        } else {
            "<html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"></head>" +
                "<body><pre style=\"white-space:pre-wrap;font-family:monospace\">" +
                TextUtils.htmlEncode(item.b) + "</pre></body></html>"
        }
        status("RUN " + item.t, true)
        runHtml(item.t, html)
    }

    private fun saveFile(fn: String, mime: String, text: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            toast("Сохранение в файл работает на Android 10+")
            return
        }
        try {
            val v = ContentValues()
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, fn)
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime)
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)
            if (uri == null) {
                toast("Не удалось сохранить")
                return
            }
            contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
            toast("Сохранено в Загрузки: $fn")
        } catch (e: Exception) {
            toast("Ошибка сохранения")
        }
    }

    private fun saveHtml(name: String, html: String) {
        var fn = name.replace(Regex("[^A-Za-zА-Яа-я0-9._-]"), "_")
        if (fn.isEmpty()) fn = "page"
        if (!fn.endsWith(".html")) fn += ".html"
        saveFile(fn, "text/html", html)
    }

    private fun runHtml(name: String, html: String) {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.background = CamoDrawable()
        col.setPadding(dp(8), dp(8), dp(8), dp(8))
        val wv = WebView(this)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.setBackgroundColor(Color.WHITE)
        wv.webViewClient = WebViewClient()
        wv.webChromeClient = WebChromeClient()
        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        col.addView(wv, lp(MATCH, 0, 1f))
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        val back = mkBtn("◀ НАЗАД", 0, 14f) { closePreview() }
        val file = mkBtn("В ФАЙЛ .html", 0, 14f) { saveHtml(name, html) }
        val bp = lp(0, dp(56), 1f)
        bp.rightMargin = dp(6)
        bar.addView(back, bp)
        bar.addView(file, lp(0, dp(56), 1f))
        col.addView(bar, gap(lp(MATCH, WRAP), 8))
        webView = wv
        previewing = true
        setContentView(col)
    }

    private fun closePreview() {
        webView?.destroy()
        webView = null
        previewing = false
        setContentView(root)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (previewing) {
            closePreview()
        } else if (writing || searching) {
            finishWriting()
        } else {
            super.onBackPressed()
        }
    }

    override fun onPause() {
        super.onPause()
        commitTyping()
    }

    // ---------- окно для задач и данных ----------

    private fun editor(key: String, idx: Int) {
        val items = proj().list(key)
        val isNew = idx < 0
        val item = if (isNew) Item("", "") else items[idx]
        val k = keys.indexOf(key)
        val dialogTitles = listOf("ЗАМЕТКА", "СНИППЕТ КОДА", "ЗАДАЧА / БАГ", "ДАННЫЕ ПРОЕКТА", "HTML-ФАЙЛ")
        val titleHints = listOf(
            "Заголовок",
            "Название (напр. Кнопка с анимацией)",
            "Что сделать / описание бага",
            "Название (напр. Package)",
            "Имя файла (напр. test)"
        )
        val bodyHints = listOf("Текст заметки", "Код", "", "Значение", "HTML-код")

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        val et = mkInput(titleHints[k], item.t, key == "tasks")
        col.addView(et, lp(MATCH, WRAP))
        val eb: EditText? = if (key == "tasks") null else mkInput(bodyHints[k], item.b, true)
        if (eb != null) col.addView(eb, gap(lp(MATCH, WRAP), 8))
        val sv = MaxHeightScrollView(this, (resources.displayMetrics.heightPixels * 0.4f).toInt())
        sv.addView(col)

        val commit: (String?) -> Unit = { bug ->
            val t = et.text.toString().trim()
            val body = eb?.text?.toString() ?: ""
            if (t.isNotEmpty() || body.isNotEmpty()) {
                item.t = if (t.isEmpty()) "Без названия" else t
                item.a = false
                item.b = if (key == "tasks") (bug ?: item.b) else body
                if (isNew) {
                    items.add(item)
                    sel[k] = items.size - 1
                    mode = 0
                }
                save()
                render()
                status("SAVED // " + item.t, true)
            }
        }

        val btns = ArrayList<DBtn>()
        btns.add(DBtn("ОТМЕНА", 0) {})
        if (key == "tasks" && isNew) {
            btns.add(DBtn("ЗАДАЧА", 1) { commit("") })
            btns.add(DBtn("БАГ", 2) { commit("bug") })
        } else {
            btns.add(DBtn("СОХРАНИТЬ", 1) { commit(null) })
        }
        openDialog(dialogTitles[k], sv, btns, true)
    }

    // ---------- сборка интерфейса ----------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sysBar = Color.parseColor("#0E120A")
        window.statusBarColor = sysBar
        window.navigationBarColor = sysBar
        prefs = getSharedPreferences("dev", MODE_PRIVATE)
        encOn = prefs.getBoolean("enc", true)
        fs = prefs.getInt("fs", 15)
        load()

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.background = CamoDrawable()
        root.setPadding(dp(10), dp(6), dp(10), dp(10))
        root.isFocusableInTouchMode = true

        // 1. заголовок
        titleTv = TextView(this)
        titleTv.text = "★  DEV - БЛОКНОТ  ★"
        titleTv.setTextColor(amber)
        titleTv.textSize = 18f
        titleTv.typeface = mono(true)
        titleTv.gravity = Gravity.CENTER
        titleTv.letterSpacing = 0.08f
        titleTv.setPadding(0, dp(2), 0, dp(4))
        root.addView(titleTv, lp(MATCH, WRAP))
        hideViews.add(titleTv)

        // 2. панель проекта
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.background = PanelDrawable(
            den, Color.parseColor("#3A4430"), Color.parseColor("#1E2515"), Color.parseColor("#0C0F08"), true
        )
        bar.setPadding(dp(14), dp(4), dp(14), dp(4))
        projTv = TextView(this)
        projTv.setTextColor(amber)
        projTv.textSize = 24f
        projTv.typeface = mono(true)
        projTv.gravity = Gravity.CENTER
        projTv.setOnClickListener { projectsDialog() }
        bar.addView(projTv, lp(0, MATCH, 1f))
        val stat = LinearLayout(this)
        stat.orientation = LinearLayout.VERTICAL
        stat.setPadding(dp(10), 0, 0, 0)
        saveTv = TextView(this)
        saveTv.text = "● SAVE OK"
        saveTv.setTextColor(Color.parseColor("#6BE07A"))
        itemsTv = TextView(this)
        itemsTv.setTextColor(dim)
        sizeTv = TextView(this)
        sizeTv.setTextColor(dim)
        for (tv in listOf(saveTv, itemsTv, sizeTv)) {
            tv.textSize = 10f
            tv.typeface = mono(true)
            stat.addView(tv, lp(WRAP, WRAP))
        }
        bar.addView(stat, lp(WRAP, WRAP))
        root.addView(bar, gap(lp(MATCH, dp(60)), 4))
        hideViews.add(bar)

        // 3. большой зелёный экран
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = PanelDrawable(
            den, Color.parseColor("#3A4430"), Color.parseColor("#1E2515"), Color.parseColor("#0C0F08"), true
        )
        card.setPadding(dp(14), dp(10), dp(14), dp(8))

        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        headTv = TextView(this)
        headTv.setTextColor(amber)
        headTv.textSize = 24f
        headTv.typeface = mono(true)
        headTv.maxLines = 1
        headTv.ellipsize = TextUtils.TruncateAt.END
        headTv.setOnClickListener { pickDialog() }
        headTv.setOnLongClickListener {
            renameCurrent()
            true
        }
        head.addView(headTv, lp(0, WRAP, 1f))
        infoTv = TextView(this)
        infoTv.setTextColor(dim)
        infoTv.textSize = 11f
        infoTv.typeface = mono(true)
        head.addView(infoTv, lp(WRAP, WRAP))
        card.addView(head, lp(MATCH, WRAP))

        val screenBox = FrameLayout(this)
        screenBox.background = ScreenDrawable(den)
        screenBox.setPadding(dp(14), dp(14), dp(14), dp(14))
        val screenSv = ScrollView(this)
        screenSv.isFillViewport = true
        val holder = FrameLayout(this)

        screenEt = EditText(this)
        screenEt.background = null
        screenEt.setTextColor(Color.parseColor("#DFF5D2"))
        screenEt.setHintTextColor(Color.parseColor("#7FA06F"))
        screenEt.hint = "// Пиши здесь…"
        screenEt.typeface = mono(false)
        screenEt.gravity = Gravity.TOP or Gravity.START
        screenEt.setPadding(dp(4), dp(4), dp(4), dp(4))
        screenEt.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        screenEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!suppress) onTyped(s?.toString() ?: "")
            }
        })
        screenEt.setOnFocusChangeListener { _, has ->
            writing = has
            applyFocusMode()
        }
        holder.addView(screenEt, FrameLayout.LayoutParams(MATCH, MATCH))

        screenTv = TextView(this)
        screenTv.setTextColor(Color.parseColor("#DFF5D2"))
        screenTv.typeface = mono(false)
        screenTv.setPadding(dp(4), dp(4), dp(4), dp(4))
        holder.addView(screenTv, FrameLayout.LayoutParams(MATCH, WRAP))

        screenSv.addView(holder)
        screenBox.addView(screenSv, FrameLayout.LayoutParams(MATCH, MATCH))
        val sbp = lp(MATCH, 0, 1f)
        sbp.topMargin = dp(8)
        sbp.bottomMargin = dp(6)
        card.addView(screenBox, sbp)

        modeRow = LinearLayout(this)
        modeRow.orientation = LinearLayout.HORIZONTAL
        val modeLabels = listOf("[</>]", "[md]", "[json]", "[tab]", "[📋]")
        for (n in modeLabels.indices) {
            val t = TextView(this)
            t.text = modeLabels[n]
            t.typeface = mono(true)
            t.textSize = 15f
            t.gravity = Gravity.CENTER
            t.setPadding(0, dp(8), 0, dp(8))
            t.setOnClickListener {
                if (n == 4) {
                    pasteClip()
                } else {
                    commitTyping()
                    mode = n
                    render()
                }
            }
            modeBtns.add(t)
            modeRow.addView(t, lp(0, WRAP, 1f))
        }
        card.addView(modeRow, lp(MATCH, WRAP))
        root.addView(card, gap(lp(MATCH, 0, 1f), 8))

        // 4. строка статуса
        val st = LinearLayout(this)
        st.orientation = LinearLayout.HORIZONTAL
        st.gravity = Gravity.CENTER_VERTICAL
        st.background = PanelDrawable(
            den, Color.parseColor("#1A2013"), Color.parseColor("#0F130B"), Color.parseColor("#060804"), false
        )
        st.setPadding(dp(14), dp(8), dp(14), dp(8))
        led = View(this)
        statusTv = TextView(this)
        statusTv.setTextColor(Color.parseColor("#C5D8B0"))
        statusTv.textSize = 12f
        statusTv.typeface = mono(false)
        statusTv.isSingleLine = true
        statusTv.ellipsize = TextUtils.TruncateAt.END
        st.addView(led, lp(dp(12), dp(12)).also { it.rightMargin = dp(10) })
        st.addView(statusTv, lp(0, WRAP, 1f))
        root.addView(st, gap(lp(MATCH, WRAP), 8))
        hideViews.add(st)

        // 5. ◀ КОПИР. ПРАВИТЬ УДАЛИТЬ ▶
        val arow = LinearLayout(this)
        arow.orientation = LinearLayout.HORIZONTAL
        val prev = mkBtn("◀", 0, 16f) { step(-1) }
        val next = mkBtn("▶", 0, 16f) { step(1) }
        act1 = mkBtn("КОПИР.", 0, 12f) { onAct1() }
        val act2 = mkBtn("ПРАВИТЬ", 0, 12f) { onEdit() }
        val act3 = mkBtn("УДАЛИТЬ", 2, 12f) { onDelete() }
        arow.addView(prev, lp(0, dp(52), 0.55f).also { it.rightMargin = dp(5) })
        arow.addView(act1, lp(0, dp(52), 1f).also { it.rightMargin = dp(5) })
        arow.addView(act2, lp(0, dp(52), 1f).also { it.rightMargin = dp(5) })
        arow.addView(act3, lp(0, dp(52), 1f).also { it.rightMargin = dp(5) })
        arow.addView(next, lp(0, dp(52), 0.55f))
        root.addView(arow, gap(lp(MATCH, WRAP), 8))
        hideViews.add(arow)

        // 6. вкладки
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        tabsRow = LinearLayout(this)
        tabsRow.orientation = LinearLayout.HORIZONTAL
        hs.addView(tabsRow)
        root.addView(hs, gap(lp(MATCH, WRAP), 8))
        hideViews.add(hs)

        // 7. инструменты
        val tools = LinearLayout(this)
        tools.orientation = LinearLayout.HORIZONTAL
        val toolDefs = listOf("</>\nSNIPS", "🛠\nDEBUG", "▶\nRUN", "🔀\nGIT")
        for (n in toolDefs.indices) {
            val b = mkBtn(toolDefs[n], 0, 11f) {
                if (n == 0) {
                    commitTyping()
                    tab = 1
                    mode = 0
                    render()
                } else if (n == 1) {
                    debugDialog()
                } else if (n == 2) {
                    runCurrent()
                } else {
                    gitDialog()
                }
            }
            val tp = lp(0, dp(54), 1f)
            if (n < 3) tp.rightMargin = dp(6)
            tools.addView(b, tp)
        }
        root.addView(tools, gap(lp(MATCH, WRAP), 8))
        hideViews.add(tools)

        // 8. поиск, CONF, ENC
        val srow = LinearLayout(this)
        srow.orientation = LinearLayout.HORIZONTAL
        srow.gravity = Gravity.CENTER_VERTICAL
        searchEt = EditText(this)
        searchEt.hint = "🔍 SCAN TARGET"
        searchEt.setHintTextColor(dim)
        searchEt.setTextColor(fg)
        searchEt.textSize = 13f
        searchEt.typeface = mono(false)
        searchEt.isSingleLine = true
        searchEt.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        searchEt.background = PanelDrawable(
            den, Color.parseColor("#151A10"), Color.parseColor("#0E120A"), Color.parseColor("#060804"), false
        )
        searchEt.setPadding(dp(14), 0, dp(14), 0)
        searchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = (s?.toString() ?: "").trim().lowercase()
                if (query.isNotEmpty()) {
                    val vis = visible()
                    if (vis.isEmpty()) {
                        status("NO MATCH", false)
                    } else if (!vis.contains(curIdx())) {
                        sel[tab] = vis[0]
                    }
                }
                render()
            }
        })
        searchEt.setOnFocusChangeListener { _, has ->
            searching = has
            applyFocusMode()
        }
        srow.addView(searchEt, lp(0, dp(48), 1f))
        val conf = mkBtn("⚙ CONF", 0, 12f) { confDialog() }
        srow.addView(conf, lp(WRAP, dp(48)).also { it.leftMargin = dp(6) })
        encBtn = mkBtn("", 0, 12f) {
            encOn = !encOn
            prefs.edit().putBoolean("enc", encOn).apply()
            render()
            status(if (encOn) "ENC ON // DATA MASKED" else "ENC OFF // DATA VISIBLE", true)
        }
        srow.addView(encBtn, lp(WRAP, dp(48)).also { it.leftMargin = dp(6) })
        root.addView(srow, gap(lp(MATCH, WRAP), 8))
        writeOnlyViews.add(srow)

        // 9. самый низ: ↩  ＋ ЗАМЕТКА  ↪
        val brow = LinearLayout(this)
        brow.orientation = LinearLayout.HORIZONTAL
        undoBtn = mkBtn("↩", 0, 22f) { undo() }
        redoBtn = mkBtn("↪", 0, 22f) { redo() }
        addBtn = Button(this)
        addBtn.isAllCaps = false
        addBtn.textSize = 18f
        addBtn.typeface = mono(true)
        addBtn.setTextColor(Color.parseColor("#1A1406"))
        addBtn.background = hazardSkin()
        addBtn.stateListAnimator = null
        addBtn.minHeight = 0
        addBtn.minimumHeight = 0
        addBtn.minWidth = 0
        addBtn.minimumWidth = 0
        addBtn.setPadding(0, 0, 0, 0)
        addBtn.setOnClickListener {
            if (writing || searching) finishWriting() else onAdd()
        }
        brow.addView(undoBtn, lp(dp(54), dp(60)).also { it.rightMargin = dp(6) })
        brow.addView(addBtn, lp(0, dp(60), 1f))
        brow.addView(redoBtn, lp(dp(54), dp(60)).also { it.leftMargin = dp(6) })
        root.addView(brow, gap(lp(MATCH, WRAP), 8))

        setContentView(root)
        render()
        status("READY", true)
        root.requestFocus()
    }
}
