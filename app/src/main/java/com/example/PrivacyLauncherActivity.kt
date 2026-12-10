package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.CloakVaultRoot
import com.example.ui.CloakVaultViewModel

class PrivacyLauncherActivity : ComponentActivity() {

    private val viewModel: CloakVaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloakVaultRoot(
                viewModel = viewModel,
                launchedAsSystemHome = true
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshInstalledApps()
    }
}
