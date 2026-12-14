package net.banatech.app.android.sabi_alarm.sound

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import net.banatech.app.android.sabi_alarm.actions.alarm.AlarmActionsCreator
import net.banatech.app.android.sabi_alarm.databinding.DefaultSoundFileViewBinding
import net.banatech.app.android.sabi_alarm.stores.alarm.AlarmStore

class DefaultSoundRecyclerAdapter(private val defaultAlarmSoundArray: Array<String>) :
    RecyclerView.Adapter<DefaultSoundRecyclerAdapter.DefaultSoundViewHolder>() {

    private lateinit var localSoundAdapter: LocalSoundRecyclerAdapter

    class DefaultSoundViewHolder(val binding: DefaultSoundFileViewBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val soundFileView: View = binding.root
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): DefaultSoundViewHolder {
        val binding = DefaultSoundFileViewBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DefaultSoundViewHolder(
            binding
        )
    }

    override fun onBindViewHolder(holder: DefaultSoundViewHolder, position: Int) {
        holder.binding.soundFileName.text = defaultAlarmSoundArray[position]
        val checkBox = holder.binding.soundFileCheck
        holder.binding.defaultSoundFileLayout.setOnClickListener {
            AlarmActionsCreator.selectSound(
                AlarmStore.selectedAlarm.id,
                defaultAlarmSoundArray[position],
                true,
                "",
                holder.soundFileView.context
            )
            if (AlarmStore.selectedAlarm.soundFileName == defaultAlarmSoundArray[position]) {
                checkBox.visibility = View.VISIBLE
            } else {
                checkBox.visibility = View.INVISIBLE
            }
            for (i in defaultAlarmSoundArray.indices) {
                if (i != position) {
                    notifyItemChanged(i)
                }
            }
            localSoundAdapter.notifyDataSetChanged()
        }
        if (AlarmStore.selectedAlarm.soundFileName == defaultAlarmSoundArray[position]) {
            checkBox.visibility = View.VISIBLE
        } else {
            checkBox.visibility = View.INVISIBLE
        }
    }

    fun setLocalSoundAdapter(adapter: LocalSoundRecyclerAdapter) {
        localSoundAdapter = adapter
    }

    override fun getItemCount() = defaultAlarmSoundArray.size
}
