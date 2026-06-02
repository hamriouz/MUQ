package com.example.muq.domain.usecase

import com.example.muq.domain.repository.BrewingRepository

class StopHeatingUseCase(
    private val repository: BrewingRepository
) : NoParamUseCase<Result<Unit>> {

    override suspend fun invoke(): Result<Unit> = repository.stopHeating()
}
