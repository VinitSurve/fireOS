package com.fireos.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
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
    val deviceName: String? = null,
    val appearance: String? = null,
    val preferredConnParams: String? = null,
    val centralAddrResolution: String? = null,
    val serverSupportedFeatures: String? = null,
    val regulatoryCertHex: String? = null,
    val pnpId: String? = null,
    val batteryCccdState: String? = null,
    val heartRateCccdState: String? = null,
    val batteryPassiveNotifyRegistered: Boolean = false,
    val batteryNotifyCount: Int = 0,
    val lastBatteryNotifyPercent: Int? = null,
    val hrPassiveNotifyRegistered: Boolean = false,
    val hrNotifyCount: Int = 0,
    val lastHeartRateBpm: Int? = null,
    val lastHeartRateDetails: String? = null,
    val hrPacketLog: List<String> = emptyList(),
    val discoveredServices: List<String> = emptyList(),
    val proprietaryReads: List<String> = emptyList(),
)

private sealed interface GattReadOp {
    val serviceUuid: UUID?
    val keyUuid: UUID

    data class CharRead(val ch: BluetoothGattCharacteristic) : GattReadOp {
        override val serviceUuid: UUID? get() = ch.service?.uuid
        override val keyUuid: UUID get() = ch.uuid
    }

    data class DescRead(val desc: BluetoothGattDescriptor) : GattReadOp {
        override val serviceUuid: UUID? get() = desc.characteristic?.service?.uuid
        override val keyUuid: UUID get() = desc.uuid
    }
}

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
    private var connectedMac: String? = null

    @Volatile
    private var queue: GattOperationQueue<GattReadOp>? = null

    private val registeredLocalNotifyChars = mutableListOf<BluetoothGattCharacteristic>()

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        synchronized(lock) {
            closeGattLocked()
            connectedMac = device.address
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
        connectedMac = null
        val current = gatt
        gatt = null
        if (current != null) {
            registeredLocalNotifyChars.forEach { ch ->
                runCatching { current.setCharacteristicNotification(ch, false) }
            }
            registeredLocalNotifyChars.clear()
            current.disconnect()
            current.close()
        } else {
            registeredLocalNotifyChars.clear()
        }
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
                        connectedMac = null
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

            val opQueue = GattOperationQueue<GattReadOp>(
                serviceUuidOf = { op -> op.serviceUuid },
                charUuidOf = { op -> op.keyUuid },
                dispatchRead = { op ->
                    when (op) {
                        is GattReadOp.CharRead -> client.readCharacteristic(op.ch)
                        is GattReadOp.DescRead -> client.readDescriptor(op.desc)
                    }
                },
                canEnqueue = { op ->
                    when (op) {
                        is GattReadOp.CharRead -> UuidAllowlist.isReadAllowed(op.serviceUuid, op.ch.uuid)
                        is GattReadOp.DescRead -> UuidAllowlist.isDescriptorReadAllowed(
                            op.serviceUuid,
                            op.desc.characteristic?.uuid,
                            op.desc.uuid,
                        )
                    }
                },
            )
            queue = opQueue

            val summaryLines = mutableListOf<String>()
            client.services.forEachIndexed { idx, service ->
                Log.i("FireOSBle", "SVC[$idx] uuid=${service.uuid} type=${service.type}")
                summaryLines.add("SVC[$idx] ${service.uuid}")
                service.characteristics.forEach { ch ->
                    val props = GattParsers.formatProperties(ch.properties)
                    val descs = ch.descriptors.joinToString(",") { it.uuid.toString() }
                    Log.i("FireOSBle", "  CHR uuid=${ch.uuid} props=[$props] descs=[$descs]")
                    summaryLines.add("  CHR ${ch.uuid} [$props]")
                }
            }

            // Register local-only passive listeners on 0x2A19 and 0x2A37 (strictly no 0x2902 CCCD writes).
            val batteryChar = client.getService(UuidAllowlist.BATTERY_SERVICE)
                ?.getCharacteristic(UuidAllowlist.BATTERY_LEVEL)
            val batteryLocalNotifyOk = registerLocalNotify(client, batteryChar)

            val hrChar = client.getService(UuidAllowlist.HEART_RATE_SERVICE)
                ?.getCharacteristic(UuidAllowlist.HEART_RATE_MEASUREMENT)
            val hrLocalNotifyOk = registerLocalNotify(client, hrChar)

            // Skip standard characteristics verified empty in Runs 1-2, plus legacy OTA chars
            // (FFD3/FFD4) that return ATT 0x0A (status=10) on Realtek protocolType=0x0014.
            val skippedProbeReads = setOf(
                UuidAllowlist.MODEL_NUMBER,
                UuidAllowlist.HARDWARE_REVISION,
                UuidAllowlist.FIRMWARE_REVISION,
                UuidAllowlist.FFD3_PATCH_VERSION,
                UuidAllowlist.FFD4_APP_VERSION,
            )
            val charReads = client.services
                .flatMap { service -> service.characteristics }
                .filter { ch ->
                    UuidAllowlist.isReadAllowed(ch.service?.uuid, ch.uuid) && ch.uuid !in skippedProbeReads
                }
                .map { GattReadOp.CharRead(it) }
            val descReads = client.services
                .flatMap { service -> service.characteristics }
                .flatMap { ch -> ch.descriptors }
                .filter { desc ->
                    UuidAllowlist.isDescriptorReadAllowed(
                        desc.characteristic?.service?.uuid,
                        desc.characteristic?.uuid,
                        desc.uuid,
                    )
                }
                .map { GattReadOp.DescRead(it) }
            val allReads = charReads + descReads
            _snapshot.value = _snapshot.value.copy(
                connectionState = WatchConnectionState.READY,
                batteryPassiveNotifyRegistered = batteryLocalNotifyOk,
                hrPassiveNotifyRegistered = hrLocalNotifyOk,
                discoveredServices = summaryLines,
                proprietaryReads = emptyList(),
            )
            Log.i("FireOSBle", "Services discovered=${client.services.size}, queuedReads=${allReads.size} (chars=${charReads.size}, descs=${descReads.size})")
            allReads.forEach { opQueue.enqueueRead(it) }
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

        @Deprecated("Required for API < 33")
        override fun onDescriptorRead(
            client: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                val payload = descriptor.value ?: ByteArray(0)
                handleDescriptorRead(descriptor, status, payload)
            }
        }

        override fun onDescriptorRead(
            client: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
            value: ByteArray,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                handleDescriptorRead(descriptor, status, value)
            }
        }

        @Deprecated("Required for API < 33")
        override fun onCharacteristicChanged(
            client: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                val payload = characteristic.value ?: ByteArray(0)
                handleCharacteristicChanged(characteristic.uuid, payload)
            }
        }

        override fun onCharacteristicChanged(
            client: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                handleCharacteristicChanged(characteristic.uuid, value)
            }
        }

        private fun handleDescriptorRead(
            descriptor: BluetoothGattDescriptor,
            status: Int,
            value: ByteArray,
        ) {
            val charUuid = descriptor.characteristic?.uuid
            val state = if (status == BluetoothGatt.GATT_SUCCESS) {
                GattParsers.parseCccdState(value) ?: "raw=[${GattParsers.formatHexBytes(value)}]"
            } else {
                "err=$status"
            }
            Log.i(
                "FireOSBle",
                "DescRead char=$charUuid desc=${descriptor.uuid} status=$status bytes=${value.size} hex=[${GattParsers.formatHexBytes(value)}] state=\"$state\"",
            )
            val current = _snapshot.value
            _snapshot.value = when (charUuid) {
                UuidAllowlist.BATTERY_LEVEL -> current.copy(batteryCccdState = state)
                UuidAllowlist.HEART_RATE_MEASUREMENT -> current.copy(heartRateCccdState = state)
                else -> current
            }
            queue?.onReadCompleted(descriptor.uuid)
        }

        private fun handleCharacteristicChanged(uuid: UUID, value: ByteArray) {
            val hex = GattParsers.formatHexBytes(value)
            if (uuid == UuidAllowlist.BATTERY_LEVEL) {
                val pct = GattParsers.parseBatteryLevel(value)
                Log.i("FireOSBle", "Notify uuid=$uuid bytes=${value.size} hex=[$hex] percent=$pct")
                val current = _snapshot.value
                _snapshot.value = current.copy(
                    batteryPercent = pct ?: current.batteryPercent,
                    batteryNotifyCount = current.batteryNotifyCount + 1,
                    lastBatteryNotifyPercent = pct,
                )
            } else if (uuid == UuidAllowlist.HEART_RATE_MEASUREMENT) {
                val parsed = GattParsers.parseHeartRateMeasurement(value)
                val details = if (parsed != null) {
                    val width = if (parsed.is16Bit) "16b" else "8b"
                    val energyPart = parsed.energyExpendedKj?.let { " energy=${it}kJ" } ?: ""
                    val rrPart = if (parsed.rrIntervalsRaw.isNotEmpty()) " rr=${parsed.rrIntervalsRaw}" else ""
                    "$width contact=${parsed.sensorContact}$energyPart$rrPart"
                } else {
                    "invalid_payload"
                }
                Log.i(
                    "FireOSBle",
                    "Notify uuid=$uuid bytes=${value.size} hex=[$hex] bpm=${parsed?.bpm} details=\"$details\"",
                )
                val current = _snapshot.value
                val newCount = current.hrNotifyCount + 1
                val entry = "#$newCount: ${parsed?.bpm?.let { "$it bpm" } ?: "invalid"} [$hex] ($details)"
                val updatedLog = (current.hrPacketLog + entry).takeLast(12)
                _snapshot.value = current.copy(
                    hrNotifyCount = newCount,
                    lastHeartRateBpm = parsed?.bpm ?: current.lastHeartRateBpm,
                    lastHeartRateDetails = details,
                    hrPacketLog = updatedLog,
                )
            }
        }

        @SuppressLint("MissingPermission")
        private fun registerLocalNotify(
            client: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic?,
        ): Boolean {
            if (characteristic == null ||
                !UuidAllowlist.isLocalNotifyAllowed(characteristic.service?.uuid, characteristic.uuid)
            ) {
                return false
            }
            val enabled = client.setCharacteristicNotification(characteristic, true)
            if (enabled) {
                synchronized(lock) { registeredLocalNotifyChars.add(characteristic) }
            }
            Log.i(
                "FireOSBle",
                "PassiveNotifyLocal uuid=${characteristic.uuid} enabled=$enabled cccdWrite=false",
            )
            return enabled
        }

        private fun handleRead(uuid: UUID, status: Int, value: ByteArray) {
            Log.i("FireOSBle", "Read uuid=$uuid status=$status bytes=${value.size}")
            if (uuid in UuidAllowlist.VETTED_PROPRIETARY_CHARACTERISTICS) {
                val summary = if (status == BluetoothGatt.GATT_SUCCESS) {
                    GattParsers.summarizeProprietaryPayload(value, connectedMac)
                } else {
                    ProprietaryReadSummary(bytes = 0, hex = "(err=$status)", ascii = null, redacted = false)
                }
                val shortId = uuid.toString().substring(4, 8).uppercase()
                val decodedNote = if (status == BluetoothGatt.GATT_SUCCESS && !summary.redacted) {
                    decodeProprietarySummary(uuid, value)
                } else {
                    null
                }
                val asciiPart = summary.ascii?.let { " ascii=\"$it\"" } ?: ""
                val decodedPart = decodedNote?.let { " decoded=\"$it\"" } ?: ""
                Log.i(
                    "FireOSBle",
                    "PropRead uuid=$uuid status=$status bytes=${summary.bytes} hex=[${summary.hex}]$asciiPart$decodedPart",
                )
                val line = "0x$shortId (status=$status, ${summary.bytes}B): ${summary.hex}$asciiPart$decodedPart"
                val current = _snapshot.value
                _snapshot.value = current.copy(proprietaryReads = current.proprietaryReads + line)
            } else if (status == BluetoothGatt.GATT_SUCCESS) {
                val hex = GattParsers.formatHexBytes(value)
                val current = _snapshot.value
                val updated = when (uuid) {
                    UuidAllowlist.BATTERY_LEVEL -> current.copy(batteryPercent = GattParsers.parseBatteryLevel(value))
                    UuidAllowlist.MANUFACTURER_NAME -> current.copy(manufacturerName = GattParsers.parseUtf8String(value))
                    UuidAllowlist.MODEL_NUMBER -> current.copy(modelNumber = GattParsers.parseUtf8String(value))
                    UuidAllowlist.HARDWARE_REVISION -> current.copy(hardwareRevision = GattParsers.parseUtf8String(value))
                    UuidAllowlist.FIRMWARE_REVISION -> current.copy(firmwareRevision = GattParsers.parseUtf8String(value))
                    UuidAllowlist.SOFTWARE_REVISION -> current.copy(softwareRevision = GattParsers.parseUtf8String(value))
                    UuidAllowlist.BODY_SENSOR_LOCATION -> current.copy(bodySensorLocation = GattParsers.parseBodySensorLocation(value))
                    UuidAllowlist.DEVICE_NAME -> current.copy(deviceName = GattParsers.parseUtf8String(value))
                    UuidAllowlist.APPEARANCE -> current.copy(appearance = GattParsers.parseAppearance(value) ?: hex)
                    UuidAllowlist.PPCP -> current.copy(preferredConnParams = GattParsers.parsePreferredConnectionParams(value) ?: hex)
                    UuidAllowlist.CENTRAL_ADDRESS_RESOLUTION -> current.copy(centralAddrResolution = GattParsers.parseCentralAddressResolution(value) ?: hex)
                    UuidAllowlist.SERVER_SUPPORTED_FEATURES -> current.copy(serverSupportedFeatures = GattParsers.parseServerSupportedFeatures(value) ?: hex)
                    UuidAllowlist.REGULATORY_CERT_LIST -> current.copy(regulatoryCertHex = hex)
                    UuidAllowlist.PNP_ID -> current.copy(pnpId = GattParsers.parsePnpId(value) ?: hex)
                    else -> current
                }
                _snapshot.value = updated
                Log.i("FireOSBle", "StdRead uuid=$uuid status=$status bytes=${value.size} hex=[$hex]")
            } else {
                Log.i("FireOSBle", "StdRead uuid=$uuid status=$status bytes=0 hex=[(err=$status)]")
            }
            queue?.onReadCompleted(uuid)
        }

        private fun decodeProprietarySummary(uuid: UUID, payload: ByteArray): String? = when (uuid) {
            UuidAllowlist.FFF3_DFU_INFO -> GattParsers.parseRealtekProtocolType(payload)
                ?.let { "Realtek protocolType=0x%04X".format(it) }
            UuidAllowlist.FFF1_DEVICE_INFO -> GattParsers.parseRealtekDeviceInfoX0014(payload)
                ?.let {
                    "ic=${it.icFamily}(0x%02X) spec=${it.specVersion} flags=0x%02X buf=${it.otaTempBufferSize} mtu=${it.mtu}".format(
                        it.icType,
                        it.featureFlags,
                    )
                }
            UuidAllowlist.FFE0_DFU_INFO -> GattParsers.parseRealtekImageVersions(payload)
                ?.let { "bank=0x%02X images=${it.entries.size}".format(it.bankIndicator) }
            UuidAllowlist.FFF4_DFU_INFO -> GattParsers.parseRealtekImageSectionSizes(payload)
                ?.let { "sections=${it.entries.size}" }
            else -> null
        }
    }
}
