package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeviceAppsRepository
import com.example.data.VaultPreferencesRepository
import com.example.guard.AppGuardSessionManager
import com.example.guard.BootCompletedReceiver
import com.example.guard.VaultAccessibilityService
import com.example.guard.VaultQuickTileService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Cloak Vault`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Cloak Vault", appName)
    }

    @Test
    fun `pin hashing and app hiding persist in DataStore`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = VaultPreferencesRepository(context)

        repo.setPin("2580")
        assertTrue(repo.verifyPin("2580"))
        assertFalse(repo.verifyPin("0000"))

        val hidden = repo.toggleHideApp("com.example.secretchat")
        assertTrue(hidden)
        assertTrue(repo.preferencesFlow.first().hiddenPackages.contains("com.example.secretchat"))

        val unhidden = repo.toggleHideApp("com.example.secretchat")
        assertFalse(unhidden)
        assertFalse(repo.preferencesFlow.first().hiddenPackages.contains("com.example.secretchat"))
    }

    @Test
    fun `app guard session tracks temporary unlock and screen-off reset`() {
        AppGuardSessionManager.clearAllUnlocked()
        AppGuardSessionManager.updatePolicySnapshot(
            guardActive = true,
            hasPin = true,
            hiddenPackages = setOf("com.example.chat")
        )

        assertFalse(AppGuardSessionManager.isUnlocked("com.example.chat"))
        AppGuardSessionManager.markTemporarilyUnlocked("com.example.chat")
        assertTrue(AppGuardSessionManager.isUnlocked("com.example.chat"))

        AppGuardSessionManager.clearAllUnlocked()
        assertFalse(AppGuardSessionManager.isUnlocked("com.example.chat"))
    }

    @Test
    fun `quick tile component and boot receiver restore guard snapshot`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tileComponent = VaultQuickTileService.componentName(context.packageName)
        assertEquals(VaultQuickTileService::class.java.name, tileComponent.className)

        val repo = VaultPreferencesRepository(context)
        repo.setPin("1357")
        repo.setAppGuardEnabled(true)
        repo.toggleHideApp("com.example.bank")

        AppGuardSessionManager.updatePolicySnapshot(
            guardActive = false,
            hasPin = false,
            hiddenPackages = emptySet()
        )

        val receiver = BootCompletedReceiver()
        receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        // Allow async coroutine inside goAsync() a moment to sync from DataStore
        var attempts = 0
        while (!AppGuardSessionManager.isGuardActive && attempts < 20) {
            Thread.sleep(25)
            attempts++
        }
        assertTrue(AppGuardSessionManager.isGuardActive)
    }

    @Test
    fun `inspectExternalApp detects declared permissions and accessibility service`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appsRepo = DeviceAppsRepository(context)
        val diag = appsRepo.inspectExternalApp(context.packageName)

        assertEquals(context.packageName, diag.packageName)
        assertTrue(diag.declaresUsageAccess)
        assertTrue(diag.declaresOverlay)
        assertTrue(
            diag.accessibilityComponent?.contains(VaultAccessibilityService::class.java.simpleName) == true
        )
    }
}
