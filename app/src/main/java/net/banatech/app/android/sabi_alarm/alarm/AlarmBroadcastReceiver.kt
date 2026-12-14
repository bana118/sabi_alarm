package net.banatech.app.android.sabi_alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.banatech.app.android.sabi_alarm.alarm.database.AlarmDatabase
import net.banatech.app.android.sabi_alarm.stores.alarm.AlarmStore


class AlarmBroadcastReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_ALARM = "net.banatech.app.android.sabi_alarm.action.ALARM"
    }

    override fun onReceive(context: Context, intent: Intent) {
        // actionのないIntentはFLAG_IMMUTABLEを付ける前のバージョンで登録されたアラーム。
        // PendingIntentのフラグが違うためcancelAlarmで取り消せないので無視する
        // (アップデート時にAlarmStartupReceiverで登録し直している)
        if (intent.action != ACTION_ALARM) {
            return
        }
        val id = intent.getIntExtra("id", 0)
        val startServiceIntent = Intent(context, AlarmSoundService::class.java)
        if (AlarmStore.alarms.isEmpty()) {
            val db = AlarmDatabase.getInstance(context)
            val dao = db.alarmDao()
            CoroutineScope(Dispatchers.Main).launch {
                withContext(Dispatchers.Main) {
                    AlarmStore.restoreAlarms(dao.getAll())
                    val alarm = AlarmStore.alarms.first { it.id == id }
                    if (alarm.isRepeatable) {
                        RepeatAlarmManager.nextSetAlarm(id, context)
                    } else {
                        alarm.enable = false
                        AlarmStore.updateDb(alarm, context)
                    }
                    startServiceIntent.putExtra("id", id)
                    context.startForegroundService(startServiceIntent)
                }
            }
        } else {
            val alarm = AlarmStore.alarms.first { it.id == id }
            if (alarm.isRepeatable) {
                RepeatAlarmManager.nextSetAlarm(id, context)
            } else {
                alarm.enable = false
                AlarmStore.updateDb(alarm, context)
            }
            startServiceIntent.putExtra("id", id)
            context.startForegroundService(startServiceIntent)
        }
    }
}
