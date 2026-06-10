package com.example.muq.domain.model

data class BrewingState(
    val targetTemperatureC: Float,
    val measuredTemperatureC: Float,
    val isHeating: Boolean = false,
    val heatingStartTemperatureC: Float? = null
)
