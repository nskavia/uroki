package com.uroki.app

import android.content.Context
import android.graphics.*
import java.util.Calendar

class Ls(val name: String, val room: String, val dow: Int, val off: Int, val s: Long, val e: Long)

object D {
    const val TW = "8:30-9:10,9:20-10:00,10:20-11:00,11:20-12:00,12:15-12:55,13:05-13:45,14:00-14:40,14:55-15:35,15:50-16:30"
    const val TS = "8:30-9:10,9:20-10:00,10:10-10:50,11:10-11:50,12:00-12:40,12:50-13:30,13:40-14:20"

    // день недели (1=пн ... 6=сб) -> "номер|предмет|кабинет;..."
    val SCH = mapOf(
        1 to "1|Разговор о важном|20;2|Физика|20;3|История|55;4|География|59;5|Вероятность и статистика|54;6|Алгебра|3;7|Английский язык|46, 58, 18",
        2 to "1|История|55;2|Алгебра|3;3|ИЗО|30;4|Английский язык|46, 58, 18;5|Русский язык|1;6|Алгебра|3",
        3 to "1|Русский язык|1;2|География|59;3|Музыка|6;4|Информатика|42, 52;5|Литература|1;6|Биология|15",
        4 to "1|Мои горизонты|30;2|Геометрия|3;3|Физкультура|спортзал №1;4|Русский язык|1;5|Русский язык|1;6|Английский язык|46, 58, 18;7|Физика|20",
        5 to "1|Труд (технология)|столярная, швейная;2|Труд (технология)|столярная, швейная;3|Геометрия|3;4|Английский язык|46, 58, 18;5|Английский язык|46, 58, 18;6|Литература|1",
        6 to "3|История|55;4|Физкультура|спортзал №1;5|Проектная деятельность|15"
    )

    // предмет|эмодзи|цвет1|цвет2|короткое название
    val TH = """Разговор о важном|💬|#0575E6|#021B79|Разговор
Физика|⚛️|#4776E6|#8E54E9|Физика
История|🏛️|#B7791F|#6B3E0A|История
География|🌍|#11998E|#0B5D6B|География
Вероятность и статистика|🎲|#7F00FF|#E100FF|Вероятность
Алгебра|➗|#F12711|#B3123C|Алгебра
Геометрия|📐|#EE0979|#FF6A00|Геометрия
Английский язык|🇬🇧|#1D2671|#C33764|Английский
Русский язык|✍️|#2193B0|#1B4F8F|Русский
Литература|📖|#614385|#516395|Литература
Биология|🧬|#2E8B2E|#0F5C3A|Биология
Информатика|💻|#141E30|#35577D|Информатика
Музыка|🎵|#DA22FF|#6A11CB|Музыка
ИЗО|🎨|#FF7E5F|#E0356B|ИЗО
Физкультура|⚽|#00B09B|#2E8B2E|Физкультура
Труд (технология)|🛠️|#485563|#232B33|Труд
Мои горизонты|🧭|#F2994A|#C0392B|Горизонты
Проектная деятельность|🚀|#3A7BD5|#1E3C9C|Проект""".lines().associate { val p = it.split("|"); p[0].lowercase() to p.drop(1) }

    val DN = listOf("воскресенье", "понедельник", "вторник", "среду", "четверг", "пятницу", "субботу")

    fun theme(n: String): List<String> {
        TH[n.trim().lowercase()]?.let { return it }
        val h = Math.abs(n.trim().lowercase().hashCode()) % 360
        fun hex(hh: Int, sat: Float, v: Float) = String.format("#%06X", 0xFFFFFF and Color.HSVToColor(floatArrayOf((hh % 360).toFloat(), sat, v)))
        return listOf("📚", hex(h, 0.7f, 0.85f), hex(h + 35, 0.85f, 0.5f), "")
    }
    fun short(n: String): String = theme(n)[3].ifEmpty { n }

    fun at(c: Calendar, hm: String): Long {
        val x = c.clone() as Calendar
        val a = hm.split(":")
        x.set(Calendar.HOUR_OF_DAY, a[0].toInt()); x.set(Calendar.MINUTE, a[1].toInt())
        x.set(Calendar.SECOND, 0); x.set(Calendar.MILLISECOND, 0)
        return x.timeInMillis
    }

    fun fmt(t: Long): String {
        val c = Calendar.getInstance(); c.timeInMillis = t
        return "${c.get(Calendar.HOUR_OF_DAY)}:${"%02d".format(c.get(Calendar.MINUTE))}"
    }

    fun mins(a: Long, b: Long): String {
        val m = maxOf(1, Math.ceil((b - a) / 60000.0).toInt())
        return if (m < 60) "$m мин" else if (m % 60 == 0) "${m / 60} ч" else "${m / 60} ч ${m % 60} мин"
    }

    fun whenL(l: Ls, now: Long): String = when (l.off) {
        0 -> "через ${mins(now, l.s)}"
        1 -> "Завтра"
        else -> "В ${DN[l.dow]}"
    }

    fun build(c: Context, now: Long): List<Ls> {
        val rows = Store.load(c)
        val out = ArrayList<Ls>()
        for (off in 0 until 8) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = now
            cal.add(Calendar.DAY_OF_YEAR, off)
            val dow = cal.get(Calendar.DAY_OF_WEEK) - 1
            for (r in rows.filter { it.dow == dow }.sortedBy { Store.m(it.start) }) {
                try {
                    out.add(Ls(r.name, r.room, dow, off, at(cal, r.start), at(cal, r.end)))
                } catch (e: Exception) {
                }
            }
        }
        return out
    }

    fun draw(c: Context, w: Int, h: Int, now: Long): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val all = build(c, now)
        val cur = all.firstOrNull { it.s <= now && now < it.e }
        val nxt = all.firstOrNull { it.s > now }
        val u = h / 158f
        val th = if (nxt != null) theme(nxt.name) else listOf("📚", "#232526", "#414345", "")

        val g = Paint(Paint.ANTI_ALIAS_FLAG)
        g.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor(th[1]), Color.parseColor(th[2]), Shader.TileMode.CLAMP)
        cv.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 22 * u, 22 * u, g)

        fun tp(size: Float, color: String = "#ffffff", a: Float = 1f): Paint {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.textSize = size
            p.typeface = Typeface.DEFAULT_BOLD
            p.color = Color.parseColor(color)
            p.alpha = (a * 255).toInt()
            return p
        }
        fun box(x: Float, y: Float, bw: Float, bh: Float, r: Float, color: String, a: Float) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = Color.parseColor(color)
            p.alpha = (a * 255).toInt()
            cv.drawRoundRect(RectF(x, y, x + bw, y + bh), r, r, p)
        }
        fun text(s: String, x: Float, y: Float, p: Paint, maxW: Float = 0f) {
            if (maxW > 0) while (p.measureText(s) > maxW && p.textSize > 5 * u) p.textSize -= 0.5f * u
            cv.drawText(s, x, y, p)
        }
        fun emoji(s: String, cx: Float, cy: Float, size: Float) {
            val p = tp(size)
            p.textAlign = Paint.Align.CENTER
            cv.drawText(s, cx, cy + size * 0.35f, p)
        }

        if (nxt == null) {
            text("Уроков больше нет 🎉", 16 * u, h / 2f, tp(20 * u), w - 32 * u)
            text("Отдыхай!", 16 * u, h / 2f + 22 * u, tp(13 * u, a = 0.75f))
            return bmp
        }
        val n: Ls = nxt
        val dayOff = if (cur != null) 0 else n.off
        val day = all.filter { it.off == dayOff }

        fun dots(x0: Float, y0: Float, hh: Float) {
            val gap = hh * 0.8f
            var x = x0
            for (l in day) {
                if (l.s <= now && now < l.e) {
                    val aw = hh * 3.5f
                    box(x, y0, aw, hh, hh / 2, "#ffffff", 0.3f)
                    val fr = (now - l.s).toFloat() / (l.e - l.s)
                    box(x, y0, maxOf(hh, aw * fr), hh, hh / 2, "#FFD479", 1f)
                    x += aw + gap
                } else {
                    val a = if (l.e <= now) 0.9f else if (l.s == n.s) 0.65f else 0.28f
                    box(x, y0, hh, hh, hh / 2, "#ffffff", a)
                    x += hh + gap
                }
            }
        }

        // ===== МАЛЕНЬКИЙ =====
        if (w < h * 1.5f) {
            box(12 * u, 12 * u, 34 * u, 34 * u, 10 * u, "#ffffff", 0.2f)
            emoji(th[0], 29 * u, 29 * u, 20 * u)
            val wp = tp(11 * u, "#FFD479")
            wp.textAlign = Paint.Align.RIGHT
            text(whenL(n, now), w - 14 * u, 33 * u, wp, w - 68 * u)
            text(short(n.name), 14 * u, 70 * u, tp(16 * u), w - 28 * u)
            text("${fmt(n.s)} – ${fmt(n.e)}", 14 * u, 92 * u, tp(15 * u), w - 28 * u)
            val rp = tp(11 * u)
            val rt = "каб. ${n.room}"
            if (n.room.isNotBlank()) box(14 * u, 100 * u, minOf(rp.measureText(rt) + 14 * u, w - 28 * u), 17 * u, 7 * u, "#000000", 0.22f)
            if (n.room.isNotBlank()) text(rt, 21 * u, 113 * u, rp, w - 42 * u)
            dots(14 * u, h - 18 * u, 6 * u)
            return bmp
        }

        // ===== СРЕДНИЙ =====
        val pw = 108 * u
        val px = w - pw - 14 * u
        val lw = px - 82 * u
        text("СЛЕДУЮЩИЙ УРОК", 16 * u, 26 * u, tp(9 * u, a = 0.65f))
        box(16 * u, 36 * u, 46 * u, 46 * u, 14 * u, "#ffffff", 0.2f)
        emoji(th[0], 39 * u, 59 * u, 26 * u)
        text(n.name, 72 * u, 56 * u, tp(17 * u), lw)
        val rp = tp(11 * u)
        val rt = "каб. ${n.room}"
        if (n.room.isNotBlank()) box(72 * u, 64 * u, minOf(rp.measureText(rt) + 14 * u, lw), 17 * u, 7 * u, "#000000", 0.22f)
        if (n.room.isNotBlank()) text(rt, 79 * u, 77 * u, rp, lw - 14 * u)
        text("${fmt(n.s)} – ${fmt(n.e)}", 16 * u, 110 * u, tp(24 * u), px - 26 * u)
        text(whenL(n, now), 16 * u, 127 * u, tp(12 * u, "#FFD479"))
        dots(16 * u, h - 20 * u, 7 * u)

        box(px, 14 * u, pw, h - 28 * u, 16 * u, "#ffffff", 0.14f)
        var y = 34 * u
        fun row(l: Ls, isCur: Boolean) {
            text("${theme(l.name)[0]} ${short(l.name)}", px + 10 * u, y, tp(11 * u), pw - 18 * u)
            val s2 = if (isCur) "до ${fmt(l.e)} ${if (l.room.isBlank()) "" else "· каб. " + l.room}" else "${fmt(l.s)} ${if (l.room.isBlank()) "" else "· каб. " + l.room}"
            text(s2, px + 10 * u, y + 12 * u, tp(9.5f * u, if (isCur) "#FFD479" else "#ffffff", if (isCur) 1f else 0.7f), pw - 18 * u)
            y += 27 * u
        }
        if (cur != null) {
            text("● СЕЙЧАС", px + 10 * u, y, tp(9 * u, "#FFD479"))
            y += 14 * u
            row(cur, true)
        }
        val later = all.filter { it.s > n.s && it.off == n.off }.take(if (cur != null) 1 else 3)
        if (later.isNotEmpty()) {
            text("ДАЛЬШЕ", px + 10 * u, y, tp(9 * u, a = 0.65f))
            y += 14 * u
            later.forEach { row(it, false) }
        } else if (cur == null) {
            text("ПОТОМ", px + 10 * u, y, tp(9 * u, a = 0.65f))
            y += 14 * u
            text("Последний урок", px + 10 * u, y, tp(10 * u, a = 0.8f), pw - 18 * u)
        }
        return bmp
    }
}
