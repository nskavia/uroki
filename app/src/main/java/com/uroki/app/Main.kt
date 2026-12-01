package com.uroki.app

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.DialogInterface
import java.time.LocalDate
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

class Main : Activity() {
    private val BG = 0xFF111113.toInt()
    private val CARD = 0xFF1C1C1F.toInt()
    private val TX = 0xFFF2F2F0.toInt()
    private val MUT = 0xFF8E8E93.toInt()
    private val AC = 0xFFE07A5F.toInt()
    private val order = listOf(1, 2, 3, 4, 5, 6, 0)
    private var sel = 1
    private var tab = 0
    private lateinit var rows: MutableList<Row>
    private lateinit var body: FrameLayout
    private lateinit var bar: LinearLayout
    private val sp get() = getSharedPreferences("u", MODE_PRIVATE)

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()
    private fun bg(col: Int, r: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(col)
        g.cornerRadius = dp(r).toFloat()
        return g
    }
    private fun tv(s: String, sz: Float, col: Int = TX, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = s; t.textSize = sz; t.setTextColor(col)
        if (bold) t.typeface = Typeface.DEFAULT_BOLD
        return t
    }
    private fun pad(v: View, l: Int, t: Int, r: Int, b: Int) = v.setPadding(dp(l), dp(t), dp(r), dp(b))
    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(-1, -2).also { it.topMargin = dp(top) }
    private fun btn(s: String, col: Int, fg: Int, click: () -> Unit): TextView {
        val t = tv(s, 15f, fg, true)
        t.gravity = Gravity.CENTER
        pad(t, 16, 15, 16, 15)
        t.background = bg(col, 14)
        t.setOnClickListener { click() }
        return t
    }
    private fun field(hint: String): EditText {
        val e = EditText(this)
        e.hint = hint; e.setHintTextColor(MUT); e.setTextColor(TX); e.textSize = 17f
        e.background = bg(CARD, 14)
        pad(e, 16, 14, 16, 14)
        return e
    }
    private fun EditText.watch(f: (String) -> Unit) {
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { f(s.toString()) }
        })
    }
    private fun page(): Pair<ScrollView, LinearLayout> {
        val sv = ScrollView(this)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        pad(col, 18, 16, 18, 24)
        sv.addView(col)
        return sv to col
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = BG
        window.navigationBarColor = CARD
        rows = Store.load(this)
        val today = LocalDate.now().toString()
        rows.removeAll { it.date.isNotEmpty() && it.date < today }
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(BG)
        root.setPadding(0, dp(28), 0, 0)
        body = FrameLayout(this)
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        bar = LinearLayout(this)
        bar.setBackgroundColor(CARD)
        root.addView(bar)
        setContentView(root)
        show()
    }

    private fun show() {
        body.removeAllViews()
        bar.removeAllViews()
        listOf("Уроки", "Балл", "Ещё").forEachIndexed { i, n ->
            val t = tv(n, 14f, if (i == tab) AC else MUT, true)
            t.gravity = Gravity.CENTER
            pad(t, 0, 16, 0, 16)
            t.setOnClickListener { tab = i; show() }
            bar.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }
        body.addView(if (tab == 0) lessons() else if (tab == 1) calc() else more())
    }

    private fun lessons(): View {
        val (sv, col) = page()
        col.addView(tv("Перемена", 30f, TX, true))
        col.addView(tv("Нажми на урок, чтобы изменить. Удерживай, чтобы добавить замену или отмену.", 13f, MUT))
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        val ch = LinearLayout(this)
        for (d in order) {
            val on = d == sel
            val t = tv(Store.DAYS[d], 15f, if (on) BG else MUT, true)
            pad(t, 18, 10, 18, 10)
            t.background = bg(if (on) AC else CARD, 20)
            t.setOnClickListener { sel = d; show() }
            val l = LinearLayout.LayoutParams(-2, -2)
            l.rightMargin = dp(8)
            ch.addView(t, l)
        }
        hs.addView(ch)
        col.addView(hs, lp(18))
        val subs = Store.loadSub(this)
        val day = rows.filter { it.dow == sel }.sortedBy { Store.m(it.start) }
        if (day.isEmpty()) col.addView(tv("В этот день уроков нет", 15f, MUT), lp(24))
        for (r in day) {
            val card = LinearLayout(this)
            card.gravity = Gravity.CENTER_VERTICAL
            pad(card, 16, 14, 16, 14)
            card.background = bg(CARD, 16)
            val stripe = View(this)
            stripe.background = bg(D.ac(r.name), 2)
            card.addView(stripe, LinearLayout.LayoutParams(dp(4), dp(40)))
            val mid = LinearLayout(this)
            mid.orientation = LinearLayout.VERTICAL
            pad(mid, 14, 0, 0, 0)
            mid.addView(tv((if (r.ev) "◆ " else "") + r.name, 17f, TX, true))
            mid.addView(tv(r.start + " – " + r.end + (if (r.room.isBlank()) "" else "  ·  каб. " + r.room) + (if (r.ev) (if (r.date.isEmpty()) "  ·  каждую неделю" else "  ·  " + r.date.substring(8) + "." + r.date.substring(5, 7)) else ""), 13f, MUT))
            for (sb in subs.filter { Store.m(it.start) == Store.m(r.start) && (if (r.date.isNotEmpty()) it.date == r.date else LocalDate.parse(it.date).dayOfWeek.value % 7 == r.dow) }) {
                mid.addView(tv("↳ " + sb.date.substring(8) + "." + sb.date.substring(5, 7) + (if (sb.kind == "x") "  отмена" else "  → " + sb.name + (if (sb.room.isBlank()) "" else ", каб. " + sb.room)), 13f, AC))
            }
            card.addView(mid, LinearLayout.LayoutParams(0, -2, 1f))
            card.setOnClickListener { edit(r, false) }
            card.setOnLongClickListener { subDialog(r); true }
            col.addView(card, lp(10))
        }
        col.addView(btn("+ Добавить урок", CARD, AC) {
            val last = day.lastOrNull()
            val s = if (last != null) Store.t(Store.m(last.end) + 10) else "8:30"
            edit(Row(sel, s, Store.t(Store.m(s) + 40), "", ""), true)
        }, lp(14))
        col.addView(btn("+ Добавить событие", CARD, TX) {
            val last = day.lastOrNull()
            val s = if (last != null) Store.t(Store.m(last.end) + 30) else "16:00"
            edit(Row(sel, s, Store.t(Store.m(s) + 60), "", "", true, ""), true)
        }, lp(10))
        return sv
    }

    private fun calc(): View {
        val (sv, col) = page()
        col.addView(tv("Средний балл", 30f, TX, true))
        col.addView(tv("Впиши оценки через пробел", 14f, MUT))
        val et = field("5 4 5 3 4")
        et.setText(sp.getString("g", ""))
        col.addView(et, lp(18))
        val out = LinearLayout(this)
        out.orientation = LinearLayout.VERTICAL
        col.addView(out, lp(14))
        fun upd() {
            out.removeAllViews()
            val g = et.text.toString().split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toInt() }.filter { it in 1..5 }
            if (g.isEmpty()) {
                out.addView(tv("Пока нет оценок", 15f, MUT))
                return
            }
            val sum = g.sum().toDouble()
            val cnt = g.size
            val avg = sum / cnt
            val grade = if (avg >= 4.5) 5 else if (avg >= 3.5) 4 else if (avg >= 2.5) 3 else 2
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            pad(card, 20, 18, 20, 18)
            card.background = bg(CARD, 18)
            card.addView(tv("%.2f".format(avg), 44f, TX, true))
            card.addView(tv("Выходит оценка $grade  ·  оценок: $cnt", 15f, AC, true))
            out.addView(card)
            for (t in (grade + 1)..5) {
                val th = t - 0.5
                val parts = ArrayList<String>()
                for (x in (if (t == 5) listOf(5) else listOf(5, t))) {
                    val k = Math.ceil((th * cnt - sum) / (x - th) - 1e-9).toInt()
                    parts.add("${maxOf(k, 1)} × $x")
                }
                out.addView(tv("Чтобы получить $t: " + parts.joinToString("  или  "), 15f, TX), lp(12))
            }
            if (grade == 5) out.addView(tv("Это максимум, держи уровень", 15f, MUT), lp(12))
        }
        et.watch { sp.edit().putString("g", it).apply(); upd() }
        upd()
        return sv
    }

    private fun more(): View {
        val (sv, col) = page()
        col.addView(tv("Ещё", 30f, TX, true))
        col.addView(btn("Экспорт расписания", CARD, TX) { export() }, lp(18))
        col.addView(btn("Импорт расписания", CARD, TX) { import() }, lp(10))
        col.addView(tv("Обратный отсчёт", 18f, TX, true), lp(26))
        for (c in Store.loadCd(this)) {
            val d = Store.days(c.date)
            val card = tv(c.name + "  ·  " + (if (d < 0) "прошло" else if (d == 0) "сегодня" else "$d дн"), 15f, TX)
            pad(card, 16, 14, 16, 14)
            card.background = bg(CARD, 14)
            card.setOnClickListener { editCd(c, false) }
            col.addView(card, lp(8))
        }
        col.addView(btn("+ Добавить отсчёт", CARD, AC) { editCd(Cd("", LocalDate.now().plusDays(7).toString()), true) }, lp(8))
        col.addView(tv("Из скриншота (ИИ)", 18f, TX, true), lp(26))
        col.addView(tv("Подойдёт ключ DeepSeek (platform.deepseek.com) или Anthropic (sk-ant-…). Ключ хранится только на телефоне.", 13f, MUT), lp(4))
        val k = field("sk-...")
        k.setSingleLine()
        k.setText(sp.getString("key", ""))
        k.watch { sp.edit().putString("key", it.trim()).apply() }
        col.addView(k, lp(10))
        col.addView(btn("Выбрать скриншот", AC, BG) {
            if (sp.getString("key", "").isNullOrBlank()) toast("Сначала вставь ключ")
            else startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 7)
        }, lp(10))
        return sv
    }

    private fun export() {
        val txt = Store.export(rows)
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("raspisanie", txt))
        toast("Скопировано в буфер")
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, txt), "Поделиться"))
    }

    private fun import() {
        val e = EditText(this)
        e.hint = "Пн|8:30|9:10|Физика|20"
        e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        e.minLines = 6
        e.gravity = Gravity.TOP
        AlertDialog.Builder(this).setTitle("Вставь расписание").setView(e)
            .setPositiveButton("Загрузить") { _, _ -> apply(Store.parse(e.text.toString())) }
            .setNegativeButton("Отмена", null).show()
    }

    private fun apply(p: List<Row>) {
        if (p.isEmpty()) { toast("Не нашёл ни одного урока"); return }
        AlertDialog.Builder(this).setTitle("Найдено уроков: ${p.size}").setMessage("Проверь, всё ли верно, и заменить текущее расписание?\n\n" + Store.export(p))
            .setPositiveButton("Заменить") { _, _ -> rows.clear(); rows.addAll(p); commit() }
            .setNegativeButton("Отмена", null).show()
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        val u = data?.data
        if (req == 7 && res == RESULT_OK && u != null) ai(u)
    }

    private fun ai(uri: Uri) {
        toast("Анализирую скриншот…")
        val key = sp.getString("key", "") ?: ""
        Thread {
            try {
                val o = BitmapFactory.Options()
                o.inJustDecodeBounds = true
                contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
                var ss = 1
                while (maxOf(o.outWidth, o.outHeight) / ss > 2000) ss *= 2
                val o2 = BitmapFactory.Options()
                o2.inSampleSize = ss
                val bm = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }!!
                val bo = ByteArrayOutputStream()
                bm.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, bo)
                val b64 = Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP)
                val prompt = "Это скриншот школьного расписания. Верни ТОЛЬКО строки формата ДЕНЬ|начало|конец|предмет|кабинет, где ДЕНЬ это Пн, Вт, Ср, Чт, Пт, Сб или Вс, время в 24-часовом виде (8:30). Без пояснений и без markdown. Если кабинета нет, оставь поле пустым. Если времени звонков на скриншоте нет, поставь уроки по 40 минут: первый в 8:30, между уроками по 10 минут."
                val content = JSONArray()
                    .put(JSONObject().put("type", "image").put("source", JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", b64)))
                    .put(JSONObject().put("type", "text").put("text", prompt))
                val ds = !key.startsWith("sk-ant")
                val dsContent = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", prompt))
                    .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$b64")))
                val body = JSONObject().put("model", if (ds) "deepseek-flash" else "claude-sonnet-5-5").put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", if (ds) dsContent else content)))
                val cn = URL(if (ds) "https://api.deepseek.com/chat/completions" else "https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
                cn.requestMethod = "POST"
                cn.doOutput = true
                cn.connectTimeout = 30000
                cn.readTimeout = 90000
                if (ds) cn.setRequestProperty("Authorization", "Bearer $key") else {
                    cn.setRequestProperty("x-api-key", key)
                    cn.setRequestProperty("anthropic-version", "2023-06-01")
                }
                cn.setRequestProperty("content-type", "application/json")
                cn.outputStream.use { it.write(body.toString().toByteArray()) }
                val code = cn.responseCode
                val txt = (if (code in 200..299) cn.inputStream else cn.errorStream).bufferedReader().readText()
                if (code !in 200..299) throw Exception("код $code, проверь ключ и баланс")
                val j = JSONObject(txt)
                val out = if (ds) j.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content") else j.getJSONArray("content").getJSONObject(0).getString("text")
                val p = Store.parse(out)
                runOnUiThread { apply(p) }
            } catch (e: Exception) {
                runOnUiThread { toast("Ошибка: ${e.message}") }
            }
        }.start()
    }

    private fun edit(r: Row, isNew: Boolean) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        pad(box, 24, 8, 24, 0)
        val name = EditText(this)
        name.hint = if (r.ev) "Название события" else "Название урока"; name.setText(r.name); name.setSingleLine()
        val room = EditText(this)
        room.hint = "Кабинет"; room.setText(r.room); room.setSingleLine()
        var s = r.start
        var e = r.end
        var dt = r.date
        val st = Button(this)
        val en = Button(this)
        st.text = "Начало: $s"
        en.text = "Конец: $e"
        val db = Button(this)
        fun lbl() { db.text = if (dt.isEmpty()) "Повтор: каждую неделю" else "Дата: " + dt.substring(8) + "." + dt.substring(5, 7) + "." + dt.substring(0, 4) }
        lbl()
        db.setOnClickListener {
            val d = if (dt.isEmpty()) LocalDate.now() else LocalDate.parse(dt)
            val dlg = DatePickerDialog(this, { _, y, m, dd -> dt = "%04d-%02d-%02d".format(y, m + 1, dd); lbl() }, d.year, d.monthValue - 1, d.dayOfMonth)
            dlg.setButton(DialogInterface.BUTTON_NEUTRAL, "Каждую неделю") { _, _ -> dt = ""; lbl() }
            dlg.show()
        }
        fun pick(cur: String, done: (String) -> Unit) {
            val x = Store.m(cur)
            TimePickerDialog(this, { _, h, mi -> done(Store.t(h * 60 + mi)) }, x / 60, x % 60, true).show()
        }
        st.setOnClickListener { pick(s) { s = it; st.text = "Начало: $s" } }
        en.setOnClickListener { pick(e) { e = it; en.text = "Конец: $e" } }
        box.addView(name); box.addView(room); box.addView(st); box.addView(en)
        if (r.ev) box.addView(db)
        val ab = AlertDialog.Builder(this)
            .setTitle(if (r.ev) (if (isNew) "Новое событие" else "Событие") else (if (isNew) "Новый урок" else "Урок"))
            .setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                if (isNew) rows.add(r)
                r.name = name.text.toString().trim().ifEmpty { "Урок" }
                r.room = room.text.toString().trim()
                r.start = s
                r.date = dt
                if (dt.isNotEmpty()) r.dow = LocalDate.parse(dt).dayOfWeek.value % 7
                sel = r.dow
                r.end = if (Store.m(e) <= Store.m(s)) Store.t(Store.m(s) + 40) else e
                commit()
            }
            .setNegativeButton("Отмена", null)
        if (!isNew) ab.setNeutralButton("Удалить") { _, _ -> rows.remove(r); commit() }
        ab.show()
    }

    private fun editCd(c: Cd, isNew: Boolean) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        pad(box, 24, 8, 24, 0)
        val name = EditText(this)
        name.hint = "Например: Каникулы"; name.setText(c.name); name.setSingleLine()
        var dt = c.date
        val db = Button(this)
        fun lbl() { db.text = "Дата: " + dt.substring(8) + "." + dt.substring(5, 7) + "." + dt.substring(0, 4) }
        lbl()
        db.setOnClickListener {
            val d = LocalDate.parse(dt)
            DatePickerDialog(this, { _, y, m, dd -> dt = "%04d-%02d-%02d".format(y, m + 1, dd); lbl() }, d.year, d.monthValue - 1, d.dayOfMonth).show()
        }
        box.addView(name); box.addView(db)
        val all = Store.loadCd(this)
        val ab = AlertDialog.Builder(this).setTitle("Отсчёт").setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                val nm = name.text.toString().trim().ifEmpty { "Событие" }
                if (isNew) all.add(Cd(nm, dt)) else all.firstOrNull { it.name == c.name && it.date == c.date }?.let { it.name = nm; it.date = dt }
                saveCds(all)
            }.setNegativeButton("Отмена", null)
        if (!isNew) ab.setNeutralButton("Удалить") { _, _ -> all.removeAll { it.name == c.name && it.date == c.date }; saveCds(all) }
        ab.show()
    }

    private fun saveCds(l: List<Cd>) {
        Store.saveCd(this, l)
        sendBroadcast(Intent(this, Widget::class.java).setAction("uroki.TICK"))
        show()
    }

    private fun subDialog(r: Row) {
        var d = if (r.date.isNotEmpty()) LocalDate.parse(r.date) else {
            var x = LocalDate.now()
            while (x.dayOfWeek.value % 7 != r.dow) x = x.plusDays(1)
            x
        }
        val all = Store.loadSub(this)
        fun same(s: Sub) = s.date == d.toString() && Store.m(s.start) == Store.m(r.start)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        pad(box, 24, 8, 24, 0)
        val hint = TextView(this)
        hint.text = "Оставь название пустым, если урок отменён"
        hint.setTextColor(MUT)
        val name = EditText(this)
        name.hint = "Заменить на (предмет)"; name.setSingleLine()
        val room = EditText(this)
        room.hint = "Кабинет"; room.setSingleLine()
        val db = Button(this)
        fun fill() {
            db.text = "Дата: " + "%02d.%02d.%d".format(d.dayOfMonth, d.monthValue, d.year)
            val c0 = all.firstOrNull { same(it) }
            name.setText(c0?.name ?: ""); room.setText(c0?.room ?: "")
        }
        fill()
        db.setOnClickListener {
            DatePickerDialog(this, { _, y, m, dd ->
                val nd = LocalDate.of(y, m + 1, dd)
                if (nd.dayOfWeek.value % 7 != r.dow) toast("Эта дата выпадает на другой день недели") else { d = nd; fill() }
            }, d.year, d.monthValue - 1, d.dayOfMonth).show()
        }
        box.addView(db); box.addView(hint); box.addView(name); box.addView(room)
        AlertDialog.Builder(this).setTitle(r.name).setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                all.removeAll { same(it) }
                val nm = name.text.toString().trim()
                all.add(Sub(d.toString(), r.start, if (nm.isEmpty()) "x" else "r", nm, room.text.toString().trim()))
                saveSubs(all)
            }
            .setNeutralButton("Убрать") { _, _ -> all.removeAll { same(it) }; saveSubs(all) }
            .setNegativeButton("Отмена", null).show()
    }

    private fun saveSubs(l: List<Sub>) {
        Store.saveSub(this, l)
        sendBroadcast(Intent(this, Widget::class.java).setAction("uroki.TICK"))
        show()
    }

    private fun commit() {
        Store.save(this, rows)
        sendBroadcast(Intent(this, Widget::class.java).setAction("uroki.TICK"))
        show()
    }
}
