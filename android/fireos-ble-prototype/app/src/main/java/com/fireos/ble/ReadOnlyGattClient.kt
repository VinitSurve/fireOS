package com.fireos.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class WatchConnectionState {
    DISCONNECTED,
    CONNECTING,
    DISCOVERING,
    READY,
    ERROR,
}

data class WatchTelemetrySnapshot(
    val connectionState: WatchConnectionState = WatchConnectionState.DISCONNECTED,
    val lastError: String? = null,
    val batteryPercent: Int? = null,
    val manufacturerName: String? = null,
    val modelNumber: String? = null,
    val hardwareRevision: String? = null,
    val firmwareRevision: String? = null,
    val softwareRevision: String? = null,
    val bodySensorLocation: String? = null,
)

/**
 * Secondary read-only BluetoothGatt client designed to coexist with Da Fit.
 * Never calls writeCharacteristic, writeDescriptor, or createBond/removeBond.
 */
class ReadOnlyGattClient(private val context: Context) {
    private val _snapshot = MutableStateFlow(WatchTelemetrySnapshot())
    val snapshot: StateFlow<WatchTelemetrySnapshot> = _snapshot.asStateFlow()

    private val lock = Any()

    @Volatile
    private var gatt: BluetoothGatt? = null

    @Volatile
    private var queue: GattOperationQueue<BluetoothGattCharacteristic>? = null

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        synchronized(lock) {
            closeGattLocked()
            _snapshot.value = WatchTelemetrySnapshot(connectionState = WatchConnectionState.CONNECTING)
            gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        synchronized(lock) {
            closeGattLocked()
            _snapshot.value = _snapshot.value.copy(connectionState = WatchConnectionState.DISCONNECTED)
        }
    }

    @SuppressLint("MissingPermission")
    private fun closeGattLocked() {
        queue?.clear()
        queue = null
        val current = gatt
        gatt = null
        current?.disconnect()
        current?.close()
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(client: BluetoothGatt, status: Int, newState: Int) {
            if (gatt !== client) {
                client.close()
                return
            }
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                _snapshot.value = _snapshot.value.copy(
                    connectionState = WatchConnectionState.DISCOVERING,
                    lastError = null,
                )
                if (!client.discoverServices()) {
                    synchronized(lock) { closeGattLocked() }
                    _snapshot.value = _snapshot.value.copy(
                        connectionState = WatchConnectionState.ERROR,
                        lastError = "discoverServices() returned false",
                    )
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                synchronized(lock) {
                    if (gatt === client) {
                        queue?.clear()
                        queue = null
                        gatt = null
                    }
                    client.close()
                }
                _snapshot.value = _snapshot.value.copy(
                    connectionState = if (status == BluetoothGatt.GATT_SUCCESS) {
                        WatchConnectionState.DISCONNECTED
                    } else {
                        WatchConnectionState.ERROR
                    },
                    lastError = if (status == BluetoothGatt.GATT_SUCCESS) null else "GATT status=$status",
                )
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(client: BluetoothGatt, status: Int) {
            if (gatt !== client) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                synchronized(lock) { closeGattLocked() }
                _snapshot.value = _snapshot.value.copy(
                    connectionState = WatchConnectionState.ERROR,
                    lastError = "onServicesDiscovered status=$status",
                )
                return
            }

            val opQueue = GattOperationQueue<BluetoothGattCharacteristic>(
                serviceUuidOf = { ch -> ch.service?.uuid },
                charUuidOf = { ch -> ch.uuid },
                dispatchRead = { characteristic -> client.readCharacteristic(characteristic) },
            )
            queue = opQueue
            _snapshot.value = _snapshot.value.copy(connectionState = WatchConnectionState.READY)

            val allowed = client.services
                .flatMap { service -> service.characteristics }
                .filter { ch -> UuidAllowlist.isReadAllowed(ch.service?.uuid, ch.uuid) }
            Log.i("FireOSBle", "Services discovered=${client.services.size}, queuedReads=${allowed.size}")
            allowed.forEach { opQueue.enqueueRead(it) }
        }

        @Deprecated("Required for API < 33")
        override fun onCharacteristicRead(
            client: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            @Suppress("DEPRECATION")
            val payload = characteristic.value ?: ByteArray(0)
            handleRead(characteristic.uuid, status, payload)
        }

        override fun onCharacteristicRead(
            client: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                handleRead(characteristic.uuid, status, value)
            }
        }

        private fun handleRead(uuid: UUID, status: Int, value: ByteArray) {
            Log.i("FireOSBle", "Read uuid=$uuid status=$status bytes=${value.size}")
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val current = _snapshot.value
                _snapshot.value = when (uuid) {
                    UuidAllowlist.BATTERY_LEVEL -> current.copy(batteryPercent = GattParsers.parseBatteryLevel(value))
                    UuidAllowlist.MANUFACTURER_NAME -> current.copy(manufacturerName = GattParsers.parseUtf8String(value))
                    UuidAllowlist.MODEL_NUMBER -> current.copy(modelNumber = GattParsers.parseUtf8String(value))
                    UuidAllowlist.HARDWARE_REVISION -> current.copy(hardwareRevision = GattParsers.parseUtf8String(value))
                    UuidAllowlist.FIRMWARE_REVISION -> current.copy(firmwareRevision = GattParsers.parseUtf8String(value))
                    UuidAllowlist.SOFTWARE_REVISION -> current.copy(softwareRevision = GattParsers.parseUtf8String(value))
                    UuidAllowlist.BODY_SENSOR_LOCATION -> current.copy(bodySensorLocation = GattParsers.parseBodySensorLocation(value))
                    else -> current
                }
            }
            queue?.onReadCompleted(uuid)
        }
    }
}
