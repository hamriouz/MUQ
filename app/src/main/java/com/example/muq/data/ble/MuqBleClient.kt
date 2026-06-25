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
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Build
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
import kotlin.coroutines.resume

/**
 * Low-level BLE client for the Arduino Nano 33 IoT "Nano33IOT-Live" peripheral.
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
    private var liveDataCharacteristic: BluetoothGattCharacteristic? = null
    private var controlCharacteristic: BluetoothGattCharacteristic? = null
    private var connectDeferred: CompletableDeferred<Result<Unit>>? = null
    private var writeDeferred: CompletableDeferred<Result<Unit>>? = null

    private val _connectedDeviceAddress = MutableStateFlow<String?>(null)
    val connectedDeviceAddress: StateFlow<String?> = _connectedDeviceAddress.asStateFlow()

    private val _liveData = MutableStateFlow<BleLiveData?>(null)
    val liveData: StateFlow<BleLiveData?> = _liveData.asStateFlow()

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
                    if (!isTargetDevice(result)) return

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

    suspend fun setRelayActive(active: Boolean): Result<Unit> {
        if (_connectedDeviceAddress.value == null) {
            return Result.failure(IllegalStateException("Not connected to a device"))
        }

        val gatt = bluetoothGatt
            ?: return Result.failure(IllegalStateException("BLE connection is not active"))

        val characteristic = controlCharacteristic
            ?: return Result.failure(
                IllegalStateException("Relay control is not available on this device")
            )

        return withContext(Dispatchers.Main) {
            try {
                withTimeout(BleConstants.WRITE_TIMEOUT_MS) {
                    val deferred = CompletableDeferred<Result<Unit>>()
                    writeDeferred = deferred

                    val command = if (active) BleConstants.RELAY_ON else BleConstants.RELAY_OFF
                    if (!writeControlPayload(gatt, characteristic, command)) {
                        writeDeferred = null
                        return@withTimeout Result.failure(
                            IllegalStateException("Failed to send relay command")
                        )
                    }

                    deferred.await()
                }
            } catch (error: Exception) {
                writeDeferred = null
                Result.failure(
                    error as? Exception ?: Exception(error.message ?: "Relay command timed out")
                )
            }
        }
    }

    private fun buildControlPayload(command: Byte): ByteArray =
        ByteArray(BleConstants.CONTROL_PAYLOAD_BYTES).also { payload ->
            payload[0] = command
        }

    private fun writeControlPayload(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        command: Byte
    ): Boolean {
        val payload = buildControlPayload(command)
        val writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, payload, writeType) ==
                BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = payload
            @Suppress("DEPRECATION")
            characteristic.writeType = writeType
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    private fun closeGatt() {
        connectDeferred?.complete(Result.failure(IllegalStateException("Connection closed")))
        connectDeferred = null
        writeDeferred?.complete(Result.failure(IllegalStateException("Connection closed")))
        writeDeferred = null
        liveDataCharacteristic = null
        controlCharacteristic = null
        bluetoothGatt?.let { gatt ->
            gatt.disconnect()
            gatt.close()
        }
        bluetoothGatt = null
        _connectedDeviceAddress.value = null
        _liveData.value = null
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
                        _liveData.value = null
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
                    liveDataCharacteristic = null
                    controlCharacteristic = null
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

            val service = gatt.getService(BleConstants.LIVE_SERVICE_UUID)
            val liveCharacteristic = service?.getCharacteristic(BleConstants.LIVE_DATA_CHARACTERISTIC_UUID)
            val relayControlCharacteristic = service?.getCharacteristic(BleConstants.CONTROL_CHARACTERISTIC_UUID)

            if (liveCharacteristic == null) {
                failConnection(gatt, "Live data characteristic not found on ${BleConstants.DEVICE_NAME}")
                return
            }
            if (relayControlCharacteristic == null) {
                failConnection(gatt, "Relay control characteristic not found on ${BleConstants.DEVICE_NAME}")
                return
            }

            liveDataCharacteristic = liveCharacteristic
            controlCharacteristic = relayControlCharacteristic
            gatt.setCharacteristicNotification(liveCharacteristic, true)

            val descriptor = liveCharacteristic.getDescriptor(BleConstants.CLIENT_CHARACTERISTIC_CONFIG_UUID)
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
                failConnection(gatt, "Failed to enable live data notifications")
                return
            }

            _connectedDeviceAddress.value = gatt.device.address
            connectDeferred?.complete(Result.success(Unit))
            connectDeferred = null

            liveDataCharacteristic?.let { characteristic ->
                gatt.readCharacteristic(characteristic)
            }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (characteristic.uuid != BleConstants.CONTROL_CHARACTERISTIC_UUID) return

            val result = if (status == BluetoothGatt.GATT_SUCCESS) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Relay command failed with status $status"))
            }
            writeDeferred?.complete(result)
            writeDeferred = null
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                applyLivePayload(characteristic.value)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            applyLivePayload(characteristic.value)
        }
    }

    private fun failConnection(gatt: BluetoothGatt, message: String) {
        connectDeferred?.complete(Result.failure(IllegalStateException(message)))
        connectDeferred = null
        gatt.disconnect()
    }

    private fun applyLivePayload(bytes: ByteArray?) {
        BleLiveDataParser.parse(bytes)?.let { parsed ->
            _liveData.value = parsed
        }
    }

    private fun isTargetDevice(result: ScanResult): Boolean {
        val advertisedName = result.scanRecord?.deviceName
        val deviceName = result.device.name
        if (deviceName.equals(BleConstants.DEVICE_NAME, ignoreCase = true)) return true
        if (advertisedName.equals(BleConstants.DEVICE_NAME, ignoreCase = true)) return true

        val serviceUuids = result.scanRecord?.serviceUuids.orEmpty()
        return serviceUuids.any { parcelUuid ->
            parcelUuid.uuid == BleConstants.LIVE_SERVICE_UUID
        }
    }

    private fun resolveDeviceName(result: ScanResult): String {
        return result.device.name
            ?: result.scanRecord?.deviceName
            ?: BleConstants.DEVICE_NAME
    }
}
