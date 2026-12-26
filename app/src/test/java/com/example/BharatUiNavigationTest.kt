package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.game.BharatViewModel
import com.example.ui.theme.BharatBattleRoyaleTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BharatUiNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `main menu opens lobby settings and profile cleanly`() {
        val vm = BharatViewModel(ApplicationProvider.getApplicationContext())
        composeRule.setContent {
            BharatBattleRoyaleTheme {
                BharatAppRoot(viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        // Main Menu visible
        composeRule.onNodeWithTag("play_explore_button").assertIsDisplayed()
        composeRule.onNodeWithTag("play_training_button").assertIsDisplayed()

        // Navigate to Lobby
        composeRule.onNodeWithTag("open_lobby_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_deploy_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()

        // Navigate to Settings and switch tabs
        composeRule.onNodeWithTag("menu_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_controls").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_hud_editor_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_hud_editor_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hud_editor_done_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()

        // Navigate to Profile
        composeRule.onNodeWithTag("menu_profile_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("PLAYER PROFILE").assertIsDisplayed()
    }
}
