package com.tbbg.armynotepad

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class Item(var t: String, var b: String, var f: Boolean = false)

class Project(var name: String) {
    private val s = HashMap<String, MutableList<Item>>()
    fun list(k: String): MutableList<Item> = s.getOrPut(k) { mutableListOf() }
}

class MainActivity : Activity() {

    private val bg = Color.parseColor("#1C2016")
    private val panel = Color.parseColor("#2B3220")
    private val edge = Color.parseColor("#4A5636")
    private val rim = Color.parseColor("#6B7A4C")
    private val fg = Color.parseColor("#D6DCB8")
    private val dim = Color.parseColor("#7C8660")
    private val gold = Color.parseColor("#C9A227")
    private val red = Color.parseColor("#B3392B")
    private val olive = Color.parseColor("#5B7A2E")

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

    private val projects = ArrayList<Project>()
    private var cur = 0
    private var tab = 0
    private var previewing = false
    private var webView: WebView? = null

    private lateinit var prefs: SharedPreferences
    private lateinit var root: LinearLayout
    private lateinit var projBtn: Button
    private lateinit var tabsRow: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var addBtn: Button

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun lp(w: Int, h: Int, wt: Float = 0f) = LinearLayout.LayoutParams(w, h, wt)

    private fun proj() = projects[cur]

    private fun toast(m: String) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    }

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

    private fun mkBtn(label: String, fill: Int, size: Float = 12f, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.textSize = size
        b.setTextColor(fg)
        b.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        b.background = states(fill)
        b.stateListAnimator = null
        b.minHeight = 0
        b.minimumHeight = 0
        b.minWidth = 0
        b.minimumWidth = 0
        b.setPadding(dp(8), dp(10), dp(8), dp(10))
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
        prefs.edit().putString("db", r.toString()).apply()
    }

    private fun load() {
        val str = prefs.getString("db", null)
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
            val p = Project("Мой проект")
            val old = getSharedPreferences("notes", MODE_PRIVATE).getString("t", "") ?: ""
            if (old.isNotBlank()) p.list("notes").add(Item("Старая заметка", old))
            projects.add(p)
        }
        if (cur !in projects.indices) cur = 0
    }

    // ---------- действия ----------

    private fun copy(s: String) {
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("dev", s))
        toast("Скопировано")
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
                    save()
                    render()
                } else if (w == n) {
                    nameDialog("Новый проект", "") {
                        projects.add(Project(it))
                        cur = projects.size - 1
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

    private fun saveHtml(name: String, html: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            toast("Сохранение в файл работает на Android 10+")
            return
        }
        try {
            var fn = name.replace(Regex("[^A-Za-zА-Яа-я0-9._-]"), "_")
            if (fn.isEmpty()) fn = "page"
            if (!fn.endsWith(".html")) fn += ".html"
            val v = ContentValues()
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, fn)
            v.put(MediaStore.MediaColumns.MIME_TYPE, "text/html")
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)
            if (uri == null) {
                toast("Не удалось сохранить")
                return
            }
            contentResolver.openOutputStream(uri)?.use { it.write(html.toByteArray()) }
            toast("Сохранено в Загрузки: $fn")
        } catch (e: Exception) {
            toast("Ошибка сохранения")
        }
    }

    private fun runHtml(html: String) {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setBackgroundColor(bg)
        col.setPadding(dp(8), dp(8), dp(8), dp(8))
        val back = mkBtn("◀ НАЗАД К БЛОКНОТУ", edge, 14f) { closePreview() }
        col.addView(back, lp(MATCH, WRAP))
        val wv = WebView(this)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.setBackgroundColor(Color.WHITE)
        wv.webViewClient = WebViewClient()
        wv.webChromeClient = WebChromeClient()
        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        val p = lp(MATCH, 0, 1f)
        p.topMargin = dp(8)
        col.ad
