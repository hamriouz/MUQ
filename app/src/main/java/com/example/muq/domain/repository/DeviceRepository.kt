package com.example.muq.domain.repository

import com.example.muq.domain.model.MuqDevice
import kotlinx.coroutines.flow.StateFlow

interface DeviceRepository {
    val connectedDeviceId: StateFlow<String?>

    suspend fun scanForDevices(): Result<List<MuqDevice>>
    suspend fun connectToDevice(deviceId: String): Result<Unit>
    suspend fun disconnectFromDevice(): Result<Unit>
}
