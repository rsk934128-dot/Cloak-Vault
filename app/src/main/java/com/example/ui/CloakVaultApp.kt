package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.AppLanguage
import com.example.data.InstalledAppInfo
import com.example.data.LocalizedStrings
import com.example.data.VaultLockMode
import com.example.data.VaultThemeMode
import com.example.data.VaultUiState
import com.example.data.stringsFor
import com.example.ui.components.AppActionBottomSheet
import com.example.ui.components.PermissionWizardSheet
import com.example.ui.components.SetPinDialog
import com.example.ui.screens.AppHelperScreen
import com.example.ui.screens.AppPickerScreen
import com.example.ui.screens.CalculatorDisguiseScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StealthHomeScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.CloakVaultTheme

const val ROUTE_VAULT = "vault"
const val ROUTE_APPS = "apps"
const val ROUTE_HOME_MODE = "home_mode"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_APP_HELPER = "app_helper"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private enum class RootScreenMode {
    ONBOARDING,
    CALCULATOR_LOCK,
    PIN_LOCK,
    LAUNCHER_HOME,
    VAULT_SHELL
}

@Composable
fun CloakVaultRoot(
    viewModel: CloakVaultViewModel,
    launchedAsSystemHome: Boolean = false
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val strings = remember(prefs.language) { stringsFor(prefs.language) }

    val darkTheme = when (prefs.themeMode) {
        VaultThemeMode.DARK -> true
        VaultThemeMode.LIGHT -> false
        VaultThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var launcherModeUnlockRequested by remember { mutableStateOf(false) }

    val rootMode = when {
        !prefs.hasCompletedOnboarding && !launchedAsSystemHome -> RootScreenMode.ONBOARDING
        launchedAsSystemHome && !launcherModeUnlockRequested -> RootScreenMode.LAUNCHER_HOME
        prefs.hasPin && !state.isVaultUnlocked -> {
            if (prefs.lockMode == VaultLockMode.CALCULATOR_DISGUISE) {
                RootScreenMode.CALCULATOR_LOCK
            } else {
                RootScreenMode.PIN_LOCK
            }
        }
        else -> RootScreenMode.VAULT_SHELL
    }

    if (launchedAsSystemHome && launcherModeUnlockRequested) {
        BackHandler {
            launcherModeUnlockRequested = false
            viewModel.lockVaultNow()
        }
    }

    CloakVaultTheme(
        darkTheme = darkTheme,
        useBengaliPrimary = prefs.language == AppLanguage.BN
    ) {
        Crossfade(targetState = rootMode, label = "root_mode") { mode ->
            when (mode) {
                RootScreenMode.ONBOARDING -> {
                    OnboardingScreen(
                        language = prefs.language,
                        strings = strings,
                        onToggleLanguage = { viewModel.setLanguage(it) },
                        onComplete = { pin, calcDisguise ->
                            viewModel.completeOnboarding(pin, calcDisguise)
                        }
                    )
                }

                RootScreenMode.CALCULATOR_LOCK -> {
                    CalculatorDisguiseScreen(
                        strings = strings,
                        pinError = state.pinError,
                        onAttemptUnlock = { pin -> viewModel.tryUnlockWithPin(pin) }
                    )
                }

                RootScreenMode.PIN_LOCK -> {
                    PinLockScreen(
                        strings = strings,
                        pinError = state.pinError,
                        onClearError = { viewModel.clearPinError() },
                        onAttemptUnlock = { pin -> viewModel.tryUnlockWithPin(pin) }
                    )
                }

                RootScreenMode.LAUNCHER_HOME -> {
                    val defaultHomeLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.StartActivityForResult()
                    ) {
                        viewModel.refreshDefaultLauncherStatus()
                    }
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        StealthHomeScreen(
                            state = state,
                            strings = strings,
                            onLaunchApp = { app -> viewModel.launchApp(app.packageName) },
                            onEnableAndOpenHomeSettings = {
                                runCatching {
                                    defaultHomeLauncher.launch(viewModel.createSetDefaultHomeIntent())
                                }.onFailure {
                                    viewModel.openSystemDefaultHomeSettings()
                                }
                            },
                            onOpenVaultOrLock = { launcherModeUnlockRequested = true },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }

                RootScreenMode.VAULT_SHELL -> {
                    CloakVaultShell(
                        state = state,
                        strings = strings,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CloakVaultShell(
    state: VaultUiState,
    strings: LocalizedStrings,
    viewModel: CloakVaultViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_VAULT
    val snackbarHostState = remember { SnackbarHostState() }
    var sheetApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var showPermissionWizard by remember { mutableStateOf(false) }
    var showPinSetupForGuard by remember { mutableStateOf(false) }
    val defaultHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultLauncherStatus()
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navItems = remember(strings) {
        listOf(
            NavDestinationItem(
                route = ROUTE_VAULT,
                label = strings.navVault,
                selectedIcon = Icons.Rounded.Lock,
                unselectedIcon = Icons.Outlined.Lock,
                testTag = "nav_vault"
            ),
            NavDestinationItem(
                route = ROUTE_APPS,
                label = strings.navApps,
                selectedIcon = Icons.Rounded.Apps,
                unselectedIcon = Icons.Outlined.Apps,
                testTag = "nav_apps"
            ),
            NavDestinationItem(
                route = ROUTE_HOME_MODE,
                label = strings.navHomeMode,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home_mode"
            ),
            NavDestinationItem(
                route = ROUTE_SETTINGS,
                label = strings.navSettings,
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings"
            )
        )
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        if (currentRoute == ROUTE_APP_HELPER) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.cancel
                                )
                            }
                        }
                    },
                    title = {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            if (currentRoute != ROUTE_APP_HELPER) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (currentRoute == ROUTE_APP_HELPER) {
                                    strings.appHelperTitle
                                } else {
                                    strings.appName
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    actions = {
                        if (state.preferences.hasPin) {
                            IconButton(
                                onClick = { viewModel.lockVaultNow() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_lock_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(id = R.string.cd_lock_vault),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_VAULT
                    ) {
                        composable(ROUTE_VAULT) {
                            VaultScreen(
                                state = state,
                                strings = strings,
                                onNavigateToApps = { navigateTab(ROUTE_APPS) },
                                onNavigateToHomeMode = { navigateTab(ROUTE_HOME_MODE) },
                                onOpenPermissionWizard = { showPermissionWizard = true },
                                onLockNow = { viewModel.lockVaultNow() },
                                onLaunchApp = { app -> viewModel.launchApp(app.packageName) },
                                onSelectAppActions = { app -> sheetApp = app }
                            )
                        }
                        composable(ROUTE_APPS) {
                            AppPickerScreen(
                                state = state,
                                strings = strings,
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onSelectCategory = { viewModel.selectCategory(it) },
                                onRefresh = { viewModel.refreshInstalledApps() },
                                onToggleHide = { app -> viewModel.toggleHideApp(app) },
                                onSelectAppActions = { app -> sheetApp = app }
                            )
                        }
                        composable(ROUTE_HOME_MODE) {
                            StealthHomeScreen(
                                state = state,
                                strings = strings,
                                onLaunchApp = { app -> viewModel.launchApp(app.packageName) },
                                onEnableAndOpenHomeSettings = {
                                    runCatching {
                                        defaultHomeLauncher.launch(viewModel.createSetDefaultHomeIntent())
                                    }.onFailure {
                                        viewModel.openSystemDefaultHomeSettings()
                                    }
                                },
                                onOpenVaultOrLock = { navigateTab(ROUTE_VAULT) }
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                state = state,
                                strings = strings,
                                onSetLockMode = { viewModel.setLockMode(it) },
                                onSetNewPin = { viewModel.setNewPin(it) },
                                onRemovePin = { viewModel.removePin() },
                                onSetAutoLock = { viewModel.setAutoLockOnBackground(it) },
                                onSetLauncherMode = { viewModel.setLauncherModeEnabled(it) },
                                onOpenHomeSettings = {
                                    runCatching {
                                        defaultHomeLauncher.launch(viewModel.createSetDefaultHomeIntent())
                                    }.onFailure {
                                        viewModel.openSystemDefaultHomeSettings()
                                    }
                                },
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onActivateDeviceAdmin = {
                                    runCatching {
                                        defaultHomeLauncher.launch(viewModel.createActivateDeviceAdminIntent())
                                    }
                                },
                                onCopyDeviceOwnerCommand = { msg -> viewModel.showStatusMessage(msg) },
                                onToggleAppGuard = { enabled ->
                                    val ok = viewModel.toggleAppGuard(enabled)
                                    if (!ok && enabled) {
                                        if (!state.preferences.hasPin) {
                                            showPinSetupForGuard = true
                                        } else if (!state.permissionHealth.isCoreGuardReady) {
                                            showPermissionWizard = true
                                        }
                                    }
                                },
                                onSetGuardCamouflageCrash = { viewModel.setGuardCamouflageCrash(it) },
                                onOpenPermissionWizard = { showPermissionWizard = true },
                                onAddQuickTile = { viewModel.requestAddQuickTile() },
                                onOpenAppHelper = { navController.navigate(ROUTE_APP_HELPER) },
                                onRequestShizukuPermission = { viewModel.requestShizukuPermission() },
                                onOpenShizukuApp = { viewModel.openShizukuAppOrStore() },
                                onUnhideAll = { viewModel.unhideAllApps() }
                            )
                        }
                        composable(ROUTE_APP_HELPER) {
                            AppHelperScreen(
                                state = state,
                                strings = strings,
                                onSelectApp = { app -> viewModel.selectHelperApp(app) },
                                onClearSelection = { viewModel.clearSelectedHelperApp() },
                                onRefreshDiagnostics = { viewModel.refreshHelperDiagnostics() },
                                onOpenPermissionSettings = { type, pkg ->
                                    viewModel.openHelperPermissionSettings(type, pkg)
                                },
                                onGrantViaShizuku = { type, pkg ->
                                    viewModel.grantHelperPermissionViaShizuku(type, pkg)
                                },
                                onOpenAppInfo = { pkg -> viewModel.openAppSystemInfo(pkg) },
                                onLaunchTestApp = { pkg -> viewModel.launchApp(pkg) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPermissionWizard) {
        PermissionWizardSheet(
            health = state.permissionHealth,
            strings = strings,
            onDismiss = { showPermissionWizard = false },
            onOpenUsageAccess = { viewModel.openUsageAccessSettings() },
            onOpenOverlay = { viewModel.openOverlayPermissionSettings() },
            onOpenAccessibility = { viewModel.openAccessibilitySettings() },
            onOpenBatterySettings = { viewModel.openBatteryOptimizationSettings() },
            onOpenOemAutoStart = { viewModel.openOemAutoStartSettings() },
            onOpenOwnAppInfo = { viewModel.openOwnAppInfo() },
            onPermissionsUpdated = { viewModel.refreshDefaultLauncherStatus() },
            onEnableGuardNow = {
                val ok = viewModel.toggleAppGuard(true)
                if (!ok && !state.preferences.hasPin) {
                    showPinSetupForGuard = true
                }
            }
        )
    }

    if (showPinSetupForGuard) {
        SetPinDialog(
            strings = strings,
            onDismiss = { showPinSetupForGuard = false },
            onSavePin = { pin ->
                showPinSetupForGuard = false
                viewModel.setNewPin(pin, enableGuardAfter = true)
            }
        )
    }

    sheetApp?.let { selectedApp ->
        val latest = state.apps.find { it.packageName == selectedApp.packageName } ?: selectedApp
        AppActionBottomSheet(
            app = latest,
            icon = state.appIcons[latest.packageName],
            strings = strings,
            onDismiss = { sheetApp = null },
            onToggleHide = { viewModel.toggleHideApp(latest) },
            onLaunch = { viewModel.launchApp(latest.packageName) },
            onOpenSystemInfo = { viewModel.openAppSystemInfo(latest.packageName) },
            onTestServices = {
                viewModel.selectHelperApp(latest)
                navController.navigate(ROUTE_APP_HELPER)
            }
        )
    }
}
