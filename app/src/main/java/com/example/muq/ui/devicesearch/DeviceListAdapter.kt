package com.example.muq.ui.devicesearch

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.muq.R
import com.example.muq.databinding.ItemDeviceBinding
import com.example.muq.domain.model.DevicePairStatus
import com.example.muq.domain.model.MuqDevice
import com.example.muq.domain.model.SignalStrength

class DeviceListAdapter(
    private val onConnectClick: (MuqDevice) -> Unit
) : ListAdapter<MuqDevice, DeviceListAdapter.DeviceViewHolder>(DeviceDiffCallback()) {

    private var connectingDeviceId: String? = null

    fun setConnectingDeviceId(deviceId: String?) {
        connectingDeviceId = deviceId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val binding = ItemDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DeviceViewHolder(binding, onConnectClick)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        holder.bind(getItem(position), connectingDeviceId)
    }

    class DeviceViewHolder(
        private val binding: ItemDeviceBinding,
        private val onConnectClick: (MuqDevice) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(device: MuqDevice, connectingDeviceId: String?) {
            val context = binding.root.context
            val isActive = device.isConnectable

            binding.root.setBackgroundResource(
                if (isActive) R.drawable.bg_device_card_active else R.drawable.bg_device_card_inactive
            )
            binding.deviceIconContainer.setBackgroundResource(
                if (isActive) R.drawable.bg_device_icon_active else R.drawable.bg_device_icon_inactive
            )

            binding.deviceName.text = device.name
            binding.deviceName.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isActive) R.color.muq_white else R.color.muq_text_muted
                )
            )

            binding.deviceStatus.text = when (device.pairStatus) {
                DevicePairStatus.READY_TO_PAIR -> context.getString(R.string.device_status_ready_to_pair)
                DevicePairStatus.SEARCHING -> context.getString(R.string.device_status_searching)
            }
            binding.deviceStatus.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isActive) R.color.muq_text_secondary else R.color.muq_text_muted
                )
            )

            val isStrongSignal = device.signalStrength == SignalStrength.STRONG
            binding.deviceSignalIcon.setImageResource(
                if (isStrongSignal) R.drawable.ic_signal_strong else R.drawable.ic_signal_weak
            )
            binding.deviceSignalText.text = context.getString(
                if (isStrongSignal) R.string.device_signal_strong else R.string.device_signal_weak
            )
            binding.deviceSignalText.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isActive && isStrongSignal) R.color.muq_gold else R.color.muq_text_muted
                )
            )

            if (device.isConnectable) {
                binding.connectButton.visibility = View.VISIBLE
                val isConnecting = connectingDeviceId == device.id
                binding.connectButton.text = context.getString(
                    if (isConnecting) R.string.device_connecting else R.string.device_connect
                )
                binding.connectButton.isEnabled = !isConnecting
                binding.connectButton.setOnClickListener { onConnectClick(device) }
            } else {
                binding.connectButton.visibility = View.GONE
                binding.connectButton.setOnClickListener(null)
            }
        }
    }

    private class DeviceDiffCallback : DiffUtil.ItemCallback<MuqDevice>() {
        override fun areItemsTheSame(oldItem: MuqDevice, newItem: MuqDevice): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: MuqDevice, newItem: MuqDevice): Boolean =
            oldItem == newItem
    }
}
