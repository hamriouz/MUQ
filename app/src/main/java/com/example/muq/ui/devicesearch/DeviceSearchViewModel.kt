package com.example.muq.ui.devicesearch

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.muq.core.base.BaseViewModel
import com.example.muq.core.common.Event
import com.example.muq.core.common.Resource
import com.example.muq.domain.model.MuqDevice
import com.example.muq.domain.usecase.ConnectToDeviceUseCase
import com.example.muq.domain.usecase.ScanForDevicesUseCase
import kotlinx.coroutines.launch

class DeviceSearchViewModel(
    private val scanForDevicesUseCase: ScanForDevicesUseCase,
    private val connectToDeviceUseCase: ConnectToDeviceUseCase
) : BaseViewModel() {

    private val _devices = MutableLiveData<Resource<List<MuqDevice>>>()
    val devices: LiveData<Resource<List<MuqDevice>>> = _devices

    private val _isScanning = MutableLiveData(true)
    val isScanning: LiveData<Boolean> = _isScanning

    private val _deviceConnected = MutableLiveData<Event<MuqDevice>>()
    val deviceConnected: LiveData<Event<MuqDevice>> = _deviceConnected

    private val _connectingDeviceId = MutableLiveData<String?>()
    val connectingDeviceId: LiveData<String?> = _connectingDeviceId

    init {
        startScan()
    }

    fun startScan() {
        viewModelScope.launch {
            _isScanning.value = true
            _devices.value = Resource.Loading
            scanForDevicesUseCase()
                .onSuccess { deviceList ->
                    _devices.value = Resource.Success(deviceList)
                }
                .onFailure { error ->
                    postError(error.message ?: "Scan failed")
                    _devices.value = Resource.Error(error.message ?: "Scan failed", error)
                }
            _isScanning.value = false
        }
    }

    fun onConnectClicked(device: MuqDevice) {
        if (!device.isConnectable || _connectingDeviceId.value != null) return

        viewModelScope.launch {
            setLoading(true)
            _connectingDeviceId.value = device.id
            connectToDeviceUseCase(device.id)
                .onSuccess {
                    _deviceConnected.value = Event(device)
                }
                .onFailure { error ->
                    postError(error.message ?: "Connection failed")
                }
            _connectingDeviceId.value = null
            setLoading(false)
        }
    }
}
