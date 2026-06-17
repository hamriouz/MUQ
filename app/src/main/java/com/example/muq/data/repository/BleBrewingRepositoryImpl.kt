package com.example.muq.data.repository

import com.example.muq.data.ble.MuqBleClient
import com.example.muq.domain.model.BrewingState
import com.example.muq.domain.repository.BrewingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BleBrewingRepositoryImpl(
    private val bleClient: MuqBleClient
) : BrewingRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _brewingState = MutableStateFlow(
        BrewingState(
            targetTemperatureC = DEFAULT_TARGET_C,
            measuredTemperatureC = 0f
        )
    )
    override val brewingState: StateFlow<BrewingState> = _brewingState.asStateFlow()

    init {
        scope.launch {
            bleClient.liveData.collect { live ->
                if (live == null) return@collect

                val state = _brewingState.value
                val temperature = live.temperatureCelsius
                val floor = maxOf(MIN_TEMP_C, temperature)
                val adjustedTarget = state.targetTemperatureC.coerceAtLeast(floor)

                var updated = state.copy(
                    measuredTemperatureC = temperature,
                    targetTemperatureC = adjustedTarget
                )

                if (live.relayActive) {
                    if (!updated.isHeating) {
                        updated = updated.copy(
                            isHeating = true,
                            heatingStartTemperatureC = temperature
                        )
                    }
                } else if (updated.isHeating) {
                    updated = updated.copy(
                        isHeating = false,
                        heatingStartTemperatureC = null
                    )
                }

                _brewingState.value = updated
            }
        }

        scope.launch {
            bleClient.connectedDeviceAddress.collect { address ->
                if (address == null) {
                    _brewingState.value = _brewingState.value.copy(
                        isHeating = false,
                        heatingStartTemperatureC = null
                    )
                }
            }
        }
    }

    override suspend fun setTargetTemperature(celsius: Float) {
        val state = _brewingState.value
        val floor = maxOf(MIN_TEMP_C, state.measuredTemperatureC)
        val clamped = celsius.coerceIn(floor, MAX_TEMP_C)
        _brewingState.value = state.copy(targetTemperatureC = clamped)
    }

    override suspend fun startHeating(): Result<Unit> {
        val current = _brewingState.value
        if (bleClient.connectedDeviceAddress.value == null) {
            return Result.failure(IllegalStateException("Not connected to a device"))
        }
        if (current.measuredTemperatureC <= 0f && bleClient.liveData.value == null) {
            return Result.failure(IllegalStateException("Waiting for temperature reading from device"))
        }
        if (current.targetTemperatureC < current.measuredTemperatureC) {
            return Result.failure(
                IllegalStateException("Target temperature must be at least the current measured temperature")
            )
        }

        return bleClient.setRelayActive(active = true).map {
            _brewingState.value = current.copy(
                isHeating = true,
                heatingStartTemperatureC = current.measuredTemperatureC
            )
        }
    }

    override suspend fun stopHeating(): Result<Unit> {
        if (bleClient.connectedDeviceAddress.value == null) {
            _brewingState.value = _brewingState.value.copy(
                isHeating = false,
                heatingStartTemperatureC = null
            )
            return Result.success(Unit)
        }

        return bleClient.setRelayActive(active = false).map {
            _brewingState.value = _brewingState.value.copy(
                isHeating = false,
                heatingStartTemperatureC = null
            )
        }
    }

    companion object {
        const val DEFAULT_TARGET_C = 92f
        const val MIN_TEMP_C = 60f
        const val MAX_TEMP_C = 100f
    }
}
