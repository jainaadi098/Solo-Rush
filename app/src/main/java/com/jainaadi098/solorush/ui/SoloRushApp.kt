package com.jainaadi098.solorush.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jainaadi098.solorush.game.AppScreen
import com.jainaadi098.solorush.game.GameViewModel
import com.jainaadi098.solorush.ui.screens.GameScreen
import com.jainaadi098.solorush.ui.screens.LobbyScreen

@Composable
fun SoloRushApp(viewModel: GameViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    var cameraPermissionDenied by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            viewModel.startGame()
        } else {
            cameraPermissionDenied = true
        }
    }

    fun requestCameraAndStart() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraPermissionDenied = false
            viewModel.startGame()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.onHostPause()
                Lifecycle.Event.ON_RESUME -> viewModel.onHostResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(state.screen) {
        val window = activity?.window ?: return@LaunchedEffect
        if (state.screen == AppScreen.GAME) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    when (state.screen) {
        AppScreen.LOBBY -> LobbyScreen(
            state = state,
            cameraPermissionDenied = cameraPermissionDenied,
            onSelectWeapon = viewModel::selectWeapon,
            onSelectEmote = viewModel::selectEmote,
            onSelectDifficulty = viewModel::selectDifficulty,
            onToggleAudio = viewModel::toggleAudio,
            onToggleMusic = viewModel::toggleMusic,
            onSfxVolumeChange = viewModel::setSfxVolume,
            onMusicVolumeChange = viewModel::setMusicVolume,
            onToggleHaptics = viewModel::toggleHaptics,
            onResetProfileStats = viewModel::resetProfileStats,
            onStartClick = { requestCameraAndStart() },
            onRetryPermission = { requestCameraAndStart() }
        )

        AppScreen.GAME -> GameScreen(
            state = state,
            onViewportChanged = viewModel::updateViewport,
            onFirePressed = viewModel::onFirePressed,
            onFireReleased = viewModel::onFireReleased,
            onReloadClick = viewModel::triggerReload,
            onSwitchWeaponClick = viewModel::cycleWeapon,
            onHealClick = viewModel::triggerHeal,
            onEmoteClick = viewModel::triggerEmote,
            onRecenterClick = viewModel::recenterView,
            onPauseClick = viewModel::pauseGame,
            onResumeClick = viewModel::resumeGame,
            onNextWaveClick = viewModel::continueToNextWave,
            onToggleAudio = viewModel::toggleAudio,
            onToggleMusic = viewModel::toggleMusic,
            onSfxVolumeChange = viewModel::setSfxVolume,
            onMusicVolumeChange = viewModel::setMusicVolume,
            onPlayAgainClick = { requestCameraAndStart() },
            onLobbyClick = viewModel::returnToLobby
        )
    }
}
