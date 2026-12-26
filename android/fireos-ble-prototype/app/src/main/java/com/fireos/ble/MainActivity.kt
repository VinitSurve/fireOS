package com.fireos.ble

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.fireos.notification.FireOsNotificationCollector
import com.fireos.notification.NotificationAccessHelper
import com.fireos.notification.NotificationAccessState
import kotlinx.coroutines.launch

/**
 * Minimal read-only host Activity for the Phase 1 FireOS BLE prototype and Milestone 3A
 * offline notification collector diagnostics. Connects only on explicit user action and never writes to the watch.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var repository: BondedWatchRepository
    private lateinit var client: ReadOnlyGattClient
    private lateinit var notificationStatusView: TextView
    private lateinit var toggleCollectionButton: Button
    private lateinit var filterPresetButton: Button
    private lateinit var statusView: TextView

    private val requestConnectPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                connectBondedWatch()
            } else {
                statusView.text = "BLUETOOTH_CONNECT permission is required."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = BondedWatchRepository(this)
        client = ReadOnlyGattClient(this)

        notificationStatusView = TextView(this).apply { text = "Notification Collector (3A Offline): initializing..." }
        val openSettingsButton = Button(this).apply {
            text = "Open Notification Access Settings"
            setOnClickListener {
                startActivity(NotificationAccessHelper.createNotificationListenerSettingsIntent())
            }
        }
        toggleCollectionButton = Button(this).apply {
            text = "Enable Notification Collection"
            setOnClickListener {
                val next = !FireOsNotificationCollector.isCollectionEnabled()
                FireOsNotificationCollector.setCollectionEnabled(next)
            }
        }
        filterPresetButton = Button(this).apply {
            text = "Cycle Filter Mode"
            setOnClickListener {
                FireOsNotificationCollector.cycleFilterPreset()
            }
        }

        statusView = TextView(this).apply { text = "Status: DISCONNECTED" }
        val connectButton = Button(this).apply {
            text = "Connect (Read-Only)"
            setOnClickListener { ensurePermissionAndConnect() }
        }
        val disconnectButton = Button(this).apply {
            text = "Disconnect"
            setOnClickListener { client.disconnect() }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
            addView(openSettingsButton)
            addView(toggleCollectionButton)
            addView(filterPresetButton)
            addView(notificationStatusView)
            addView(connectButton)
            addView(disconnectButton)
            addView(statusView)
        }
        setContentView(ScrollView(this).apply { addView(layout) })

        lifecycleScope.launch {
            FireOsNotificationCollector.uiState.collect { ui ->
                toggleCollectionButton.text = if (ui.collectionEnabled) {
                    "Disable Notification Collection"
                } else {
                    "Enable Notification Collection"
                }
                filterPresetButton.text = "Filter: ${ui.filterPreset.label}"
                notificationStatusView.text = buildString {
                    appendLine("=== Notification Collector (3A Offline) ===")
                    appendLine("Notification Access: ${ui.accessState}")
                    appendLine("Listener Service Bound: ${ui.listenerBound}")
                    appendLine("Collection Enabled: ${ui.collectionEnabled}")
                    appendLine("Filter Mode: ${ui.filterPreset.label}")
                    appendLine(
                        "Stats: posted=${ui.stats.postedCount}, updated=${ui.stats.updatedCount}, " +
                            "removed=${ui.stats.removedCount}, filtered=${ui.stats.filteredCount}, " +
                            "dropped=${ui.stats.droppedCount}, active=${ui.stats.activeTrackedCount}, " +
                            "noOpDispatches=${FireOsNotificationCollector.noOpTransport.totalHandledCount()}"
                    )
                    if (ui.recentTelemetry.isNotEmpty()) {
                        appendLine("Recent Redacted Events (metadata only):")
                        ui.recentTelemetry.forEach { appendLine("  $it") }
                    }
                    appendLine()
                }
            }
        }

        lifecycleScope.launch {
            client.snapshot.collect { snap ->
                fun fmt(value: String?): String = when {
                    value == null -> "--"
                    value.isEmpty() -> "(empty)"
                    else -> value
                }
                statusView.text = buildString {
                    appendLine("State: ${snap.connectionState}")
                    snap.lastError?.let { appendLine("Error: $it") }
                    appendLine("Battery: ${snap.batteryPercent?.let { "$it%" } ?: "--"}")
                    appendLine("Manufacturer: ${fmt(snap.manufacturerName)}")
                    appendLine("Model: (0-byte empty on device; not retried)")
                    appendLine("Hardware: (0-byte empty on device; not retried)")
                    appendLine("Firmware: (0-byte empty on device; not retried)")
                    appendLine("Software: ${fmt(snap.softwareRevision)}")
                    appendLine("Sensor Location: ${fmt(snap.bodySensorLocation)}")
                    appendLine("GAP Name (0x2A00): ${fmt(snap.deviceName)}")
                    appendLine("Appearance (0x2A01): ${fmt(snap.appearance)}")
                    appendLine("PPCP (0x2A04): ${fmt(snap.preferredConnParams)}")
                    appendLine("CAR (0x2AA6): ${fmt(snap.centralAddrResolution)}")
                    appendLine("GATT Features (0x2B3A): ${fmt(snap.serverSupportedFeatures)}")
                    appendLine("Reg Cert (0x2A2A): ${fmt(snap.regulatoryCertHex)}")
                    appendLine("PnP ID (0x2A50): ${fmt(snap.pnpId)}")
                    appendLine("Battery CCCD (0x2A19/0x2902): ${fmt(snap.batteryCccdState)}")
                    appendLine("Battery Notify (local-only): registered=${snap.batteryPassiveNotifyRegistered}, count=${snap.batteryNotifyCount}, last=${snap.lastBatteryNotifyPercent?.let { "$it%" } ?: "--"}")
                    appendLine("HR CCCD (0x2A37/0x2902): ${fmt(snap.heartRateCccdState)}")
                    appendLine("HR Notify (local-only, cccdWrite=false): registered=${snap.hrPassiveNotifyRegistered}, count=${snap.hrNotifyCount}, last=${snap.lastHeartRateBpm?.let { "$it bpm" } ?: "--"} (${fmt(snap.lastHeartRateDetails)})")
                    if (snap.hrPacketLog.isNotEmpty()) {
                        appendLine("Recent HR Packets:")
                        snap.hrPacketLog.forEach { appendLine("  $it") }
                    }
                    if (snap.proprietaryReads.isNotEmpty()) {
                        appendLine()
                        appendLine("Vetted Proprietary READs (${snap.proprietaryReads.size}):")
                        snap.proprietaryReads.forEach { appendLine("  $it") }
                    }
                    if (snap.discoveredServices.isNotEmpty()) {
                        appendLine()
                        appendLine("GATT Inventory (${snap.discoveredServices.count { it.startsWith("SVC[") }} services):")
                        snap.discoveredServices.forEach { appendLine(it) }
                    }
                }
            }
        }
    }

    private fun ensurePermissionAndConnect() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestConnectPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
            return
        }
        connectBondedWatch()
    }

    private fun connectBondedWatch() {
        val watch = repository.findBondedWatch()
        if (watch == null) {
            statusView.text = "Bonded FireBoltt 162 not found."
            return
        }
        client.connect(watch)
    }

    override fun onResume() {
        super.onResume()
        val accessState: NotificationAccessState = NotificationAccessHelper.checkAccess(this)
        FireOsNotificationCollector.refreshAccessState(accessState)
    }

    override fun onDestroy() {
        client.disconnect()
        super.onDestroy()
    }
}
