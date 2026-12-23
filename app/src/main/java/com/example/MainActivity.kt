package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.LensaBoothAppScaffold
import com.example.ui.theme.LensaBoothTheme
import com.example.ui.viewmodel.MainUiEvent
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val session by viewModel.session.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            val driveResolutionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult(),
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    viewModel.handleDriveResolutionResult(this@MainActivity, result.data)
                }
            }

            // Immersive full-screen & safe screen-pinning when Kiosk Mode is enabled
            LaunchedEffect(uiState.settings.kioskModeEnabled) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (uiState.settings.kioskModeEnabled) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                    runCatching { startLockTask() }
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    runCatching { stopLockTask() }
                }
            }

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is MainUiEvent.ShowMessage -> {
                            snackbarHostState.showSnackbar(event.message)
                        }
                        is MainUiEvent.LaunchDriveResolution -> {
                            val req = IntentSenderRequest.Builder(event.intentSender).build()
                            driveResolutionLauncher.launch(req)
                        }
                    }
                }
            }

            LensaBoothTheme(darkTheme = uiState.settings.useDarkTheme) {
                LensaBoothAppScaffold(
                    uiState = uiState,
                    session = session,
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                )
            }
        }
    }
}
