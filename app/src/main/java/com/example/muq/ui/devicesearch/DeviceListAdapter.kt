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
    private val onDeviceRowClick: (MuqDevice) -> Unit,
    private val onDeviceActionClick: (MuqDevice) -> Unit
) : ListAdapter<MuqDevice, DeviceListAdapter.DeviceViewHolder>(DeviceDiffCallback()) {

    private var connectingDeviceId: String? = null
    private var connectedDeviceId: String? = null

    fun setConnectingDeviceId(deviceId: String?) {
        connectingDeviceId = deviceId
        notifyDataSetChanged()
    }

    fun setConnectedDeviceId(deviceId: String?) {
        connectedDeviceId = deviceId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val binding = ItemDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DeviceViewHolder(binding, onDeviceRowClick, onDeviceActionClick)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        holder.bind(getItem(position), connectingDeviceId, connectedDeviceId)
    }

    class DeviceViewHolder(
        private val binding: ItemDeviceBinding,
        private val onDeviceRowClick: (MuqDevice) -> Unit,
        private val onDeviceActionClick: (MuqDevice) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(device: MuqDevice, connectingDeviceId: String?, connectedDeviceId: String?) {
            val context = binding.root.context
            val isActive = device.isConnectable
            val isConnected = connectedDeviceId == device.id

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

            binding.deviceStatus.text = when {
                isConnected -> context.getString(R.string.device_status_connected)
                device.pairStatus == DevicePairStatus.READY_TO_PAIR ->
                    context.getString(R.string.device_status_ready_to_pair)
                else -> context.getString(R.string.device_status_searching)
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
                when {
                    isConnecting -> {
                        binding.connectButton.text = context.getString(R.string.device_connecting)
                        binding.connectButton.setBackgroundResource(R.drawable.bg_connect_button)
                        binding.connectButton.setTextColor(
                            ContextCompat.getColor(context, R.color.muq_connect_text)
                        )
                    }
                    isConnected -> {
                        binding.connectButton.text = context.getString(R.string.device_disconnect)
                        binding.connectButton.background = null
                        binding.connectButton.setTextColor(
                            ContextCompat.getColor(context, R.color.muq_stop_red)
                        )
                    }
                    else -> {
                        binding.connectButton.text = context.getString(R.string.device_connect)
                        binding.connectButton.setBackgroundResource(R.drawable.bg_connect_button)
                        binding.connectButton.setTextColor(
                            ContextCompat.getColor(context, R.color.muq_connect_text)
                        )
                    }
                }
                binding.connectButton.isEnabled = !isConnecting
                binding.connectButton.setOnClickListener { onDeviceActionClick(device) }

                if (isConnected) {
                    binding.root.setOnClickListener { onDeviceRowClick(device) }
                    binding.root.isClickable = true
                } else {
                    binding.root.setOnClickListener(null)
                    binding.root.isClickable = false
                }
            } else {
                binding.connectButton.visibility = View.GONE
                binding.connectButton.setOnClickListener(null)
                binding.root.setOnClickListener(null)
                binding.root.isClickable = false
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
