package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "cloak_vault_prefs")

class VaultPreferencesRepository(private val context: Context) {

    private object Keys {
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val LOCK_MODE = stringPreferencesKey("lock_mode")
        val LAUNCHER_MODE_ENABLED = booleanPreferencesKey("launcher_mode_enabled")
        val APP_GUARD_ENABLED = booleanPreferencesKey("app_guard_enabled")
        val GUARD_CAMOUFLAGE_CRASH = booleanPreferencesKey("guard_camouflage_crash")
        val AUTO_LOCK_BACKGROUND = booleanPreferencesKey("auto_lock_background")
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("has_completed_onboarding")
    }

    val preferencesFlow: Flow<VaultPreferences> = context.vaultDataStore.data.map { prefs ->
        VaultPreferences(
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            pinHash = prefs[Keys.PIN_HASH],
            lockMode = prefs[Keys.LOCK_MODE]?.let {
                runCatching { VaultLockMode.valueOf(it) }.getOrNull()
            } ?: VaultLockMode.CALCULATOR_DISGUISE,
            isLauncherModeEnabled = prefs[Keys.LAUNCHER_MODE_ENABLED] ?: true,
            isAppGuardEnabled = prefs[Keys.APP_GUARD_ENABLED] ?: false,
            guardCamouflageCrash = prefs[Keys.GUARD_CAMOUFLAGE_CRASH] ?: false,
            autoLockOnBackground = prefs[Keys.AUTO_LOCK_BACKGROUND] ?: true,
            language = prefs[Keys.LANGUAGE]?.let {
                runCatching { AppLanguage.valueOf(it) }.getOrNull()
            } ?: AppLanguage.BN,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { VaultThemeMode.valueOf(it) }.getOrNull()
            } ?: VaultThemeMode.DARK,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false
        )
    }

    suspend fun toggleHideApp(packageName: String): Boolean {
        var nowHidden = false
        context.vaultDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()
            if (current.contains(packageName)) {
                prefs[Keys.HIDDEN_PACKAGES] = current - packageName
                nowHidden = false
            } else {
                prefs[Keys.HIDDEN_PACKAGES] = current + packageName
                nowHidden = true
            }
        }
        return nowHidden
    }

    suspend fun setAppHidden(packageName: String, hidden: Boolean) {
        context.vaultDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_PACKAGES] = if (hidden) current + packageName else current - packageName
        }
    }

    suspend fun unhideAllApps() {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.HIDDEN_PACKAGES] = emptySet()
        }
    }

    suspend fun setPin(pin: String) {
        val hashed = hashPin(pin)
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hashed
        }
    }

    suspend fun clearPin() {
        context.vaultDataStore.edit { prefs ->
            prefs.remove(Keys.PIN_HASH)
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val stored = context.vaultDataStore.data.first()[Keys.PIN_HASH] ?: return true
        return stored == hashPin(pin)
    }

    suspend fun setLockMode(mode: VaultLockMode) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.LOCK_MODE] = mode.name
        }
    }

    suspend fun setLauncherModeEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.LAUNCHER_MODE_ENABLED] = enabled
        }
    }

    suspend fun setAppGuardEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.APP_GUARD_ENABLED] = enabled
        }
    }

    suspend fun setGuardCamouflageCrash(enabled: Boolean) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.GUARD_CAMOUFLAGE_CRASH] = enabled
        }
    }

    suspend fun setAutoLockOnBackground(enabled: Boolean) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_BACKGROUND] = enabled
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.name
        }
    }

    suspend fun setThemeMode(themeMode: VaultThemeMode) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun completeOnboarding() {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = true
        }
    }

    companion object {
        private const val PIN_SALT = "CloakVault_Privacy_Salt_2026"

        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("$PIN_SALT:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
