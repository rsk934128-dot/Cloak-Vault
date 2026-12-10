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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExternalAppDiagnostics
import com.example.data.InstalledAppInfo
import com.example.data.LocalizedStrings
import com.example.data.VaultUiState
import com.example.guard.ShizukuConnectionState
import com.example.ui.HelperPermissionType
import com.example.ui.components.AppIconBadge

@Composable
fun AppHelperScreen(
    state: VaultUiState,
    strings: LocalizedStrings,
    onSelectApp: (InstalledAppInfo) -> Unit,
    onClearSelection: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onOpenPermissionSettings: (HelperPermissionType, String) -> Unit,
    onGrantViaShizuku: (HelperPermissionType, String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onLaunchTestApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = state.selectedHelperApp
    val diagnostics = state.helperDiagnostics
    val shizukuReady = state.shizukuState == ShizukuConnectionState.READY
    var search by remember { mutableStateOf("") }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (selected == null) {
            val filtered = remember(state.apps, search) {
                val q = search.trim()
                val userFirst = state.apps.sortedWith(
                    compareBy<InstalledAppInfo> { it.isSystemApp }.thenBy { it.label.lowercase() }
                )
                if (q.isEmpty()) userFirst else userFirst.filter {
                    it.label.contains(q, ignoreCase = true) ||
                        it.packageName.contains(q, ignoreCase = true)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appHelperTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.appHelperSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (shizukuReady) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = if (shizukuReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (shizukuReady) strings.appHelperShizukuReadyNote else strings.appHelperShizukuMissingNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.searchAppsHint) },
                    leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(
                                onClick = { search = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.cancel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("helper_search_input")
                )

                Text(
                    text = strings.appHelperNoAppSelected,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("helper_pick_${app.packageName}")
                                .clickable { onSelectApp(app) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBadge(
                                    icon = state.appIcons[app.packageName],
                                    contentDescription = app.label,
                                    size = 44.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (app.isSystemApp) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = strings.systemAppBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Selected App Header Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconBadge(
                                icon = state.appIcons[selected.packageName],
                                contentDescription = selected.label,
                                size = 52.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selected.label,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selected.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onRefreshDiagnostics,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("helper_refresh_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = strings.refreshApps
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onClearSelection,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("helper_switch_app_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.appHelperChangeAppBtn, maxLines = 1)
                            }

                            Button(
                                onClick = { onLaunchTestApp(selected.packageName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("helper_launch_test_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Launch,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.appHelperLaunchTestBtn, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = { onOpenAppInfo(selected.packageName) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("helper_app_info_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.appHelperAppInfoBtn)
                        }
                    }
                }

                if (diagnostics == null || diagnostics.isRefreshing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                diagnostics?.let { diag ->
                    DiagnosticServiceRows(
                        diag = diag,
                        strings = strings,
                        shizukuReady = shizukuReady,
                        onOpenSettings = { type -> onOpenPermissionSettings(type, selected.packageName) },
                        onGrantViaShizuku = { type -> onGrantViaShizuku(type, selected.packageName) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DiagnosticServiceRows(
    diag: ExternalAppDiagnostics,
    strings: LocalizedStrings,
    shizukuReady: Boolean,
    onOpenSettings: (HelperPermissionType) -> Unit,
    onGrantViaShizuku: (HelperPermissionType) -> Unit
) {
    // 1. Usage Access
    HelperPermissionCard(
        icon = Icons.Rounded.QueryStats,
        title = strings.permUsageTitle,
        subtitle = strings.permUsageDesc,
        statusLabel = when {
            diag.hasUsageAccess == true -> strings.permGrantedBadge
            diag.hasUsageAccess == false -> strings.permNeededBadge
            diag.declaresUsageAccess -> strings.appHelperDeclaredBadge
            else -> strings.appHelperNotDeclaredBadge
        },
        isPositive = diag.hasUsageAccess == true,
        isWarning = diag.declaresUsageAccess && diag.hasUsageAccess != true,
        shizukuReady = shizukuReady,
        shizukuEnabledForAction = diag.declaresUsageAccess || diag.hasUsageAccess != null,
        strings = strings,
        openSettingsTag = "helper_open_usage",
        shizukuTag = "helper_shizuku_usage",
        onOpenSettings = { onOpenSettings(HelperPermissionType.USAGE_ACCESS) },
        onGrantViaShizuku = { onGrantViaShizuku(HelperPermissionType.USAGE_ACCESS) }
    )

    // 2. Display Over Other Apps
    HelperPermissionCard(
        icon = Icons.Rounded.Layers,
        title = strings.permOverlayTitle,
        subtitle = strings.permOverlayDesc,
        statusLabel = when {
            diag.hasOverlay == true -> strings.permGrantedBadge
            diag.hasOverlay == false -> strings.permNeededBadge
            diag.declaresOverlay -> strings.appHelperDeclaredBadge
            else -> strings.appHelperNotDeclaredBadge
        },
        isPositive = diag.hasOverlay == true,
        isWarning = diag.declaresOverlay && diag.hasOverlay != true,
        shizukuReady = shizukuReady,
        shizukuEnabledForAction = diag.declaresOverlay || diag.hasOverlay != null,
        strings = strings,
        openSettingsTag = "helper_open_overlay",
        shizukuTag = "helper_shizuku_overlay",
        onOpenSettings = { onOpenSettings(HelperPermissionType.OVERLAY) },
        onGrantViaShizuku = { onGrantViaShizuku(HelperPermissionType.OVERLAY) }
    )

    // 3. AccessibilityService
    val accSubtitle = if (diag.accessibilityComponent != null) {
        "${strings.permAccessibilityDesc}\n(${diag.accessibilityComponent})"
    } else {
        strings.permAccessibilityDesc
    }
    HelperPermissionCard(
        icon = Icons.Rounded.AccessibilityNew,
        title = strings.permAccessibilityTitle,
        subtitle = accSubtitle,
        statusLabel = when {
            diag.hasAccessibilityEnabled -> strings.permGrantedBadge
            diag.accessibilityComponent != null -> strings.permNeededBadge
            else -> strings.appHelperNotDeclaredBadge
        },
        isPositive = diag.hasAccessibilityEnabled,
        isWarning = diag.accessibilityComponent != null && !diag.hasAccessibilityEnabled,
        shizukuReady = shizukuReady,
        shizukuEnabledForAction = diag.accessibilityComponent != null,
        strings = strings,
        openSettingsTag = "helper_open_accessibility",
        shizukuTag = "helper_shizuku_accessibility",
        onOpenSettings = { onOpenSettings(HelperPermissionType.ACCESSIBILITY) },
        onGrantViaShizuku = { onGrantViaShizuku(HelperPermissionType.ACCESSIBILITY) }
    )

    // 4. Battery Exemption
    HelperPermissionCard(
        icon = Icons.Rounded.BatterySaver,
        title = strings.permBatteryTitle,
        subtitle = strings.permBatteryDesc,
        statusLabel = if (diag.hasBatteryExemption) strings.permGrantedBadge else strings.permOptionalBadge,
        isPositive = diag.hasBatteryExemption,
        isWarning = !diag.hasBatteryExemption,
        shizukuReady = shizukuReady,
        shizukuEnabledForAction = true,
        strings = strings,
        openSettingsTag = "helper_open_battery",
        shizukuTag = "helper_shizuku_battery",
        onOpenSettings = { onOpenSettings(HelperPermissionType.BATTERY) },
        onGrantViaShizuku = { onGrantViaShizuku(HelperPermissionType.BATTERY) }
    )

    // 5. Notifications
    HelperPermissionCard(
        icon = Icons.Rounded.NotificationsActive,
        title = strings.permNotifTitle,
        subtitle = strings.permNotifDesc,
        statusLabel = when {
            diag.hasNotifications -> strings.permGrantedBadge
            diag.declaresNotifications -> strings.permNeededBadge
            else -> strings.appHelperNotDeclaredBadge
        },
        isPositive = diag.hasNotifications,
        isWarning = diag.declaresNotifications && !diag.hasNotifications,
        shizukuReady = shizukuReady,
        shizukuEnabledForAction = diag.declaresNotifications,
        strings = strings,
        openSettingsTag = "helper_open_notif",
        shizukuTag = "helper_shizuku_notif",
        onOpenSettings = { onOpenSettings(HelperPermissionType.NOTIFICATIONS) },
        onGrantViaShizuku = { onGrantViaShizuku(HelperPermissionType.NOTIFICATIONS) }
    )
}

@Composable
private fun HelperPermissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    statusLabel: String,
    isPositive: Boolean,
    isWarning: Boolean,
    shizukuReady: Boolean,
    shizukuEnabledForAction: Boolean,
    strings: LocalizedStrings,
    openSettingsTag: String,
    shizukuTag: String,
    onOpenSettings: () -> Unit,
    onGrantViaShizuku: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isPositive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            if (isPositive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        isPositive -> MaterialTheme.colorScheme.primaryContainer
                        isWarning -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isPositive -> MaterialTheme.colorScheme.onPrimaryContainer
                            isWarning -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(openSettingsTag),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.appHelperOpenSettingsBtn, maxLines = 1)
                }

                if (shizukuReady && shizukuEnabledForAction && !isPositive) {
                    Button(
                        onClick = onGrantViaShizuku,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(shizukuTag),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(strings.appHelperShizukuEnableBtn, maxLines = 1)
                    }
                }
            }
        }
    }
}
