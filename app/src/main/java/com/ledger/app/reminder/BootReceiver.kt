package com.ledger.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ledger.app.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 重启或应用更新后闹钟会被系统清掉，这里按开关状态重新排一次 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val enabled = SettingsRepository(appContext).reminderEnabled.first()
                if (enabled) ReminderScheduler.schedule(appContext) else ReminderScheduler.cancel(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}
