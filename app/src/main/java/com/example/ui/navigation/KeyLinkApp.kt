package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DEFAULT_PRICE_BDT
import com.example.data.model.UiState
import com.example.ui.auth.signOutFromApp
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.KeyboardScreen
import com.example.ui.screens.LicenseScreen
import com.example.ui.screens.TouchpadScreen
import com.example.ui.theme.ElectricCyan
import com.example.viewmodel.KeyLinkViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun KeyLinkApp(
    viewModel: KeyLinkViewModel,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val localSettings by viewModel.localSettings.collectAsStateWithLifecycle()
    val paymentConfigState by viewModel.paymentConfigState.collectAsStateWithLifecycle()
    val myPurchasesState by viewModel.myPurchasesState.collectAsStateWithLifecycle()
    val adminPurchasesState by viewModel.adminPurchasesState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdminFlow.collectAsStateWithLifecycle()
    val hasActiveLicense by viewModel.hasActiveLicense.collectAsStateWithLifecycle()
    val latchedModifiers by viewModel.latchedModifiers.collectAsStateWithLifecycle()
    val lastSentKey by viewModel.lastSentKey.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val priceBdt = (paymentConfigState as? UiState.Success)?.data?.safePriceInt ?: DEFAULT_PRICE_BDT

    val tabs = remember(isAdmin) {
        if (isAdmin) {
            listOf(AppTab.CONNECT, AppTab.KEYBOARD, AppTab.TOUCHPAD, AppTab.LICENSE, AppTab.ADMIN)
        } else {
            listOf(AppTab.CONNECT, AppTab.KEYBOARD, AppTab.TOUCHPAD, AppTab.LICENSE)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.CONNECT) }

    // Ensure non-admins cannot stay on ADMIN tab if email changes
    LaunchedEffect(isAdmin) {
        if (!isAdmin && currentTab == AppTab.ADMIN) {
            currentTab = AppTab.CONNECT
        }
    }

    // Return to Connect tab on back press from secondary tabs
    BackHandler(enabled = currentTab != AppTab.CONNECT) {
        currentTab = AppTab.CONNECT
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val screenContent: @Composable () -> Unit = {
        Crossfade(targetState = currentTab, label = "tab_fade") { tab ->
            when (tab) {
                AppTab.CONNECT -> ConnectScreen(
                    activeMode = activeMode,
                    connectionStatus = connectionStatus,
                    pairedDevices = pairedDevices,
                    localSettings = localSettings,
                    hasActiveLicense = hasActiveLicense,
                    isAdmin = isAdmin,
                    priceBdt = priceBdt,
                    userEmail = userEmail,
                    onSelectMode = viewModel::selectConnectionMode,
                    onConnectWifi = viewModel::connectWifi,
                    onConnectBluetooth = viewModel::connectBluetooth,
                    onDisconnect = viewModel::disconnectRemote,
                    onRefreshBluetooth = viewModel::refreshBluetoothDevices,
                    onSensitivityChange = viewModel::updateSensitivity,
                    onHapticChange = viewModel::updateHaptic,
                    onDarkThemeChange = viewModel::updateDarkTheme,
                    onBuyClick = { currentTab = AppTab.LICENSE },
                    onSignOutClick = {
                        viewModel.disconnectRemote()
                        signOutFromApp(credentialManager, scope)
                    },
                    onShowMessage = viewModel::emitMessage
                )

                AppTab.KEYBOARD -> KeyboardScreen(
                    connectionStatus = connectionStatus,
                    latchedModifiers = latchedModifiers,
                    lastSentKey = lastSentKey,
                    hasActiveLicense = hasActiveLicense,
                    isAdmin = isAdmin,
                    priceBdt = priceBdt,
                    onToggleModifier = viewModel::toggleModifier,
                    onKeyPress = viewModel::sendKey,
                    onSendText = viewModel::sendText,
                    onBuyClick = { currentTab = AppTab.LICENSE }
                )

                AppTab.TOUCHPAD -> TouchpadScreen(
                    connectionStatus = connectionStatus,
                    hasActiveLicense = hasActiveLicense,
                    isAdmin = isAdmin,
                    priceBdt = priceBdt,
                    onMove = viewModel::sendMouseMove,
                    onClick = viewModel::sendMouseClick,
                    onScroll = viewModel::sendScroll,
                    onMedia = viewModel::sendMedia,
                    onBuyClick = { currentTab = AppTab.LICENSE }
                )

                AppTab.LICENSE -> LicenseScreen(
                    paymentConfigState = paymentConfigState,
                    myPurchasesState = myPurchasesState,
                    hasActiveLicense = hasActiveLicense,
                    isAdmin = isAdmin,
                    isBusy = isBusy,
                    onSubmitPurchase = viewModel::submitPurchase,
                    onShowMessage = viewModel::emitMessage
                )

                AppTab.ADMIN -> AdminScreen(
                    paymentConfigState = paymentConfigState,
                    adminPurchasesState = adminPurchasesState,
                    adminUsersState = adminUsersState,
                    isBusy = isBusy,
                    onSaveConfig = viewModel::savePaymentConfig,
                    onApprove = { req -> viewModel.approvePurchase(req) },
                    onReject = { id -> viewModel.rejectPurchase(id) },
                    onToggleUserLicense = viewModel::toggleUserLicense,
                    onShowMessage = viewModel::emitMessage
                )
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        if (useRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        screenContent()
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    screenContent()
                }
            }
        }
    }
}
