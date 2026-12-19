package com.yuanbao.shiftcal.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.yuanbao.shiftcal.MainActivity
import com.yuanbao.shiftcal.R
import com.yuanbao.shiftcal.data.D
import com.yuanbao.shiftcal.data.Repo
import com.yuanbao.shiftcal.data.ScheduleEngine
import java.util.Calendar

/** 桌面小组件：显示今天班次 + 明天班次 + 最近纪念日；点击打开App */
class ScheduleWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val repo = Repo(ctx)
        val conf = repo.sched
        val table = repo.table
        val today = D.today()
        val t = ScheduleEngine.shiftOf(conf, table[D.str(today)])
        val tm = D.addDays(today, 1)
        val tw = ScheduleEngine.shiftOf(conf, table[D.str(tm)])
        for (id in ids) {
            val v = RemoteViews(ctx.packageName, R.layout.widget_schedule)
            v.setTextViewText(R.id.wDate, "${today.get(Calendar.MONTH) + 1}月${today.get(Calendar.DAY_OF_MONTH)}日")
            v.setTextViewText(R.id.wShift, t?.name ?: if (conf.enabled) "今天没排班" else "倒班模块未启用")
            v.setTextViewText(R.id.wTime, t?.spanText() ?: "")
            v.setTextViewText(R.id.wTomorrow, "明天：" + (tw?.name ?: "未排班"))
            // 最近纪念日
            val nx = repo.events.filter { it.mode != "since" }
                .mapNotNull { ev -> com.yuanbao.shiftcal.screen.daysLeft(ev).let { d -> if (d >= 0) d to ev else null } }
                .minByOrNull { it.first }
            v.setTextViewText(R.id.wEvent, nx?.let { "${it.second.icon}${it.second.title} 还有${it.first}天" } ?: "")
            v.setOnClickPendingIntent(R.id.wRoot, PendingIntent.getActivity(ctx, 99,
                Intent(ctx, MainActivity::class.java).putExtra("tab", 1),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            mgr.updateAppWidget(id, v)
        }
    }

    companion object {
        fun refresh(ctx: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(ctx)
                val ids = mgr.getAppWidgetIds(android.content.ComponentName(ctx, ScheduleWidget::class.java))
                if (ids.isNotEmpty()) ctx.sendBroadcast(Intent(ctx, ScheduleWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                })
            } catch (_: Exception) {}
        }
    }
}
