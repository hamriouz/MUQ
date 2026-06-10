package com.example.muq.ui.devicesearch

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.muq.core.base.BaseViewModel
import com.example.muq.core.common.Event
import com.example.muq.core.common.Resource
import com.example.muq.domain.model.MuqDevice
import com.example.muq.domain.usecase.ConnectToDeviceUseCase
import com.example.muq.domain.usecase.DisconnectFromDeviceUseCase
import com.example.muq.domain.usecase.ObserveConnectedDeviceUseCase
import com.example.muq.domain.usecase.ScanForDevicesUseCase
import kotlinx.coroutines.launch

class DeviceSearchViewModel(
    private val scanForDevicesUseCase: ScanForDevicesUseCase,
    private val connectToDeviceUseCase: ConnectToDeviceUseCase,
    private val disconnectFromDeviceUseCase: DisconnectFromDeviceUseCase,
    private val observeConnectedDeviceUseCase: ObserveConnectedDeviceUseCase
) : BaseViewModel() {

    private val _devices = MutableLiveData<Resource<List<MuqDevice>>>()
    val devices: LiveData<Resource<List<MuqDevice>>> = _devices

    private val _isScanning = MutableLiveData(false)
    val isScanning: LiveData<Boolean> = _isScanning

    private val _deviceConnected = MutableLiveData<Event<MuqDevice>>()
    val deviceConnected: LiveData<Event<MuqDevice>> = _deviceConnected

    private val _connectingDeviceId = MutableLiveData<String?>()
    val connectingDeviceId: LiveData<String?> = _connectingDeviceId

    private val _connectedDeviceId = MutableLiveData<String?>()
    val connectedDeviceId: LiveData<String?> = _connectedDeviceId

    init {
        viewModelScope.launch {
            observeConnectedDeviceUseCase().collect { deviceId ->
                _connectedDeviceId.value = deviceId
            }
        }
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

    fun onDeviceActionClicked(device: MuqDevice) {
        if (!device.isConnectable || _connectingDeviceId.value != null) return

        val isCurrentlyConnected = _connectedDeviceId.value == device.id
        if (isCurrentlyConnected) {
            disconnectDevice()
        } else {
            connectDevice(device)
        }
    }

    fun onConnectedDeviceRowClicked(device: MuqDevice) {
        if (_connectedDeviceId.value == device.id) {
            _deviceConnected.value = Event(device)
        }
    }

    private fun connectDevice(device: MuqDevice) {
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

    private fun disconnectDevice() {
        viewModelScope.launch {
            setLoading(true)
            disconnectFromDeviceUseCase()
                .onFailure { error ->
                    postError(error.message ?: "Disconnect failed")
                }
            setLoading(false)
        }
    }
}
