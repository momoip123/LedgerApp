package com.ledger.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * 每日记账提醒：用 AlarmManager 在固定时刻唤醒，而不是 24 小时周期的 WorkManager。
 * WorkManager 在省电 / 待机后会被推迟数小时，提醒时间会漂移；闹钟只在系统极度省电时略延迟。
 */
object ReminderScheduler {

    private const val REQUEST_CODE = 2001
    const val HOUR_OF_DAY = 20

    fun schedule(context: Context, hourOfDay: Int = HOUR_OF_DAY) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = Calendar.getInstance()
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val pending = pendingIntent(context)
        manager.cancel(pending)
        // setAndAllowWhileIdle 不要求精确闹钟权限，仍能在 Doze 中唤醒一次。
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pending)
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}
