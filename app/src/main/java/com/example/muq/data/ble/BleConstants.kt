package com.example.muq.data.ble

import java.util.UUID

object BleConstants {
    const val DEVICE_NAME = "Nano33IOT-Live"

    val LIVE_SERVICE_UUID: UUID =
        UUID.fromString("12345678-1234-5678-1234-56789abcdef0")

    val LIVE_DATA_CHARACTERISTIC_UUID: UUID =
        UUID.fromString("12345678-1234-5678-1234-56789abcdef1")

    val CONTROL_CHARACTERISTIC_UUID: UUID =
        UUID.fromString("12345678-1234-5678-1234-56789abcdef2")

    val CLIENT_CHARACTERISTIC_CONFIG_UUID: UUID =
        UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    const val RELAY_ON: Byte = 1
    const val RELAY_OFF: Byte = 0

    /** Matches the 4-byte control characteristic size on the Arduino. */
    const val CONTROL_PAYLOAD_BYTES = 4

    const val LIVE_DATA_PAYLOAD_BYTES = 6

    const val SCAN_DURATION_MS = 10_000L
    const val CONNECT_TIMEOUT_MS = 15_000L
    const val WRITE_TIMEOUT_MS = 5_000L
    const val STRONG_SIGNAL_RSSI = -70
}
