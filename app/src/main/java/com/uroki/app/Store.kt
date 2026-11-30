package com.uroki.app

import android.content.Context

class Row(var dow: Int, var start: String, var end: String, var name: String, var room: String)

object Store {
    fun m(hm: String): Int {
        val a = hm.split(":")
        return (a[0].toIntOrNull() ?: 0) * 60 + (a.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    fun t(x: Int): String {
        val v = ((x % 1440) + 1440) % 1440
        return "${v / 60}:${"%02d".format(v % 60)}"
    }

    private fun String.clean() = replace("|", "/").replace("\n", " ")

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

    fun load(c: Context): MutableList<Row> {
        val sp = c.getSharedPreferences("u", Context.MODE_PRIVATE)
        val raw = sp.getString("sched", null)
        if (raw == null) {
            val d = defaults()
            save(c, d)
            return d
        }
        val out = ArrayList<Row>()
        for (ln in raw.split("\n")) {
            val p = ln.split("|")
            if (p.size >= 5) out.add(Row(p[0].toIntOrNull() ?: continue, p[1], p[2], p[3], p[4]))
        }
        return out
    }

    fun save(c: Context, rows: List<Row>) {
        val s = rows.joinToString("\n") { "${it.dow}|${it.start}|${it.end}|${it.name.clean()}|${it.room.clean()}" }
        c.getSharedPreferences("u", Context.MODE_PRIVATE).edit().putString("sched", s).apply()
    }
}
