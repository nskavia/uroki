package com.uroki.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews

class Widget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { upd(c, m, it) }
        sched(c)
    }

    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) {
        upd(c, m, id)
    }

    override fun onReceive(c: Context, i: Intent) {
        if (i.action == "uroki.TICK") {
            val m = AppWidgetManager.getInstance(c)
            onUpdate(c, m, m.getAppWidgetIds(ComponentName(c, Widget::class.java)))
        } else super.onReceive(c, i)
    }

    private fun upd(c: Context, m: AppWidgetManager, id: Int) {
        val o = m.getAppWidgetOptions(id)
        val d = c.resources.displayMetrics.density
        val w = (o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300) * d).toInt().coerceIn(100, 1200)
        val h = (o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 140) * d).toInt().coerceIn(100, 800)
        val rv = RemoteViews(c.packageName, R.layout.widget)
        rv.setImageViewBitmap(R.id.img, D.draw(c, w, h, System.currentTimeMillis()))
        rv.setOnClickPendingIntent(R.id.img, PendingIntent.getActivity(c, 1, Intent(c, Main::class.java), PendingIntent.FLAG_IMMUTABLE))
        m.updateAppWidget(id, rv)
    }

    private fun sched(c: Context) {
        val now = System.currentTimeMillis()
        val all = D.build(c, now)
        var t = now + 5 * 60000L
        all.firstOrNull { it.s <= now && now < it.e }?.let { if (it.e < t) t = it.e }
        all.firstOrNull { it.s > now }?.let { if (it.s < t) t = it.s }
        val pi = PendingIntent.getBroadcast(
            c, 0, Intent(c, Widget::class.java).setAction("uroki.TICK"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
            .setAndAllowWhileIdle(AlarmManager.RTC, t, pi)
    }
}
