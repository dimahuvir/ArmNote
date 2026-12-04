package com.tbbg.armynotepad

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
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
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.Html
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowManager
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

class Item(var t: String, var b: String, var f: Boolean = false)

class Project(var name: String) {
    private val s = HashMap<String, MutableList<Item>>()
    fun list(k: String): MutableList<Item> = s.getOrPut(k) { mutableListOf() }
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
        val band = 38f * d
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
        "＋ ЗАМЕТКУ", "＋ СНИППЕТ", "＋ ЗАДАЧУ / БАГ", "＋ ДАННЫЕ", "＋ HTML-ФАЙЛ"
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
    private lateinit var projTv: TextView
    private lateinit var saveTv: TextView
    private lateinit var itemsTv: TextView
    private lateinit var sizeTv: TextView
    private lateinit var tabsRow: LinearLayout
    private lateinit var searchEt: EditText
    private lateinit var encBtn: Button
    private lateinit var headTv: TextView
    private lateinit var infoTv: TextView
    private lateinit var screenSv: ScrollView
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
        b.setPadding(dp(8), dp(4), dp(8), dp(4))
        b.setOnClickListener { onClick() }
        return b
    }

    // ---------- хранение ----------

    private fun save() {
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
                    ia.put(io)
                }
                so.put(k, ia)
            }
            o.put("s", so)
            arr.put(o)
        }
        val r = JSONObject()
        r.put("cur", cur)
        r.put("projects", arr)
        val out = r.toString()
        dbSize = out.length
        prefs.edit().putString("db", out).apply()
        saveTv.text = "● SAVED " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    private fun load() {
        val str = prefs.getString("db", null)
        dbSize = str?.length ?: 0
        if (str != null) {
            try {
                val r = JSONObject(str)
                cur = r.optInt("cur", 0)
                val arr = r.getJSONArray("projects")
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
                                    Item(io.optString("t"), io.optString("b"), io.optBoolean("f"))
                                )
                            }
                        }
                    }
                    projects.add(p)
                }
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
        val vis = visible()
        if (vis.isEmpty()) return -1
        if (!vis.contains(sel[tab])) sel[tab] = vis[0]
        return sel[tab]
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
        for (i in vis) {
            val mark = if (key == "tasks") (if (items[i].f) "☑ " else "☐ ") else ""
            names.add(mark + items[i].t)
        }
        AlertDialog.Builder(this)
            .setTitle(tabNames[tab])
            .setItems(names.toTypedArray()) { _, w ->
                sel[tab] = vis[w]
                mode = 0
                render()
            }
            .show()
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

        tabsRow.removeAllViews()
        for (n in keys.indices) {
            val b = mkBtn(tabNames[n], if (n == tab) 1 else 0, 13f) {
                tab = n
                mode = 0
                render()
            }
            val bp = lp(WRAP, dp(44))
            bp.rightMargin = dp(6)
            tabsRow.addView(b, bp)
        }
        addBtn.text = addLabels[tab]

        val items = p.list(key)
        val vis = visible()
        val idx = curIdx()
        if (idx < 0) {
            headTv.text = tabNames[tab]
            infoTv.text = if (query.isEmpty()) "EMPTY" else "NO MATCH"
            screenTv.text = "// ПУСТО\n// Нажми кнопку внизу"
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
            headTv.text = item.t + "  ▼"
            infoTv.text = "L:" + item.b.split("\n").size + "  C:" + item.b.length
            screenTv.text = renderBody(key, item)
            act1.text = "КОПИР."
        }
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

    private fun onEdit() {
        val idx = curIdx()
        if (idx < 0) {
            status("NO DATA", false)
        } else {
            editor(keys[tab], idx)
        }
    }

    private fun onDelete() {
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
            status("DELETED", true)
        }
    }

    private fun pasteClip() {
        val idx = curIdx()
        if (idx < 0) {
            status("NO DATA", false)
            return
        }
        val key = keys[tab]
        if (key == "tasks") return
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip
        val txt = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(this).toString() else ""
        if (txt.isEmpty()) {
            status("CLIPBOARD EMPTY", false)
            return
        }
        val item = proj().list(key)[idx]
        item.b = if (item.b.isEmpty()) txt else item.b + "\n" + txt
        save()
        render()
        status("PASTED " + txt.length + " CHARS", true)
    }

    private fun confirm(msg: String, onYes: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(msg)
            .setPositiveButton("ДА") { _, _ -> onYes() }
            .setNegativeButton("НЕТ", null)
            .show()
    }

    private fun nameDialog(title: String, initial: String, onOk: (String) -> Unit) {
        val wrap = LinearLayout(this)
        wrap.setPadding(dp(16), dp(8), dp(16), 0)
        val et = EditText(this)
        et.setText(initial)
        et.isSingleLine = true
        wrap.addView(et, lp(MATCH, WRAP))
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(wrap)
            .setPositiveButton("ОК") { _, _ ->
                val s = et.text.toString().trim()
                if (s.isNotEmpty()) onOk(s)
            }
            .setNegativeButton("ОТМЕНА", null)
            .show()
    }

    private fun projectsDialog() {
        val names = ArrayList<String>()
        for (p in projects) names.add(p.name)
        names.add("＋ Новый проект")
        names.add("✎ Переименовать текущий")
        names.add("✕ Удалить текущий")
        AlertDialog.Builder(this)
            .setTitle("Проекты")
            .setItems(names.toTypedArray()) { _, w ->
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
                    nameDialog("Переименовать", proj().name) {
                        proj().name = it
                        save()
                        render()
                    }
                } else {
                    if (projects.size > 1) {
                        confirm("Удалить проект «${proj().name}» со всем содержимым?") {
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
            .show()
    }

    private fun confDialog() {
        val names = arrayOf(
            "Текст экрана крупнее (A+)",
            "Текст экрана мельче (A−)",
            "Экспорт всех данных в .json",
            "О приложении"
        )
        AlertDialog.Builder(this)
            .setTitle("CONF")
            .setItems(names) { _, w ->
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
                    AlertDialog.Builder(this)
                        .setTitle("Dev-блокнот")
                        .setMessage("Заметки, код, задачи, данные и HTML по проектам. Всё хранится на телефоне.\n\nENC скрывает значения во вкладке ДАННЫЕ, это маскировка, а не шифрование.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
            .show()
    }

    private fun gitDialog() {
        val names = arrayOf("build.yml (GitHub Actions)", ".gitignore (Android)", "Шаблон коммита")
        AlertDialog.Builder(this)
            .setTitle("GIT: скопировать шаблон")
            .setItems(names) { _, w ->
                val txt = when (w) {
                    0 -> gitWorkflow
                    1 -> gitIgnore
                    else -> gitCommit
                }
                copy(txt)
                status("GIT COPIED: " + names[w], true)
            }
            .show()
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
        AlertDialog.Builder(this)
            .setTitle("DEBUG")
            .setMessage(sb.toString())
            .setPositiveButton("OK", null)
            .show()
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
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        val back = mkBtn("◀ НАЗАД", 0, 14f) { closePreview() }
        val file = mkBtn("В ФАЙЛ .html", 0, 14f) { saveHtml(name, html) }
        val bp = lp(0, dp(46), 1f)
        bp.rightMargin = dp(6)
        bar.addView(back, bp)
        bar.addView(file, lp(0, dp(46), 1f))
        col.addView(bar, lp(MATCH, WRAP))
        val wv = WebView(this)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.setBackgroundColor(Color.WHITE)
        wv.webViewClient = WebViewClient()
        wv.webChromeClient = WebChromeClient()
        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        col.addView(wv, gap(lp(MATCH, 0, 1f), 8))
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
        if (previewing) closePreview() else super.onBackPressed()
    }

    // ---------- редактор ----------

    private fun editor(key: String, idx: Int) {
        val items = proj().list(key)
        val isNew = idx < 0
        val item = if (isNew) Item("", if (key == "html") template else "") else items[idx]
        val k = keys.indexOf(key)
        val dialogTitles = listOf("Заметка", "Сниппет кода", "Задача / баг", "Данные проекта", "HTML-файл")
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
        col.setPadding(dp(16), dp(8), dp(16), 0)

        val et = EditText(this)
        et.setText(item.t)
        et.hint = titleHints[k]
        if (key == "tasks") {
            et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        } else {
            et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        col.addView(et, lp(MATCH, WRAP))

        val eb = EditText(this)
        eb.setText(item.b)
        eb.hint = bodyHints[k]
        eb.typeface = Typeface.MONOSPACE
        eb.textSize = 14f
        eb.minLines = 8
        eb.gravity = Gravity.TOP or Gravity.START
        if (key == "notes") {
            eb.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        } else {
            eb.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        if (key == "tasks") eb.visibility = View.GONE
        col.addView(eb, lp(MATCH, WRAP))

        val sv = ScrollView(this)
        sv.addView(col)

        val commit: (String?) -> Unit = { bug ->
            val t = et.text.toString().trim()
            val body = eb.text.toString()
            if (t.isNotEmpty() || body.isNotEmpty()) {
                item.t = if (t.isEmpty()) "Без названия" else t
                item.b = if (key == "tasks") (bug ?: item.b) else body
                if (isNew) {
                    items.add(item)
                    sel[k] = items.size - 1
                    mode = 0
                    if (query.isNotEmpty()) searchEt.setText("")
                }
                save()
                render()
                status("SAVED // " + item.t, true)
            }
        }

        val dlg = AlertDialog.Builder(this)
            .setTitle(dialogTitles[k])
            .setView(sv)
        if (key == "tasks" && isNew) {
            dlg.setPositiveButton("ЗАДАЧА") { _, _ -> commit("") }
            dlg.setNeutralButton("БАГ") { _, _ -> commit("bug") }
        } else {
            dlg.setPositiveButton("СОХРАНИТЬ") { _, _ -> commit(null) }
        }
        dlg.setNegativeButton("ОТМЕНА", null)
        val d = dlg.create()
        d.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        d.show()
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

        // заголовок
        val title = TextView(this)
        title.text = "★  DEV - БЛОКНОТ  ★"
        title.setTextColor(amber)
        title.textSize = 20f
        title.typeface = mono(true)
        title.gravity = Gravity.CENTER
        title.letterSpacing = 0.1f
        title.setPadding(0, dp(2), 0, dp(4))
        root.addView(title, lp(MATCH, WRAP))

        // панель проекта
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

        // вкладки
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        tabsRow = LinearLayout(this)
        tabsRow.orientation = LinearLayout.HORIZONTAL
        hs.addView(tabsRow)
        root.addView(hs, gap(lp(MATCH, WRAP), 8))

        // инструменты
        val tools = LinearLayout(this)
        tools.orientation = LinearLayout.HORIZONTAL
        val toolDefs = listOf("</>\nSNIPS", "🛠\nDEBUG", "▶\nRUN", "🔀\nGIT")
        for (n in toolDefs.indices) {
            val b = mkBtn(toolDefs[n], 0, 11f) {
                if (n == 0) {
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
            val tp = lp(0, dp(52), 1f)
            if (n < 3) tp.rightMargin = dp(6)
            tools.addView(b, tp)
        }
        root.addView(tools, gap(lp(MATCH, WRAP), 8))

        // поиск, CONF, ENC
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
                render()
            }
        })
        srow.addView(searchEt, lp(0, dp(44), 1f))
        val conf = mkBtn("⚙ CONF", 0, 12f) { confDialog() }
        srow.addView(conf, lp(WRAP, dp(44)).also { it.leftMargin = dp(6) })
        encBtn = mkBtn("", 0, 12f) {
            encOn = !encOn
            prefs.edit().putBoolean("enc", encOn).apply()
            render()
            status(if (encOn) "ENC ON // DATA MASKED" else "ENC OFF // DATA VISIBLE", true)
        }
        srow.addView(encBtn, lp(WRAP, dp(44)).also { it.leftMargin = dp(6) })
        root.addView(srow, gap(lp(MATCH, WRAP), 8))

        // большой экран записи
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
        screenSv = ScrollView(this)
        screenTv = TextView(this)
        screenTv.setTextColor(Color.parseColor("#DFF5D2"))
        screenTv.typeface = mono(false)
        screenTv.setPadding(dp(4), dp(4), dp(4), dp(4))
        screenSv.addView(screenTv)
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
                    mode = n
                    render()
                }
            }
            modeBtns.add(t)
            modeRow.addView(t, lp(0, WRAP, 1f))
        }
        card.addView(modeRow, lp(MATCH, WRAP))
        root.addView(card, gap(lp(MATCH, 0, 1f), 8))

        // строка статуса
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

        // КОПИР. / ПРАВИТЬ / УДАЛИТЬ
        val arow = LinearLayout(this)
        arow.orientation = LinearLayout.HORIZONTAL
        act1 = mkBtn("КОПИР.", 0, 14f) { onAct1() }
        val act2 = mkBtn("ПРАВИТЬ", 0, 14f) { onEdit() }
        val act3 = mkBtn("УДАЛИТЬ", 2, 14f) { onDelete() }
        arow.addView(act1, lp(0, dp(48), 1f).also { it.rightMargin = dp(6) })
        arow.addView(act2, lp(0, dp(48), 1f).also { it.rightMargin = dp(6) })
        arow.addView(act3, lp(0, dp(48), 1f))
        root.addView(arow, gap(lp(MATCH, WRAP), 8))

        // кнопка добавления
        addBtn = Button(this)
        addBtn.isAllCaps = false
        addBtn.textSize = 22f
        addBtn.typeface = mono(true)
        addBtn.setTextColor(Color.parseColor("#1A1406"))
        addBtn.background = hazardSkin()
        addBtn.stateListAnimator = null
        addBtn.minHeight = 0
        addBtn.minimumHeight = 0
        addBtn.setOnClickListener { editor(keys[tab], -1) }
        root.addView(addBtn, gap(lp(MATCH, dp(58)), 8))

        setContentView(root)
        render()
        status("READY", true)
        root.requestFocus()
    }
}
