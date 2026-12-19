package com.yuanbao.shiftcal

import android.app.Application
import com.yuanbao.shiftcal.util.ReminderScheduler

class ScheduleCalApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try { ReminderScheduler.rescheduleAll(this) } catch (_: Exception) {}
    }
}
