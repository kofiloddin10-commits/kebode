package com.example.data.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ConnectionMode(val labelBn: String) {
    BLUETOOTH("ব্লুটুথ"),
    WIFI("ওয়াইফাই")
}

sealed interface ConnectionStatus {
    data object Disconnected : ConnectionStatus
    data class Connecting(val targetName: String) : ConnectionStatus
    data class Connected(val targetName: String, val mode: ConnectionMode) : ConnectionStatus
    data class Error(val message: String) : ConnectionStatus
}

data class PairedDeviceItem(
    val name: String,
    val address: String
)

enum class ModifierKey(val label: String, val hidBit: Int, val wireName: String) {
    CTRL("Ctrl", 0x01, "ctrl"),
    SHIFT("Shift", 0x02, "shift"),
    ALT("Alt", 0x04, "alt"),
    WIN("Win", 0x08, "win")
}

enum class MouseButton(val hidBit: Int, val wireName: String) {
    LEFT(0x01, "left"),
    RIGHT(0x02, "right"),
    MIDDLE(0x04, "middle")
}

enum class MediaAction(val label: String, val wireName: String, val hidKeyCode: Int) {
    VOL_DOWN("Vol-", "vol_down", 0x81),
    MUTE("Mute", "mute", 0x7F),
    VOL_UP("Vol+", "vol_up", 0x80),
    PREV("Prev", "prev", 0x00),
    PLAY_PAUSE("Play", "play_pause", 0x00),
    NEXT("Next", "next", 0x00)
}

data class LocalSettings(
    val wifiHost: String = "192.168.0.100",
    val wifiPort: Int = 5055,
    val touchpadSensitivity: Float = 1.6f,
    val hapticEnabled: Boolean = true,
    val darkTheme: Boolean = true,
    val preferredMode: ConnectionMode = ConnectionMode.WIFI
)
