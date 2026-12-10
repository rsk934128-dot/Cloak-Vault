package com.example.data

import android.Manifest
import android.app.AppOpsManager
import android.app.StatusBarManager
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.example.R
import com.example.VaultDeviceAdminReceiver
import com.example.guard.AppGuardSessionManager
import com.example.guard.ShizukuBridge
import com.example.guard.ShizukuConnectionState
import com.example.guard.ShizukuPackageHiderService
import com.example.guard.VaultAccessibilityService
import com.example.guard.VaultQuickTileService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceAppsRepository(private val context: Context) {

    private val iconCache = mutableMapOf<String, ImageBitmap>()

    private val adminComponent: ComponentName
        get() = ComponentName(context, VaultDeviceAdminReceiver::class.java)

    private val devicePolicyManager: DevicePolicyManager?
        get() = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

    fun isDeviceAdminActive(): Boolean {
        return runCatching {
            devicePolicyManager?.isAdminActive(adminComponent) == true
        }.getOrDefault(false)
    }

    fun isDeviceOwnerActive(): Boolean {
        return runCatching {
            devicePolicyManager?.isDeviceOwnerApp(context.packageName) == true
        }.getOrDefault(false)
    }

    fun getDeviceOwnerAdbCommand(): String {
        return "adb shell dpm set-device-owner ${context.packageName}/${VaultDeviceAdminReceiver::class.java.name}"
    }

    fun createActivateDeviceAdminIntent(): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Allows Cloak Vault to protect and hide apps at the device level without changing your default launcher."
            )
        }
    }

    suspend fun setSystemApplicationHidden(packageName: String, hidden: Boolean): Boolean {
        val dpm = devicePolicyManager
        if (dpm != null && isDeviceOwnerActive()) {
            return runCatching {
                dpm.setApplicationHidden(adminComponent, packageName, hidden)
            }.getOrDefault(false)
        }
        if (ShizukuBridge.getConnectionState(context) == ShizukuConnectionState.READY) {
            return ShizukuBridge.setPackageHidden(context, packageName, hidden)
        }
        return false
    }

    fun getShizukuState(): ShizukuConnectionState {
        return ShizukuBridge.getConnectionState(context)
    }

    fun requestShizukuPermission(): Boolean {
        return ShizukuBridge.requestPermission()
    }

    fun openShizukuAppOrStore() {
        ShizukuBridge.openShizukuAppOrStore(context)
    }

    fun isSystemApplicationHidden(packageName: String): Boolean {
        val dpm = devicePolicyManager ?: return false
        if (!isDeviceOwnerActive()) return false
        return runCatching {
            dpm.isApplicationHidden(adminComponent, packageName)
        }.getOrDefault(false)
    }

    fun getPermissionHealthStatus(): PermissionHealthStatus {
        return PermissionHealthStatus(
            hasUsageAccess = hasUsageAccessPermission(),
            hasOverlayPermission = Settings.canDrawOverlays(context),
            hasAccessibilityService = isAccessibilityServiceEnabled(),
            hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            },
            hasBatteryExemption = isIgnoringBatteryOptimizations()
        )
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return runCatching {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(false)
    }

    private fun hasUsageAccessPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabledServices = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()
        val fullName = "${context.packageName}/${VaultAccessibilityService::class.java.name}"
        val shortName = "${context.packageName}/.guard.VaultAccessibilityService"
        return enabledServices.contains(fullName, ignoreCase = true) ||
            enabledServices.contains(shortName, ignoreCase = true)
    }

    fun openUsageAccessSettings(): Boolean {
        val packageSpecific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(packageSpecific) }.isSuccess) {
            return true
        }
        val general = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(general)
            true
        }.getOrDefault(false)
    }

    fun openOverlayPermissionSettings(): Boolean {
        val packageSpecific = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(packageSpecific) }.isSuccess) {
            return true
        }
        val general = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(general)
            true
        }.getOrDefault(false)
    }

    fun openAccessibilitySettings(): Boolean {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openBatteryOptimizationSettings(): Boolean {
        val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(listIntent) }.isSuccess) {
            return true
        }
        return openAppSystemSettings(context.packageName)
    }

    fun openOemAutoStartSettings(): Boolean {
        val candidates = listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")
        )
        for (component in candidates) {
            val intent = Intent().apply {
                this.component = component
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return openBatteryOptimizationSettings()
    }

    fun requestAddQuickSettingsTile(onResult: (Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val statusBarManager = context.getSystemService(StatusBarManager::class.java)
            if (statusBarManager != null) {
                runCatching {
                    statusBarManager.requestAddTileService(
                        VaultQuickTileService.componentName(context.packageName),
                        context.getString(R.string.quick_tile_label),
                        Icon.createWithResource(context, R.drawable.ic_tile_cloak),
                        context.mainExecutor
                    ) { resultCode ->
                        onResult(
                            resultCode == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                                resultCode == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                        )
                    }
                    return
                }
            }
        }
        onResult(false)
    }

    fun openUsageAccessSettingsFor(packageName: String): Boolean {
        val packageSpecific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(packageSpecific) }.isSuccess) {
            return true
        }
        return openUsageAccessSettings()
    }

    fun openOverlaySettingsFor(packageName: String): Boolean {
        val packageSpecific = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(packageSpecific) }.isSuccess) {
            return true
        }
        return openOverlayPermissionSettings()
    }

    suspend fun inspectExternalApp(packageName: String): ExternalAppDiagnostics = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val requestedPermissions = runCatching {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS).requestedPermissions?.toSet()
        }.getOrNull().orEmpty()

        val declaresUsage = requestedPermissions.contains(Manifest.permission.PACKAGE_USAGE_STATS)
        val declaresOverlay = requestedPermissions.contains(Manifest.permission.SYSTEM_ALERT_WINDOW)
        val declaresNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestedPermissions.contains(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        val accessibilityIntent = Intent("android.accessibilityservice.AccessibilityService").apply {
            setPackage(packageName)
        }
        val accServiceInfo = runCatching {
            pm.queryIntentServices(accessibilityIntent, 0).firstOrNull()?.serviceInfo
        }.getOrNull()
        val accComponent = accServiceInfo?.let { "${it.packageName}/${it.name}" }

        val enabledServices = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()

        val shortAccComponent = accServiceInfo?.name?.let { name ->
            if (name.startsWith(packageName)) {
                "$packageName/${name.removePrefix(packageName)}"
            } else null
        }

        val hasAccessibility = accComponent != null && (
            enabledServices.contains(accComponent, ignoreCase = true) ||
                (shortAccComponent != null && enabledServices.contains(shortAccComponent, ignoreCase = true))
            )

        val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.checkPermission(Manifest.permission.POST_NOTIFICATIONS, packageName) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val hasBattery = runCatching {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            powerManager?.isIgnoringBatteryOptimizations(packageName) == true
        }.getOrDefault(false)

        val shizukuReady = ShizukuBridge.getConnectionState(context) == ShizukuConnectionState.READY
        val hasUsage = if (shizukuReady) {
            ShizukuBridge.queryAppOpAllowed(context, packageName, "GET_USAGE_STATS")
        } else {
            null
        }
        val hasOverlay = if (shizukuReady) {
            ShizukuBridge.queryAppOpAllowed(context, packageName, "SYSTEM_ALERT_WINDOW")
        } else {
            null
        }

        ExternalAppDiagnostics(
            packageName = packageName,
            declaresUsageAccess = declaresUsage,
            hasUsageAccess = hasUsage,
            declaresOverlay = declaresOverlay,
            hasOverlay = hasOverlay,
            accessibilityComponent = accComponent,
            hasAccessibilityEnabled = hasAccessibility,
            declaresNotifications = declaresNotif,
            hasNotifications = hasNotifications,
            hasBatteryExemption = hasBattery,
            isRefreshing = false
        )
    }

    suspend fun grantExternalUsageAccessViaShizuku(packageName: String): Boolean {
        return ShizukuBridge.grantAppPermission(
            context,
            packageName,
            ShizukuPackageHiderService.OP_USAGE_ACCESS
        )
    }

    suspend fun grantExternalOverlayViaShizuku(packageName: String): Boolean {
        return ShizukuBridge.grantAppPermission(
            context,
            packageName,
            ShizukuPackageHiderService.OP_OVERLAY
        )
    }

    suspend fun grantExternalBatteryViaShizuku(packageName: String): Boolean {
        return ShizukuBridge.grantAppPermission(
            context,
            packageName,
            ShizukuPackageHiderService.OP_BATTERY_EXEMPT
        )
    }

    suspend fun grantExternalNotificationsViaShizuku(packageName: String): Boolean {
        return ShizukuBridge.grantAppPermission(
            context,
            packageName,
            ShizukuPackageHiderService.OP_NOTIFICATIONS
        )
    }

    suspend fun grantExternalAccessibilityViaShizuku(
        packageName: String,
        accessibilityComponent: String
    ): Boolean {
        val current = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()
        val entries = current.split(':')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        if (entries.none { it.equals(accessibilityComponent, ignoreCase = true) }) {
            entries.add(accessibilityComponent)
        }
        val merged = entries.joinToString(":")
        return ShizukuBridge.grantAppPermission(
            context,
            packageName,
            ShizukuPackageHiderService.OP_ACCESSIBILITY_SERVICE,
            merged
        )
    }

    suspend fun recloakHiddenAppsIfNeeded(hiddenPackages: Set<String>) {
        if (isDeviceOwnerActive()) {
            val dpm = devicePolicyManager ?: return
            for (pkg in hiddenPackages) {
                if (pkg == context.packageName) continue
                runCatching {
                    if (!dpm.isApplicationHidden(adminComponent, pkg)) {
                        dpm.setApplicationHidden(adminComponent, pkg, true)
                    }
                }
            }
            return
        }
        if (ShizukuBridge.getConnectionState(context) == ShizukuConnectionState.READY) {
            for (pkg in hiddenPackages) {
                if (pkg == context.packageName) continue
                val isCurrentlyDisabled = runCatching {
                    !context.packageManager.getApplicationInfo(pkg, 0).enabled
                }.getOrDefault(false)
                if (!isCurrentlyDisabled) {
                    ShizukuBridge.setPackageHidden(context, pkg, true)
                }
            }
        }
    }

    suspend fun loadLaunchableApps(hiddenPackages: Set<String>): Pair<List<InstalledAppInfo>, Map<String, ImageBitmap>> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = runCatching {
                pm.queryIntentActivities(mainIntent, 0)
            }.getOrDefault(emptyList())

            val seenPackages = HashSet<String>()
            val appList = mutableListOf<InstalledAppInfo>()

            for (info in resolved) {
                val activityInfo = info.activityInfo ?: continue
                val pkg = activityInfo.packageName ?: continue
                if (pkg == context.packageName) continue
                if (!seenPackages.add(pkg)) continue

                val appInfo = activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = runCatching { info.loadLabel(pm).toString().trim() }
                    .getOrDefault(pkg)
                    .ifEmpty { pkg }

                val versionName = runCatching {
                    pm.getPackageInfo(pkg, 0).versionName ?: ""
                }.getOrDefault("")

                if (!iconCache.containsKey(pkg)) {
                    runCatching {
                        val drawable = info.loadIcon(pm)
                        drawableToImageBitmap(drawable)
                    }.getOrNull()?.let { bmp ->
                        iconCache[pkg] = bmp
                    }
                }

                appList.add(
                    InstalledAppInfo(
                        packageName = pkg,
                        label = label,
                        isSystemApp = isSystem,
                        versionName = versionName,
                        isHidden = hiddenPackages.contains(pkg)
                    )
                )
            }

            // Include packages that were hidden at OS level via DevicePolicyManager
            for (hiddenPkg in hiddenPackages) {
                if (seenPackages.contains(hiddenPkg) || hiddenPkg == context.packageName) continue
                runCatching {
                    @Suppress("DEPRECATION")
                    val appInfo = pm.getApplicationInfo(hiddenPkg, PackageManager.MATCH_UNINSTALLED_PACKAGES)
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    val label = pm.getApplicationLabel(appInfo).toString().trim().ifEmpty { hiddenPkg }
                    if (!iconCache.containsKey(hiddenPkg)) {
                        runCatching {
                            drawableToImageBitmap(pm.getApplicationIcon(appInfo))
                        }.getOrNull()?.let { bmp ->
                            iconCache[hiddenPkg] = bmp
                        }
                    }
                    seenPackages.add(hiddenPkg)
                    appList.add(
                        InstalledAppInfo(
                            packageName = hiddenPkg,
                            label = label,
                            isSystemApp = isSystem,
                            versionName = "",
                            isHidden = true
                        )
                    )
                }
            }

            val sorted = appList.sortedWith(
                compareByDescending<InstalledAppInfo> { it.isHidden }
                    .thenBy { it.label.lowercase() }
            )
            sorted to iconCache.toMap()
        }

    suspend fun launchApp(packageName: String): Boolean {
        if (isDeviceOwnerActive() && isSystemApplicationHidden(packageName)) {
            setSystemApplicationHidden(packageName, false)
        } else if (ShizukuBridge.getConnectionState(context) == ShizukuConnectionState.READY) {
            val isDisabled = runCatching {
                !context.packageManager.getApplicationInfo(packageName, PackageManager.MATCH_UNINSTALLED_PACKAGES).enabled
            }.getOrDefault(false)
            if (isDisabled) {
                ShizukuBridge.setPackageHidden(context, packageName, false)
            }
        }
        AppGuardSessionManager.markTemporarilyUnlocked(packageName)
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun openAppSystemSettings(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun setSystemLauncherComponentEnabled(enabled: Boolean) {
        val component = ComponentName(context.packageName, "${context.packageName}.PrivacyLauncherActivity")
        val state = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            context.packageManager.setComponentEnabledSetting(
                component,
                state,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    fun createSetDefaultHomeIntent(): Intent {
        setSystemLauncherComponentEnabled(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openDefaultHomeSettings(): Boolean {
        setSystemLauncherComponentEnabled(true)
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun isDefaultHomeLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = runCatching {
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    private fun drawableToImageBitmap(drawable: Drawable, targetSizePx: Int = 96): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width == targetSizePx && src.height == targetSizePx) {
                return src.asImageBitmap()
            }
            val scaled = Bitmap.createScaledBitmap(src, targetSizePx, targetSizePx, true)
            return scaled.asImageBitmap()
        }
        val width = targetSizePx
        val height = targetSizePx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
