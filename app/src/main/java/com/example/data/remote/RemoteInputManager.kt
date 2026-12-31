package com.example.data.remote

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.ConnectionMode
import com.example.data.model.ConnectionStatus
import com.example.data.model.MediaAction
import com.example.data.model.ModifierKey
import com.example.data.model.MouseButton
import com.example.data.model.PairedDeviceItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Unified input router switching cleanly between real Bluetooth HID and Wi-Fi TCP socket.
 */
class RemoteInputManager(context: Context) {
    private val appContext = context.applicationContext
    val bluetoothController = BluetoothHidController(appContext)
    val wifiController = WifiSocketController()

    private val _activeMode = MutableStateFlow(ConnectionMode.WIFI)
    val activeMode: StateFlow<ConnectionMode> = _activeMode.asStateFlow()

    val bluetoothStatus: StateFlow<ConnectionStatus> = bluetoothController.connectionStatus
    val wifiStatus: StateFlow<ConnectionStatus> = wifiController.connectionStatus
    val pairedDevices: StateFlow<List<PairedDeviceItem>> = bluetoothController.pairedDevices

    fun setMode(mode: ConnectionMode) {
        _activeMode.value = mode
    }

    fun currentStatus(): ConnectionStatus = when (_activeMode.value) {
        ConnectionMode.BLUETOOTH -> bluetoothStatus.value
        ConnectionMode.WIFI -> wifiStatus.value
    }

    fun isConnected(): Boolean = currentStatus() is ConnectionStatus.Connected

    suspend fun connectWifi(host: String, port: Int) {
        _activeMode.value = ConnectionMode.WIFI
        wifiController.connect(host, port)
    }

    fun connectBluetooth(address: String, name: String) {
        _activeMode.value = ConnectionMode.BLUETOOTH
        bluetoothController.connectToDevice(address, name)
    }

    suspend fun disconnectAll() {
        wifiController.disconnect()
        bluetoothController.disconnect()
    }

    fun refreshPairedDevices() = bluetoothController.refreshPairedDevices()

    suspend fun sendKey(keyName: String, modifiers: Set<ModifierKey>, haptic: Boolean) {
        if (haptic) pulse(14)
        when (_activeMode.value) {
            ConnectionMode.BLUETOOTH -> bluetoothController.sendKey(keyName, modifiers)
            ConnectionMode.WIFI -> wifiController.sendKey(keyName, modifiers)
        }
    }

    suspend fun sendText(text: String, haptic: Boolean) {
        if (haptic) pulse(18)
        when (_activeMode.value) {
            ConnectionMode.BLUETOOTH -> bluetoothController.sendText(text)
            ConnectionMode.WIFI -> wifiController.sendText(text)
        }
    }

    suspend fun sendMouseMove(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        when (_activeMode.value) {
            ConnectionMode.BLUETOOTH -> bluetoothController.sendMouseMove(dx, dy)
            ConnectionMode.WIFI -> wifiController.sendMouseMove(dx, dy)
        }
    }

    suspend fun sendMouseClick(button: MouseButton, haptic: Boolean) {
        if (haptic) pulse(16)
        when (_activeMode.value) {
            ConnectionMode.BLUETOOTH -> bluetoothController.sendMouseClick(button)
            ConnectionMode.WIFI -> wifiController.sendMouseClick(button)
        }
    }

    suspend fun sendScroll(dy: Int) {
        if (dy == 0) return
        when (_activeMode.value) {
            ConnectionMode.BLUETOOTH -> bluetoothController.sendMouseMove(0, 0, wheel = dy)
            ConnectionMode.WIFI -> wifiController.sendScroll(dy)
        }
    }

    suspend fun sendMedia(action: MediaAction, haptic: Boolean) {
        if (haptic) pulse(15)
        when (_activeMode.value) {
            ConnectionMode.BLUETOOTH -> {
                if (action.hidKeyCode != 0x00) {
                    bluetoothController.sendKey(action.wireName, emptySet())
                }
            }
            ConnectionMode.WIFI -> wifiController.sendMedia(action)
        }
    }

    fun release() {
        bluetoothController.release()
    }

    private fun pulse(durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Vibrator::class.java)
            } ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Device may lack vibrator hardware
        }
    }
}
