package net.banatech.app.android.sabi_alarm.setting

import android.graphics.Color
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import net.banatech.app.android.sabi_alarm.R
import net.banatech.app.android.sabi_alarm.databinding.SettingBinding
import net.banatech.app.android.sabi_alarm.util.applySystemBarsPadding

class SettingActivity : AppCompatActivity() {

    private lateinit var binding: SettingBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        // ツールバーの色に合わせてステータスバーのアイコンを白にする
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        binding = SettingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        binding.settingAppBar.applySystemBarsPadding(top = true)
        binding.settingsContainer.applySystemBarsPadding(bottom = true)

        supportFragmentManager
            .beginTransaction()
            .replace(R.id.settings_container, PreferenceFragment())
            .commit()
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
