package com.example.muq.data.ble

import java.nio.ByteBuffer
import java.nio.ByteOrder

object BleLiveDataParser {

    /**
     * Parses the 6-byte live payload from the Nano 33 IoT:
     * - int16 temperature * 10 (little-endian)
     * - int16 relay active (0/1)
     * - int16 sensor error flag (0/1)
     */
    fun parse(bytes: ByteArray?): BleLiveData? {
        if (bytes == null || bytes.size < BleConstants.LIVE_DATA_PAYLOAD_BYTES) return null

        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val temperatureTenths = buffer.short.toInt()
        val relayActive = buffer.short.toInt() == 1
        val sensorError = buffer.short.toInt() == 1

        return BleLiveData(
            temperatureCelsius = temperatureTenths / 10f,
            relayActive = relayActive,
            sensorError = sensorError
        )
    }
}
