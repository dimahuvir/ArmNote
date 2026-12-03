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
        col.addView(wv, p)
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
                if (isNew) items.add(item)
                save()
                render()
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

    // ---------- интерфейс ----------

    private fun card(key: String, i: Int, item: Item): View {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = box(panel, edge)
        c.setPadding(dp(10), dp(10), dp(10), dp(10))

        val done = key == "tasks" && item.f
        val tv = TextView(this)
        var head = item.t
        if (key == "tasks") {
            head = (if (item.f) "☑ " else "☐ ") +
                (if (item.b == "bug") "[БАГ] " else "") + item.t
        }
        tv.text = head
        tv.setTextColor(if (done) dim else gold)
        tv.textSize = 15f
        tv.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        if (done) tv.paintFlags = tv.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        c.addView(tv, lp(MATCH, WRAP))

        if (key != "tasks" && item.b.isNotEmpty()) {
            val bv = TextView(this)
            bv.text = item.b
            bv.setTextColor(fg)
            bv.textSize = 13f
            bv.typeface = Typeface.MONOSPACE
            bv.maxLines = 4
            bv.ellipsize = TextUtils.TruncateAt.END
            bv.setPadding(0, dp(6), 0, 0)
            c.addView(bv, lp(MATCH, WRAP))
        }

        val acts = ArrayList<Button>()
        if (key == "html") {
            acts.add(mkBtn("▶ ЗАПУСК", olive) { runHtml(item.b) })
        }
        if (key == "tasks") {
            acts.add(mkBtn(if (item.f) "ВЕРНУТЬ" else "✓ ГОТОВО", edge) {
                item.f = !item.f
                save()
                render()
            })
        } else {
            acts.add(mkBtn("КОПИР.", edge) { copy(item.b) })
        }
        if (key == "html") {
            acts.add(mkBtn("В ФАЙЛ", edge) { saveHtml(item.t, item.b) })
        }
        acts.add(mkBtn("ПРАВИТЬ", edge) { editor(key, i) })
        acts.add(mkBtn("УДАЛИТЬ", red) {
            confirm("Удалить «${item.t}»?") {
                proj().list(key).removeAt(i)
                save()
                render()
            }
        })

        var n = 0
        while (n < acts.size) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(0, dp(8), 0, 0)
            for (j in n until minOf(n + 3, acts.size)) {
                val p = lp(0, WRAP, 1f)
                p.rightMargin = dp(4)
                row.addView(acts[j], p)
            }
            c.addView(row, lp(MATCH, WRAP))
            n += 3
        }
        return c
    }

    private fun render() {
        projBtn.text = "▼  " + proj().name
        tabsRow.removeAllViews()
        for (n in keys.indices) {
            val sel = n == tab
            val b = mkBtn(tabNames[n], if (sel) gold else edge, 13f) {
                tab = n
                render()
            }
            if (sel) b.setTextColor(bg)
            val p = lp(WRAP, WRAP)
            p.rightMargin = dp(6)
            tabsRow.addView(b, p)
        }
        addBtn.text = addLabels[tab]

        content.removeAllViews()
        val items = proj().list(keys[tab])
        if (items.isEmpty()) {
            val e = TextView(this)
            e.text = "Пусто. Нажми кнопку внизу."
            e.setTextColor(dim)
            e.textSize = 14f
            e.typeface = Typeface.MONOSPACE
            e.gravity = Gravity.CENTER
            e.setPadding(0, dp(40), 0, 0)
            content.addView(e, lp(MATCH, WRAP))
        }
        for (i in items.indices) {
            val p = lp(MATCH, WRAP)
            p.bottomMargin = dp(8)
            content.addView(card(keys[tab], i, items[i]), p)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        prefs = getSharedPreferences("dev", MODE_PRIVATE)
        load()

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)
        root.setPadding(dp(12), dp(8), dp(12), dp(12))

        val title = TextView(this)
        title.text = "★ DEV-БЛОКНОТ ★"
        title.setTextColor(gold)
        title.textSize = 18f
        title.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        title.gravity = Gravity.CENTER
        title.letterSpacing = 0.15f
        title.setPadding(0, dp(4), 0, dp(8))
        root.addView(title, lp(MATCH, WRAP))

        projBtn = mkBtn("", edge, 15f) { projectsDialog() }
        root.addView(projBtn, lp(MATCH, WRAP))

        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        tabsRow = LinearLayout(this)
        tabsRow.orientation = LinearLayout.HORIZONTAL
        hs.addView(tabsRow)
        val hp = lp(MATCH, WRAP)
        hp.topMargin = dp(8)
        root.addView(hs, hp)

        val sv = ScrollView(this)
        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        sv.addView(content)
        val sp = lp(MATCH, 0, 1f)
        sp.topMargin = dp(8)
        root.addView(sv, sp)

        addBtn = mkBtn("", gold, 15f) { editor(keys[tab], -1) }
        addBtn.setTextColor(bg)
        val ap = lp(MATCH, WRAP)
        ap.topMargin = dp(8)
        root.addView(addBtn, ap)

        setContentView(root)
        render()
    }
}
