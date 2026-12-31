package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ConnectionStatus
import com.example.data.model.ModifierKey
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.KeycapSurface
import com.example.ui.components.LicenseStatusBanner
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SignalIndigo

private data class ShortcutCombo(
    val label: String,
    val key: String,
    val mods: Set<ModifierKey>
)

private val QUICK_SHORTCUTS = listOf(
    ShortcutCombo("Copy", "c", setOf(ModifierKey.CTRL)),
    ShortcutCombo("Paste", "v", setOf(ModifierKey.CTRL)),
    ShortcutCombo("Cut", "x", setOf(ModifierKey.CTRL)),
    ShortcutCombo("Undo", "z", setOf(ModifierKey.CTRL)),
    ShortcutCombo("Save", "s", setOf(ModifierKey.CTRL)),
    ShortcutCombo("All", "a", setOf(ModifierKey.CTRL)),
    ShortcutCombo("Alt+Tab", "tab", setOf(ModifierKey.ALT)),
    ShortcutCombo("Desktop", "d", setOf(ModifierKey.WIN)),
    ShortcutCombo("Task Mgr", "esc", setOf(ModifierKey.CTRL, ModifierKey.SHIFT)),
    ShortcutCombo("Alt+F4", "f4", setOf(ModifierKey.ALT))
)

private val FUNCTION_KEYS = listOf(
    "esc" to "Esc",
    "f1" to "F1", "f2" to "F2", "f3" to "F3", "f4" to "F4",
    "f5" to "F5", "f6" to "F6", "f7" to "F7", "f8" to "F8",
    "f9" to "F9", "f10" to "F10", "f11" to "F11", "f12" to "F12",
    "printscreen" to "PrtSc", "insert" to "Ins", "home" to "Home",
    "end" to "End", "pageup" to "PgUp", "pagedown" to "PgDn", "delete" to "Del"
)

@Composable
fun KeyboardScreen(
    connectionStatus: ConnectionStatus,
    latchedModifiers: Set<ModifierKey>,
    lastSentKey: String?,
    hasActiveLicense: Boolean,
    isAdmin: Boolean,
    priceBdt: Int,
    onToggleModifier: (ModifierKey) -> Unit,
    onKeyPress: (keyName: String, overrideMods: Set<ModifierKey>?, label: String) -> Unit,
    onSendText: (String) -> Unit,
    onBuyClick: () -> Unit
) {
    var quickText by rememberSaveable { mutableStateOf("") }
    var showNumpad by remember { mutableStateOf(false) }
    var shiftVisual by remember { mutableStateOf(false) }

    val activeShift = shiftVisual || ModifierKey.SHIFT in latchedModifiers

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Status + Last Key
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConnectionStatusPill(status = connectionStatus)
                if (lastSentKey != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Sent: $lastSentKey",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        if (!hasActiveLicense) {
            item {
                LicenseStatusBanner(
                    hasLicense = false,
                    isAdmin = isAdmin,
                    priceBdt = priceBdt,
                    onBuyClick = onBuyClick
                )
            }
        }

        // Quick Text Sender (type paragraph / Bengali / English and send in one shot)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickText,
                    onValueChange = { quickText = it },
                    placeholder = { Text("এখানে লিখে ল্যাপটপে পাঠান…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_text_input")
                )
                Button(
                    onClick = {
                        if (quickText.isNotBlank()) {
                            onSendText(quickText)
                            quickText = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF001F26)
                    ),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("quick_text_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "ল্যাপটপে পাঠান",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Shortcuts Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QUICK_SHORTCUTS.forEach { combo ->
                    KeycapSurface(
                        label = combo.label,
                        onClick = { onKeyPress(combo.key, combo.mods, combo.key.uppercase()) },
                        accentColor = SignalIndigo,
                        minHeight = 48.dp,
                        fontSizeSp = 12f,
                        modifier = Modifier.width(if (combo.label.length > 6) 84.dp else 66.dp)
                    )
                }
            }
        }

        // Function Keys Row (Esc, F1-F12, PrtSc, Home, End, Del)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FUNCTION_KEYS.forEach { (wireKey, label) ->
                    KeycapSurface(
                        label = label,
                        onClick = { onKeyPress(wireKey, null, label) },
                        accentColor = if (wireKey == "esc") MaterialTheme.colorScheme.error else ElectricCyan,
                        minHeight = 48.dp,
                        fontSizeSp = 12f,
                        modifier = Modifier.width(56.dp)
                    )
                }
            }
        }

        // Mode Toggle (QWERTY vs Numpad) + Sticky Modifiers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModifierKey.entries.forEach { mod ->
                    KeycapSurface(
                        label = mod.label,
                        active = mod in latchedModifiers,
                        accentColor = ElectricCyan,
                        onClick = { onToggleModifier(mod) },
                        minHeight = 48.dp,
                        fontSizeSp = 12f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mod_${mod.wireName}_key")
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (showNumpad) SignalIndigo.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (showNumpad) SignalIndigo else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showNumpad = !showNumpad }
                        .testTag("toggle_numpad_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (showNumpad) Icons.Rounded.Keyboard else Icons.Rounded.Dialpad,
                            contentDescription = if (showNumpad) "QWERTY দেখুন" else "নামপ্যাড দেখুন",
                            tint = if (showNumpad) SignalIndigo else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Full Keyboard Surface
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!showNumpad) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                        val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
                        val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                        val row3 = listOf("z", "x", "c", "v", "b", "n", "m")

                        // Row 0: Numbers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            digits.forEach { d ->
                                KeycapSurface(
                                    label = d,
                                    onClick = { onKeyPress(d, null, d) },
                                    minHeight = 48.dp,
                                    fontSizeSp = 13f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        // Row 1: Q-P
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            row1.forEach { ch ->
                                val label = if (activeShift) ch.uppercase() else ch.lowercase()
                                KeycapSurface(
                                    label = label.uppercase(),
                                    onClick = {
                                        onKeyPress(ch, null, label)
                                        if (shiftVisual) shiftVisual = false
                                    },
                                    minHeight = 48.dp,
                                    fontSizeSp = 13f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        // Row 2: A-L + Caps
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KeycapSurface(
                                label = "Tab",
                                onClick = { onKeyPress("tab", null, "Tab") },
                                accentColor = SignalIndigo,
                                minHeight = 48.dp,
                                fontSizeSp = 11f,
                                modifier = Modifier.weight(1.3f)
                            )
                            row2.forEach { ch ->
                                val label = if (activeShift) ch.uppercase() else ch.lowercase()
                                KeycapSurface(
                                    label = label.uppercase(),
                                    onClick = {
                                        onKeyPress(ch, null, label)
                                        if (shiftVisual) shiftVisual = false
                                    },
                                    minHeight = 48.dp,
                                    fontSizeSp = 13f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        // Row 3: Shift + Z-M + Backspace
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KeycapSurface(
                                label = "⇧",
                                active = activeShift,
                                onClick = { shiftVisual = !shiftVisual },
                                minHeight = 48.dp,
                                fontSizeSp = 16f,
                                modifier = Modifier.weight(1.35f)
                            )
                            row3.forEach { ch ->
                                val label = if (activeShift) ch.uppercase() else ch.lowercase()
                                KeycapSurface(
                                    label = label.uppercase(),
                                    onClick = {
                                        onKeyPress(ch, null, label)
                                        if (shiftVisual) shiftVisual = false
                                    },
                                    minHeight = 48.dp,
                                    fontSizeSp = 13f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1.5f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onKeyPress("backspace", null, "Backspace") }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        // Row 4: Symbols + Space + Enter
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KeycapSurface(
                                label = "Caps",
                                onClick = { onKeyPress("capslock", null, "Caps") },
                                fontSizeSp = 11f,
                                modifier = Modifier.weight(1.2f)
                            )
                            KeycapSurface(
                                label = ",",
                                onClick = { onKeyPress(",", null, ",") },
                                modifier = Modifier.weight(0.8f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(3.5f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onKeyPress("space", null, "Space") }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.SpaceBar,
                                        contentDescription = "Space",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            KeycapSurface(
                                label = ".",
                                onClick = { onKeyPress(".", null, ".") },
                                modifier = Modifier.weight(0.8f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ElectricCyan.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, ElectricCyan),
                                modifier = Modifier
                                    .weight(1.6f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onKeyPress("enter", null, "Enter") }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                                        contentDescription = "Enter",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        // Symbols strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("-", "=", "/", "\\", ";", "'", "[", "]", "@", "#", "$", "_", "(", ")", "!", "?")
                                .forEach { sym ->
                                    KeycapSurface(
                                        label = sym,
                                        onClick = { onKeyPress(sym, null, sym) },
                                        minHeight = 48.dp,
                                        modifier = Modifier.width(48.dp)
                                    )
                                }
                        }
                    }
                } else {
                    // Numpad layout
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val numRows = listOf(
                            listOf("7", "8", "9", "/"),
                            listOf("4", "5", "6", "*"),
                            listOf("1", "2", "3", "-"),
                            listOf("0", ".", "=", "+")
                        )
                        numRows.forEach { r ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                r.forEach { k ->
                                    KeycapSurface(
                                        label = k,
                                        onClick = { onKeyPress(k, null, k) },
                                        minHeight = 56.dp,
                                        fontSizeSp = 18f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Arrow Keys Cluster
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "অ্যারো ও নেভিগেশন কি",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "স্লাইড, ব্রাউজিং ও ডকুমেন্ট স্ক্রল করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ArrowKeyButton(Icons.Rounded.KeyboardArrowUp, "Up") {
                            onKeyPress("up", null, "Up")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ArrowKeyButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Left") {
                                onKeyPress("left", null, "Left")
                            }
                            ArrowKeyButton(Icons.Rounded.KeyboardArrowDown, "Down") {
                                onKeyPress("down", null, "Down")
                            }
                            ArrowKeyButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Right") {
                                onKeyPress("right", null, "Right")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ArrowKeyButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = ElectricCyan,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
