package com.example.muq.domain.usecase

import com.example.muq.domain.repository.DeviceRepository

class ConnectToDeviceUseCase(
    private val repository: DeviceRepository
) : UseCase<String, Result<Unit>> {

    override suspend fun invoke(parameters: String): Result<Unit> =
        repository.connectToDevice(parameters)
}
