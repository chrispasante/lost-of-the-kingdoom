package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.GameScreenRoute
import com.example.ui.MainViewModel
import com.example.ui.screens.ChronicleModal
import com.example.ui.screens.ConfirmNewGameModal
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.SettingsModal
import com.example.ui.screens.ViewportSceneScreen
import com.example.ui.theme.ShadowsOfTheLostKingdomTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        setContent {
            ShadowsOfTheLostKingdomTheme {
                ShadowsRootApp()
            }
        }
    }
}

@Composable
fun ShadowsRootApp(viewModel: MainViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        when (uiState.currentScreen) {
            GameScreenRoute.MAIN_MENU -> {
                MainMenuScreen(
                    settings = uiState.settings,
                    saveSummary = uiState.saveSummary,
                    onContinue = viewModel::onContinueClicked,
                    onNewGame = viewModel::onNewGameClicked,
                    onOpenViewportLab = viewModel::onOpenViewportLab,
                    onOpenSettings = viewModel::onOpenSettings,
                    onOpenChronicle = viewModel::onOpenChronicle
                )
            }

            GameScreenRoute.ELDORIA_VIEWPORT -> {
                ViewportSceneScreen(
                    settings = uiState.settings,
                    isPaused = uiState.isPaused,
                    initialSnapshot = uiState.loadedSnapshot,
                    sessionToken = uiState.sessionToken,
                    onTogglePause = viewModel::onTogglePause,
                    onOpenSettings = viewModel::onOpenSettings,
                    onReturnToMenu = viewModel::onReturnToMenu,
                    onRecordPlaytime = viewModel::onRecordPlaytime,
                    onCheckpointActivated = viewModel::onCheckpointActivated,
                    onRpgProgressChanged = viewModel::onRpgProgressChanged,
                    onSaveWorldState = viewModel::onSaveWorldState
                )
            }
        }

        if (uiState.showSettingsModal) {
            SettingsModal(
                settings = uiState.settings,
                onUpdateSettings = viewModel::onUpdateSettings,
                onDismiss = viewModel::onCloseSettings
            )
        }

        if (uiState.showChronicleModal) {
            ChronicleModal(
                onDismiss = viewModel::onCloseChronicle
            )
        }

        if (uiState.showNewGameConfirm) {
            ConfirmNewGameModal(
                onConfirm = viewModel::onConfirmNewGame,
                onCancel = viewModel::onDismissNewGameConfirm
            )
        }
    }
}
