package com.uroki.app

import android.content.Context
import android.graphics.*
import java.util.Calendar

class Ls(val name: String, val room: String, val dow: Int, val off: Int, val s: Long, val e: Long, val ev: Boolean = false, val cx: Boolean = false, val chg: Boolean = false)

object D {
    const val TW = "8:30-9:10,9:20-10:00,10:20-11:00,11:20-12:00,12:15-12:55,13:05-13:45,14:00-14:40,14:55-15:35,15:50-16:30"
    const val TS = "8:30-9:10,9:20-10:00,10:10-10:50,11:10-11:50,12:00-12:40,12:50-13:30,13:40-14:20"
    val SCH = mapOf(
        1 to "1|Разговор о важном|20;2|Физика|20;3|История|55;4|География|59;5|Вероятность и статистика|54;6|Алгебра|3;7|Английский язык|46, 58, 18",
        2 to "1|История|55;2|Алгебра|3;3|ИЗО|30;4|Английский язык|46, 58, 18;5|Русский язык|1;6|Алгебра|3",
        3 to "1|Русский язык|1;2|География|59;3|Музыка|6;4|Информатика|42, 52;5|Литература|1;6|Биология|15",
        4 to "1|Мои горизонты|30;2|Геометрия|3;3|Физкультура|спортзал №1;4|Русский язык|1;5|Русский язык|1;6|Английский язык|46, 58, 18;7|Физика|20",
        5 to "1|Труд (технология)|столярная, швейная;2|Труд (технология)|столярная, швейная;3|Геометрия|3;4|Английский язык|46, 58, 18;5|Английский язык|46, 58, 18;6|Литература|1",
        6 to "3|История|55;4|Физкультура|спортзал №1;5|Проектная деятельность|15"
    )
    val DN = listOf("воскресенье", "понедельник", "вторник", "среду", "четверг", "пятницу", "субботу")
    private val PAL = longArrayOf(0xFFE07A5F, 0xFF81B29A, 0xFFE9C46A, 0xFF7B9ACF, 0xFFC08497, 0xFF9AB87A, 0xFFD4A373, 0xFF6FB1C9, 0xFFB5A3D6, 0xFF8E9AAF).map { it.toInt() }.toIntArray()
    private val MED = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL)
    private val ITAL = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
    val EV: Int get() = Th.sub["§ev"] ?: 0xFF4DD6C1.toInt()
    fun ca(l: Ls): Int = if (l.ev) EV else ac(l.name)

    fun ac(n: String): Int = Th.sub[Th.key(n)] ?: PAL[Math.abs(n.trim().lowercase().hashCode()) % PAL.size]

    fun at(c: Calendar, hm: String): Long {
        val x = c.clone() as Calendar
        val a = hm.split(":")
        x.set(Calendar.HOUR_OF_DAY, a[0].trim().toInt()); x.set(Calendar.MINUTE, a[1].trim().toInt())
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
        val subs = Store.loadSub(c)
        val out = ArrayList<Ls>()
        for (off in 0 until 8) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = now
            cal.add(Calendar.DAY_OF_YEAR, off)
            val ds = "%04d-%02d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
            val dow = cal.get(Calendar.DAY_OF_WEEK) - 1
            val list = ArrayList<Ls>()
            for (r in rows) {
                val ok = if (r.date.isNotEmpty()) r.date == ds else r.dow == dow
                if (ok) {
                    try {
                        val sb = subs.firstOrNull { it.date == ds && Store.m(it.start) == Store.m(r.start) }
                        val rep = sb != null && sb.kind == "r"
                        list.add(Ls(if (rep) sb!!.name else r.name, if (rep) sb!!.room else r.room, dow, off, at(cal, r.start), at(cal, r.end), r.ev, sb != null && sb.kind == "x", rep))
                    } catch (e: Exception) {
                    }
                }
            }
            out.addAll(list.sortedBy { it.s })
        }
        return out
    }

    fun draw(c: Context, w: Int, h: Int, now: Long): Bitmap {
        Th.load(c)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val all = build(c, now)
        val cur = all.firstOrNull { !it.cx && it.s <= now && now < it.e }
        val nxt = all.firstOrNull { !it.cx && it.s > now }
        val u = h / 158f
        val fw = w.toFloat()
        val fh = h.toFloat()
        val white = Th.wtx(c)
        val muted = Th.wmut(c)
        val line = Th.wline(c)
        val ts = Th.wTs(c) / 100f
        val rad = Th.wRad(c) * u
        val walpha = Th.wAlpha(c) * 255 / 100
        val showRoom = Th.flag(c, "w_room")
        val showBar = Th.flag(c, "w_bar")
        val showList = Th.flag(c, "w_list")
        val showBorder = Th.flag(c, "w_border")
        val forced = Th.wac(c)

        fun pt(col: Int, sz: Float = 0f, tf: Typeface = Typeface.DEFAULT, a: Int = 255): Paint {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = col; p.alpha = a; p.textSize = sz * ts; p.typeface = tf
            return p
        }
        fun text(s0: String, x: Float, y: Float, p: Paint, maxW: Float = 0f) {
            var s = s0
            if (maxW > 0) {
                while (p.measureText(s) > maxW && p.textSize > 8 * u) p.textSize -= 0.5f * u
                while (p.measureText(s) > maxW && s.length > 1) s = s.dropLast(1)
                if (s != s0) s = s.dropLast(1) + "…"
            }
            cv.drawText(s, x, y, p)
        }
        fun rr(x: Float, y: Float, rw: Float, rh: Float, r: Float, col: Int, a: Int = 255) {
            cv.drawRoundRect(RectF(x, y, x + rw, y + rh), r, r, pt(col).also { it.alpha = a })
        }

        rr(0f, 0f, fw, fh, rad, Th.wbg(c), walpha)
        if (showBorder) {
            val st = pt(line)
            st.style = Paint.Style.STROKE; st.strokeWidth = 1.2f * u
            cv.drawRoundRect(RectF(0.6f * u, 0.6f * u, fw - 0.6f * u, fh - 0.6f * u), rad, rad, st)
        }

        if (nxt == null && cur == null) {
            text("Уроков больше нет", 20 * u, fh / 2f, pt(white, 20 * u, MED), fw - 40 * u)
            text("Хорошего отдыха", 20 * u, fh / 2f + 22 * u, pt(muted, 13 * u), fw - 40 * u)
            return bmp
        }
        val n: Ls = cur ?: nxt!!
        val a = forced ?: ca(n)
        val day = all.filter { it.off == (if (cur != null) 0 else n.off) }
        val med = showList && w >= h * 1.5f
        val rw = if (med) 140 * u else 0f
        val lx = 20 * u
        val lw = fw - rw - lx - 22 * u

        val lab = pt(muted, 9 * u, MED)
        lab.letterSpacing = 0.14f
        val brk = cur == null && n.off == 0 && all.any { !it.cx && it.off == 0 && it.e <= now } && n.s - now <= 30 * 60000L
        fun label(s: String, pill: Boolean, col: Int) {
            val p = pt(col, 9 * u, MED)
            p.letterSpacing = 0.14f
            if (pill) rr(lx - 6 * u, 17 * u, p.measureText(s) + 12 * u, 15 * u, 7 * u, col, 60)
            text(s, lx, 28 * u, p)
        }
        if (cur != null) {
            label(if (cur.ev) "СОБЫТИЕ · СЕЙЧАС" else if (cur.chg) "ЗАМЕНА · СЕЙЧАС" else "СЕЙЧАС", cur.ev || cur.chg, a)
            rr(lx, 40 * u, 3 * u, 48 * u, 1.5f * u, a)
            text(cur.name, lx + 12 * u, 62 * u, pt(white, 21 * u, MED), lw - 12 * u)
            if (showRoom && cur.room.isNotBlank()) text("каб. ${cur.room}", lx + 12 * u, 84 * u, pt(muted, 12 * u), lw - 12 * u)
            text("до ${fmt(cur.e)}", lx, 116 * u, pt(white, 26 * u, LIGHT), lw)
            if (showBar) {
                rr(lx, 124 * u, lw, 3 * u, 1.5f * u, white, 40)
                rr(lx, 124 * u, maxOf(3 * u, lw * ((now - cur.s).toFloat() / (cur.e - cur.s)).coerceIn(0f, 1f)), 3 * u, 1.5f * u, a)
            }
            text("осталось ${mins(now, cur.e)}", lx, 144 * u, pt(a, 12 * u, MED), lw)
        } else if (brk) {
            text("ПЕРЕМЕНА", lx, 28 * u, lab)
            text(mins(now, n.s), lx, 76 * u, pt(white, 34 * u, LIGHT), lw)
            text("до следующего урока", lx, 94 * u, pt(muted, 11 * u), lw)
            rr(lx, 108 * u, 3 * u, 38 * u, 1.5f * u, a)
            text(n.name, lx + 12 * u, 124 * u, pt(white, 17 * u, MED), lw - 12 * u)
            text(fmt(n.s) + (if (showRoom && n.room.isNotBlank()) "  ·  каб. ${n.room}" else ""), lx + 12 * u, 142 * u, pt(muted, 12 * u), lw - 12 * u)
        } else {
            label(if (n.ev) "СОБЫТИЕ" else if (n.chg) "ЗАМЕНА" else "СЛЕДУЮЩИЙ", n.ev || n.chg, if (n.ev || n.chg) a else muted)
            rr(lx, 40 * u, 3 * u, 48 * u, 1.5f * u, a)
            text(n.name, lx + 12 * u, 62 * u, pt(white, 21 * u, MED), lw - 12 * u)
            if (showRoom && n.room.isNotBlank()) text("каб. ${n.room}", lx + 12 * u, 84 * u, pt(muted, 12 * u), lw - 12 * u)
            text("${fmt(n.s)} – ${fmt(n.e)}", lx, 122 * u, pt(white, 28 * u, LIGHT), lw)
            text(whenL(n, now), lx, 142 * u, pt(a, 12 * u, MED), lw)
        }

        if (med) {
            val px = fw - rw
            rr(px - 14 * u, 22 * u, 1 * u, fh - 44 * u, 0f, line)
            val cd = Store.nearestCd(c)
            if (cd != null) text("${cd.first} · ${if (cd.second == 0) "сегодня" else "${cd.second} дн"}", px, 26 * u, pt(a, 9 * u, MED), fw - 14 * u - px)
            val y0 = if (cd != null) 48 * u else 36 * u
            val step = minOf(24 * u, (fh - y0 - 24 * u) / maxOf(day.size, 1))
            var y = y0
            for (l in day) {
                val past = l.e <= now
                val isCur = !l.cx && l.s <= now && now < l.e
                val al = if (past) 90 else 255
                val col = forced ?: ca(l)
                if (isCur) rr(px - 6 * u, y - 10 * u, 12 * u, 12 * u, 6 * u, col, 70)
                if (l.ev) rr(px - 3 * u, y - 7 * u, 6 * u, 6 * u, 1 * u, col, al) else cv.drawCircle(px, y - 4 * u, 3 * u, pt(col).also { it.alpha = al })
                text(fmt(l.s), px + 12 * u, y, pt(muted, 10 * u, Typeface.DEFAULT, al))
                text(l.name, px + 46 * u, y, pt(if (l.chg || l.ev) col else white, 12 * u, if (isCur) MED else if (l.ev) ITAL else Typeface.DEFAULT, if (past || l.cx) 100 else 255), fw - 14 * u - (px + 46 * u))
                if (l.cx) rr(px + 46 * u, y - 4 * u, minOf(pt(white, 12 * u).measureText(l.name), fw - 14 * u - (px + 46 * u)), 1.2f * u, 0f, muted)
                y += step
            }
        }
        return bmp
    }
}
