package com.example.muq.domain.repository

import com.example.muq.domain.model.MuqDevice

interface DeviceRepository {
    suspend fun scanForDevices(): Result<List<MuqDevice>>
    suspend fun connectToDevice(deviceId: String): Result<Unit>
}
