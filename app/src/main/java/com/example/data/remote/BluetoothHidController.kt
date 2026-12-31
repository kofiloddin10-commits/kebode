package com.example.data.remote

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.model.ConnectionMode
import com.example.data.model.ConnectionStatus
import com.example.data.model.ModifierKey
import com.example.data.model.MouseButton
import com.example.data.model.PairedDeviceItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

class BluetoothHidController(context: Context) {
    private val appContext = context.applicationContext
    private val bluetoothManager = appContext.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val executor = Executors.newSingleThreadExecutor()

    private var hidDevice: BluetoothHidDevice? = null
    private var hostDevice: BluetoothDevice? = null
    private var isAppRegistered = false

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<PairedDeviceItem>>(emptyList())
    val pairedDevices: StateFlow<List<PairedDeviceItem>> = _pairedDevices.asStateFlow()

    fun hasRequiredPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothAvailable(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = try {
        bluetoothAdapter?.isEnabled == true
    } catch (_: SecurityException) {
        false
    }

    fun isHidSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        if (!hasRequiredPermission() || bluetoothAdapter == null) {
            _pairedDevices.value = emptyList()
            return
        }
        try {
            val bonded = bluetoothAdapter.bondedDevices.orEmpty()
            _pairedDevices.value = bonded
                .map { device ->
                    val safeName = try {
                        device.name?.takeIf { it.isNotBlank() } ?: "Unknown Device"
                    } catch (_: SecurityException) {
                        "Paired Device"
                    }
                    PairedDeviceItem(name = safeName, address = device.address)
                }
                .sortedBy { it.name.lowercase() }
        } catch (e: SecurityException) {
            Log.w("BluetoothHid", "Permission denied listing paired devices: ${e.message}")
            _pairedDevices.value = emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(deviceAddress: String, displayName: String) {
        if (!isHidSupported()) {
            _connectionStatus.value = ConnectionStatus.Error(
                "ব্লুটুথ কিবোর্ড (HID) ব্যবহার করতে Android 9 বা তার উপরের ভার্সন প্রয়োজন।"
            )
            return
        }
        if (!hasRequiredPermission()) {
            _connectionStatus.value = ConnectionStatus.Error(
                "ব্লুটুথ পারমিশন দেওয়া হয়নি। প্রথমে অনুমতি দিন।"
            )
            return
        }
        if (bluetoothAdapter == null || !isBluetoothEnabled()) {
            _connectionStatus.value = ConnectionStatus.Error(
                "ফোনের ব্লুটুথ চালু করে ল্যাপটপের সাথে পেয়ার করুন।"
            )
            return
        }

        _connectionStatus.value = ConnectionStatus.Connecting(displayName)
        try {
            val target = bluetoothAdapter.getRemoteDevice(deviceAddress)
            hostDevice = target
            if (hidDevice != null && isAppRegistered) {
                val started = hidDevice?.connect(target) == true
                if (!started) {
                    _connectionStatus.value = ConnectionStatus.Error(
                        "$displayName এর সাথে সংযোগ শুরু করা যায়নি।"
                    )
                }
                return
            }

            bluetoothAdapter.getProfileProxy(
                appContext,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                        if (profile != BluetoothProfile.HID_DEVICE || proxy !is BluetoothHidDevice) {
                            _connectionStatus.value = ConnectionStatus.Error(
                                "Bluetooth HID প্রোফাইল পাওয়া যায়নি।"
                            )
                            return
                        }
                        hidDevice = proxy
                        registerHidAndConnect(proxy, target, displayName)
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        hidDevice = null
                        isAppRegistered = false
                        _connectionStatus.value = ConnectionStatus.Disconnected
                    }
                },
                BluetoothProfile.HID_DEVICE
            )
        } catch (e: SecurityException) {
            _connectionStatus.value = ConnectionStatus.Error(
                "ব্লুটুথ নিরাপত্তা অনুমতি ব্যর্থ হয়েছে: ${e.localizedMessage ?: ""}"
            )
        } catch (e: Exception) {
            _connectionStatus.value = ConnectionStatus.Error(
                "ব্লুটুথ সংযোগ ত্রুটি: ${e.localizedMessage ?: "Unknown"}"
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidAndConnect(
        proxy: BluetoothHidDevice,
        target: BluetoothDevice,
        displayName: String
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "KeyLink PC",
            "Wireless Keyboard and Touchpad",
            "KeyLink",
            BluetoothHidDevice.SUBCLASS1_COMBO,
            HidDescriptors.COMPOSITE_KEYBOARD_MOUSE
        )
        try {
            proxy.registerApp(
                sdp,
                null,
                null,
                executor,
                object : BluetoothHidDevice.Callback() {
                    override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                        isAppRegistered = registered
                        if (registered) {
                            try {
                                val started = proxy.connect(target)
                                if (!started) {
                                    _connectionStatus.value = ConnectionStatus.Error(
                                        "$displayName এ কানেক্ট করা যায়নি। ল্যাপটপ থেকে পেয়ারিং চেক করুন।"
                                    )
                                }
                            } catch (e: SecurityException) {
                                _connectionStatus.value = ConnectionStatus.Error(
                                    "ব্লুটুথ কানেক্ট অনুমতি নেই।"
                                )
                            }
                        } else {
                            _connectionStatus.value = ConnectionStatus.Disconnected
                        }
                    }

                    override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
                        when (state) {
                            BluetoothProfile.STATE_CONNECTED -> {
                                hostDevice = device
                                val label = try {
                                    device?.name?.takeIf { it.isNotBlank() } ?: displayName
                                } catch (_: SecurityException) {
                                    displayName
                                }
                                _connectionStatus.value = ConnectionStatus.Connected(
                                    label,
                                    ConnectionMode.BLUETOOTH
                                )
                            }
                            BluetoothProfile.STATE_CONNECTING -> {
                                _connectionStatus.value = ConnectionStatus.Connecting(displayName)
                            }
                            BluetoothProfile.STATE_DISCONNECTED -> {
                                _connectionStatus.value = ConnectionStatus.Disconnected
                            }
                        }
                    }
                }
            )
        } catch (e: SecurityException) {
            _connectionStatus.value = ConnectionStatus.Error("Bluetooth HID রেজিস্টার করা যায়নি।")
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun sendKey(keyName: String, modifiers: Set<ModifierKey>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val device = hostDevice ?: return
        val proxy = hidDevice ?: return
        val resolved = HidDescriptors.resolveKey(keyName) ?: return

        var modByte = 0
        modifiers.forEach { modByte = modByte or it.hidBit }
        if (resolved.needsShift) {
            modByte = modByte or ModifierKey.SHIFT.hidBit
        }

        val pressReport = byteArrayOf(
            modByte.toByte(), 0x00, resolved.usageId.toByte(), 0x00, 0x00, 0x00, 0x00, 0x00
        )
        val releaseReport = ByteArray(8)
        try {
            proxy.sendReport(device, HidDescriptors.KEYBOARD_REPORT_ID, pressReport)
            delay(18)
            proxy.sendReport(device, HidDescriptors.KEYBOARD_REPORT_ID, releaseReport)
        } catch (e: SecurityException) {
            Log.w("BluetoothHid", "Failed to send key report: ${e.message}")
        }
    }

    suspend fun sendText(text: String) {
        for (ch in text) {
            val hidKey = HidDescriptors.lookupChar(ch) ?: continue
            val mods = if (hidKey.needsShift) setOf(ModifierKey.SHIFT) else emptySet()
            sendKey(ch.toString(), mods)
            delay(12)
        }
    }

    @SuppressLint("MissingPermission")
    fun sendMouseMove(dx: Int, dy: Int, wheel: Int = 0, buttonsMask: Int = 0) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val device = hostDevice ?: return
        val proxy = hidDevice ?: return
        val clampedDx = dx.coerceIn(-127, 127).toByte()
        val clampedDy = dy.coerceIn(-127, 127).toByte()
        val clampedWheel = wheel.coerceIn(-127, 127).toByte()
        val report = byteArrayOf(buttonsMask.toByte(), clampedDx, clampedDy, clampedWheel)
        try {
            proxy.sendReport(device, HidDescriptors.MOUSE_REPORT_ID, report)
        } catch (e: SecurityException) {
            Log.w("BluetoothHid", "Failed to send mouse report: ${e.message}")
        }
    }

    suspend fun sendMouseClick(button: MouseButton) {
        sendMouseMove(0, 0, 0, button.hidBit)
        delay(24)
        sendMouseMove(0, 0, 0, 0)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                hostDevice?.let { hidDevice?.disconnect(it) }
                if (isAppRegistered) {
                    hidDevice?.unregisterApp()
                    isAppRegistered = false
                }
            } catch (e: SecurityException) {
                Log.w("BluetoothHid", "Error disconnecting HID: ${e.message}")
            }
        }
        hostDevice = null
        _connectionStatus.value = ConnectionStatus.Disconnected
    }

    fun release() {
        disconnect()
        try {
            bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice)
        } catch (_: Exception) {
            // Safe cleanup
        }
        executor.shutdown()
    }
}
