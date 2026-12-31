package com.example.data.remote

/**
 * Standard USB HID composite descriptor:
 * - Report ID 1: Keyboard (8-byte boot-compatible layout: modifier, reserved, 6 keycodes)
 * - Report ID 2: Mouse (4 bytes: buttons, dx, dy, wheel)
 */
object HidDescriptors {
    const val KEYBOARD_REPORT_ID: Int = 1
    const val MOUSE_REPORT_ID: Int = 2

    val COMPOSITE_KEYBOARD_MOUSE: ByteArray = byteArrayOf(
        // Keyboard (Report ID 1)
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x06.toByte(), // Usage (Keyboard)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), KEYBOARD_REPORT_ID.toByte(), // Report ID (1)
        0x05.toByte(), 0x07.toByte(), // Usage Page (Key Codes)
        0x19.toByte(), 0xE0.toByte(), // Usage Minimum (224)
        0x29.toByte(), 0xE7.toByte(), // Usage Maximum (231)
        0x15.toByte(), 0x00.toByte(), // Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), // Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(), // Report Size (1)
        0x95.toByte(), 0x08.toByte(), // Report Count (8)
        0x81.toByte(), 0x02.toByte(), // Input (Data, Variable, Absolute) - Modifier byte
        0x95.toByte(), 0x01.toByte(), // Report Count (1)
        0x75.toByte(), 0x08.toByte(), // Report Size (8)
        0x81.toByte(), 0x01.toByte(), // Input (Constant) - Reserved byte
        0x95.toByte(), 0x06.toByte(), // Report Count (6)
        0x75.toByte(), 0x08.toByte(), // Report Size (8)
        0x15.toByte(), 0x00.toByte(), // Logical Minimum (0)
        0x25.toByte(), 0x65.toByte(), // Logical Maximum (101)
        0x05.toByte(), 0x07.toByte(), // Usage Page (Key Codes)
        0x19.toByte(), 0x00.toByte(), // Usage Minimum (0)
        0x29.toByte(), 0x65.toByte(), // Usage Maximum (101)
        0x81.toByte(), 0x00.toByte(), // Input (Data, Array) - Key arrays
        0xC0.toByte(),                // End Collection

        // Mouse (Report ID 2)
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x02.toByte(), // Usage (Mouse)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), MOUSE_REPORT_ID.toByte(), // Report ID (2)
        0x09.toByte(), 0x01.toByte(), // Usage (Pointer)
        0xA1.toByte(), 0x00.toByte(), // Collection (Physical)
        0x05.toByte(), 0x09.toByte(), // Usage Page (Button)
        0x19.toByte(), 0x01.toByte(), // Usage Minimum (1)
        0x29.toByte(), 0x03.toByte(), // Usage Maximum (3)
        0x15.toByte(), 0x00.toByte(), // Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), // Logical Maximum (1)
        0x95.toByte(), 0x03.toByte(), // Report Count (3)
        0x75.toByte(), 0x01.toByte(), // Report Size (1)
        0x81.toByte(), 0x02.toByte(), // Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01.toByte(), // Report Count (1)
        0x75.toByte(), 0x05.toByte(), // Report Size (5)
        0x81.toByte(), 0x01.toByte(), // Input (Constant) - padding
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x30.toByte(), // Usage (X)
        0x09.toByte(), 0x31.toByte(), // Usage (Y)
        0x09.toByte(), 0x38.toByte(), // Usage (Wheel)
        0x15.toByte(), 0x81.toByte(), // Logical Minimum (-127)
        0x25.toByte(), 0x7F.toByte(), // Logical Maximum (127)
        0x75.toByte(), 0x08.toByte(), // Report Size (8)
        0x95.toByte(), 0x03.toByte(), // Report Count (3)
        0x81.toByte(), 0x06.toByte(), // Input (Data, Variable, Relative)
        0xC0.toByte(),                // End Collection
        0xC0.toByte()                 // End Collection
    )

    data class HidKey(val usageId: Int, val needsShift: Boolean = false)

    private val specialKeys: Map<String, Int> = mapOf(
        "enter" to 0x28,
        "esc" to 0x29,
        "backspace" to 0x2A,
        "tab" to 0x2B,
        "space" to 0x2C,
        "capslock" to 0x39,
        "f1" to 0x3A,
        "f2" to 0x3B,
        "f3" to 0x3C,
        "f4" to 0x3D,
        "f5" to 0x3E,
        "f6" to 0x3F,
        "f7" to 0x40,
        "f8" to 0x41,
        "f9" to 0x42,
        "f10" to 0x43,
        "f11" to 0x44,
        "f12" to 0x45,
        "printscreen" to 0x46,
        "scrolllock" to 0x47,
        "pause" to 0x48,
        "insert" to 0x49,
        "home" to 0x4A,
        "pageup" to 0x4B,
        "delete" to 0x4C,
        "end" to 0x4D,
        "pagedown" to 0x4E,
        "right" to 0x4F,
        "left" to 0x50,
        "down" to 0x51,
        "up" to 0x52,
        "vol_up" to 0x80,
        "vol_down" to 0x81,
        "mute" to 0x7F
    )

    private val shiftedSymbols: Map<Char, Int> = mapOf(
        '!' to 0x1E, '@' to 0x1F, '#' to 0x20, '$' to 0x21, '%' to 0x22,
        '^' to 0x23, '&' to 0x24, '*' to 0x25, '(' to 0x26, ')' to 0x27,
        '_' to 0x2D, '+' to 0x2E, '{' to 0x2F, '}' to 0x30, '|' to 0x31,
        ':' to 0x33, '"' to 0x34, '~' to 0x35, '<' to 0x36, '>' to 0x37,
        '?' to 0x38
    )

    private val plainSymbols: Map<Char, Int> = mapOf(
        '-' to 0x2D, '=' to 0x2E, '[' to 0x2F, ']' to 0x30, '\\' to 0x31,
        ';' to 0x33, '\'' to 0x34, '`' to 0x35, ',' to 0x36, '.' to 0x37,
        '/' to 0x38, ' ' to 0x2C, '\n' to 0x28, '\t' to 0x2B
    )

    fun lookupSpecialKey(name: String): Int? = specialKeys[name.lowercase()]

    fun lookupChar(ch: Char): HidKey? {
        return when (ch) {
            in 'a'..'z' -> HidKey(0x04 + (ch - 'a'), false)
            in 'A'..'Z' -> HidKey(0x04 + (ch - 'A'), true)
            in '1'..'9' -> HidKey(0x1E + (ch - '1'), false)
            '0' -> HidKey(0x27, false)
            else -> plainSymbols[ch]?.let { HidKey(it, false) }
                ?: shiftedSymbols[ch]?.let { HidKey(it, true) }
        }
    }

    fun resolveKey(keyName: String): HidKey? {
        lookupSpecialKey(keyName)?.let { return HidKey(it, false) }
        return if (keyName.length == 1) lookupChar(keyName[0]) else null
    }
}
