package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.LocalizedStrings
import com.example.data.VaultLockMode
import com.example.data.VaultPreferences
import com.example.data.VaultPreferencesRepository
import com.example.data.VaultThemeMode
import com.example.data.stringsFor
import com.example.guard.AppGuardSessionManager
import com.example.ui.screens.CalculatorDisguiseScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.theme.CloakVaultTheme

class AppLockGateActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        val targetLabel = intent.getStringExtra(EXTRA_TARGET_LABEL).orEmpty()
        val prefsRepo = VaultPreferencesRepository(applicationContext)

        setContent {
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = VaultPreferences()
            )
            val strings = remember(prefs.language) { stringsFor(prefs.language) }
            val darkTheme = when (prefs.themeMode) {
                VaultThemeMode.DARK -> true
                VaultThemeMode.LIGHT -> false
                VaultThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            var pinError by remember { mutableStateOf(false) }
            var bypassedFakeCrash by remember { mutableStateOf(false) }

            BackHandler {
                goHomeWithoutUnlocking()
            }

            fun verifyAndUnlock(enteredPin: String): Boolean {
                val valid = !prefs.hasPin ||
                    prefs.pinHash == VaultPreferencesRepository.hashPin(enteredPin)
                if (valid) {
                    pinError = false
                    if (targetPackage.isNotBlank()) {
                        AppGuardSessionManager.markTemporarilyUnlocked(targetPackage)
                    }
                    finish()
                } else {
                    pinError = true
                }
                return valid
            }

            CloakVaultTheme(
                darkTheme = darkTheme,
                useBengaliPrimary = prefs.language == AppLanguage.BN
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (prefs.guardCamouflageCrash && !bypassedFakeCrash) {
                        FakeUnavailableScreen(
                            appLabel = targetLabel.ifBlank { strings.appName },
                            strings = strings,
                            onClose = { goHomeWithoutUnlocking() },
                            onSecretLongPress = { bypassedFakeCrash = true }
                        )
                    } else if (prefs.lockMode == VaultLockMode.CALCULATOR_DISGUISE) {
                        CalculatorDisguiseScreen(
                            strings = strings,
                            pinError = pinError,
                            onAttemptUnlock = { pin -> verifyAndUnlock(pin) }
                        )
                    } else {
                        PinLockScreen(
                            strings = strings,
                            pinError = pinError,
                            onClearError = { pinError = false },
                            onAttemptUnlock = { pin -> verifyAndUnlock(pin) }
                        )
                        if (targetLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 56.dp)
                            ) {
                                Text(
                                    text = targetLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun goHomeWithoutUnlocking() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { startActivity(homeIntent) }
        finish()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val EXTRA_TARGET_LABEL = "extra_target_label"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FakeUnavailableScreen(
    appLabel: String,
    strings: LocalizedStrings,
    onClose: () -> Unit,
    onSecretLongPress: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = strings.fakeCrashTitle(appLabel),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.fakeCrashBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("fake_crash_close_btn")
                        .combinedClickable(
                            onClick = onClose,
                            onLongClick = onSecretLongPress
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.fakeCrashCloseBtn,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
