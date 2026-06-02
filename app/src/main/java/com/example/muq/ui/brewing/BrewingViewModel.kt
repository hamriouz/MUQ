package com.example.muq.ui.brewing

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.muq.core.base.BaseViewModel
import com.example.muq.domain.model.BrewingState
import com.example.muq.domain.usecase.ObserveBrewingStateUseCase
import com.example.muq.domain.usecase.SetTargetTemperatureUseCase
import com.example.muq.domain.usecase.StartHeatingUseCase
import com.example.muq.domain.usecase.StopHeatingUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BrewingViewModel(
    private val deviceName: String,
    private val observeBrewingStateUseCase: ObserveBrewingStateUseCase,
    private val setTargetTemperatureUseCase: SetTargetTemperatureUseCase,
    private val startHeatingUseCase: StartHeatingUseCase,
    private val stopHeatingUseCase: StopHeatingUseCase
) : BaseViewModel() {

    val brewingState: LiveData<BrewingState> =
        observeBrewingStateUseCase().asLiveData()

    fun getDeviceName(): String = deviceName

    fun onTargetTemperatureChanged(celsius: Float) {
        viewModelScope.launch {
            setTargetTemperatureUseCase(celsius)
        }
    }

    fun onHeatingButtonClicked() {
        viewModelScope.launch {
            setLoading(true)
            val isHeating = observeBrewingStateUseCase().first().isHeating
            val result = if (isHeating) stopHeatingUseCase() else startHeatingUseCase()
            result.onFailure { error ->
                postError(
                    error.message ?: if (isHeating) "Failed to stop heating" else "Failed to start heating"
                )
            }
            setLoading(false)
        }
    }
}

class BrewingViewModelFactory(
    private val deviceName: String,
    private val observeBrewingStateUseCase: ObserveBrewingStateUseCase,
    private val setTargetTemperatureUseCase: SetTargetTemperatureUseCase,
    private val startHeatingUseCase: StartHeatingUseCase,
    private val stopHeatingUseCase: StopHeatingUseCase
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BrewingViewModel::class.java)) {
            return BrewingViewModel(
                deviceName,
                observeBrewingStateUseCase,
                setTargetTemperatureUseCase,
                startHeatingUseCase,
                stopHeatingUseCase
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
