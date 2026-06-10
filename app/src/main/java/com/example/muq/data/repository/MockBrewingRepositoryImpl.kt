package com.example.muq.data.repository

import com.example.muq.domain.model.BrewingState
import com.example.muq.domain.repository.BrewingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Mock brewing data until Bluetooth telemetry is implemented.
 */
class MockBrewingRepositoryImpl : BrewingRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var heatingSimulationJob: Job? = null

    private val _brewingState = MutableStateFlow(
        BrewingState(
            targetTemperatureC = DEFAULT_TARGET_C,
            measuredTemperatureC = MOCK_MEASURED_C
        )
    )
    override val brewingState: StateFlow<BrewingState> = _brewingState.asStateFlow()

    override suspend fun setTargetTemperature(celsius: Float) {
        val state = _brewingState.value
        val floor = maxOf(MIN_TEMP_C, state.measuredTemperatureC)
        val clamped = celsius.coerceIn(floor, MAX_TEMP_C)
        _brewingState.value = state.copy(targetTemperatureC = clamped)
    }

    override suspend fun startHeating(): Result<Unit> {
        val current = _brewingState.value
        if (current.targetTemperatureC < current.measuredTemperatureC) {
            return Result.failure(
                IllegalStateException("Target temperature must be at least the current measured temperature")
            )
        }
        _brewingState.value = current.copy(
            isHeating = true,
            heatingStartTemperatureC = current.measuredTemperatureC
        )
        startTemperatureSimulation()
        return Result.success(Unit)
    }

    override suspend fun stopHeating(): Result<Unit> {
        heatingSimulationJob?.cancel()
        heatingSimulationJob = null
        _brewingState.value = _brewingState.value.copy(
            isHeating = false,
            heatingStartTemperatureC = null
        )
        return Result.success(Unit)
    }

    private fun startTemperatureSimulation() {
        heatingSimulationJob?.cancel()
        heatingSimulationJob = scope.launch {
            while (isActive && _brewingState.value.isHeating) {
                delay(TEMPERATURE_UPDATE_INTERVAL_MS)
                val state = _brewingState.value
                if (state.measuredTemperatureC >= state.targetTemperatureC) continue
                val next = (state.measuredTemperatureC + TEMPERATURE_STEP_C)
                    .coerceAtMost(state.targetTemperatureC)
                _brewingState.value = state.copy(measuredTemperatureC = next)
            }
        }
    }

    companion object {
        const val DEFAULT_TARGET_C = 92f
        const val MOCK_MEASURED_C = 76.6f
        const val MIN_TEMP_C = 60f
        const val MAX_TEMP_C = 100f
        private const val TEMPERATURE_UPDATE_INTERVAL_MS = 500L
        private const val TEMPERATURE_STEP_C = 0.4f
    }
}
