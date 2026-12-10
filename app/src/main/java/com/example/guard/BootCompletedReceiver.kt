package com.example.guard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.DeviceAppsRepository
import com.example.data.VaultPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != ACTION_QUICKBOOT_POWERON
        ) {
            return
        }

        val pendingResult: PendingResult? = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefsRepo = VaultPreferencesRepository(appContext)
                val appsRepo = DeviceAppsRepository(appContext)
                val prefs = prefsRepo.preferencesFlow.first()

                AppGuardSessionManager.updatePolicySnapshot(
                    guardActive = prefs.isAppGuardEnabled,
                    hasPin = prefs.hasPin,
                    hiddenPackages = prefs.hiddenPackages
                )

                if (prefs.hiddenPackages.isNotEmpty()) {
                    appsRepo.recloakHiddenAppsIfNeeded(prefs.hiddenPackages)
                }

                if (prefs.isAppGuardEnabled &&
                    prefs.hasPin &&
                    appsRepo.getPermissionHealthStatus().isCoreGuardReady
                ) {
                    AppGuardService.start(appContext)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}
