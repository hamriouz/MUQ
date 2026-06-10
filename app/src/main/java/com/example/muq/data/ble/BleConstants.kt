package com.example.muq.data.ble

import java.util.UUID

object BleConstants {
    const val DEVICE_NAME = "NanoTemp"

    val TEMPERATURE_SERVICE_UUID: UUID =
        UUID.fromString("19B10000-E8F2-537E-4F6C-D104768A1214")

    val TEMPERATURE_CHARACTERISTIC_UUID: UUID =
        UUID.fromString("19B10001-E8F2-537E-4F6C-D104768A1214")

    val CLIENT_CHARACTERISTIC_CONFIG_UUID: UUID =
        UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    const val SCAN_DURATION_MS = 10_000L
    const val CONNECT_TIMEOUT_MS = 15_000L
    const val STRONG_SIGNAL_RSSI = -70
}
