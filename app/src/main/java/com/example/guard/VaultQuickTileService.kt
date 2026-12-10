package com.example.guard

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.R
import com.example.data.DeviceAppsRepository
import com.example.data.VaultPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VaultQuickTileService : TileService() {

    private var tileScope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        tileScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        tileScope = scope
        scope.launch {
            val prefs = VaultPreferencesRepository(applicationContext).preferencesFlow.first()
            val health = DeviceAppsRepository(applicationContext).getPermissionHealthStatus()
            withContext(Dispatchers.Main) {
                applyTileState(
                    guardEnabled = prefs.isAppGuardEnabled,
                    isReady = prefs.hasPin && health.isCoreGuardReady
                )
            }
        }
    }

    override fun onStopListening() {
        tileScope?.cancel()
        tileScope = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val appContext = applicationContext
        val scope = tileScope ?: CoroutineScope(SupervisorJob() + Dispatchers.IO).also { tileScope = it }
        scope.launch {
            val prefsRepo = VaultPreferencesRepository(appContext)
            val appsRepo = DeviceAppsRepository(appContext)
            val prefs = prefsRepo.preferencesFlow.first()
            val health = appsRepo.getPermissionHealthStatus()

            if (!prefs.hasPin || !health.isCoreGuardReady) {
                withContext(Dispatchers.Main) {
                    openMainApp()
                }
                return@launch
            }

            val nextEnabled = !prefs.isAppGuardEnabled
            AppGuardSessionManager.clearAllUnlocked()
            AppGuardSessionManager.updatePolicySnapshot(
                guardActive = nextEnabled,
                hasPin = prefs.hasPin,
                hiddenPackages = prefs.hiddenPackages
            )
            prefsRepo.setAppGuardEnabled(nextEnabled)

            if (nextEnabled) {
                AppGuardService.start(appContext)
            } else {
                AppGuardService.stop(appContext)
            }

            withContext(Dispatchers.Main) {
                applyTileState(guardEnabled = nextEnabled, isReady = true)
            }
        }
    }

    private fun applyTileState(guardEnabled: Boolean, isReady: Boolean) {
        val tile = qsTile ?: return
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_cloak)
        tile.label = getString(R.string.quick_tile_label)
        tile.state = when {
            !isReady -> Tile.STATE_INACTIVE
            guardEnabled -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !isReady -> "Setup"
                guardEnabled -> "ON"
                else -> "OFF"
            }
        }
        tile.updateTile()
    }

    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                4201,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        fun componentName(packageName: String): ComponentName =
            ComponentName(packageName, VaultQuickTileService::class.java.name)
    }
}
