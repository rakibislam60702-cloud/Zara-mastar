package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAuthStatus
import com.example.data.ReadOnlyAdminConfig
import com.example.data.ReadOnlyDashboardSummary
import com.example.data.ReadOnlyNodeEntry
import com.example.data.UiState
import com.example.data.ZaraAdminRepository
import com.example.domain.ZaraAdminDomain
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for strictly Read-Only Firebase Realtime Database inspection.
 * Never attaches database listeners unless [authStatus] is [AdminAuthStatus.Authorized].
 */
class ZaraAdminViewModel(
    private val repository: ZaraAdminRepository,
    val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    private val _authStatus = MutableStateFlow<AdminAuthStatus>(AdminAuthStatus.Checking)
    val authStatus: StateFlow<AdminAuthStatus> = _authStatus.asStateFlow()

    private val _selectedDeviceKey = MutableStateFlow<String?>(null)
    val selectedDeviceKey: StateFlow<String?> = _selectedDeviceKey.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val adminConfigState: StateFlow<UiState<ReadOnlyAdminConfig>> = repository.observeAdminConfig()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val devicesState: StateFlow<UiState<List<ReadOnlyNodeEntry>>> = repository.observeDevices()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val pendingPaymentsState: StateFlow<UiState<List<ReadOnlyNodeEntry>>> =
        repository.observePendingPayments()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val dashboardSummary: StateFlow<ReadOnlyDashboardSummary> = combine(
        adminConfigState,
        devicesState,
        pendingPaymentsState
    ) { config, devices, pending ->
        ZaraAdminDomain.buildDashboardSummary(
            adminConfigState = config,
            devicesState = devices,
            pendingPaymentsState = pending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ReadOnlyDashboardSummary(
            totalDevicesText = "…",
            devicesCaption = "Reading /devices",
            pendingPaymentsText = "…",
            pendingCaption = "Reading /pending_payments",
            adminConfigKeysText = "…",
            adminConfigCaption = "Reading /admin_config",
            schemaPendingNote = "VIP, Active, Blocked, and First-Activation metrics stay Not Available until exact field names are confirmed."
        )
    )

    init {
        checkAdminAccess()
    }

    fun checkAdminAccess() {
        _authStatus.value = repository.verifyAdminAuthorization()
    }

    fun selectDevice(deviceKey: String?) {
        _selectedDeviceKey.value = deviceKey
    }

    fun emitReadOnlyNotice(featureName: String) {
        _snackbarEvents.tryEmit("$featureName is disabled in Read-Only Mode.")
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
