package com.example.muq.domain.model

enum class SignalStrength {
    STRONG,
    WEAK
}

enum class DevicePairStatus {
    READY_TO_PAIR,
    SEARCHING
}

data class MuqDevice(
    val id: String,
    val name: String,
    val pairStatus: DevicePairStatus,
    val signalStrength: SignalStrength,
    val isConnectable: Boolean
)
