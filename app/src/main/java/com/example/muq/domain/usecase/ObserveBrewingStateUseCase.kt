package com.example.muq.domain.usecase

import com.example.muq.domain.model.BrewingState
import com.example.muq.domain.repository.BrewingRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveBrewingStateUseCase(
    private val repository: BrewingRepository
) {
    operator fun invoke(): StateFlow<BrewingState> = repository.brewingState
}
