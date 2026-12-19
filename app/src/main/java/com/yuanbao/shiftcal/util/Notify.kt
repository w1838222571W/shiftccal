package com.yuanbao.shiftcal.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.yuanbao.shiftcal.R

object Notify {
    const val CH = "shiftcal"
    fun show(ctx: Context, title: String, text: String) {
        if (!Perm.notifyEnabled(ctx)) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CH, "倒计时台历提醒", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "上下班打卡与纪念日提醒"
        })
        val n = NotificationCompat.Builder(ctx, CH).apply {
            setSmallIcon(R.drawable.ic_notif)
            setContentTitle(title); setContentText(text)
            setStyle(NotificationCompat.BigTextStyle().bigText(text))
            setAutoCancel(true); setPriority(NotificationCompat.PRIORITY_HIGH)
            setContentIntent(android.app.PendingIntent.getActivity(ctx, 0,
                ctx.packageManager.getLaunchIntentForPackage(ctx.packageName),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE))
        }.build()
        try { nm.notify((System.currentTimeMillis() % 100000).toInt(), n) } catch (_: Exception) {}
    }
}
