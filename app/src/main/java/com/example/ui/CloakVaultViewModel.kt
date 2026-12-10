package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppCategory
import com.example.data.AppLanguage
import com.example.data.DeviceAppsRepository
import com.example.data.InstalledAppInfo
import com.example.data.VaultLockMode
import com.example.data.VaultPreferencesRepository
import com.example.data.VaultThemeMode
import com.example.data.VaultUiState
import com.example.data.stringsFor
import com.example.guard.AppGuardService
import com.example.guard.AppGuardSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HelperPermissionType {
    USAGE_ACCESS,
    OVERLAY,
    ACCESSIBILITY,
    BATTERY,
    NOTIFICATIONS
}

class CloakVaultViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = VaultPreferencesRepository(application)
    private val appsRepo = DeviceAppsRepository(application)

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var launchingExternalApp = false

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                val wasUnlocked = _uiState.value.isVaultUnlocked
                val autoUnlock = !prefs.hasPin && prefs.hasCompletedOnboarding
                AppGuardSessionManager.updatePolicySnapshot(
                    guardActive = prefs.isAppGuardEnabled,
                    hasPin = prefs.hasPin,
                    hiddenPackages = prefs.hiddenPackages
                )
                if (prefs.isAppGuardEnabled && prefs.hasPin && appsRepo.getPermissionHealthStatus().isCoreGuardReady) {
                    AppGuardService.start(getApplication())
                }
                _uiState.update { current ->
                    val updatedApps = current.apps.map { app ->
                        app.copy(isHidden = prefs.hiddenPackages.contains(app.packageName))
                    }.sortedWith(
                        compareByDescending<InstalledAppInfo> { it.isHidden }
                            .thenBy { it.label.lowercase() }
                    )
                    current.copy(
                        preferences = prefs,
                        apps = updatedApps,
                        isVaultUnlocked = wasUnlocked || autoUnlock,
                        isDefaultHomeLauncher = appsRepo.isDefaultHomeLauncher(),
                        isDeviceAdmin = appsRepo.isDeviceAdminActive(),
                        isDeviceOwner = appsRepo.isDeviceOwnerActive(),
                        shizukuState = appsRepo.getShizukuState(),
                        deviceOwnerCommand = appsRepo.getDeviceOwnerAdbCommand(),
                        permissionHealth = appsRepo.getPermissionHealthStatus()
                    )
                }
            }
        }
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val hidden = _uiState.value.preferences.hiddenPackages
            val (apps, icons) = appsRepo.loadLaunchableApps(hidden)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    apps = apps,
                    appIcons = icons,
                    isDefaultHomeLauncher = appsRepo.isDefaultHomeLauncher(),
                    isDeviceAdmin = appsRepo.isDeviceAdminActive(),
                    isDeviceOwner = appsRepo.isDeviceOwnerActive(),
                    shizukuState = appsRepo.getShizukuState(),
                    deviceOwnerCommand = appsRepo.getDeviceOwnerAdbCommand(),
                    permissionHealth = appsRepo.getPermissionHealthStatus()
                )
            }
        }
    }

    fun completeOnboarding(pin: String?, enableCalcDisguise: Boolean) {
        viewModelScope.launch {
            if (!pin.isNullOrBlank()) {
                prefsRepo.setPin(pin)
            }
            prefsRepo.setLockMode(
                if (enableCalcDisguise) VaultLockMode.CALCULATOR_DISGUISE else VaultLockMode.PIN
            )
            prefsRepo.completeOnboarding()
            _uiState.update { it.copy(isVaultUnlocked = true, pinError = false) }
        }
    }

    fun tryUnlockWithPin(pin: String): Boolean {
        val prefs = _uiState.value.preferences
        val valid = !prefs.hasPin || prefs.pinHash == VaultPreferencesRepository.hashPin(pin)
        if (valid) {
            _uiState.update { it.copy(isVaultUnlocked = true, pinError = false) }
        } else {
            _uiState.update { it.copy(pinError = true) }
        }
        return valid
    }

    fun clearPinError() {
        _uiState.update { it.copy(pinError = false) }
    }

    fun lockVaultNow() {
        AppGuardSessionManager.clearAllUnlocked()
        if (_uiState.value.preferences.hasPin) {
            _uiState.update { it.copy(isVaultUnlocked = false, pinError = false) }
        }
    }

    fun onAppWentToBackground() {
        if (launchingExternalApp) {
            launchingExternalApp = false
            return
        }
        val prefs = _uiState.value.preferences
        if (prefs.autoLockOnBackground && prefs.hasPin && prefs.hasCompletedOnboarding) {
            _uiState.update { it.copy(isVaultUnlocked = false, pinError = false) }
        }
    }

    fun toggleHideApp(app: InstalledAppInfo) {
        viewModelScope.launch {
            val nowHidden = prefsRepo.toggleHideApp(app.packageName)
            appsRepo.setSystemApplicationHidden(app.packageName, nowHidden)
            val strings = stringsFor(_uiState.value.preferences.language)
            val msg = if (nowHidden) {
                strings.appHiddenMsg(app.label)
            } else {
                strings.appUnhiddenMsg(app.label)
            }
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun unhideAllApps() {
        viewModelScope.launch {
            val currentHidden = _uiState.value.preferences.hiddenPackages
            currentHidden.forEach { pkg ->
                appsRepo.setSystemApplicationHidden(pkg, false)
            }
            prefsRepo.unhideAllApps()
            val strings = stringsFor(_uiState.value.preferences.language)
            _uiState.update { it.copy(statusMessage = strings.allUnhiddenMsg) }
        }
    }

    fun launchApp(packageName: String) {
        launchingExternalApp = true
        viewModelScope.launch {
            val ok = appsRepo.launchApp(packageName)
            if (!ok) {
                launchingExternalApp = false
                val strings = stringsFor(_uiState.value.preferences.language)
                _uiState.update { it.copy(statusMessage = strings.cannotLaunchMsg) }
            }
        }
    }

    fun openAppSystemInfo(packageName: String) {
        launchingExternalApp = true
        appsRepo.openAppSystemSettings(packageName)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: AppCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setNewPin(pin: String, enableGuardAfter: Boolean = false) {
        viewModelScope.launch {
            prefsRepo.setPin(pin)
            val strings = stringsFor(_uiState.value.preferences.language)
            if (enableGuardAfter && appsRepo.getPermissionHealthStatus().isCoreGuardReady) {
                AppGuardSessionManager.updatePolicySnapshot(
                    guardActive = true,
                    hasPin = true,
                    hiddenPackages = _uiState.value.preferences.hiddenPackages
                )
                prefsRepo.setAppGuardEnabled(true)
                AppGuardService.start(getApplication())
                _uiState.update { it.copy(statusMessage = strings.guardEnabledMsg) }
            } else {
                _uiState.update { it.copy(statusMessage = strings.pinSavedMsg) }
            }
        }
    }

    fun removePin() {
        viewModelScope.launch {
            prefsRepo.clearPin()
            val strings = stringsFor(_uiState.value.preferences.language)
            _uiState.update { it.copy(statusMessage = strings.pinRemovedMsg) }
        }
    }

    fun setLockMode(mode: VaultLockMode) {
        viewModelScope.launch {
            prefsRepo.setLockMode(mode)
        }
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoLockOnBackground(enabled)
        }
    }

    fun setLauncherModeEnabled(enabled: Boolean) {
        appsRepo.setSystemLauncherComponentEnabled(enabled)
        viewModelScope.launch {
            prefsRepo.setLauncherModeEnabled(enabled)
            _uiState.update { it.copy(isDefaultHomeLauncher = appsRepo.isDefaultHomeLauncher()) }
        }
    }

    fun createSetDefaultHomeIntent(): android.content.Intent {
        launchingExternalApp = true
        appsRepo.setSystemLauncherComponentEnabled(true)
        viewModelScope.launch {
            prefsRepo.setLauncherModeEnabled(true)
        }
        return appsRepo.createSetDefaultHomeIntent()
    }

    fun createActivateDeviceAdminIntent(): android.content.Intent {
        launchingExternalApp = true
        return appsRepo.createActivateDeviceAdminIntent()
    }

    fun toggleAppGuard(enabled: Boolean): Boolean {
        val strings = stringsFor(_uiState.value.preferences.language)
        if (enabled) {
            if (!_uiState.value.preferences.hasPin) {
                _uiState.update { it.copy(statusMessage = strings.guardNeedsPinMsg) }
                return false
            }
            val health = appsRepo.getPermissionHealthStatus()
            if (!health.isCoreGuardReady) {
                _uiState.update {
                    it.copy(
                        permissionHealth = health,
                        statusMessage = strings.guardNeedsPermMsg
                    )
                }
                return false
            }
            AppGuardSessionManager.updatePolicySnapshot(
                guardActive = true,
                hasPin = true,
                hiddenPackages = _uiState.value.preferences.hiddenPackages
            )
            viewModelScope.launch {
                prefsRepo.setAppGuardEnabled(true)
                AppGuardService.start(getApplication())
            }
            _uiState.update { it.copy(statusMessage = strings.guardEnabledMsg) }
            return true
        } else {
            AppGuardSessionManager.updatePolicySnapshot(
                guardActive = false,
                hasPin = _uiState.value.preferences.hasPin,
                hiddenPackages = _uiState.value.preferences.hiddenPackages
            )
            viewModelScope.launch {
                prefsRepo.setAppGuardEnabled(false)
                AppGuardService.stop(getApplication())
            }
            _uiState.update { it.copy(statusMessage = strings.guardDisabledMsg) }
            return true
        }
    }

    fun openUsageAccessSettings() {
        launchingExternalApp = true
        appsRepo.openUsageAccessSettings()
    }

    fun openOverlayPermissionSettings() {
        launchingExternalApp = true
        appsRepo.openOverlayPermissionSettings()
    }

    fun openAccessibilitySettings() {
        launchingExternalApp = true
        appsRepo.openAccessibilitySettings()
    }

    fun openOwnAppInfo() {
        launchingExternalApp = true
        appsRepo.openAppSystemSettings(getApplication<Application>().packageName)
    }

    fun openBatteryOptimizationSettings() {
        launchingExternalApp = true
        appsRepo.openBatteryOptimizationSettings()
    }

    fun openOemAutoStartSettings() {
        launchingExternalApp = true
        appsRepo.openOemAutoStartSettings()
    }

    fun requestAddQuickTile() {
        val strings = stringsFor(_uiState.value.preferences.language)
        appsRepo.requestAddQuickSettingsTile { added ->
            _uiState.update {
                it.copy(
                    statusMessage = if (added) strings.quickTileAddedMsg else strings.quickTileManualHint
                )
            }
        }
    }

    fun setGuardCamouflageCrash(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setGuardCamouflageCrash(enabled)
        }
    }

    fun requestShizukuPermission() {
        appsRepo.requestShizukuPermission()
    }

    fun openShizukuAppOrStore() {
        launchingExternalApp = true
        appsRepo.openShizukuAppOrStore()
    }

    fun onAppResumed() {
        viewModelScope.launch {
            appsRepo.recloakHiddenAppsIfNeeded(_uiState.value.preferences.hiddenPackages)
            refreshDefaultLauncherStatus()
            _uiState.value.selectedHelperApp?.let { selected ->
                val diagnostics = appsRepo.inspectExternalApp(selected.packageName)
                _uiState.update { it.copy(helperDiagnostics = diagnostics) }
            }
        }
    }

    fun selectHelperApp(app: InstalledAppInfo) {
        _uiState.update {
            it.copy(
                selectedHelperApp = app,
                helperDiagnostics = it.helperDiagnostics?.takeIf { diag ->
                    diag.packageName == app.packageName
                }?.copy(isRefreshing = true)
            )
        }
        refreshHelperDiagnostics(app.packageName)
    }

    fun clearSelectedHelperApp() {
        _uiState.update { it.copy(selectedHelperApp = null, helperDiagnostics = null) }
    }

    fun refreshHelperDiagnostics(packageName: String? = _uiState.value.selectedHelperApp?.packageName) {
        val target = packageName ?: return
        viewModelScope.launch {
            val diagnostics = appsRepo.inspectExternalApp(target)
            _uiState.update { current ->
                if (current.selectedHelperApp?.packageName == target) {
                    current.copy(helperDiagnostics = diagnostics)
                } else {
                    current
                }
            }
        }
    }

    fun openHelperPermissionSettings(type: HelperPermissionType, packageName: String) {
        launchingExternalApp = true
        when (type) {
            HelperPermissionType.USAGE_ACCESS -> appsRepo.openUsageAccessSettingsFor(packageName)
            HelperPermissionType.OVERLAY -> appsRepo.openOverlaySettingsFor(packageName)
            HelperPermissionType.ACCESSIBILITY -> appsRepo.openAccessibilitySettings()
            HelperPermissionType.BATTERY -> appsRepo.openBatteryOptimizationSettings()
            HelperPermissionType.NOTIFICATIONS -> appsRepo.openAppSystemSettings(packageName)
        }
    }

    fun grantHelperPermissionViaShizuku(type: HelperPermissionType, packageName: String) {
        viewModelScope.launch {
            val strings = stringsFor(_uiState.value.preferences.language)
            val ok = when (type) {
                HelperPermissionType.USAGE_ACCESS -> appsRepo.grantExternalUsageAccessViaShizuku(packageName)
                HelperPermissionType.OVERLAY -> appsRepo.grantExternalOverlayViaShizuku(packageName)
                HelperPermissionType.BATTERY -> appsRepo.grantExternalBatteryViaShizuku(packageName)
                HelperPermissionType.NOTIFICATIONS -> appsRepo.grantExternalNotificationsViaShizuku(packageName)
                HelperPermissionType.ACCESSIBILITY -> {
                    val component = _uiState.value.helperDiagnostics?.accessibilityComponent
                    if (component.isNullOrBlank()) {
                        false
                    } else {
                        appsRepo.grantExternalAccessibilityViaShizuku(packageName, component)
                    }
                }
            }
            val updated = appsRepo.inspectExternalApp(packageName)
            _uiState.update {
                it.copy(
                    helperDiagnostics = updated,
                    statusMessage = if (ok) strings.appHelperPermEnabledMsg else strings.appHelperPermFailedMsg
                )
            }
        }
    }

    fun refreshDefaultLauncherStatus() {
        _uiState.update {
            it.copy(
                isDefaultHomeLauncher = appsRepo.isDefaultHomeLauncher(),
                isDeviceAdmin = appsRepo.isDeviceAdminActive(),
                isDeviceOwner = appsRepo.isDeviceOwnerActive(),
                shizukuState = appsRepo.getShizukuState(),
                permissionHealth = appsRepo.getPermissionHealthStatus()
            )
        }
    }

    fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun openSystemDefaultHomeSettings() {
        launchingExternalApp = true
        appsRepo.openDefaultHomeSettings()
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
        }
    }

    fun setThemeMode(mode: VaultThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
