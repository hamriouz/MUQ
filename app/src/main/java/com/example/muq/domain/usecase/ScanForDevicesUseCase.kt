package com.example.muq.domain.usecase

import com.example.muq.domain.model.MuqDevice
import com.example.muq.domain.repository.DeviceRepository

class ScanForDevicesUseCase(
    private val repository: DeviceRepository
) : NoParamUseCase<Result<List<MuqDevice>>> {

    override suspend fun invoke(): Result<List<MuqDevice>> = repository.scanForDevices()
}
