package com.example.muq.data.repository

import com.example.muq.data.ble.MuqBleClient
import com.example.muq.domain.model.MuqDevice
import com.example.muq.domain.repository.DeviceRepository
import kotlinx.coroutines.flow.StateFlow

class BleDeviceRepositoryImpl(
    private val bleClient: MuqBleClient
) : DeviceRepository {

    override val connectedDeviceId: StateFlow<String?> = bleClient.connectedDeviceAddress

    override suspend fun scanForDevices(): Result<List<MuqDevice>> = bleClient.scanForDevices()

    override suspend fun connectToDevice(deviceId: String): Result<Unit> = bleClient.connect(deviceId)

    override suspend fun disconnectFromDevice(): Result<Unit> = bleClient.disconnect()
}
