package com.example.data

import androidx.compose.ui.graphics.ImageBitmap
import com.example.guard.ShizukuConnectionState

enum class AppLanguage {
    BN,
    EN
}

enum class VaultLockMode {
    PIN,
    CALCULATOR_DISGUISE
}

enum class VaultThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class AppCategory {
    ALL,
    USER,
    SYSTEM,
    HIDDEN
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val versionName: String,
    val isHidden: Boolean = false
)

data class VaultPreferences(
    val hiddenPackages: Set<String> = emptySet(),
    val pinHash: String? = null,
    val lockMode: VaultLockMode = VaultLockMode.CALCULATOR_DISGUISE,
    val isLauncherModeEnabled: Boolean = true,
    val isAppGuardEnabled: Boolean = false,
    val guardCamouflageCrash: Boolean = false,
    val autoLockOnBackground: Boolean = true,
    val language: AppLanguage = AppLanguage.BN,
    val themeMode: VaultThemeMode = VaultThemeMode.DARK,
    val hasCompletedOnboarding: Boolean = false
) {
    val hasPin: Boolean get() = !pinHash.isNullOrBlank()
}

data class PermissionHealthStatus(
    val hasUsageAccess: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasAccessibilityService: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val hasBatteryExemption: Boolean = false
) {
    val isCoreGuardReady: Boolean get() = (hasUsageAccess || hasAccessibilityService) && hasOverlayPermission
}

data class ExternalAppDiagnostics(
    val packageName: String = "",
    val declaresUsageAccess: Boolean = false,
    val hasUsageAccess: Boolean? = null,
    val declaresOverlay: Boolean = false,
    val hasOverlay: Boolean? = null,
    val accessibilityComponent: String? = null,
    val hasAccessibilityEnabled: Boolean = false,
    val declaresNotifications: Boolean = false,
    val hasNotifications: Boolean = false,
    val hasBatteryExemption: Boolean = false,
    val isRefreshing: Boolean = false
)

data class VaultUiState(
    val isLoading: Boolean = true,
    val apps: List<InstalledAppInfo> = emptyList(),
    val appIcons: Map<String, ImageBitmap> = emptyMap(),
    val preferences: VaultPreferences = VaultPreferences(),
    val isVaultUnlocked: Boolean = false,
    val isDefaultHomeLauncher: Boolean = false,
    val isDeviceAdmin: Boolean = false,
    val isDeviceOwner: Boolean = false,
    val shizukuState: ShizukuConnectionState = ShizukuConnectionState.NOT_INSTALLED,
    val deviceOwnerCommand: String = "",
    val permissionHealth: PermissionHealthStatus = PermissionHealthStatus(),
    val selectedHelperApp: InstalledAppInfo? = null,
    val helperDiagnostics: ExternalAppDiagnostics? = null,
    val searchQuery: String = "",
    val selectedCategory: AppCategory = AppCategory.ALL,
    val pinError: Boolean = false,
    val statusMessage: String? = null
) {
    val hiddenApps: List<InstalledAppInfo>
        get() = apps.filter { it.isHidden }

    val visibleApps: List<InstalledAppInfo>
        get() = apps.filter { !it.isHidden }

    val filteredApps: List<InstalledAppInfo>
        get() {
            val base = when (selectedCategory) {
                AppCategory.ALL -> apps
                AppCategory.USER -> apps.filter { !it.isSystemApp }
                AppCategory.SYSTEM -> apps.filter { it.isSystemApp }
                AppCategory.HIDDEN -> apps.filter { it.isHidden }
            }
            val query = searchQuery.trim()
            return if (query.isEmpty()) {
                base
            } else {
                base.filter {
                    it.label.contains(query, ignoreCase = true) ||
                        it.packageName.contains(query, ignoreCase = true)
                }
            }
        }
}
