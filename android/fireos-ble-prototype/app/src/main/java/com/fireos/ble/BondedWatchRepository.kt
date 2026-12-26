package com.fireos.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context

/** Resolves the already-bonded Fire-Boltt 162 without scanning or modifying bonds. */
class BondedWatchRepository(context: Context) {
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

    @SuppressLint("MissingPermission")
    fun findBondedWatch(targetAddress: String? = null, namePrefix: String = "FireBoltt 162"): BluetoothDevice? {
        val bonded = bluetoothManager.adapter?.bondedDevices.orEmpty()
        return bonded.firstOrNull { device ->
            val addressMatch = targetAddress != null && device.address.equals(targetAddress, ignoreCase = true)
            val nameMatch = device.name?.startsWith(namePrefix, ignoreCase = true) == true
            if (targetAddress != null) addressMatch else nameMatch
        }
    }
}
