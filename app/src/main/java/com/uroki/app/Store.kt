package com.uroki.app

import android.content.Context

class Row(var dow: Int, var start: String, var end: String, var name: String, var room: String)

object Store {
    val DAYS = listOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")

    fun m(hm: String): Int {
        val a = hm.split(":")
        return (a[0].trim().toIntOrNull() ?: 0) * 60 + (a.getOrNull(1)?.trim()?.toIntOrNull() ?: 0)
    }

    fun t(x: Int): String {
        val v = ((x % 1440) + 1440) % 1440
        return "${v / 60}:${"%02d".format(v % 60)}"
    }

    private fun cl(s: String) = s.replace("|", "/").replace("\n", " ")

    fun defaults(): MutableList<Row> {
        val out = ArrayList<Row>()
        for ((dow, s) in D.SCH) {
            val times = (if (dow == 6) D.TS else D.TW).split(",")
            for (x in s.split(";")) {
                val p = x.split("|")
                val tt = times[p[0].toInt() - 1].split("-")
                out.add(Row(dow, tt[0], tt[1], p[1], p[2]))
            }
        }
        return out
    }

    fun parse(text: String): MutableList<Row> {
        val out = ArrayList<Row>()
        for (ln in text.lines()) {
            val p = ln.trim().split("|").map { it.trim() }
            if (p.size < 4) continue
            val i = DAYS.indexOfFirst { it.equals(p[0], true) }
            val d = if (i >= 0) i else (p[0].toIntOrNull() ?: -1)
            if (d !in 0..6 || !p[1].contains(":") || !p[2].contains(":")) continue
            out.add(Row(d, p[1], p[2], p[3], p.getOrElse(4) { "" }))
        }
        return out
    }

    fun export(rows: List<Row>): String =
        rows.sortedWith(compareBy({ (it.dow + 6) % 7 }, { m(it.start) }))
            .joinToString("\n") { "${DAYS[it.dow]}|${it.start}|${it.end}|${cl(it.name)}|${cl(it.room)}" }

    fun load(c: Context): MutableList<Row> {
        val raw = c.getSharedPreferences("u", Context.MODE_PRIVATE).getString("sched", null)
        if (raw == null) {
            val d = defaults()
            save(c, d)
            return d
        }
        return parse(raw)
    }

    fun save(c: Context, rows: List<Row>) {
        c.getSharedPreferences("u", Context.MODE_PRIVATE).edit().putString("sched", export(rows)).apply()
    }
}
