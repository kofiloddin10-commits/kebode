package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConnectionMode
import com.example.data.model.ConnectionStatus
import com.example.data.model.LocalSettings
import com.example.data.model.PairedDeviceItem
import com.example.data.remote.CompanionScript
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.LicenseStatusBanner
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalIndigo

@Composable
fun ConnectScreen(
    activeMode: ConnectionMode,
    connectionStatus: ConnectionStatus,
    pairedDevices: List<PairedDeviceItem>,
    localSettings: LocalSettings,
    hasActiveLicense: Boolean,
    isAdmin: Boolean,
    priceBdt: Int,
    userEmail: String,
    onSelectMode: (ConnectionMode) -> Unit,
    onConnectWifi: (String, String) -> Unit,
    onConnectBluetooth: (PairedDeviceItem) -> Unit,
    onDisconnect: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onBuyClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var hostInput by rememberSaveable { mutableStateOf(localSettings.wifiHost) }
    var portInput by rememberSaveable { mutableStateOf(localSettings.wifiPort.toString()) }
    var showScriptDialog by remember { mutableStateOf(false) }

    LaunchedEffect(localSettings.wifiHost, localSettings.wifiPort) {
        if (hostInput.isBlank()) hostInput = localSettings.wifiHost
        if (portInput.isBlank()) portInput = localSettings.wifiPort.toString()
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.all { it }
        if (granted) {
            onRefreshBluetooth()
            onShowMessage("ব্লুটুথ অনুমতি পাওয়া গেছে।")
        } else {
            onShowMessage("ব্লুটুথ ডিভাইস দেখতে পারমিশন অনুমতি দিন।")
        }
    }

    fun requestBluetoothAndRefresh() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            )
        } else {
            onRefreshBluetooth()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Connection Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hero_keylink_connect_1798708758350),
                    contentDescription = stringResource(R.string.cd_hero_connect),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ObsidianBg.copy(alpha = 0.92f),
                                    ObsidianBg.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConnectionStatusPill(status = connectionStatus)
                        if (connectionStatus is ConnectionStatus.Connected) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = DangerRed.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onDisconnect)
                                    .testTag("disconnect_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LinkOff,
                                        contentDescription = "বিচ্ছিন্ন করুন",
                                        tint = DangerRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Disconnect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DangerRed
                                    )
                                }
                            }
                        }
                    }
                    Column {
                        Text(
                            text = "ল্যাপটপ কানেক্ট করুন",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "ব্লুটুথ অথবা ওয়াইফাই বেছে নিয়ে সংযুক্ত হোন",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // License banner
        item {
            LicenseStatusBanner(
                hasLicense = hasActiveLicense,
                isAdmin = isAdmin,
                priceBdt = priceBdt,
                onBuyClick = onBuyClick
            )
        }

        // Mode Switcher (Wi-Fi / Bluetooth)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeSelectorCard(
                    title = "ওয়াইফাই (Wi-Fi)",
                    subtitle = "সব ডিভাইসে ফাস্ট",
                    icon = Icons.Rounded.Wifi,
                    accent = SignalIndigo,
                    selected = activeMode == ConnectionMode.WIFI,
                    onClick = { onSelectMode(ConnectionMode.WIFI) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_wifi_card")
                )
                ModeSelectorCard(
                    title = "ব্লুটুথ (HID)",
                    subtitle = "কিবোর্ড + মাউস",
                    icon = Icons.Rounded.Bluetooth,
                    accent = ElectricCyan,
                    selected = activeMode == ConnectionMode.BLUETOOTH,
                    onClick = {
                        onSelectMode(ConnectionMode.BLUETOOTH)
                        requestBluetoothAndRefresh()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_bluetooth_card")
                )
            }
        }

        // Connection Error Feedback
        if (connectionStatus is ConnectionStatus.Error) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = connectionStatus.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Mode-specific Connection Card
        if (activeMode == ConnectionMode.WIFI) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Wi-Fi কানেকশন সেটআপ",
                            subtitle = "ফোন ও ল্যাপটপ একই Wi-Fi বা হটস্পটে সংযুক্ত রাখুন",
                            accent = SignalIndigo
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = hostInput,
                                onValueChange = { hostInput = it },
                                label = { Text("ল্যাপটপের IP অ্যাড্রেস") },
                                placeholder = { Text("192.168.0.100") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("wifi_ip_input")
                            )
                            OutlinedTextField(
                                value = portInput,
                                onValueChange = { portInput = it.filter { ch -> ch.isDigit() }.take(5) },
                                label = { Text("Port") },
                                placeholder = { Text("5055") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wifi_port_input")
                            )
                        }
                        Button(
                            onClick = { onConnectWifi(hostInput, portInput) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalIndigo,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("wifi_connect_button")
                        ) {
                            Icon(Icons.Rounded.Wifi, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Wi-Fi দিয়ে ল্যাপটপ কানেক্ট করুন",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { showScriptDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_companion_script_button")
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ল্যাপটপের Companion Script কপি করুন")
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "পেয়ার করা ব্লুটুথ ল্যাপটপ",
                                subtitle = "কোনো সফটওয়্যার ছাড়াই সরাসরি Bluetooth HID",
                                accent = ElectricCyan
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { requestBluetoothAndRefresh() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("refresh_bt_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("রিফ্রেশ")
                            }
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("BT সেটিংস")
                            }
                        }

                        if (pairedDevices.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Computer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "কোনো পেয়ার করা ল্যাপটপ পাওয়া যায়নি। প্রথমে ফোনের Bluetooth সেটিংসে গিয়ে ল্যাপটপ পেয়ার করে রিফ্রেশ করুন।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            pairedDevices.forEach { device ->
                                val isCurrent = connectionStatus is ConnectionStatus.Connected &&
                                    connectionStatus.mode == ConnectionMode.BLUETOOTH &&
                                    connectionStatus.targetName == device.name
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCurrent) {
                                        ConnectedGreen.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCurrent) ConnectedGreen else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onConnectBluetooth(device) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isCurrent) {
                                                Icons.Rounded.BluetoothConnected
                                            } else {
                                                Icons.Rounded.Computer
                                            },
                                            contentDescription = device.name,
                                            tint = if (isCurrent) ConnectedGreen else ElectricCyan,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = device.address,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = if (isCurrent) "সংযুক্ত" else "কানেক্ট",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isCurrent) ConnectedGreen else ElectricCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Settings & Account Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "কন্ট্রোল ও অ্যাকাউন্ট সেটিংস",
                        accent = ElectricCyan
                    )
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("টাচপ্যাড স্পিড", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = String.format("%.1fx", localSettings.touchpadSensitivity),
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                        Slider(
                            value = localSettings.touchpadSensitivity,
                            onValueChange = onSensitivityChange,
                            valueRange = 0.6f..3.5f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("কিবোর্ড ভাইব্রেশন (Haptics)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = localSettings.hapticEnabled,
                            onCheckedChange = onHapticChange
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (localSettings.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ডার্ক থিম", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = localSettings.darkTheme,
                            onCheckedChange = onDarkThemeChange
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Google অ্যাকাউন্ট",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = userEmail.ifBlank { "Signed in" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onSignOutClick,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.sign_out),
                                    tint = DangerRed
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showScriptDialog) {
        AlertDialog(
            onDismissRequest = { showScriptDialog = false },
            title = { Text("ল্যাপটপ Wi-Fi Companion Script") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "১. ল্যাপটপে একবার রান করুন: pip install pyautogui\n২. নিচের কোডটি keylink_pc_server.py নামে সেভ করে চালান: python keylink_pc_server.py\n৩. স্ক্রিনে দেখানো IP অ্যাড্রেসটি এখানে লিখুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        Text(
                            text = CompanionScript.PYTHON_SCRIPT.take(700) + "\n...",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = ElectricCyan,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        copyText(context, "KeyLink PC Script", CompanionScript.PYTHON_SCRIPT)
                        onShowMessage("Python Companion Script কপি করা হয়েছে!")
                        showScriptDialog = false
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কপি করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "keylink_pc_server.py")
                            putExtra(Intent.EXTRA_TEXT, CompanionScript.PYTHON_SCRIPT)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "স্ক্রিপ্ট শেয়ার করুন"))
                    }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("শেয়ার")
                }
            }
        )
    }
}

@Composable
private fun ModeSelectorCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

internal fun copyText(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cb?.setPrimaryClip(ClipData.newPlainText(label, text))
}
