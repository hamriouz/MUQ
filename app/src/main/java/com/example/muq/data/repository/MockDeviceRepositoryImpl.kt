package com.example.muq.data.repository

import com.example.muq.domain.model.DevicePairStatus
import com.example.muq.domain.model.MuqDevice
import com.example.muq.domain.model.SignalStrength
import com.example.muq.domain.repository.DeviceRepository
import kotlinx.coroutines.delay

class MockDeviceRepositoryImpl : DeviceRepository {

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
        return Result.success(Unit)
    }

    private fun mockDevices(): List<MuqDevice> = listOf(
        MuqDevice(
            id = MOCK_MUQ_DEVICE_ID,
            name = "muq_pro_v1",
            pairStatus = DevicePairStatus.READY_TO_PAIR,
            signalStrength = SignalStrength.STRONG,
            isConnectable = true
        )
    )

    companion object {
        const val MOCK_MUQ_DEVICE_ID = "muq_pro_v1"
        private const val SCAN_DELAY_MS = 1_500L
        private const val CONNECT_DELAY_MS = 800L
    }
}
