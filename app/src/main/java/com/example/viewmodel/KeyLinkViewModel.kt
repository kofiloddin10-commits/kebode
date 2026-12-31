package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.ConnectionMode
import com.example.data.model.ConnectionStatus
import com.example.data.model.LocalSettings
import com.example.data.model.MediaAction
import com.example.data.model.ModifierKey
import com.example.data.model.MouseButton
import com.example.data.model.PairedDeviceItem
import com.example.data.model.PaymentConfig
import com.example.data.model.PurchaseMethod
import com.example.data.model.PurchaseRequest
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.RemoteInputManager
import com.example.data.repository.KeyLinkRepository
import com.example.data.repository.SettingsDataStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class KeyLinkViewModel(
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val emailVerified: Boolean,
    private val repository: KeyLinkRepository,
    private val settingsStore: SettingsDataStore,
    val remoteManager: RemoteInputManager
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _latchedModifiers = MutableStateFlow<Set<ModifierKey>>(emptySet())
    val latchedModifiers: StateFlow<Set<ModifierKey>> = _latchedModifiers.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastSentKey = MutableStateFlow<String?>(null)
    val lastSentKey: StateFlow<String?> = _lastSentKey.asStateFlow()

    val localSettings: StateFlow<LocalSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalSettings())

    val activeMode: StateFlow<ConnectionMode> = remoteManager.activeMode
    val pairedDevices: StateFlow<List<PairedDeviceItem>> = remoteManager.pairedDevices

    val connectionStatus: StateFlow<ConnectionStatus> = combine(
        remoteManager.activeMode,
        remoteManager.wifiStatus,
        remoteManager.bluetoothStatus
    ) { mode, wifi, bt ->
        if (mode == ConnectionMode.WIFI) wifi else bt
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ConnectionStatus.Disconnected)

    val paymentConfigState: StateFlow<UiState<PaymentConfig>> = repository.observePaymentConfig()
        .map<PaymentConfig, UiState<PaymentConfig>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "পেমেন্ট তথ্য লোড করা যায়নি"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).localizedMessage ?: "প্রোফাইল লোড ব্যর্থ"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myPurchasesState: StateFlow<UiState<List<PurchaseRequest>>> =
        repository.observeMyPurchases(currentUserId)
            .map<List<PurchaseRequest>, UiState<List<PurchaseRequest>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).localizedMessage ?: "পেমেন্ট হিস্ট্রি লোড ব্যর্থ"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val isAdminFlow: StateFlow<Boolean> = paymentConfigState
        .map { state ->
            val configuredEmail = (state as? UiState.Success)?.data?.adminEmail?.trim()?.lowercase()
            val myEmail = currentUserEmail.trim().lowercase()
            emailVerified && myEmail.isNotEmpty() &&
                (myEmail == BOOTSTRAP_ADMIN_EMAIL.lowercase() || myEmail == configuredEmail)
        }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            emailVerified && currentUserEmail.trim().equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
        )

    val hasActiveLicense: StateFlow<Boolean> = combine(
        userProfileState,
        isAdminFlow
    ) { profileState, isAdmin ->
        isAdmin || ((profileState as? UiState.Success)?.data?.licenseActive == true)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        emailVerified && currentUserEmail.trim().equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    )

    val adminPurchasesState: StateFlow<UiState<List<PurchaseRequest>>> = isAdminFlow
        .flatMapLatest { isAdmin ->
            if (!isAdmin) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllPurchases()
                    .map<List<PurchaseRequest>, UiState<List<PurchaseRequest>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = unwrapFirestoreError(error)
                        if (fsError == null && error is CancellationException) throw error
                        emit(UiState.Error((fsError ?: error).localizedMessage ?: "সব পেমেন্ট লোড করা যায়নি"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> = isAdminFlow
        .flatMapLatest { isAdmin ->
            if (!isAdmin) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllUsers()
                    .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = unwrapFirestoreError(error)
                        if (fsError == null && error is CancellationException) throw error
                        emit(UiState.Error((fsError ?: error).localizedMessage ?: "ইউজার লিস্ট লোড করা যায়নি"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun selectConnectionMode(mode: ConnectionMode) {
        remoteManager.setMode(mode)
        viewModelScope.launch {
            settingsStore.savePreferredMode(mode)
        }
    }

    fun refreshBluetoothDevices() {
        remoteManager.refreshPairedDevices()
    }

    fun connectWifi(host: String, portStr: String) {
        val port = portStr.trim().toIntOrNull() ?: CompanionScriptPortFallback
        viewModelScope.launch {
            settingsStore.saveWifiEndpoint(host, port)
            remoteManager.connectWifi(host, port)
        }
    }

    fun connectBluetooth(device: PairedDeviceItem) {
        remoteManager.connectBluetooth(device.address, device.name)
    }

    fun disconnectRemote() {
        viewModelScope.launch {
            remoteManager.disconnectAll()
        }
    }

    fun updateSensitivity(value: Float) {
        viewModelScope.launch { settingsStore.saveSensitivity(value) }
    }

    fun updateHaptic(enabled: Boolean) {
        viewModelScope.launch { settingsStore.saveHaptic(enabled) }
    }

    fun updateDarkTheme(dark: Boolean) {
        viewModelScope.launch { settingsStore.saveDarkTheme(dark) }
    }

    fun toggleModifier(mod: ModifierKey) {
        val current = _latchedModifiers.value
        _latchedModifiers.value = if (mod in current) current - mod else current + mod
    }

    fun clearModifiers() {
        _latchedModifiers.value = emptySet()
    }

    fun sendKey(keyName: String, overrideModifiers: Set<ModifierKey>? = null, label: String = keyName) {
        val mods = overrideModifiers ?: _latchedModifiers.value
        val display = if (mods.isEmpty()) label else mods.joinToString("+") { it.label } + "+$label"
        _lastSentKey.value = display
        if (!hasActiveLicense.value) {
            emitMessage("ল্যাপটপে কি পাঠাতে লাইসেন্স সক্রিয় করুন।")
            return
        }
        viewModelScope.launch {
            remoteManager.sendKey(keyName, mods, localSettings.value.hapticEnabled)
            if (overrideModifiers == null && mods.isNotEmpty()) {
                _latchedModifiers.value = emptySet()
            }
        }
    }

    fun sendText(text: String) {
        if (text.isEmpty()) return
        if (!hasActiveLicense.value) {
            emitMessage("টেক্সট পাঠাতে লাইসেন্স সক্রিয় করুন।")
            return
        }
        viewModelScope.launch {
            remoteManager.sendText(text, localSettings.value.hapticEnabled)
            _lastSentKey.value = "Text (${text.length} chars)"
        }
    }

    fun sendMouseMove(dx: Float, dy: Float) {
        if (!hasActiveLicense.value || !remoteManager.isConnected()) return
        val sens = localSettings.value.touchpadSensitivity
        val ix = (dx * sens).toInt()
        val iy = (dy * sens).toInt()
        if (ix == 0 && iy == 0) return
        viewModelScope.launch {
            remoteManager.sendMouseMove(ix, iy)
        }
    }

    fun sendMouseClick(button: MouseButton) {
        if (!hasActiveLicense.value) {
            emitMessage("মাউস কন্ট্রোল করতে লাইসেন্স সক্রিয় করুন।")
            return
        }
        viewModelScope.launch {
            remoteManager.sendMouseClick(button, localSettings.value.hapticEnabled)
            _lastSentKey.value = "${button.wireName.uppercase()} CLICK"
        }
    }

    fun sendScroll(dy: Int) {
        if (!hasActiveLicense.value || !remoteManager.isConnected() || dy == 0) return
        viewModelScope.launch {
            remoteManager.sendScroll(dy)
        }
    }

    fun sendMedia(action: MediaAction) {
        if (!hasActiveLicense.value) {
            emitMessage("মিডিয়া কন্ট্রোল করতে লাইসেন্স সক্রিয় করুন।")
            return
        }
        viewModelScope.launch {
            remoteManager.sendMedia(action, localSettings.value.hapticEnabled)
            _lastSentKey.value = action.label
        }
    }

    fun submitPurchase(method: PurchaseMethod, senderNumber: String, trxId: String, amountBdt: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitPurchase(method, senderNumber, trxId, amountBdt)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("আপনার ${method.labelBn} পেমেন্ট রিকোয়েস্ট জমা হয়েছে। অ্যাডমিন যাচাই করলেই লাইসেন্স চালু হবে।")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "পেমেন্ট জমা দেওয়া যায়নি।")
            }
        }
    }

    fun savePaymentConfig(
        priceText: String,
        bkashNumber: String,
        nagadNumber: String,
        adminEmail: String,
        paymentNote: String
    ) {
        val price = priceText.trim().toIntOrNull()
        if (price == null || price <= 0) {
            emitMessage("সঠিক দাম (টাকায়) লিখুন।")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePaymentConfig(price, bkashNumber, nagadNumber, adminEmail, paymentNote)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("দাম, বিকাশ/নগদ নাম্বার ও অ্যাডমিন ইমেইল সফলভাবে আপডেট হয়েছে।")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "সেটিংস সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun approvePurchase(request: PurchaseRequest, note: String = "Verified") {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approvePurchase(request, note)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("${request.userName} এর লাইসেন্স চালু করা হয়েছে।")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "অনুমোদন ব্যর্থ হয়েছে।")
            }
        }
    }

    fun rejectPurchase(purchaseId: String, note: String = "TrxID মেলেনি") {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectPurchase(purchaseId, note)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("পেমেন্ট রিকোয়েস্ট বাতিল করা হয়েছে।")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "বাতিল করা যায়নি।")
            }
        }
    }

    fun toggleUserLicense(user: UserProfile, active: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.setUserLicense(user.userId, active)
            _isBusy.value = false
            result.onSuccess {
                emitMessage(
                    if (active) "${user.displayName} এর লাইসেন্স সক্রিয় করা হয়েছে।"
                    else "${user.displayName} এর লাইসেন্স বন্ধ করা হয়েছে।"
                )
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "আপডেট ব্যর্থ হয়েছে।")
            }
        }
    }

    fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        remoteManager.release()
    }

    companion object {
        private const val CompanionScriptPortFallback = 5055
    }
}
