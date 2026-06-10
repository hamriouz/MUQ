package com.example.muq.domain.usecase

import com.example.muq.domain.repository.DeviceRepository

class DisconnectFromDeviceUseCase(
    private val repository: DeviceRepository
) : NoParamUseCase<Result<Unit>> {

    override suspend fun invoke(): Result<Unit> = repository.disconnectFromDevice()
}
