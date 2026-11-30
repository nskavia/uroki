package com.uroki.app

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class Main : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val t = TextView(this)
        t.text = "Виджет «Уроки» установлен.\n\nДолгое нажатие на рабочем столе → Виджеты → Уроки."
        t.textSize = 18f
        t.setPadding(48, 96, 48, 48)
        setContentView(t)
    }
}
