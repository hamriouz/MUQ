package com.example.muq.domain.usecase

import com.example.muq.domain.repository.DeviceRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveConnectedDeviceUseCase(
    private val repository: DeviceRepository
) {
    operator fun invoke(): StateFlow<String?> = repository.connectedDeviceId
}
