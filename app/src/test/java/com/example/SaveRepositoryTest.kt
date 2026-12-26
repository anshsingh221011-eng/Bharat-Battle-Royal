package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.AccentColorId
import com.example.game.AudioSettings
import com.example.game.ControlButtonId
import com.example.game.ControlOffset
import com.example.game.ControlSettings
import com.example.game.CustomizationData
import com.example.game.DistrictId
import com.example.game.EmoteType
import com.example.game.GraphicsPreset
import com.example.game.GraphicsSettings
import com.example.game.HeadgearId
import com.example.game.LayoutPreset
import com.example.game.OutfitId
import com.example.game.SaveData
import com.example.game.SaveRepository
import com.example.game.TrainingProgress
import com.example.game.WeatherMode
import com.example.game.WorldPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SaveRepositoryTest {

    @Test
    fun `save and reload preserves all settings customization and training records`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(context)
        repo.reset()

        val original = SaveData(
            graphics = GraphicsSettings.fromPreset(GraphicsPreset.ULTRA).copy(resolutionScale = 0.92f),
            audio = AudioSettings(masterVolume = 0.65f, sfxVolume = 0.72f, ambientVolume = 0.4f, muted = true),
            controls = ControlSettings(
                layoutPreset = LayoutPreset.TABLET,
                cameraSensitivity = 1.45f,
                invertY = true,
                joystickScale = 1.18f,
                buttonOffsets = mapOf(
                    ControlButtonId.JUMP to ControlOffset(offsetXDp = -18f, offsetYDp = 12f, scale = 1.2f)
                ),
            ),
            customization = CustomizationData(
                callsign = "KASHI-99",
                outfit = OutfitId.ROYAL_HERITAGE,
                accentColor = AccentColorId.PEACOCK,
                headgear = HeadgearId.TURBAN,
                favoriteEmote = EmoteType.VICTORY,
            ),
            training = TrainingProgress(
                personalBestSeconds = 24.35f,
                totalRunsCompleted = 5,
                totalCheckpointsCleared = 30,
                bestSprintSpeed = 10.8f,
                distanceExploredMeters = 412.5f,
                visitedDistricts = setOf(DistrictId.TRAINING, DistrictId.BANARAS, DistrictId.METRO),
            ),
            world = WorldPreferences(
                timeOfDayHours = 18.5f,
                weatherMode = WeatherMode.MONSOON,
                showTutorialTips = false,
                showFpsCounter = true,
            ),
        )

        repo.save(original)
        val reloaded = repo.load()

        assertEquals(GraphicsPreset.ULTRA, reloaded.graphics.preset)
        assertEquals(0.92f, reloaded.graphics.resolutionScale, 0.001f)
        assertEquals(120, reloaded.graphics.fpsLimit)
        assertTrue(reloaded.audio.muted)
        assertEquals(0.65f, reloaded.audio.masterVolume, 0.001f)
        assertEquals(LayoutPreset.TABLET, reloaded.controls.layoutPreset)
        assertEquals(1.45f, reloaded.controls.cameraSensitivity, 0.001f)
        assertTrue(reloaded.controls.invertY)
        assertEquals(-18f, reloaded.controls.buttonOffsets[ControlButtonId.JUMP]?.offsetXDp ?: 0f, 0.01f)
        assertEquals("KASHI-99", reloaded.customization.callsign)
        assertEquals(OutfitId.ROYAL_HERITAGE, reloaded.customization.outfit)
        assertEquals(HeadgearId.TURBAN, reloaded.customization.headgear)
        assertEquals(24.35f, reloaded.training.personalBestSeconds ?: 0f, 0.01f)
        assertEquals(5, reloaded.training.totalRunsCompleted)
        assertEquals(3, reloaded.training.visitedDistricts.size)
        assertEquals(WeatherMode.MONSOON, reloaded.world.weatherMode)
    }

    @Test
    fun `reset clears saved data cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(context)
        repo.save(SaveData(customization = CustomizationData(callsign = "TEMP-USER")))
        repo.reset()
        val after = repo.load()
        assertEquals("YATRI-01", after.customization.callsign)
        assertNull(after.training.personalBestSeconds)
    }
}
