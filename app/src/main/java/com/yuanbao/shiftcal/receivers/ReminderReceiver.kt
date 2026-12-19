package com.yuanbao.shiftcal.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yuanbao.shiftcal.util.Notify
import com.yuanbao.shiftcal.util.ReminderScheduler

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        when (i.action) {
            ReminderScheduler.ACTION_SHIFT, ReminderScheduler.ACTION_EVENT -> {
                val t = i.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: return
                val x = i.getStringExtra(ReminderScheduler.EXTRA_TEXT) ?: return
                Notify.show(ctx, t, x)
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                try { ReminderScheduler.rescheduleAll(ctx) } catch (_: Exception) {}
            }
        }
    }
}
