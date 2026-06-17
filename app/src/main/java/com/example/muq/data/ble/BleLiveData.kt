package com.example.muq.data.ble

data class BleLiveData(
    val temperatureCelsius: Float,
    val relayActive: Boolean,
    val sensorError: Boolean
)
