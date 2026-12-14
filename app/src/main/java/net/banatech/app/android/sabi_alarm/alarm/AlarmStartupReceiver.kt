package net.banatech.app.android.sabi_alarm.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.banatech.app.android.sabi_alarm.alarm.database.AlarmDatabase
import net.banatech.app.android.sabi_alarm.stores.alarm.AlarmStore

class AlarmStartupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                val pendingResult = goAsync()
                val dao = AlarmDatabase.getInstance(context).alarmDao()
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        AlarmStore.rescheduleAlarms(dao.getAll(), context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
