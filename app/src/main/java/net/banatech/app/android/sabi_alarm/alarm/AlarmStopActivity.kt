package net.banatech.app.android.sabi_alarm.alarm

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.PreferenceManager
import net.banatech.app.android.sabi_alarm.databinding.ActivityStopAlarmBinding
import net.banatech.app.android.sabi_alarm.util.applySystemBarsPadding
import net.banatech.app.android.sabi_alarm.alarm.database.Alarm


class AlarmStopActivity : AppCompatActivity() {
    lateinit var alarm: Alarm
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val binding = ActivityStopAlarmBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding(top = true, bottom = true)
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
        val stopAlarmMinutes = sharedPreferences.getString("stop_sound_time", "0")?.toLong() ?: 0
        if (stopAlarmMinutes > 0) {
            Handler(Looper.getMainLooper()).postDelayed({
                stopService(Intent(this, AlarmSoundService::class.java))
                finish()
            }, stopAlarmMinutes * 60 * 1000)
        }
        binding.soundStopButton.setOnClickListener {
            stopService(Intent(this, AlarmSoundService::class.java))
            startActivity(Intent(this, AlarmActivity::class.java))
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopService(Intent(this, AlarmSoundService::class.java))
        finish()
    }
}
