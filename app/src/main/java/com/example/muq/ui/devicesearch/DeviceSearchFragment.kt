package com.example.muq.ui.devicesearch

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import com.example.muq.MuqApplication
import com.example.muq.R
import com.example.muq.core.base.BaseFragment
import com.example.muq.core.base.BaseViewModel
import com.example.muq.core.common.Resource
import com.example.muq.databinding.FragmentDeviceSearchBinding
import com.example.muq.ui.brewing.BrewingFragment

class DeviceSearchFragment : BaseFragment<FragmentDeviceSearchBinding>() {

    private val deviceSearchViewModel: DeviceSearchViewModel by viewModels {
        val container = MuqApplication.container(requireActivity().application)
        DeviceSearchViewModelFactory(
            container.scanForDevicesUseCase,
            container.connectToDeviceUseCase,
            container.disconnectFromDeviceUseCase,
            container.observeConnectedDeviceUseCase
        )
    }

    override val viewModel: BaseViewModel
        get() = deviceSearchViewModel

    private val deviceAdapter = DeviceListAdapter { device ->
        deviceSearchViewModel.onDeviceActionClicked(device)
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentDeviceSearchBinding =
        FragmentDeviceSearchBinding.inflate(inflater, container, false)

    override fun onViewReady() {
        binding.devicesRecycler.adapter = deviceAdapter

        deviceSearchViewModel.devices.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> Unit
                is Resource.Success -> deviceAdapter.submitList(resource.data)
                is Resource.Error -> deviceAdapter.submitList(emptyList())
            }
        }

        deviceSearchViewModel.isScanning.observe(viewLifecycleOwner) { scanning ->
            binding.scanningLabel.isVisible = scanning
        }

        deviceSearchViewModel.connectingDeviceId.observe(viewLifecycleOwner) { deviceId ->
            deviceAdapter.setConnectingDeviceId(deviceId)
        }

        deviceSearchViewModel.connectedDeviceId.observe(viewLifecycleOwner) { deviceId ->
            deviceAdapter.setConnectedDeviceId(deviceId)
        }

        deviceSearchViewModel.deviceConnected.observe(viewLifecycleOwner) { event ->
            event.getContentIfNotHandled()?.let { device ->
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.nav_host_fragment, BrewingFragment.newInstance(device))
                    .addToBackStack(null)
                    .commit()
            }
        }
    }
}
