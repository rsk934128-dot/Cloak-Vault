package com.example.guard

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.example.data.VaultPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class VaultAccessibilityService : AccessibilityService() {

    private var serviceScope: CoroutineScope? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        serviceScope = scope
        val prefsRepo = VaultPreferencesRepository(applicationContext)
        scope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                AppGuardSessionManager.updatePolicySnapshot(
                    guardActive = prefs.isAppGuardEnabled,
                    hasPin = prefs.hasPin,
                    hiddenPackages = prefs.hiddenPackages
                )
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        AppGuardSessionManager.maybeTriggerLockGate(applicationContext, pkg)
    }

    override fun onInterrupt() {
        // No persistent state to clean up
    }

    override fun onDestroy() {
        serviceScope?.cancel()
        serviceScope = null
        super.onDestroy()
    }
}
