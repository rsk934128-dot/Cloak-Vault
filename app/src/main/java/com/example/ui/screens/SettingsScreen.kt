package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.LocalizedStrings
import com.example.data.VaultLockMode
import com.example.data.VaultThemeMode
import com.example.data.VaultUiState
import com.example.guard.ShizukuConnectionState
import com.example.ui.components.SetPinDialog
import com.example.ui.theme.MonoFontFamily

@Composable
fun SettingsScreen(
    state: VaultUiState,
    strings: LocalizedStrings,
    onSetLockMode: (VaultLockMode) -> Unit,
    onSetNewPin: (String) -> Unit,
    onRemovePin: () -> Unit,
    onSetAutoLock: (Boolean) -> Unit,
    onSetLauncherMode: (Boolean) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (VaultThemeMode) -> Unit,
    onActivateDeviceAdmin: () -> Unit,
    onCopyDeviceOwnerCommand: (String) -> Unit,
    onToggleAppGuard: (Boolean) -> Unit,
    onSetGuardCamouflageCrash: (Boolean) -> Unit,
    onOpenPermissionWizard: () -> Unit,
    onAddQuickTile: () -> Unit,
    onOpenAppHelper: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onUnhideAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    var showPinDialog by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Section 1: Security & Disguise
            SettingsSectionCard(title = strings.sectionSecurity) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.disguiseModeLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (prefs.lockMode == VaultLockMode.CALCULATOR_DISGUISE) {
                                strings.disguiseCalcDesc
                            } else {
                                strings.disguisePinDesc
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.lockMode == VaultLockMode.CALCULATOR_DISGUISE,
                        onCheckedChange = { isCalc ->
                            onSetLockMode(
                                if (isCalc) VaultLockMode.CALCULATOR_DISGUISE else VaultLockMode.PIN
                            )
                        },
                        modifier = Modifier.testTag("settings_calc_disguise_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPinDialog = true }
                        .padding(vertical = 4.dp)
                        .testTag("settings_change_pin_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (prefs.hasPin) strings.changePinLabel else strings.setPinLabel,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (prefs.hasPin) {
                    OutlinedButton(
                        onClick = onRemovePin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_remove_pin_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(strings.removePinLabel)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockClock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.autoLockLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = strings.autoLockDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.autoLockOnBackground,
                        onCheckedChange = onSetAutoLock,
                        modifier = Modifier.testTag("settings_autolock_switch")
                    )
                }
            }

            // Section 2: Real-Time App Lock Guard (Usage Access & Accessibility)
            SettingsSectionCard(title = strings.appGuardCardTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.appGuardToggleLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = strings.appGuardToggleDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.isAppGuardEnabled,
                        onCheckedChange = onToggleAppGuard,
                        modifier = Modifier.testTag("settings_app_guard_switch")
                    )
                }

                FilledTonalButton(
                    onClick = onOpenPermissionWizard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_permission_wizard_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.openPermissionWizardBtn)
                }

                OutlinedButton(
                    onClick = onAddQuickTile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_add_quick_tile_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Tune, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.addQuickTileBtn)
                }

                Text(
                    text = strings.bootAutoStartNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.fakeCrashToggleLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = strings.fakeCrashToggleDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.guardCamouflageCrash,
                        onCheckedChange = onSetGuardCamouflageCrash,
                        modifier = Modifier.testTag("settings_fake_crash_switch")
                    )
                }
            }

            // Section 3: Developer App Tester & Permission Helper
            SettingsSectionCard(title = strings.appHelperCardTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.appHelperCardDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = onOpenAppHelper,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_app_helper_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.openAppHelperBtn)
                }
            }

            // Section 3: Shizuku Wireless Mode (True Hide Without Default Launcher)
            SettingsSectionCard(title = strings.shizukuCardTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.shizukuCardTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when (state.shizukuState) {
                            ShizukuConnectionState.READY -> MaterialTheme.colorScheme.primaryContainer
                            ShizukuConnectionState.NEEDS_PERMISSION -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = when (state.shizukuState) {
                                ShizukuConnectionState.READY -> strings.shizukuReadyBadge
                                ShizukuConnectionState.NEEDS_PERMISSION -> strings.shizukuNeedsPermBadge
                                ShizukuConnectionState.NOT_RUNNING -> strings.shizukuNotRunningBadge
                                ShizukuConnectionState.NOT_INSTALLED -> strings.shizukuNotInstalledBadge
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when (state.shizukuState) {
                                ShizukuConnectionState.READY -> MaterialTheme.colorScheme.onPrimaryContainer
                                ShizukuConnectionState.NEEDS_PERMISSION -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = if (state.shizukuState == ShizukuConnectionState.READY) {
                        strings.shizukuActiveBanner
                    } else {
                        strings.shizukuDesc
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when (state.shizukuState) {
                    ShizukuConnectionState.READY -> Unit
                    ShizukuConnectionState.NEEDS_PERMISSION -> {
                        Button(
                            onClick = onRequestShizukuPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_shizuku_grant_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.shizukuRequestPermBtn)
                        }
                    }
                    ShizukuConnectionState.NOT_RUNNING -> {
                        FilledTonalButton(
                            onClick = onOpenShizukuApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_shizuku_open_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.shizukuOpenAppBtn)
                        }
                    }
                    ShizukuConnectionState.NOT_INSTALLED -> {
                        OutlinedButton(
                            onClick = onOpenShizukuApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_shizuku_get_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.shizukuGetAppBtn)
                        }
                    }
                }
            }

            // Section 4: Device Control (Hide Without Default Launcher)
            SettingsSectionCard(title = strings.sectionDeviceControl) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.deviceControlTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            state.isDeviceOwner -> MaterialTheme.colorScheme.primaryContainer
                            state.isDeviceAdmin -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = when {
                                state.isDeviceOwner -> strings.deviceOwnerActiveBadge
                                state.isDeviceAdmin -> strings.deviceAdminActiveBadge
                                else -> strings.deviceControlInactiveBadge
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                state.isDeviceOwner -> MaterialTheme.colorScheme.onPrimaryContainer
                                state.isDeviceAdmin -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = strings.deviceControlDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onActivateDeviceAdmin,
                    enabled = !state.isDeviceAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_activate_admin_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (state.isDeviceAdmin) {
                            strings.deviceAdminAlreadyActive
                        } else {
                            strings.activateDeviceAdminBtn
                        }
                    )
                }

                if (!state.isDeviceOwner && state.deviceOwnerCommand.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Text(
                        text = strings.deviceOwnerAdbTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.deviceOwnerAdbDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.deviceOwnerCommand,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(state.deviceOwnerCommand))
                            onCopyDeviceOwnerCommand(strings.commandCopiedMsg)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_copy_adb_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.copyCommandBtn)
                    }
                }
            }

            // Section 3: Home Launcher Mode
            SettingsSectionCard(title = strings.sectionLauncher) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.systemLauncherLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = strings.systemLauncherDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.isLauncherModeEnabled,
                        onCheckedChange = onSetLauncherMode,
                        modifier = Modifier.testTag("settings_launcher_switch")
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!prefs.isLauncherModeEnabled) {
                            onSetLauncherMode(true)
                        }
                        onOpenHomeSettings()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_home_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.openHomeSettingsLabel)
                }
            }

            // Section 3: Language & Theme
            SettingsSectionCard(title = strings.sectionAppearance) {
                SettingHeaderLabel(icon = Icons.Rounded.Language, text = strings.languageLabel)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.language == AppLanguage.BN,
                        onClick = { onSetLanguage(AppLanguage.BN) },
                        label = { Text("বাংলা") },
                        modifier = Modifier.testTag("lang_chip_bn")
                    )
                    FilterChip(
                        selected = prefs.language == AppLanguage.EN,
                        onClick = { onSetLanguage(AppLanguage.EN) },
                        label = { Text("English") },
                        modifier = Modifier.testTag("lang_chip_en")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                SettingHeaderLabel(icon = Icons.Rounded.Palette, text = strings.themeLabel)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.themeMode == VaultThemeMode.DARK,
                        onClick = { onSetThemeMode(VaultThemeMode.DARK) },
                        label = { Text(strings.themeDark) },
                        modifier = Modifier.testTag("theme_chip_dark")
                    )
                    FilterChip(
                        selected = prefs.themeMode == VaultThemeMode.LIGHT,
                        onClick = { onSetThemeMode(VaultThemeMode.LIGHT) },
                        label = { Text(strings.themeLight) },
                        modifier = Modifier.testTag("theme_chip_light")
                    )
                    FilterChip(
                        selected = prefs.themeMode == VaultThemeMode.SYSTEM,
                        onClick = { onSetThemeMode(VaultThemeMode.SYSTEM) },
                        label = { Text(strings.themeSystem) },
                        modifier = Modifier.testTag("theme_chip_system")
                    )
                }

                if (state.hiddenApps.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onUnhideAll)
                            .padding(vertical = 4.dp)
                            .testTag("settings_unhide_all_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.unhideAllLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = strings.unhideAllDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // How Hiding Works Info Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.howHidingWorksTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = strings.howHidingWorksDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showPinDialog) {
        SetPinDialog(
            strings = strings,
            onDismiss = { showPinDialog = false },
            onSavePin = { pin ->
                showPinDialog = false
                onSetNewPin(pin)
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingHeaderLabel(
    icon: ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}
