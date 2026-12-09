package com.wakeme.app.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wakeme.app.WakeMeApplication
import com.wakeme.app.service.LocationTrackingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in supported) return

        val app = context.applicationContext as? WakeMeApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = app.container.alarmRepository
                val scheduler = app.container.alarmScheduler

                val enabledTimeAlarms = repo.getEnabledTimeAlarms()
                enabledTimeAlarms.forEach { alarm ->
                    scheduler.scheduleTimeAlarm(alarm)
                }

                val enabledLocationAlarms = repo.getEnabledLocationAlarms()
                if (enabledLocationAlarms.isNotEmpty()) {
                    LocationTrackingService.sync(context, hasEnabledLocationAlarms = true)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
