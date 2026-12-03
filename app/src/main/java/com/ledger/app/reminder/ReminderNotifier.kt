package com.ledger.app.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ledger.app.MainActivity
import com.ledger.app.R
import com.ledger.app.data.local.LedgerDatabase
import com.ledger.app.data.settings.SettingsRepository
import com.ledger.app.ui.i18n.I18n
import kotlinx.coroutines.flow.first
import java.util.Calendar

/** 每日提醒的通知内容与「今天是否已经记过账」判断 */
object ReminderNotifier {

    const val CHANNEL_ID = "ledger_reminder"
    const val NOTIFICATION_ID = 1001

    suspend fun showIfNeeded(context: Context): Boolean {
        val settings = SettingsRepository(context)
        if (!settings.reminderEnabled.first()) return false
        I18n.init(context)

        val manager = context.getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                I18n.tr("记账提醒"),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = I18n.tr("每天提醒你记账") }
            manager.createNotificationChannel(channel)
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return true
        }

        // 今天已经记过账就不再打扰，避免「今天的账还没记」误报。
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = start + 24 * 60 * 60 * 1000L
        val todayCount = runCatching {
            LedgerDatabase.get(context).transactionDao().countInRange(start, end)
        }.getOrDefault(0)
        if (todayCount > 0) return true

        val intent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(I18n.tr("记账提醒"))
            .setContentText(I18n.tr("今天的账还没记，花 30 秒记一笔吧。"))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        return true
    }
}
