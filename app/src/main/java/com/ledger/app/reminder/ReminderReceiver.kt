package com.ledger.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 闹钟到点：弹提醒，并把下一次闹钟排到明天同一时刻 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val stillEnabled = ReminderNotifier.showIfNeeded(appContext)
                if (stillEnabled) ReminderScheduler.schedule(appContext) else ReminderScheduler.cancel(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}
