package com.example.muq.ui.devicesearch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.muq.domain.usecase.ConnectToDeviceUseCase
import com.example.muq.domain.usecase.DisconnectFromDeviceUseCase
import com.example.muq.domain.usecase.ObserveConnectedDeviceUseCase
import com.example.muq.domain.usecase.ScanForDevicesUseCase

class DeviceSearchViewModelFactory(
    private val scanForDevicesUseCase: ScanForDevicesUseCase,
    private val connectToDeviceUseCase: ConnectToDeviceUseCase,
    private val disconnectFromDeviceUseCase: DisconnectFromDeviceUseCase,
    private val observeConnectedDeviceUseCase: ObserveConnectedDeviceUseCase
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DeviceSearchViewModel::class.java)) {
            return DeviceSearchViewModel(
                scanForDevicesUseCase,
                connectToDeviceUseCase,
                disconnectFromDeviceUseCase,
                observeConnectedDeviceUseCase
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
