package net.banatech.app.android.sabi_alarm.alarm

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.VibrationEffect
import android.os.VibrationEffect.DEFAULT_AMPLITUDE
import android.os.Vibrator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.core.content.ContextCompat.getSystemService
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import net.banatech.app.android.sabi_alarm.R
import net.banatech.app.android.sabi_alarm.actions.alarm.AlarmActionsCreator
import net.banatech.app.android.sabi_alarm.alarm.database.Alarm
import net.banatech.app.android.sabi_alarm.databinding.AlarmViewBinding
import net.banatech.app.android.sabi_alarm.sound.LocalSoundRecyclerAdapter
import net.banatech.app.android.sabi_alarm.sound.SoundSelectActivity
import java.io.IOException
import java.util.*
import kotlin.collections.ArrayList


class AlarmRecyclerAdapter(actionsCreator: AlarmActionsCreator) :
    RecyclerView.Adapter<AlarmRecyclerAdapter.AlarmViewHolder>() {
    lateinit var itemListener: OnItemClickListener
    lateinit var soundStartTimeTextListener: OnSoundStartTimeTextClickListener
    private var alarmIdToSoundTestMediaPlayers: Pair<Int, MediaPlayer?> = Pair(0, null)
    private var playingSoundStartButton: ImageButton? = null
    private var playingSoundStopButton: ImageButton? = null

    companion object {
        lateinit var actionsCreator: AlarmActionsCreator
    }

    private var alarms: ArrayList<Alarm> = ArrayList()

    init {
        AlarmRecyclerAdapter.actionsCreator = actionsCreator
    }

    class AlarmViewHolder(val binding: AlarmViewBinding) : RecyclerView.ViewHolder(binding.root) {
        val alarmView: View = binding.root
    }

    override fun getItemId(position: Int): Long {
        setHasStableIds(true)
        return alarms[position].id.toLong()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): AlarmViewHolder {
        val binding = AlarmViewBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return AlarmViewHolder(
            binding
        )
    }

    override fun onBindViewHolder(viewHolder: AlarmViewHolder, position: Int) {
        // non available sound uri
        val isAvailable = LocalSoundRecyclerAdapter.isAvailable(
            Uri.parse(alarms[position].soundFileUri),
            viewHolder.alarmView.context
        )
        if (!alarms[position].isDefaultSound && !isAvailable) {
            LocalSoundRecyclerAdapter.setDefaultSound(
                alarms[position].id,
                viewHolder.alarmView.context
            )
        }

        //Show alarm detail
        viewHolder.alarmView.setOnClickListener {
            itemListener.onItemClickListener(it, position, alarms[position])
        }

        //Edit alarm time
        viewHolder.binding.alarmTime.text = alarms[position].timeText
        viewHolder.binding.alarmTime.setOnClickListener {
            val hour = alarms[position].hour
            val minute = alarms[position].minute
            val timePickerDialog = TimePickerDialog(
                viewHolder.alarmView.context,
                TimePickerDialog.OnTimeSetListener { _: TimePicker, pickerHour: Int, pickerMinute: Int ->
                    actionsCreator.edit(
                        alarms[position].id,
                        pickerHour,
                        pickerMinute,
                        viewHolder.alarmView.context
                    )
                    notifyDataSetChanged()
                },
                hour, minute, true
            )
            timePickerDialog.show()
        }

        //Change sound start time
        viewHolder.binding.includeAlarmDetail.soundStartTimeText.text = alarms[position].soundStartTimeText

        // Change sound start time by number picker
        viewHolder.binding.includeAlarmDetail.soundStartTimeText.setOnClickListener {
            soundStartTimeTextListener.onSoundStartTimeTextClickListener(
                it,
                position,
                alarms[position]
            )
        }

        // Change sound start time by seek bar
        val soundSeekBar = viewHolder.binding.includeAlarmDetail.soundStartTime
        try {
            val retriever = MediaMetadataRetriever()
            if (alarms[position].isDefaultSound) {
                val assetFileDescriptor =
                    viewHolder.alarmView.context.assets.openFd("default/${alarms[position].soundFileName}")
                retriever.setDataSource(
                    assetFileDescriptor.fileDescriptor,
                    assetFileDescriptor.startOffset,
                    assetFileDescriptor.length
                )
            } else {
                retriever.setDataSource(
                    viewHolder.alarmView.context,
                    Uri.parse(alarms[position].soundFileUri)
                )
            }
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            retriever.release()
            check(duration is String) { "Duration value must be String" }
            val durationMilli = Integer.parseInt(duration)
            soundSeekBar.max = durationMilli
            soundSeekBar.progress = alarms[position].soundStartTime
        } catch (e: RuntimeException) {
            e.printStackTrace()
        }

        soundSeekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    val sumSeconds = seekBar.progress / 1000
                    val minute = sumSeconds / 60
                    val second = sumSeconds % 60
                    val milli = seekBar.progress % 1000
                    val soundStartTimeText = String.format("%02d:%02d.%03d", minute, second, milli)
                    viewHolder.binding.includeAlarmDetail.soundStartTimeText.text = soundStartTimeText
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) {
                }

                override fun onStopTrackingTouch(seekBar: SeekBar) {
                    val sumSeconds = seekBar.progress / 1000
                    val minute = sumSeconds / 60
                    val second = sumSeconds % 60
                    val milli = seekBar.progress % 1000
                    val soundStartTimeText = String.format("%02d:%02d.%03d", minute, second, milli)
                    viewHolder.binding.includeAlarmDetail.soundStartTimeText.text = soundStartTimeText
                    actionsCreator.changeSoundStartTime(
                        alarms[position].id,
                        seekBar.progress,
                        soundStartTimeText,
                        viewHolder.alarmView.context
                    )
                }
            }
        )

        val alarmDetailBinding = viewHolder.binding.includeAlarmDetail
        val alarmDetail = alarmDetailBinding.root
        val alarmSwitch = viewHolder.binding.alarmSwitch

        // Sound test play
        alarmDetailBinding.soundPlayButton.setOnClickListener {
            soundPlayAndStop(
                alarms[position],
                viewHolder.alarmView.context,
                alarmDetailBinding.soundPlayButton,
                alarmDetailBinding.soundStopButton
            )
        }
        alarmDetailBinding.soundStopButton.setOnClickListener {
            soundPlayAndStop(
                alarms[position],
                viewHolder.alarmView.context,
                alarmDetailBinding.soundPlayButton,
                alarmDetailBinding.soundStopButton
            )
        }

        //Switch alarm on/off
        alarmSwitch.setOnClickListener {
            actionsCreator.switchEnable(
                alarms[position].id,
                alarmSwitch.isChecked,
                viewHolder.alarmView.context
            )
        }
        alarmSwitch.isChecked = alarms[position].enable

        if (alarms[position].isShowDetail) {
            alarmDetail.visibility = View.VISIBLE
            viewHolder.binding.alarmDownArrow.visibility = View.GONE
        } else {
            alarmDetail.visibility = View.GONE
            viewHolder.binding.alarmDownArrow.visibility = View.VISIBLE
        }

        //Switch alarm vibration
        val vibrator = getSystemService(viewHolder.alarmView.context, Vibrator::class.java)
        val vibrationEffect = VibrationEffect.createOneShot(300, DEFAULT_AMPLITUDE)
        alarmDetailBinding.vibrationCheckBox.setOnClickListener {
            actionsCreator.switchVibration(
                alarms[position].id,
                alarmDetailBinding.vibrationCheckBox.isChecked,
                viewHolder.alarmView.context
            )
            if (alarms[position].isVibration) {
                vibrator?.vibrate(vibrationEffect)
            }
        }
        alarmDetailBinding.vibrationCheckBox.isChecked = alarms[position].isVibration

        //Switch alarm repeatable
        alarmDetailBinding.repeatCheckBox.setOnClickListener {
            actionsCreator.switchRepeatable(
                alarms[position].id,
                alarmDetailBinding.repeatCheckBox.isChecked,
                viewHolder.alarmView.context
            )
            if (alarms[position].isRepeatable) {
                alarmDetailBinding.includeAlarmWeek.root.visibility = View.VISIBLE
            } else {
                alarmDetailBinding.includeAlarmWeek.root.visibility = View.GONE
            }
        }
        alarmDetailBinding.repeatCheckBox.isChecked = alarms[position].isRepeatable
        if (alarms[position].isRepeatable) {
            alarmDetailBinding.includeAlarmWeek.root.visibility = View.VISIBLE
        } else {
            alarmDetailBinding.includeAlarmWeek.root.visibility = View.GONE
        }

        //Switch day of the day alarm
        val week = alarmDetailBinding.includeAlarmWeek
        val weekList = listOf(
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY
        )
        val weekAlarmArray = arrayOf(
            alarms[position].isSundayAlarm,
            alarms[position].isMondayAlarm,
            alarms[position].isTuesdayAlarm,
            alarms[position].isWednesdayAlarm,
            alarms[position].isThursdayAlarm,
            alarms[position].isFridayAlarm,
            alarms[position].isSaturdayAlarm
        )
        val weekButtonList = listOf(
            week.sundayButton,
            week.mondayButton,
            week.tuesdayButton,
            week.wednesdayButton,
            week.thursdayButton,
            week.fridayButton,
            week.saturdayButton
        )
        for (i in 0 until 7) {
            weekButtonList[i].setOnClickListener {
                actionsCreator.switchDayAlarm(
                    alarms[position].id,
                    weekList[i],
                    !weekAlarmArray[i],
                    viewHolder.alarmView.context
                )
                weekAlarmArray[i] = !weekAlarmArray[i]
                if (weekAlarmArray[i]) {
                    selectWeekButton(weekButtonList[i], viewHolder)
                } else {
                    unselectWeekButton(weekButtonList[i], viewHolder)
                }
                if (!alarms[position].isRepeatable) {
                    alarmDetailBinding.repeatCheckBox.isChecked = false
                    alarmDetailBinding.includeAlarmWeek.root.visibility = View.GONE
                    weekAlarmArray[i] = !weekAlarmArray[i]
                    selectWeekButton(weekButtonList[i], viewHolder)
                }
            }
            if (weekAlarmArray[i]) {
                selectWeekButton(weekButtonList[i], viewHolder)
            } else {
                unselectWeekButton(weekButtonList[i], viewHolder)
            }
        }

        //Destroy alarm
        alarmDetailBinding.deleteButton.setOnClickListener {
            stopPlayingSound(
                alarmDetailBinding.soundPlayButton,
                alarmDetailBinding.soundStopButton
            )
            alarmDetail.visibility = View.GONE
            viewHolder.binding.alarmDownArrow.visibility = View.VISIBLE
            alarmDetailBinding.repeatCheckBox.isChecked = false
            alarmDetailBinding.includeAlarmWeek.root.visibility = View.GONE
            alarmDetailBinding.vibrationCheckBox.isChecked = false
            alarmSwitch.isChecked = true
            soundSeekBar.progress = 0
            for (i in 0 until 7) {
                if (i == 0 || i == 6) {
                    unselectWeekButton(weekButtonList[i], viewHolder)
                } else {
                    selectWeekButton(weekButtonList[i], viewHolder)
                }
            }
            actionsCreator.destroy(alarms[position].id, viewHolder.alarmView.context)
            notifyItemRemoved(position)
            notifyItemRangeChanged(position, alarms.size)
        }

        //Select alarm sound
        alarmDetailBinding.soundButton.setOnClickListener {
            stopPlayingSound(
                alarmDetailBinding.soundPlayButton,
                alarmDetailBinding.soundStopButton
            )
            val intent = Intent(alarmDetail.context, SoundSelectActivity::class.java).apply {
                putExtra("ALARM_ID", alarms[position].id)
            }
            alarmDetail.context.startActivity(intent)
        }
        alarmDetailBinding.soundButton.text = alarms[position].soundFileName

        // TODO The sabi detection function will have to wait
//        alarmDetail.sabi_detect_button.setOnClickListener {
//            stopPlayingSound(alarmDetailBinding.soundPlayButton, alarmDetailBinding.soundStopButton)
//            Detector.detect(Uri.parse(""), viewHolder.alarmView.context.assets)
//        }
    }

    private fun selectWeekButton(weekButton: Button, viewHolder: AlarmViewHolder) {
        weekButton.setTextColor(
            ContextCompat.getColor(
                viewHolder.alarmView.context,
                R.color.week_text_selected_color
            )
        )
        weekButton.setBackgroundResource(R.drawable.selected_round_button)
    }

    private fun unselectWeekButton(weekButton: Button, viewHolder: AlarmViewHolder) {
        weekButton.setTextColor(
            ContextCompat.getColor(
                viewHolder.alarmView.context,
                R.color.week_text_unselected_color
            )
        )
        weekButton.setBackgroundResource(R.drawable.unselected_round_button)
    }

    private fun soundPlayAndStop(
        alarm: Alarm,
        context: Context,
        soundStartButton: ImageButton,
        soundStopButton: ImageButton
    ) {
        if (alarmIdToSoundTestMediaPlayers.second != null && alarmIdToSoundTestMediaPlayers.first == alarm.id) {
            val mediaPlayer = alarmIdToSoundTestMediaPlayers.second
            check(mediaPlayer != null) { "mediaPlayer must not be null" }
            mediaPlayer.stop()
            mediaPlayer.reset()
            mediaPlayer.release()
            soundStartButton.visibility = View.VISIBLE
            soundStopButton.visibility = View.INVISIBLE
            alarmIdToSoundTestMediaPlayers = Pair(0, null)
        } else if (alarmIdToSoundTestMediaPlayers.second == null) {
            val mediaPlayer = MediaPlayer()
            alarmIdToSoundTestMediaPlayers = Pair(alarm.id, mediaPlayer)
            this.playingSoundStartButton = soundStartButton
            this.playingSoundStopButton = soundStopButton
            if (alarm.isDefaultSound) {
                val fileName = "default/${alarm.soundFileName}"
                val assetFileDescriptor = context.assets.openFd(fileName)
                try {
                    mediaPlayer.setDataSource(assetFileDescriptor)
                    mediaPlayer.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    mediaPlayer.prepare()
                    mediaPlayer.seekTo(alarm.soundStartTime)
                    mediaPlayer.start()
                    soundStartButton.visibility = View.INVISIBLE
                    soundStopButton.visibility = View.VISIBLE
                    mediaPlayer.setOnCompletionListener {
                        val sharedPreferences =
                            PreferenceManager.getDefaultSharedPreferences(context)
                        val soundFinishAction =
                            sharedPreferences.getString("sound_finish_action", "0")?.toInt() ?: 0
                        when (soundFinishAction) {
                            0 -> {
                                it.seekTo(alarm.soundStartTime)
                                it.start()
                            }
                            1 -> {
                                it.seekTo(0)
                                it.start()
                            }
                            2 -> {
                                it.release()
                                alarmIdToSoundTestMediaPlayers = Pair(0, null)
                                soundStartButton.visibility = View.VISIBLE
                                soundStopButton.visibility = View.INVISIBLE
                            }
                        }
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                    Toast.makeText(context, "音楽ファイルの読み込みに失敗しました", Toast.LENGTH_SHORT).show()
                }
            } else {
                val fileUri = Uri.parse(alarm.soundFileUri)
                try {
                    mediaPlayer.setDataSource(context, fileUri)
                    mediaPlayer.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    mediaPlayer.prepare()
                    mediaPlayer.seekTo(alarm.soundStartTime)
                    mediaPlayer.start()
                    soundStartButton.visibility = View.INVISIBLE
                    soundStopButton.visibility = View.VISIBLE
                    mediaPlayer.setOnCompletionListener {
                        val sharedPreferences =
                            PreferenceManager.getDefaultSharedPreferences(context)
                        val soundFinishAction =
                            sharedPreferences.getString("sound_finish_action", "0")?.toInt() ?: 0
                        when (soundFinishAction) {
                            0 -> {
                                it.seekTo(alarm.soundStartTime)
                                it.start()
                            }
                            1 -> {
                                it.seekTo(0)
                                it.start()
                            }
                            2 -> {
                                it.release()
                                alarmIdToSoundTestMediaPlayers = Pair(0, null)
                                soundStartButton.visibility = View.VISIBLE
                                soundStopButton.visibility = View.INVISIBLE
                            }
                        }
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                    Toast.makeText(context, "音楽ファイルの読み込みに失敗しました", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            val existMediaPlayer = alarmIdToSoundTestMediaPlayers.second
            check(existMediaPlayer != null) { "existMediaPlayer must not be null" }
            existMediaPlayer.stop()
            existMediaPlayer.reset()
            existMediaPlayer.release()
            this.playingSoundStartButton?.visibility = View.VISIBLE
            this.playingSoundStopButton?.visibility = View.INVISIBLE
            soundStartButton.visibility = View.INVISIBLE
            soundStopButton.visibility = View.VISIBLE
            val mediaPlayer = MediaPlayer()
            alarmIdToSoundTestMediaPlayers = Pair(alarm.id, mediaPlayer)
            this.playingSoundStartButton = soundStartButton
            this.playingSoundStopButton = soundStopButton
            if (alarm.isDefaultSound) {
                val fileName = "default/${alarm.soundFileName}"
                val assetFileDescriptor = context.assets.openFd(fileName)
                try {
                    mediaPlayer.setDataSource(assetFileDescriptor)
                    mediaPlayer.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    mediaPlayer.prepare()
                    mediaPlayer.seekTo(alarm.soundStartTime)
                    mediaPlayer.start()
                    mediaPlayer.setOnCompletionListener {
                        val sharedPreferences =
                            PreferenceManager.getDefaultSharedPreferences(context)
                        val soundFinishAction =
                            sharedPreferences.getString("sound_finish_action", "0")?.toInt() ?: 0
                        when (soundFinishAction) {
                            0 -> {
                                it.seekTo(alarm.soundStartTime)
                                it.start()
                            }
                            1 -> {
                                it.seekTo(0)
                                it.start()
                            }
                            2 -> {
                                it.release()
                                alarmIdToSoundTestMediaPlayers = Pair(0, null)
                                soundStartButton.visibility = View.VISIBLE
                                soundStopButton.visibility = View.INVISIBLE
                            }
                        }
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                    Toast.makeText(context, "音楽ファイルの読み込みに失敗しました", Toast.LENGTH_SHORT).show()
                }
            } else {
                val fileUri = Uri.parse(alarm.soundFileUri)
                try {
                    mediaPlayer.setDataSource(context, fileUri)
                    mediaPlayer.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    mediaPlayer.prepare()
                    mediaPlayer.seekTo(alarm.soundStartTime)
                    mediaPlayer.start()
                    mediaPlayer.setOnCompletionListener {
                        val sharedPreferences =
                            PreferenceManager.getDefaultSharedPreferences(context)
                        val soundFinishAction =
                            sharedPreferences.getString("sound_finish_action", "0")?.toInt() ?: 0
                        when (soundFinishAction) {
                            0 -> {
                                it.seekTo(alarm.soundStartTime)
                                it.start()
                            }
                            1 -> {
                                it.seekTo(0)
                                it.start()
                            }
                            2 -> {
                                it.release()
                                alarmIdToSoundTestMediaPlayers = Pair(0, null)
                                soundStartButton.visibility = View.VISIBLE
                                soundStopButton.visibility = View.INVISIBLE
                            }
                        }
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                    Toast.makeText(context, "音楽ファイルの読み込みに失敗しました", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun stopPlayingSound(soundPlayButton: ImageButton, soundStopButton: ImageButton) {
        if (alarmIdToSoundTestMediaPlayers.second != null) {
            val mediaPlayer = alarmIdToSoundTestMediaPlayers.second
            check(mediaPlayer != null) { "mediaPlayer must not be null" }
            mediaPlayer.stop()
            mediaPlayer.reset()
            mediaPlayer.release()
            soundPlayButton.visibility = View.VISIBLE
            soundStopButton.visibility = View.INVISIBLE
            alarmIdToSoundTestMediaPlayers = Pair(0, null)
        }
    }

    override fun getItemCount() = alarms.size

    fun setItems(alarms: ArrayList<Alarm>, alarmSortPreferenceValue: Int) {
        when (alarmSortPreferenceValue) {
            0 -> {
                alarms.sortWith(compareBy({ it.hour }, { it.minute }))
                this.alarms = alarms
            }
            1 -> {
                alarms.sortWith(compareBy({ -it.hour }, { -it.minute }))
                this.alarms = alarms
            }
            2 -> {
                this.alarms = alarms
            }
        }
    }

    interface OnItemClickListener {
        fun onItemClickListener(view: View, position: Int, alarm: Alarm)
    }


    fun setOnItemClickListener(listener: OnItemClickListener) {
        this.itemListener = listener
    }

    interface OnSoundStartTimeTextClickListener {
        fun onSoundStartTimeTextClickListener(view: View, position: Int, alarm: Alarm)
    }

    fun setOnSoundStartTimeTextClickListener(listener: OnSoundStartTimeTextClickListener) {
        this.soundStartTimeTextListener = listener
    }
}
