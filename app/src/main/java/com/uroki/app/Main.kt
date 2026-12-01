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
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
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
    private var BG = 0
    private var CARD = 0
    private var TX = 0
    private var MUT = 0
    private var AC = 0
    private var ON = 0
    private var curSv: ScrollView? = null
    private var previewImg: ImageView? = null
    private val order = listOf(1, 2, 3, 4, 5, 6, 0)
    private var sel = 1
    private var tab = 0
    private var lastCheck = 0L
    private var updUrl = ""
    private lateinit var banner: LinearLayout
    private lateinit var bannerText: TextView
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
        curSv = sv
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        pad(col, 18, 16, 18, 24)
        sv.addView(col)
        if (Th.keepScroll > 0) {
            val y = Th.keepScroll
            Th.keepScroll = 0
            sv.post { sv.scrollTo(0, y) }
        }
        return sv to col
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    override fun onCreate(b: Bundle?) {
        Th.load(this)
        BG = Th.bg(this); CARD = Th.card(this); TX = Th.tx(this); MUT = Th.mut(this); AC = Th.ac(this); ON = Th.on(AC)
        val lightUi = Th.lum(BG) > 140
        setTheme(if (lightUi) android.R.style.Theme_DeviceDefault_Light_NoActionBar else android.R.style.Theme_DeviceDefault_NoActionBar)
        super.onCreate(b)
        if (b != null) { tab = Th.keepTab; sel = Th.keepSel }
        window.statusBarColor = BG
        window.navigationBarColor = CARD
        if (lightUi) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        rows = Store.load(this)
        val today = LocalDate.now().toString()
        rows.removeAll { it.date.isNotEmpty() && it.date < today }
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(BG)
        root.setPadding(0, dp(28), 0, 0)
        banner = LinearLayout(this)
        banner.gravity = Gravity.CENTER_VERTICAL
        pad(banner, 16, 8, 8, 8)
        banner.background = bg(Th.mix(CARD, AC, 0.18f), 14)
        banner.visibility = View.GONE
        bannerText = tv("", 14f, TX, true)
        banner.addView(bannerText, LinearLayout.LayoutParams(0, -2, 1f))
        banner.addView(btn("Обновить", AC, ON) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updUrl))) })
        val bnl = LinearLayout.LayoutParams(-1, -2)
        bnl.setMargins(dp(14), dp(6), dp(14), dp(4))
        root.addView(banner, bnl)
        body = FrameLayout(this)
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        bar = LinearLayout(this)
        bar.setBackgroundColor(CARD)
        root.addView(bar)
        setContentView(root)
        show()
        if (!sp.getBoolean("tour", false)) tour(0)
    }

    override fun onResume() {
        super.onResume()
        checkUpdate(false)
    }

    private fun show() {
        Th.keepTab = tab
        Th.keepSel = sel
        body.removeAllViews()
        bar.removeAllViews()
        listOf("Уроки", "Балл", "Вид", "Ещё").forEachIndexed { i, n ->
            val t = tv(n, 14f, if (i == tab) AC else MUT, true)
            t.gravity = Gravity.CENTER
            pad(t, 0, 16, 0, 16)
            t.setOnClickListener { tab = i; show() }
            bar.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }
        body.addView(when (tab) { 0 -> lessons(); 1 -> calc(); 2 -> look(); else -> more() })
    }

    private fun lessons(): View {
        val (sv, col) = page()
        col.addView(tv("Перемена", 30f, TX, true))
        col.addView(tv("Нажми на урок, чтобы изменить. Удерживай, чтобы добавить замену или отмену.", 13f, MUT))
        val nowT = System.currentTimeMillis()
        val ls = D.build(this, nowT)
        val cn = ls.firstOrNull { !it.cx && it.s <= nowT && nowT < it.e }
        val nx = ls.firstOrNull { !it.cx && it.s > nowT && it.off == 0 }
        val bl = cn ?: nx
        if (bl != null) {
            val bn = LinearLayout(this)
            bn.orientation = LinearLayout.VERTICAL
            pad(bn, 18, 14, 18, 14)
            bn.background = bg(CARD, 16)
            bn.addView(tv((if (cn != null) "СЕЙЧАС" else "ДАЛЬШЕ") + (if (bl.ev) " · СОБЫТИЕ" else ""), 11f, D.ca(bl), true))
            bn.addView(tv(bl.name, 19f, TX, true))
            bn.addView(tv(if (cn != null) "до " + D.fmt(cn.e) + "  ·  осталось " + D.mins(nowT, cn.e) else "в " + D.fmt(bl.s) + "  ·  через " + D.mins(nowT, bl.s), 13f, MUT))
            col.addView(bn, lp(16))
        }
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        val ch = LinearLayout(this)
        for (d in order) {
            val on = d == sel
            val t = tv(Store.DAYS[d], 15f, if (on) ON else MUT, true)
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
            card.background = bg(if (r.ev) Th.mix(CARD, D.EV, 0.14f) else CARD, 16)
            val stripe = View(this)
            stripe.background = bg(if (r.ev) D.EV else D.ac(r.name), 2)
            card.addView(stripe, LinearLayout.LayoutParams(dp(4), dp(40)))
            val mid = LinearLayout(this)
            mid.orientation = LinearLayout.VERTICAL
            pad(mid, 14, 0, 0, 0)
            if (r.ev) mid.addView(tv("СОБЫТИЕ", 11f, D.EV, true))
            mid.addView(tv(r.name, 17f, if (r.ev) D.EV else TX, true))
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
        col.addView(tv("Версия " + BuildConfig.BUILD, 13f, MUT))
        col.addView(btn("Как пользоваться", CARD, AC) { tour(0) }, lp(18))
        col.addView(btn("Проверить обновления", CARD, TX) { checkUpdate(true) }, lp(10))
        col.addView(btn("Экспорт расписания", CARD, TX) { export() }, lp(10))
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
        col.addView(btn("Выбрать скриншот", AC, ON) {
            if (sp.getString("key", "").isNullOrBlank()) toast("Сначала вставь ключ")
            else startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 7)
        }, lp(10))
        return sv
    }

    private fun refreshWidget() {
        sendBroadcast(Intent(this, Widget::class.java).setAction("uroki.TICK"))
    }

    private fun restart() {
        Th.keepScroll = curSv?.scrollY ?: 0
        refreshWidget()
        recreate()
    }

    private fun widgetChanged() {
        refreshWidget()
        updatePreview()
    }

    private fun setMode(m: Int) {
        val e = sp.edit()
        e.putInt("th", m)
        for (k in listOf("c_bg", "c_card", "c_tx", "c_mut", "c_ac", "w_bg", "w_tx", "w_mut", "w_line", "w_ac")) e.remove(k)
        e.apply()
        restart()
    }

    private fun updatePreview() {
        val iv = previewImg ?: return
        val now = System.currentTimeMillis()
        val nx = D.build(this, now).firstOrNull { !it.cx && it.s > now }
        val t = if (nx != null) nx.s + minOf(15 * 60000L, (nx.e - nx.s) / 2) else now
        iv.setImageBitmap(D.draw(this, resources.displayMetrics.widthPixels - dp(36), dp(150), t))
    }

    private fun pickColor(title: String, start: Int, reset: (() -> Unit)?, done: (Int) -> Unit) {
        var c = start or 0xFF000000.toInt()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        pad(box, 20, 12, 20, 8)
        val pv = View(this)
        val hex = EditText(this)
        hex.setSingleLine()
        hex.filters = arrayOf<android.text.InputFilter>(android.text.InputFilter.LengthFilter(7))
        val bars = Array(3) { SeekBar(this) }
        var lock = false
        fun sync(fromHex: Boolean) {
            lock = true
            pv.background = bg(c, 10)
            for (i in 0..2) bars[i].progress = (c shr (16 - 8 * i)) and 255
            if (!fromHex) hex.setText("#%06X".format(c and 0xFFFFFF))
            lock = false
        }
        box.addView(pv, LinearLayout.LayoutParams(-1, dp(48)))
        val pal = longArrayOf(
            0xFFE07A5F, 0xFFF2994A, 0xFFE9C46A, 0xFF9AB87A, 0xFF81B29A, 0xFF4DD6C1, 0xFF6FB1C9, 0xFF7B9ACF,
            0xFF5B6EE1, 0xFFB5A3D6, 0xFFC08497, 0xFFEF5B8B, 0xFFFFFFFF, 0xFF8E8E93, 0xFF2C2C30, 0xFF000000
        ).map { it.toInt() }
        for (rowI in 0..1) {
            val rw = LinearLayout(this)
            for (k in 0..7) {
                val sc = pal[rowI * 8 + k]
                val sw = View(this)
                sw.background = bg(sc, 6)
                sw.setOnClickListener { c = sc; sync(false) }
                val l = LinearLayout.LayoutParams(0, dp(32), 1f)
                l.setMargins(dp(2), dp(2), dp(2), dp(2))
                rw.addView(sw, l)
            }
            box.addView(rw, lp(if (rowI == 0) 10 else 0))
        }
        box.addView(hex, lp(10))
        val tints = intArrayOf(0xFFE05050.toInt(), 0xFF50C050.toInt(), 0xFF5080E0.toInt())
        for (i in 0..2) {
            val sb = bars[i]
            sb.max = 255
            sb.progressTintList = ColorStateList.valueOf(tints[i])
            sb.thumbTintList = ColorStateList.valueOf(tints[i])
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (lock) return
                    val r = if (i == 0) p else Color.red(c)
                    val g = if (i == 1) p else Color.green(c)
                    val bl = if (i == 2) p else Color.blue(c)
                    c = Color.rgb(r, g, bl)
                    sync(false)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            box.addView(sb, lp(4))
        }
        hex.watch { t ->
            if (lock) return@watch
            val v = t.trim().removePrefix("#")
            val n = if (v.length == 6) v.toLongOrNull(16) else null
            if (n != null) {
                c = (0xFF000000 or n).toInt()
                sync(true)
            }
        }
        sync(false)
        val scv = ScrollView(this)
        scv.addView(box)
        val ab = AlertDialog.Builder(this).setTitle(title).setView(scv)
            .setPositiveButton("Готово") { _, _ -> done(c) }
            .setNegativeButton("Отмена", null)
        if (reset != null) ab.setNeutralButton("Сбросить") { _, _ -> reset() }
        ab.show()
    }

    private fun colorRow(label: String, cur: () -> Int, reset: (() -> Unit)?, put: (Int) -> Unit): View {
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        pad(row, 16, 12, 16, 12)
        row.background = bg(CARD, 14)
        row.addView(tv(label, 15f, TX), LinearLayout.LayoutParams(0, -2, 1f))
        val dot = View(this)
        fun paint() {
            val g = bg(cur(), 8)
            g.setStroke(dp(1), MUT)
            dot.background = g
        }
        paint()
        row.addView(dot, LinearLayout.LayoutParams(dp(28), dp(28)))
        var rs: (() -> Unit)? = null
        if (reset != null) rs = { reset(); paint() }
        row.setOnClickListener { pickColor(label, cur(), rs) { put(it); paint() } }
        return row
    }

    private fun appRow(label: String, key: String, getv: () -> Int): View =
        colorRow(label, getv, { sp.edit().remove(key).apply(); restart() }) { sp.edit().putInt(key, it).apply(); restart() }

    private fun widRow(label: String, key: String, getv: () -> Int): View =
        colorRow(label, getv, { sp.edit().remove(key).apply(); widgetChanged() }) { sp.edit().putInt(key, it).apply(); widgetChanged() }

    private fun subRow(label: String, name: String): View =
        colorRow(label, { if (name == "§ev") D.EV else D.ac(name) }, { Th.setSub(this, name, null); widgetChanged() }) { Th.setSub(this, name, it); widgetChanged() }

    private fun slider(col: LinearLayout, label: String, key: String, min: Int, max: Int, def: Int, unit: String) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        pad(box, 16, 12, 16, 8)
        box.background = bg(CARD, 14)
        val v0 = sp.getInt(key, def).coerceIn(min, max)
        val t = tv("$label: $v0$unit", 15f, TX)
        val sb = SeekBar(this)
        sb.max = max - min
        sb.progress = v0 - min
        sb.progressTintList = ColorStateList.valueOf(AC)
        sb.thumbTintList = ColorStateList.valueOf(AC)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                val v = p + min
                t.text = "$label: $v$unit"
                sp.edit().putInt(key, v).apply()
                updatePreview()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) { refreshWidget() }
        })
        box.addView(t)
        box.addView(sb)
        col.addView(box, lp(8))
    }

    private fun toggle(col: LinearLayout, label: String, key: String) {
        val s = Switch(this)
        s.text = label
        s.textSize = 15f
        s.setTextColor(TX)
        s.isChecked = Th.flag(this, key)
        pad(s, 16, 12, 16, 12)
        s.background = bg(CARD, 14)
        s.setOnCheckedChangeListener { _, v -> sp.edit().putBoolean(key, v).apply(); widgetChanged() }
        col.addView(s, lp(8))
    }

    private fun look(): View {
        val (sv, col) = page()
        col.addView(tv("Вид", 30f, TX, true))
        col.addView(tv("Тема, цвета и виджет", 14f, MUT))

        col.addView(tv("Тема", 18f, TX, true), lp(22))
        val modes = LinearLayout(this)
        val cm = Th.mode(this)
        listOf("Тёмная", "Светлая", "Чёрная", "Авто").forEachIndexed { i, n ->
            val on = i == cm
            val t = tv(n, 14f, if (on) ON else MUT, true)
            t.gravity = Gravity.CENTER
            pad(t, 0, 12, 0, 12)
            t.background = bg(if (on) AC else CARD, 14)
            t.setOnClickListener { setMode(i) }
            val l = LinearLayout.LayoutParams(0, -2, 1f)
            l.rightMargin = dp(if (i < 3) 8 else 0)
            modes.addView(t, l)
        }
        col.addView(modes, lp(10))

        col.addView(tv("Цвета приложения", 18f, TX, true), lp(26))
        col.addView(appRow("Фон", "c_bg") { Th.bg(this) }, lp(10))
        col.addView(appRow("Карточки", "c_card") { Th.card(this) }, lp(8))
        col.addView(appRow("Текст", "c_tx") { Th.tx(this) }, lp(8))
        col.addView(appRow("Второй текст", "c_mut") { Th.mut(this) }, lp(8))
        col.addView(appRow("Акцент (кнопки, выделение)", "c_ac") { Th.ac(this) }, lp(8))

        col.addView(tv("Виджет", 18f, TX, true), lp(26))
        val pv = ImageView(this)
        pv.scaleType = ImageView.ScaleType.FIT_XY
        pv.background = bg(Th.mix(BG, AC, 0.3f), 24)
        previewImg = pv
        col.addView(pv, LinearLayout.LayoutParams(-1, dp(150)).also { it.topMargin = dp(10) })
        col.addView(tv("Так виджет выглядит во время урока", 12f, MUT), lp(6))
        updatePreview()
        col.addView(widRow("Фон виджета", "w_bg") { Th.wbg(this) }, lp(10))
        col.addView(widRow("Текст", "w_tx") { Th.wtx(this) }, lp(8))
        col.addView(widRow("Второй текст", "w_mut") { Th.wmut(this) }, lp(8))
        col.addView(widRow("Рамка", "w_line") { Th.wline(this) }, lp(8))
        col.addView(widRow("Один цвет вместо цветов предметов", "w_ac") { Th.wac(this) ?: AC }, lp(8))
        slider(col, "Прозрачность фона", "w_alpha", 0, 100, 100, "%")
        slider(col, "Скругление углов", "w_rad", 0, 40, 24, "")
        slider(col, "Размер текста", "w_ts", 80, 120, 100, "%")
        toggle(col, "Показывать кабинет", "w_room")
        toggle(col, "Полоса времени урока", "w_bar")
        toggle(col, "Список уроков дня справа", "w_list")
        toggle(col, "Рамка", "w_border")

        col.addView(tv("Цвета предметов", 18f, TX, true), lp(26))
        col.addView(tv("Нажми на предмет, чтобы выбрать цвет", 13f, MUT), lp(4))
        val subjects = rows.filter { !it.ev }.map { it.name.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.sorted()
        for (nm in subjects) col.addView(subRow(nm, nm), lp(8))
        if (rows.any { it.ev }) col.addView(subRow("События", "§ev"), lp(8))

        col.addView(btn("Сбросить цвета и настройки виджета", CARD, TX) {
            val e = sp.edit()
            for (k in listOf("c_bg", "c_card", "c_tx", "c_mut", "c_ac", "w_bg", "w_tx", "w_mut", "w_line", "w_ac", "sc", "w_alpha", "w_rad", "w_ts", "w_room", "w_bar", "w_list", "w_border")) e.remove(k)
            e.apply()
            restart()
        }, lp(22))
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

    private val TOUR = listOf(
        arrayOf("Привет! Это «Перемена»", "Расписание, которое всегда перед глазами. Виджет на рабочем столе показывает, какой сейчас урок и когда он закончится. Покажу, как всё устроено: это займёт минуту.", "СЕЙЧАС", "Физика", "до 9:15  ·  осталось 23 мин", "E07A5F"),
        arrayOf("Добавь виджет на экран", "Удерживай пустое место на рабочем столе, выбери «Виджеты» и найди «Перемена». Растяни виджет до размера 4×2, чтобы справа появилась лента уроков дня. Нажмёшь на виджет, и откроется приложение.", "СЛЕДУЮЩИЙ", "Алгебра", "10:20 – 11:05  ·  каб. 104", "7B9ACF"),
        arrayOf("Расписание на каждый день", "На вкладке «Уроки» выбери день сверху. Нажми на урок, чтобы поменять время, название или кабинет. Кнопка «+ Добавить урок» добавит новый, а в окне урока его можно удалить.", "ВТОРНИК", "История", "9:25 – 10:10  ·  каб. 1", "81B29A"),
        arrayOf("Замены и отмены", "Удерживай палец на уроке: выбери дату и впиши предмет, на который заменили. Оставишь название пустым, и урок отменён. Виджет покажет изменение только в этот день, а обычное расписание останется прежним.", "ЗАМЕНА", "Алгебра → Химия", "05.12  ·  каб. 13", "E07A5F"),
        arrayOf("События и отсчёт", "«+ Добавить событие» нужно для секций и кружков: можно каждую неделю или на одну дату. События бирюзовые. А в «Ещё» есть обратный отсчёт до каникул или контрольной, он виден в виджете.", "СОБЫТИЕ", "Шахматы", "16:00 – 17:00  ·  каждую неделю", "4DD6C1"),
        arrayOf("Оценки и перенос", "На вкладке «Балл» впиши оценки через пробел: увидишь средний балл и сколько нужно получить, чтобы выйти на следующую оценку. В «Ещё» расписание можно экспортировать и импортировать текстом, например на другой телефон.", "СРЕДНИЙ БАЛЛ", "4.38", "Выходит оценка 4", "E9C46A"),
        arrayOf("Тема и цвета", "На вкладке «Вид» можно выбрать тему, покрасить приложение и виджет в любые цвета, настроить прозрачность, скругление и размер текста, а ещё выбрать свой цвет для каждого предмета.", "ВИД", "Светлая тема", "Любой цвет на твой вкус", "B5A3D6")
    )
    private var tourDlg: android.app.Dialog? = null

    private fun endTour() {
        tourDlg?.dismiss()
        tourDlg = null
        sp.edit().putBoolean("tour", true).apply()
    }

    private fun tour(i: Int) {
        val dlg = tourDlg ?: android.app.Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar).also {
            tourDlg = it
            it.window?.setBackgroundDrawable(ColorDrawable(BG))
            it.window?.statusBarColor = BG
            it.window?.navigationBarColor = BG
            it.setOnCancelListener { endTour() }
        }
        val p = TOUR[i]
        val last = TOUR.size - 1
        val c = Color.parseColor("#" + p[5])
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(BG)
        pad(root, 24, 48, 24, 24)
        val skip = tv(if (i < last) "Пропустить" else " ", 14f, MUT)
        skip.gravity = Gravity.END
        skip.setOnClickListener { endTour() }
        root.addView(skip, lp())
        root.addView(View(this), LinearLayout.LayoutParams(-1, 0, 1f))
        val card = LinearLayout(this)
        card.gravity = Gravity.CENTER_VERTICAL
        pad(card, 20, 18, 20, 18)
        card.background = bg(CARD, 18)
        val st = View(this)
        st.background = bg(c, 2)
        card.addView(st, LinearLayout.LayoutParams(dp(4), dp(64)))
        val mid = LinearLayout(this)
        mid.orientation = LinearLayout.VERTICAL
        pad(mid, 16, 0, 0, 0)
        mid.addView(tv(p[2], 11f, c, true))
        mid.addView(tv(p[3], 22f, TX, true))
        mid.addView(tv(p[4], 13f, MUT))
        card.addView(mid, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(card, lp())
        root.addView(tv(p[0], 28f, TX, true), lp(36))
        val body = tv(p[1], 16f, MUT)
        body.setLineSpacing(0f, 1.25f)
        root.addView(body, lp(12))
        root.addView(View(this), LinearLayout.LayoutParams(-1, 0, 1.2f))
        val dots = LinearLayout(this)
        dots.gravity = Gravity.CENTER
        for (k in TOUR.indices) {
            val dv = View(this)
            dv.background = bg(if (k == i) AC else CARD, 4)
            val dl = LinearLayout.LayoutParams(dp(if (k == i) 22 else 8), dp(8))
            dl.setMargins(dp(4), 0, dp(4), 0)
            dots.addView(dv, dl)
        }
        root.addView(dots, lp())
        root.addView(btn(if (i < last) "Дальше" else "Понятно, начинаем", AC, ON) { if (i < last) tour(i + 1) else endTour() }, lp(20))
        dlg.setContentView(root)
        dlg.show()
    }

    private fun checkUpdate(manual: Boolean) {
        val now = System.currentTimeMillis()
        if (!manual && now - lastCheck < 600000) return
        lastCheck = now
        Thread {
            var msg = ""
            var n = 0
            var url = ""
            try {
                val cn = URL("https://api.github.com/repos/nskavia/uroki/releases/latest").openConnection() as HttpURLConnection
                cn.connectTimeout = 10000
                cn.readTimeout = 10000
                cn.setRequestProperty("Accept", "application/vnd.github+json")
                if (cn.responseCode == 200) {
                    val j = JSONObject(cn.inputStream.bufferedReader().readText())
                    n = j.getString("tag_name").filter { it.isDigit() }.toIntOrNull() ?: 0
                    url = j.getString("html_url")
                } else {
                    msg = "Не удалось проверить: код " + cn.responseCode + ". Репозиторий должен быть публичным."
                }
            } catch (e: Exception) {
                msg = "Не удалось проверить обновление, нужен интернет"
            }
            runOnUiThread {
                if (n > BuildConfig.BUILD) {
                    updUrl = url
                    bannerText.text = "Доступна новая версия " + n + "\nУ тебя сейчас " + BuildConfig.BUILD
                    banner.visibility = View.VISIBLE
                } else {
                    banner.visibility = View.GONE
                    if (manual) toast(if (msg.isNotEmpty()) msg else "У тебя последняя версия")
                }
            }
        }.start()
    }

    private fun commit() {
        Store.save(this, rows)
        sendBroadcast(Intent(this, Widget::class.java).setAction("uroki.TICK"))
        show()
    }
}
