package com.example.muq.domain.usecase

import com.example.muq.domain.repository.BrewingRepository

class SetTargetTemperatureUseCase(
    private val repository: BrewingRepository
) : UseCase<Float, Result<Unit>> {

    override suspend fun invoke(parameters: Float): Result<Unit> = runCatching {
        repository.setTargetTemperature(parameters)
    }
}
