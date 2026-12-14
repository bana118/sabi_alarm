package net.banatech.app.android.sabi_alarm.setting

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import net.banatech.app.android.sabi_alarm.R

class PreferenceFragment : PreferenceFragmentCompat() {
    companion object {
        private const val NOTIFICATION_SETTING_KEY = "notification_setting"
        private const val FULL_SCREEN_INTENT_SETTING_KEY = "full_screen_intent_setting"
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        val packageName = requireContext().packageName
        findPreference<Preference>(NOTIFICATION_SETTING_KEY)?.intent =
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        findPreference<Preference>(FULL_SCREEN_INTENT_SETTING_KEY)?.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                intent = Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:$packageName")
                )
            } else {
                // API 33以前は全画面通知の許可が不要
                isVisible = false
            }
        }
    }

    // 設定画面から戻ってきたときに許可の状態を反映する
    override fun onResume() {
        super.onResume()
        val notificationManager = NotificationManagerCompat.from(requireContext())
        findPreference<Preference>(NOTIFICATION_SETTING_KEY)?.setSummary(
            permissionSummary(notificationManager.areNotificationsEnabled())
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            findPreference<Preference>(FULL_SCREEN_INTENT_SETTING_KEY)?.setSummary(
                permissionSummary(notificationManager.canUseFullScreenIntent())
            )
        }
    }

    private fun permissionSummary(isAllowed: Boolean): Int {
        return if (isAllowed) R.string.permission_allowed_summary else R.string.permission_denied_summary
    }
}
