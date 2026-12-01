package com.uroki.app

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color

object Th {
    var keepTab = 0
    var keepSel = 1
    var keepScroll = 0
    var sub: Map<String, Int> = emptyMap()

    private fun sp(c: Context) = c.getSharedPreferences("u", Context.MODE_PRIVATE)

    fun key(n: String): String = n.trim().lowercase().replace("|", "/").replace("\n", " ")

    fun load(c: Context) {
        val m = HashMap<String, Int>()
        for (ln in (sp(c).getString("sc", "") ?: "").lines()) {
            val i = ln.lastIndexOf('|')
            if (i > 0) {
                val v = ln.substring(i + 1).toIntOrNull()
                if (v != null) m[ln.substring(0, i)] = v
            }
        }
        sub = m
    }

    fun setSub(c: Context, name: String, col: Int?) {
        val m = HashMap<String, Int>(sub)
        val k = key(name)
        if (col == null) m.remove(k) else m[k] = col
        sub = m
        sp(c).edit().putString("sc", m.entries.joinToString("\n") { it.key + "|" + it.value }).apply()
    }

    fun mode(c: Context): Int = sp(c).getInt("th", 0)

    fun light(c: Context): Boolean {
        val m = mode(c)
        if (m == 1) return true
        if (m == 3) return (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES
        return false
    }

    private fun d(c: Context, k: String, dk: Long, lt: Long, bk: Long): Int {
        val s = sp(c)
        if (s.contains(k)) return s.getInt(k, dk.toInt())
        return (if (mode(c) == 2) bk else if (light(c)) lt else dk).toInt()
    }

    fun bg(c: Context) = d(c, "c_bg", 0xFF111113, 0xFFF4F4F1, 0xFF000000)
    fun card(c: Context) = d(c, "c_card", 0xFF1C1C1F, 0xFFFFFFFF, 0xFF121214)
    fun tx(c: Context) = d(c, "c_tx", 0xFFF2F2F0, 0xFF1C1C1E, 0xFFF2F2F0)
    fun mut(c: Context) = d(c, "c_mut", 0xFF8E8E93, 0xFF6E6E73, 0xFF8E8E93)
    fun ac(c: Context) = d(c, "c_ac", 0xFFE07A5F, 0xFFD2603F, 0xFFE07A5F)

    fun wbg(c: Context) = d(c, "w_bg", 0xFF17171A, 0xFFFFFFFF, 0xFF000000)
    fun wtx(c: Context) = d(c, "w_tx", 0xFFF2F2F0, 0xFF1C1C1E, 0xFFF2F2F0)
    fun wmut(c: Context) = d(c, "w_mut", 0xFF8E8E93, 0xFF6E6E73, 0xFF8E8E93)
    fun wline(c: Context) = d(c, "w_line", 0xFF2C2C30, 0xFFE2E2DE, 0xFF26262A)

    fun wac(c: Context): Int? {
        val s = sp(c)
        return if (s.contains("w_ac")) s.getInt("w_ac", 0) else null
    }

    fun wAlpha(c: Context): Int = sp(c).getInt("w_alpha", 100).coerceIn(0, 100)
    fun wRad(c: Context): Int = sp(c).getInt("w_rad", 24).coerceIn(0, 40)
    fun wTs(c: Context): Int = sp(c).getInt("w_ts", 100).coerceIn(70, 130)
    fun flag(c: Context, k: String): Boolean = sp(c).getBoolean(k, true)

    fun lum(c: Int): Int = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)).toInt()

    fun on(c: Int): Int = if (lum(c) > 150) 0xFF111113.toInt() else 0xFFFFFFFF.toInt()

    fun mix(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt()
    )
}
