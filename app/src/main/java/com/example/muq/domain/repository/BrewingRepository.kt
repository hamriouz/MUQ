package com.example.muq.domain.repository

import com.example.muq.domain.model.BrewingState
import kotlinx.coroutines.flow.StateFlow

interface BrewingRepository {
    val brewingState: StateFlow<BrewingState>
    suspend fun setTargetTemperature(celsius: Float)
    suspend fun startHeating(): Result<Unit>
    suspend fun stopHeating(): Result<Unit>
}
