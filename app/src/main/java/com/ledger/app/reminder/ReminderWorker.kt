package com.ledger.app.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import com.ledger.app.MainActivity
import com.ledger.app.R
import com.ledger.app.data.settings.SettingsRepository
import com.ledger.app.ui.i18n.I18n

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val enabled = SettingsRepository(applicationContext).reminderEnabled.first()
        if (!enabled) return Result.success()
        I18n.init(applicationContext)

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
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
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val intent = android.content.Intent(applicationContext, MainActivity::class.java)
        val pending = android.app.PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(I18n.tr("记账提醒"))
            .setContentText(I18n.tr("今天的账还没记，花 30 秒记一笔吧。"))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "ledger_reminder"
        const val NOTIFICATION_ID = 1001
        const val WORK_NAME = "ledger_daily_reminder"
    }
}
