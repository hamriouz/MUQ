package com.example.muq.data.repository

import com.example.muq.domain.model.BrewingState
import com.example.muq.domain.repository.BrewingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Mock brewing data until Bluetooth telemetry is implemented.
 */
class MockBrewingRepositoryImpl : BrewingRepository {

    private val _brewingState = MutableStateFlow(
        BrewingState(
            targetTemperatureC = DEFAULT_TARGET_C,
            measuredTemperatureC = MOCK_MEASURED_C
        )
    )
    override val brewingState: StateFlow<BrewingState> = _brewingState.asStateFlow()

    override suspend fun setTargetTemperature(celsius: Float) {
        _brewingState.value = _brewingState.value.copy(targetTemperatureC = celsius)
    }

    override suspend fun startHeating(): Result<Unit> {
        _brewingState.value = _brewingState.value.copy(isHeating = true)
        return Result.success(Unit)
    }

    override suspend fun stopHeating(): Result<Unit> {
        _brewingState.value = _brewingState.value.copy(isHeating = false)
        return Result.success(Unit)
    }

    companion object {
        const val DEFAULT_TARGET_C = 92f
        const val MOCK_MEASURED_C = 76.6f
        const val MIN_TEMP_C = 20f
        const val MAX_TEMP_C = 100f
    }
}
