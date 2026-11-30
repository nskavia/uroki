package com.uroki.app

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.*

class Main : Activity() {
    private val days = listOf(1 to "Пн", 2 to "Вт", 3 to "Ср", 4 to "Чт", 5 to "Пт", 6 to "Сб", 0 to "Вс")
    private var sel = 1
    private lateinit var rows: MutableList<Row>
    private lateinit var list: LinearLayout
    private lateinit var tabs: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        rows = Store.load(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(24, 64, 24, 24)
        val title = TextView(this)
        title.text = "Расписание"
        title.textSize = 24f
        root.addView(title)
        val hs = HorizontalScrollView(this)
        tabs = LinearLayout(this)
        hs.addView(tabs)
        root.addView(hs)
        val sv = ScrollView(this)
        list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        sv.addView(list)
        root.addView(sv, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        render()
    }

    private fun render() {
        tabs.removeAllViews()
        for ((d, n) in days) {
            val bt = Button(this)
            bt.text = n
            bt.isEnabled = d != sel
            bt.setOnClickListener { sel = d; render() }
            tabs.addView(bt)
        }
        list.removeAllViews()
        val day = rows.filter { it.dow == sel }.sortedBy { Store.m(it.start) }
        if (day.isEmpty()) {
            val t = TextView(this)
            t.text = "В этот день уроков нет"
            t.setPadding(0, 32, 0, 32)
            list.addView(t)
        }
        day.forEachIndexed { i, r ->
            val t = TextView(this)
            t.text = "${i + 1}. ${r.start}–${r.end}  ${r.name}" + (if (r.room.isBlank()) "" else "  (каб. ${r.room})")
            t.textSize = 17f
            t.setPadding(24, 28, 24, 28)
            t.setBackgroundColor(Color.parseColor("#EEEEEE"))
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.setMargins(0, 8, 0, 8)
            t.setOnClickListener { edit(r, false) }
            list.addView(t, lp)
        }
        val add = Button(this)
        add.text = "+ Добавить урок"
        add.setOnClickListener {
            val last = day.lastOrNull()
            val s = if (last != null) Store.t(Store.m(last.end) + 10) else "8:30"
            edit(Row(sel, s, Store.t(Store.m(s) + 40), "", ""), true)
        }
        list.addView(add)
    }

    private fun edit(r: Row, isNew: Boolean) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(48, 16, 48, 0)
        val name = EditText(this)
        name.hint = "Название урока"
        name.setText(r.name)
        name.setSingleLine()
        val room = EditText(this)
        room.hint = "Кабинет"
        room.setText(r.room)
        room.setSingleLine()
        var s = r.start
        var e = r.end
        val st = Button(this)
        val en = Button(this)
        st.text = "Начало: $s"
        en.text = "Конец: $e"
        fun pick(cur: String, done: (String) -> Unit) {
            val x = Store.m(cur)
            TimePickerDialog(this, { _, h, mi -> done(Store.t(h * 60 + mi)) }, x / 60, x % 60, true).show()
        }
        st.setOnClickListener { pick(s) { s = it; st.text = "Начало: $s" } }
        en.setOnClickListener { pick(e) { e = it; en.text = "Конец: $e" } }
        box.addView(name)
        box.addView(room)
        box.addView(st)
        box.addView(en)
        val ab = AlertDialog.Builder(this)
            .setTitle(if (isNew) "Новый урок" else "Урок")
            .setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                if (isNew) rows.add(r)
                r.name = name.text.toString().trim().ifEmpty { "Урок" }
                r.room = room.text.toString().trim()
                r.start = s
                r.end = if (Store.m(e) <= Store.m(s)) Store.t(Store.m(s) + 40) else e
                commit()
            }
            .setNegativeButton("Отмена", null)
        if (!isNew) ab.setNeutralButton("Удалить") { _, _ -> rows.remove(r); commit() }
        ab.show()
    }

    private fun commit() {
        Store.save(this, rows)
        sendBroadcast(Intent(this, Widget::class.java).setAction("uroki.TICK"))
        render()
    }
}
