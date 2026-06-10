package com.example.muq.data.repository

import com.example.muq.domain.model.DevicePairStatus
import com.example.muq.domain.model.MuqDevice
import com.example.muq.domain.model.SignalStrength
import com.example.muq.domain.repository.DeviceRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MockDeviceRepositoryImpl : DeviceRepository {

    private val _connectedDeviceId = MutableStateFlow<String?>(null)
    override val connectedDeviceId: StateFlow<String?> = _connectedDeviceId.asStateFlow()

    override suspend fun scanForDevices(): Result<List<MuqDevice>> {
        delay(SCAN_DELAY_MS)
        return Result.success(mockDevices())
    }

    override suspend fun connectToDevice(deviceId: String): Result<Unit> {
        delay(CONNECT_DELAY_MS)
        val device = mockDevices().find { it.id == deviceId }
            ?: return Result.failure(IllegalArgumentException("Device not found"))
        if (!device.isConnectable) {
            return Result.failure(IllegalStateException("Device is not connectable"))
        }

        val currentConnection = _connectedDeviceId.value
        if (currentConnection != null && currentConnection != deviceId) {
            _connectedDeviceId.value = null
            delay(DISCONNECT_DELAY_MS)
        }

        _connectedDeviceId.value = deviceId
        return Result.success(Unit)
    }

    override suspend fun disconnectFromDevice(): Result<Unit> {
        if (_connectedDeviceId.value == null) {
            return Result.success(Unit)
        }
        delay(DISCONNECT_DELAY_MS)
        _connectedDeviceId.value = null
        return Result.success(Unit)
    }

    private fun mockDevices(): List<MuqDevice> = listOf(
        MuqDevice(
            id = MOCK_MUQ_DEVICE_ID,
            name = "muq_pro_v1",
            pairStatus = DevicePairStatus.READY_TO_PAIR,
            signalStrength = SignalStrength.STRONG,
            isConnectable = true
        ),
        MuqDevice(
            id = MOCK_MUQ_DEVICE_ID_2,
            name = "muq_lite_v2",
            pairStatus = DevicePairStatus.READY_TO_PAIR,
            signalStrength = SignalStrength.STRONG,
            isConnectable = true
        ),
        MuqDevice(
            id = MOCK_MUQ_DEVICE_ID_3,
            name = "muq_studio",
            pairStatus = DevicePairStatus.READY_TO_PAIR,
            signalStrength = SignalStrength.WEAK,
            isConnectable = true
        )
    )

    companion object {
        const val MOCK_MUQ_DEVICE_ID = "muq_pro_v1"
        const val MOCK_MUQ_DEVICE_ID_2 = "muq_lite_v2"
        const val MOCK_MUQ_DEVICE_ID_3 = "muq_studio"
        private const val SCAN_DELAY_MS = 1_500L
        private const val CONNECT_DELAY_MS = 800L
        private const val DISCONNECT_DELAY_MS = 400L
    }
}
