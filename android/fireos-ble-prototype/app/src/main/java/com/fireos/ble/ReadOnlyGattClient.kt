package com.fireos.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class WatchConnectionState {
    DISCONNECTED,
    CONNECTING,
    DISCOVERING,
    READY,
}

data class WatchTelemetrySnapshot(
    val connectionState: WatchConnectionState = WatchConnectionState.DISCONNECTED,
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

    private var gatt: BluetoothGatt? = null
    private var queue: GattOperationQueue? = null

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        disconnect()
        _snapshot.value = WatchTelemetrySnapshot(connectionState = WatchConnectionState.CONNECTING)
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        queue?.clear()
        queue = null
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        _snapshot.value = _snapshot.value.copy(connectionState = WatchConnectionState.DISCONNECTED)
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(client: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                _snapshot.value = _snapshot.value.copy(connectionState = WatchConnectionState.DISCOVERING)
                client.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                queue?.clear()
                client.close()
                if (gatt === client) gatt = null
                _snapshot.value = _snapshot.value.copy(connectionState = WatchConnectionState.DISCONNECTED)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(client: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return
            val opQueue = GattOperationQueue { characteristic -> client.readCharacteristic(characteristic) }
            queue = opQueue
            _snapshot.value = _snapshot.value.copy(connectionState = WatchConnectionState.READY)

            val allowedChars = client.services
                .flatMap { it.characteristics }
                .filter { UuidAllowlist.isReadAllowed(it.uuid) }
            allowedChars.forEach { opQueue.enqueueRead(it) }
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
