package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.BharatViewModel
import com.example.game.Screen
import com.example.ui.components.StatusPill
import com.example.ui.screens.CharacterScreen
import com.example.ui.screens.ControlLayoutEditor
import com.example.ui.screens.FriendsPartyScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BharatBattleRoyaleTheme
import com.example.ui.theme.PeacockTeal

class MainActivity : ComponentActivity() {
    private val viewModel: BharatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BharatBattleRoyaleTheme {
                BharatAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun BharatAppRoot(viewModel: BharatViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        when (state.currentScreen) {
            Screen.MainMenu -> MainMenuScreen(
                state = state,
                onNavigate = { viewModel.navigateTo(it) },
                onQuickPlay = { mode, district -> viewModel.launchGame(mode, district) },
            )

            Screen.Lobby -> LobbyScreen(
                state = state,
                onBack = { viewModel.navigateBack() },
                onSelectMode = { viewModel.selectMode(it) },
                onSelectDistrict = { viewModel.selectDistrict(it) },
                onDeploy = { mode, district -> viewModel.launchGame(mode, district) },
                onCheckBackend = { viewModel.checkMultiplayerBackend() },
            )

            Screen.Character -> CharacterScreen(
                state = state,
                onBack = { viewModel.navigateBack() },
                onUpdateCustomization = { viewModel.updateCustomization(it) },
            )

            Screen.Profile -> ProfileScreen(
                state = state,
                onBack = { viewModel.navigateBack() },
                onUpdateCustomization = { viewModel.updateCustomization(it) },
            )

            Screen.Friends -> FriendsPartyScreen(
                state = state,
                onBack = { viewModel.navigateBack() },
                onCheckBackend = { viewModel.checkMultiplayerBackend() },
                onCopyPartyCode = { code -> viewModel.showToast("Copied $code") },
            )

            Screen.Settings -> SettingsScreen(
                state = state,
                onBack = { viewModel.navigateBack() },
                onApplyPreset = { viewModel.applyGraphicsPreset(it) },
                onUpdateGraphics = { viewModel.updateGraphics(it) },
                onUpdateAudio = { viewModel.updateAudio(it) },
                onUpdateControls = { viewModel.updateControls(it) },
                onUpdateWorldPrefs = { viewModel.updateWorldPrefs(it) },
                onOpenControlEditor = { viewModel.navigateTo(Screen.ControlEditor) },
                onResetData = { viewModel.resetAllSavedData() },
            )

            Screen.ControlEditor -> ControlLayoutEditor(
                state = state,
                onBack = { viewModel.navigateBack() },
                onUpdateControls = { viewModel.updateControls(it) },
                onResetLayout = { viewModel.resetAllControlsLayout() },
            )

            Screen.Loading -> LoadingScreen(state = state)

            Screen.Gameplay -> GameplayScreen(
                state = state,
                sound = viewModel.sound,
                onPauseToggle = { viewModel.togglePause(it) },
                onOpenSettings = { viewModel.navigateTo(Screen.Settings) },
                onExitToLobby = { viewModel.dismissResultsAndReturnLobby() },
                onDistrictVisited = { viewModel.onDistrictVisited(it) },
                onCourseCompleted = { res, dist, peak -> viewModel.onCourseCompleted(res, dist, peak) },
                onSaveDistance = { dist, peak -> viewModel.saveDistanceSnapshot(dist, peak) },
                onClearResults = { viewModel.clearResultsForRestart() },
                onUpdateWorldPrefs = { viewModel.updateWorldPrefs(it) },
            )
        }

        // Transient notification pill
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp),
        ) {
            state.toastMessage?.let { msg ->
                StatusPill(text = msg, dotColor = PeacockTeal)
            }
        }
    }
}
