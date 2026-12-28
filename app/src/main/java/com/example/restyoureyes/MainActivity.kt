package com.example.restyoureyes

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restyoureyes.data.SettingsRepository
import com.example.restyoureyes.data.StatsRepository
import com.example.restyoureyes.data.update.GitHubUpdateChecker
import com.example.restyoureyes.data.update.UpdateCheckResult
import com.example.restyoureyes.data.update.UpdateInfo
import com.example.restyoureyes.ui.MainViewModel
import com.example.restyoureyes.ui.components.UpdateAvailableDialog
import com.example.restyoureyes.ui.screens.SettingsScreen
import com.example.restyoureyes.ui.theme.RestYourEyesTheme

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _: Boolean ->
        // Handle response
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val settingsRepository = SettingsRepository(applicationContext)
        val statsRepository = StatsRepository(applicationContext)

        setContent {
            RestYourEyesTheme {
                var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }

                LaunchedEffect(Unit) {
                    val result = GitHubUpdateChecker.checkForUpdate(
                        context = this@MainActivity,
                        owner = "AnaCataVC",
                        repo = "rest-your-eyes",
                        force = false
                    )
                    if (result is UpdateCheckResult.Available &&
                        !GitHubUpdateChecker.isVersionDismissed(this@MainActivity, result.info.latestVersion)
                    ) {
                        availableUpdate = result.info
                    }
                }

                availableUpdate?.let { info ->
                    UpdateAvailableDialog(
                        info = info,
                        onDismissLater = {
                            GitHubUpdateChecker.dismissVersion(this@MainActivity, info.latestVersion)
                            availableUpdate = null
                        },
                        onDownloaded = { availableUpdate = null }
                    )
                }

                val viewModel: MainViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return MainViewModel(settingsRepository, statsRepository) as T
                        }
                    }
                )
                SettingsScreen(viewModel)
            }
        }
    }
}
