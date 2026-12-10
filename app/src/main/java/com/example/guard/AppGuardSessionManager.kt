package com.example.guard

import android.content.Context
import android.content.Intent
import com.example.AppLockGateActivity
import java.util.Collections

object AppGuardSessionManager {

    private val unlockedPackages: MutableSet<String> =
        Collections.synchronizedSet(mutableSetOf())

    @Volatile
    var isGuardActive: Boolean = false

    @Volatile
    var hasPinConfigured: Boolean = false

    @Volatile
    var protectedPackages: Set<String> = emptySet()

    @Volatile
    private var lastPromptPackage: String? = null

    @Volatile
    private var lastPromptTimestamp: Long = 0L

    fun isUnlocked(packageName: String): Boolean {
        return unlockedPackages.contains(packageName)
    }

    fun markTemporarilyUnlocked(packageName: String) {
        unlockedPackages.add(packageName)
        if (lastPromptPackage == packageName) {
            lastPromptPackage = null
        }
    }

    fun clearAllUnlocked() {
        unlockedPackages.clear()
        lastPromptPackage = null
        lastPromptTimestamp = 0L
    }

    fun updatePolicySnapshot(
        guardActive: Boolean,
        hasPin: Boolean,
        hiddenPackages: Set<String>
    ) {
        isGuardActive = guardActive
        hasPinConfigured = hasPin
        protectedPackages = hiddenPackages
    }

    fun maybeTriggerLockGate(context: Context, foregroundPackage: String) {
        if (!isGuardActive || !hasPinConfigured) return
        if (foregroundPackage == context.packageName) return
        if (!protectedPackages.contains(foregroundPackage)) return
        if (isUnlocked(foregroundPackage)) return

        val now = System.currentTimeMillis()
        if (lastPromptPackage == foregroundPackage && (now - lastPromptTimestamp) < 1200L) {
            return
        }
        lastPromptPackage = foregroundPackage
        lastPromptTimestamp = now

        val label = runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(foregroundPackage, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(foregroundPackage)

        val intent = Intent(context, AppLockGateActivity::class.java).apply {
            putExtra(AppLockGateActivity.EXTRA_TARGET_PACKAGE, foregroundPackage)
            putExtra(AppLockGateActivity.EXTRA_TARGET_LABEL, label)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        runCatching {
            context.startActivity(intent)
        }
    }
}
