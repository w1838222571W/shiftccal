package com.yuanbao.shiftcal.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.yuanbao.shiftcal.data.D
import com.yuanbao.shiftcal.data.Repo
import com.yuanbao.shiftcal.data.ScheduleEngine
import com.yuanbao.shiftcal.receivers.ReminderReceiver
import java.util.Calendar

/** 准点提醒调度：用 AlarmManager 精确闹钟，后台被杀也能响 */
object ReminderScheduler {

    const val ACTION_SHIFT = "com.yuanbao.shiftcal.REMIND_SHIFT"
    const val ACTION_EVENT = "com.yuanbao.shiftcal.REMIND_EVENT"
    const val EXTRA_KIND = "kind"
    const val EXTRA_TEXT = "text"
    const val EXTRA_TITLE = "title"

    fun rescheduleAll(ctx: Context) {
        val repo = Repo(ctx)
        val nc = repo.notify
        cancelAll(ctx)
        if (!nc.master) return
        if (nc.shiftClock) scheduleShiftClocks(ctx, repo)
        scheduleEventDaily(ctx, repo)
    }

    /** 为未来 14 天的每个工作班次安排「上班/下班/提前」提醒 */
    private fun scheduleShiftClocks(ctx: Context, repo: Repo) {
        val conf = repo.sched
        if (!conf.enabled) return
        val nc = repo.notify
        val table = repo.table
        val t0 = D.today()
        for (i in 0..13) {
            val day = D.addDays(t0, i)
            val key = D.str(day)
            val sh = ScheduleEngine.shiftOf(conf, table[key]) ?: continue
            if (sh.isRest && !nc.shiftNotifyOnRest) continue
            if (sh.start.isNullOrBlank()) continue
            val startMin = D.minutes(sh.start) ?: continue
            val endMin = D.minutes(sh.end)

            // 上班提醒（当天 start）
            alarmAt(ctx, day, startMin, ACTION_SHIFT,
                "⏰ 上班时间到", "${sh.name} ${sh.start}${if (sh.end != null) "–${sh.end}" else ""}")
            // 提前提醒
            if (nc.shiftAdvance && nc.shiftAdvanceMin > 0) {
                val adv = startMin - nc.shiftAdvanceMin
                if (adv >= 0) alarmAt(ctx, day, adv, ACTION_SHIFT,
                    "⏰ 上班预告", "${sh.name} 还有 ${nc.shiftAdvanceMin} 分钟上班（${sh.start}）")
            }
            // 下班提醒：跨零点夜班 -> 次日 end
            if (endMin != null) {
                if (sh.crossDay || endMin <= startMin) {
                    alarmAt(ctx, D.addDays(day, 1), endMin, ACTION_SHIFT,
                        "🌙 下班时间到", "${sh.name} 已到下班时间（${sh.end}）")
                } else {
                    alarmAt(ctx, day, endMin, ACTION_SHIFT,
                        "🌙 下班时间到", "${sh.name} 已到下班时间（${sh.end}）")
                }
            }
        }
    }

    /** 纪念日：每天早上汇总一条 */
    private fun scheduleEventDaily(ctx: Context, repo: Repo) {
        val nc = repo.notify
        if (!nc.annDaily && !nc.annOnDay) return
        alarmAt(ctx, D.today(), nc.remindStartHour * 60 + 5, ACTION_EVENT,
            "🎉 今日提醒", buildEventDigest(repo))
    }

    fun buildEventDigest(repo: Repo): String {
        val today = D.today()
        val list = repo.events.filter { ev ->
            val t = eventOccurrence(ev, today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1)
            t != null && D.str(t) == D.str(today)
        }
        return if (list.isEmpty()) "今天没有纪念日" else
            "今天有 ${list.size} 个重要日子：" + list.joinToString("、") { it.title }
    }

    /** 计算纪念日在某年某月的公历日期（处理重复/农历） */
    fun eventOccurrence(ev: com.yuanbao.shiftcal.data.Event, year: Int, month: Int): Calendar? {
        return if (ev.calendar == "lunar") {
            try {
                Lunar.lunarToSolar(year, ev.lunarMonth, ev.lunarDay, ev.lunarLeap)
            } catch (e: Exception) { null }
        } else {
            val base = D.parse(ev.date) ?: return null
            if (!ev.repeatYearly) {
                return if (base.get(Calendar.YEAR) == year && base.get(Calendar.MONTH) + 1 == month) base else null
            }
            try { D.cal(year, base.get(Calendar.MONTH) + 1, base.get(Calendar.DAY_OF_MONTH)) } catch (e: Exception) { null }
        }
    }

    private fun alarmAt(ctx: Context, day: Calendar, minutes: Int, action: String, title: String, text: String) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = day.timeInMillis
            set(Calendar.HOUR_OF_DAY, minutes / 60)
            set(Calendar.MINUTE, minutes % 60)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis() + 5000) return
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx, action, title, text, cal.timeInMillis.hashCode())
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            else am.setExact(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        } catch (e: Exception) { }
    }

    private fun pending(ctx: Context, action: String, title: String, text: String, req: Int): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TITLE, title); putExtra(EXTRA_TEXT, text)
        }
        return PendingIntent.getBroadcast(ctx, req, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun cancelAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (req in 0..64) {
            am.cancel(pending(ctx, ACTION_SHIFT, "", "", req))
            am.cancel(pending(ctx, ACTION_EVENT, "", "", req + 1000))
        }
    }
}
