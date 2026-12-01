package com.uroki.app

import android.content.Context

class Row(var dow: Int, var start: String, var end: String, var name: String, var room: String, var ev: Boolean = false, var date: String = "")

class Cd(var name: String, var date: String)

class Sub(var date: String, var start: String, var kind: String, var name: String, var room: String)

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
            out.add(Row(d, p[1], p[2], p[3], p.getOrElse(4) { "" }, p.getOrNull(5) == "1", p.getOrElse(6) { "" }))
        }
        return out
    }

    fun export(rows: List<Row>): String =
        rows.sortedWith(compareBy({ (it.dow + 6) % 7 }, { m(it.start) }))
            .joinToString("\n") { "${DAYS[it.dow]}|${it.start}|${it.end}|${cl(it.name)}|${cl(it.room)}${if (it.ev) "|1|" + it.date else ""}" }

    fun loadCd(c: Context): MutableList<Cd> {
        val raw = c.getSharedPreferences("u", Context.MODE_PRIVATE).getString("cd", "") ?: ""
        val out = ArrayList<Cd>()
        for (ln in raw.lines()) {
            val p = ln.split("|")
            if (p.size >= 2 && p[1].length == 10) out.add(Cd(p[0], p[1]))
        }
        return out
    }

    fun saveCd(c: Context, l: List<Cd>) {
        c.getSharedPreferences("u", Context.MODE_PRIVATE).edit().putString("cd", l.joinToString("\n") { cl(it.name) + "|" + it.date }).apply()
    }

    fun days(date: String): Int = try {
        java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), java.time.LocalDate.parse(date)).toInt()
    } catch (e: Exception) {
        -1
    }

    fun nearestCd(c: Context): Pair<String, Int>? =
        loadCd(c).map { it.name to days(it.date) }.filter { it.second >= 0 }.minByOrNull { it.second }

    fun loadSub(c: Context): MutableList<Sub> {
        val raw = c.getSharedPreferences("u", Context.MODE_PRIVATE).getString("sub", "") ?: ""
        val today = java.time.LocalDate.now().toString()
        val out = ArrayList<Sub>()
        for (ln in raw.lines()) {
            val p = ln.split("|")
            if (p.size >= 5 && p[0].length == 10 && p[0] >= today) out.add(Sub(p[0], p[1], p[2], p[3], p[4]))
        }
        return out
    }

    fun saveSub(c: Context, l: List<Sub>) {
        c.getSharedPreferences("u", Context.MODE_PRIVATE).edit()
            .putString("sub", l.joinToString("\n") { it.date + "|" + it.start + "|" + it.kind + "|" + cl(it.name) + "|" + cl(it.room) }).apply()
    }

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
