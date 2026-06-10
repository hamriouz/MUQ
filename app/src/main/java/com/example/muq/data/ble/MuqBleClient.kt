package com.example.muq.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.muq.domain.model.DevicePairStatus
import com.example.muq.domain.model.MuqDevice
import com.example.muq.domain.model.SignalStrength
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.nio.charset.Charset
import kotlin.coroutines.resume

/**
 * Low-level BLE client for the Arduino Nano 33 IoT "NanoTemp" peripheral.
 */
@SuppressLint("MissingPermission")
class MuqBleClient(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val connectionMutex = Mutex()

    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter

    private var bluetoothGatt: BluetoothGatt? = null
    private var temperatureCharacteristic: BluetoothGattCharacteristic? = null
    private var connectDeferred: CompletableDeferred<Result<Unit>>? = null

    private val _connectedDeviceAddress = MutableStateFlow<String?>(null)
    val connectedDeviceAddress: StateFlow<String?> = _connectedDeviceAddress.asStateFlow()

    private val _temperatureCelsius = MutableStateFlow<Float?>(null)
    val temperatureCelsius: StateFlow<Float?> = _temperatureCelsius.asStateFlow()

    fun isBluetoothAvailable(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    suspend fun scanForDevices(): Result<List<MuqDevice>> = withContext(Dispatchers.Main) {
        val adapter = bluetoothAdapter
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth is not available on this device"))

        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth is turned off"))
        }

        val scanner = adapter.bluetoothLeScanner
            ?: return@withContext Result.failure(IllegalStateException("BLE scanner is not available"))

        suspendCancellableCoroutine { continuation ->
            val discovered = linkedMapOf<String, MuqDevice>()

            val callback = object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    if (!isNanoTempDevice(result)) return

                    val device = result.device
                    val address = device.address
                    val displayName = resolveDeviceName(result)
                    val rssi = result.rssi

                    discovered[address] = MuqDevice(
                        id = address,
                        name = displayName,
                        pairStatus = DevicePairStatus.READY_TO_PAIR,
                        signalStrength = if (rssi >= BleConstants.STRONG_SIGNAL_RSSI) {
                            SignalStrength.STRONG
                        } else {
                            SignalStrength.WEAK
                        },
                        isConnectable = true
                    )
                }

                override fun onScanFailed(errorCode: Int) {
                    scanner.stopScan(this)
                    if (continuation.isActive) {
                        continuation.resume(
                            Result.failure(IllegalStateException("BLE scan failed with code $errorCode"))
                        )
                    }
                }
            }

            scanner.startScan(callback)

            mainHandler.postDelayed({
                scanner.stopScan(callback)
                if (continuation.isActive) {
                    continuation.resume(Result.success(discovered.values.toList()))
                }
            }, BleConstants.SCAN_DURATION_MS)

            continuation.invokeOnCancellation {
                mainHandler.post { scanner.stopScan(callback) }
            }
        }
    }

    suspend fun connect(deviceAddress: String): Result<Unit> = connectionMutex.withLock {
        withContext(Dispatchers.Main) {
            val adapter = bluetoothAdapter
                ?: return@withContext Result.failure(IllegalStateException("Bluetooth is not available"))

            if (!adapter.isEnabled) {
                return@withContext Result.failure(IllegalStateException("Bluetooth is turned off"))
            }

            val currentAddress = _connectedDeviceAddress.value
            if (currentAddress == deviceAddress && bluetoothGatt != null) {
                return@withContext Result.success(Unit)
            }

            if (currentAddress != null) {
                closeGatt()
            }

            try {
                withTimeout(BleConstants.CONNECT_TIMEOUT_MS) {
                    val deferred = CompletableDeferred<Result<Unit>>()
                    connectDeferred = deferred

                    val device = adapter.getRemoteDevice(deviceAddress)
                    bluetoothGatt = device.connectGatt(
                        appContext,
                        false,
                        gattCallback,
                        BluetoothDevice.TRANSPORT_LE
                    ) ?: return@withTimeout Result.failure(
                        IllegalStateException("Failed to start BLE connection")
                    )

                    deferred.await()
                }
            } catch (error: Exception) {
                closeGatt()
                Result.failure(
                    error as? Exception ?: Exception(error.message ?: "Connection timed out")
                )
            }
        }
    }

    suspend fun disconnect(): Result<Unit> = connectionMutex.withLock {
        withContext(Dispatchers.Main) {
            closeGatt()
            Result.success(Unit)
        }
    }

    private fun closeGatt() {
        connectDeferred?.complete(Result.failure(IllegalStateException("Connection closed")))
        connectDeferred = null
        temperatureCharacteristic = null
        bluetoothGatt?.let { gatt ->
            gatt.disconnect()
            gatt.close()
        }
        bluetoothGatt = null
        _connectedDeviceAddress.value = null
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (_connectedDeviceAddress.value == gatt.device.address) {
                        _connectedDeviceAddress.value = null
                    }
                    if (connectDeferred?.isActive == true) {
                        val message = if (status == BluetoothGatt.GATT_SUCCESS) {
                            "BLE device disconnected"
                        } else {
                            "BLE connection failed with status $status"
                        }
                        connectDeferred?.complete(Result.failure(IllegalStateException(message)))
                        connectDeferred = null
                    }
                    temperatureCharacteristic = null
                    gatt.close()
                    if (bluetoothGatt == gatt) {
                        bluetoothGatt = null
                    }
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                failConnection(gatt, "Service discovery failed with status $status")
                return
            }

            val service = gatt.getService(BleConstants.TEMPERATURE_SERVICE_UUID)
            val characteristic = service?.getCharacteristic(BleConstants.TEMPERATURE_CHARACTERISTIC_UUID)
            if (characteristic == null) {
                failConnection(gatt, "Temperature characteristic not found on NanoTemp")
                return
            }

            temperatureCharacteristic = characteristic
            gatt.setCharacteristicNotification(characteristic, true)

            val descriptor = characteristic.getDescriptor(BleConstants.CLIENT_CHARACTERISTIC_CONFIG_UUID)
            if (descriptor == null) {
                failConnection(gatt, "Notification descriptor not found")
                return
            }

            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            gatt.writeDescriptor(descriptor)
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                failConnection(gatt, "Failed to enable temperature notifications")
                return
            }

            _connectedDeviceAddress.value = gatt.device.address
            connectDeferred?.complete(Result.success(Unit))
            connectDeferred = null

            temperatureCharacteristic?.let { characteristic ->
                gatt.readCharacteristic(characteristic)
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                parseTemperature(characteristic.value)?.let { parsed ->
                    _temperatureCelsius.value = parsed
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            parseTemperature(characteristic.value)?.let { parsed ->
                _temperatureCelsius.value = parsed
            }
        }
    }

    private fun failConnection(gatt: BluetoothGatt, message: String) {
        connectDeferred?.complete(Result.failure(IllegalStateException(message)))
        connectDeferred = null
        gatt.disconnect()
    }

    private fun parseTemperature(bytes: ByteArray?): Float? {
        if (bytes == null || bytes.isEmpty()) return null
        val raw = String(bytes, Charset.forName("UTF-8")).trim()
        if (raw.isEmpty() || raw == "--") return null
        return raw.toFloatOrNull()
    }

    private fun isNanoTempDevice(result: ScanResult): Boolean {
        val advertisedName = result.scanRecord?.deviceName
        val deviceName = result.device.name
        if (deviceName.equals(BleConstants.DEVICE_NAME, ignoreCase = true)) return true
        if (advertisedName.equals(BleConstants.DEVICE_NAME, ignoreCase = true)) return true

        val serviceUuids = result.scanRecord?.serviceUuids.orEmpty()
        return serviceUuids.any { parcelUuid ->
            parcelUuid.uuid == BleConstants.TEMPERATURE_SERVICE_UUID
        }
    }

    private fun resolveDeviceName(result: ScanResult): String {
        return result.device.name
            ?: result.scanRecord?.deviceName
            ?: BleConstants.DEVICE_NAME
    }
}
