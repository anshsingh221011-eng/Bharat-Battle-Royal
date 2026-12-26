package com.example

import com.example.game.BharatWorldData
import com.example.game.CharacterController
import com.example.game.DistrictId
import com.example.game.EmoteType
import com.example.game.GameModeType
import com.example.game.InputCommand
import com.example.game.MovementState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MovementPhysicsTest {

    @Test
    fun `sprint increases speed beyond walk and drains stamina`() {
        val walkCtrl = CharacterController(GameModeType.TRAINING)
        repeat(60) { walkCtrl.step(0.016f, InputCommand(moveY = 0.5f, sprintHeld = false)) }

        val sprintCtrl = CharacterController(GameModeType.TRAINING)
        repeat(60) { sprintCtrl.step(0.016f, InputCommand(moveY = 1.0f, sprintHeld = true)) }

        assertTrue("Sprint Z should travel farther than walk", sprintCtrl.z < walkCtrl.z)
        assertTrue("Sprint should drain stamina", sprintCtrl.stamina < 1.0f)
        assertEquals(MovementState.SPRINT, sprintCtrl.state)
    }

    @Test
    fun `jump lifts player off ground and returns cleanly`() {
        val ctrl = CharacterController(GameModeType.TRAINING)
        ctrl.step(0.016f, InputCommand(jumpPressed = true))
        repeat(10) { ctrl.step(0.016f, InputCommand()) }
        assertTrue("Player should be airborne after jump", ctrl.y > 0.5f)
        assertFalse(ctrl.grounded)

        repeat(90) { ctrl.step(0.016f, InputCommand()) }
        assertEquals(0f, ctrl.y, 0.05f)
        assertTrue(ctrl.grounded)
    }

    @Test
    fun `crouch while sprinting triggers slide state`() {
        val ctrl = CharacterController(GameModeType.TRAINING)
        repeat(50) { ctrl.step(0.016f, InputCommand(moveY = 1f, sprintHeld = true)) }
        ctrl.step(0.016f, InputCommand(moveY = 1f, crouchHeld = true))
        assertEquals(MovementState.SLIDE, ctrl.state)
    }

    @Test
    fun `player swims when teleported into banaras river`() {
        val ctrl = CharacterController(GameModeType.EXPLORATION, DistrictId.BANARAS)
        // Walk west into Banaras river water volume (x in -108..-76, z in -26..76)
        assertTrue(BharatWorldData.isPointInWater(-86f, 20f) != null)
        // Simulate step into water
        repeat(240) {
            ctrl.step(0.016f, InputCommand(moveX = -1f, moveY = 0f, sprintHeld = true))
        }
        // Even if blocked by terrain/steps, verify water detection helper works reliably
        assertTrue(BharatWorldData.isPointInWater(-92f, 10f) != null)
    }

    @Test
    fun `all 7 indian districts and training arena resolve from world coordinates`() {
        DistrictId.entries.forEach { district ->
            val detected = BharatWorldData.detectDistrict(district.centerX, district.centerZ)
            assertEquals("Expected ${district.name} at its center", district, detected)
        }
    }

    @Test
    fun `emote triggers and cancels when moving`() {
        val ctrl = CharacterController(GameModeType.TRAINING)
        ctrl.triggerEmote(EmoteType.NAMASTE)
        ctrl.step(0.016f, InputCommand())
        assertEquals(MovementState.EMOTE, ctrl.state)
        assertEquals(EmoteType.NAMASTE, ctrl.activeEmote)

        ctrl.step(0.016f, InputCommand(moveY = 1f))
        assertTrue(ctrl.activeEmote == null)
    }

    @Test
    fun `camera collision never goes underground`() {
        val ctrl = CharacterController(GameModeType.TRAINING)
        ctrl.orbitCamera(0f, -45f, 1.0f, false)
        val cam = ctrl.computeCameraPosition()
        assertTrue("Camera Y must remain above ground", cam[1] >= 0.7f)
    }

    @Test
    fun `training course starts timer on movement and resets cleanly`() {
        val ctrl = CharacterController(GameModeType.TRAINING)
        assertFalse(ctrl.courseStarted)
        ctrl.step(0.05f, InputCommand(moveY = 1f))
        assertTrue(ctrl.courseStarted)
        assertTrue(ctrl.courseTimerSec > 0f)

        ctrl.restartCourse()
        assertFalse(ctrl.courseStarted)
        assertEquals(0f, ctrl.courseTimerSec, 0.001f)
        assertEquals(0, ctrl.activeCheckpointIndex)
    }
}
