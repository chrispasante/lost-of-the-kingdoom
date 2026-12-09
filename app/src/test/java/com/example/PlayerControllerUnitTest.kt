package com.example

import com.example.engine.EldoriaForestLevelFactory
import com.example.engine.KaelController
import com.example.engine.KaelPhysicsState
import com.example.engine.KaelState
import com.example.engine.PlayerInputFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControllerUnitTest {

    private val controller = KaelController()
    private val level = EldoriaForestLevelFactory.createAwakeningClearing()

    @Test
    fun `walk and run thresholds transition cleanly`() {
        var state = KaelPhysicsState()
        repeat(15) {
            state = controller.step(state, PlayerInputFrame(moveX = 0.45f), level, 0.016f).first
        }
        assertEquals(KaelState.WALK, state.state)

        repeat(20) {
            state = controller.step(state, PlayerInputFrame(moveX = 1.0f), level, 0.016f).first
        }
        assertEquals(KaelState.RUN, state.state)
    }

    @Test
    fun `variable jump height produces shorter arc when jump is released early`() {
        val start = KaelPhysicsState()

        var heldState = controller.step(
            start,
            PlayerInputFrame(jumpJustPressed = true, jumpHeld = true),
            level,
            0.016f
        ).first
        var heldPeakY = heldState.y
        repeat(20) {
            heldState = controller.step(heldState, PlayerInputFrame(jumpHeld = true), level, 0.016f).first
            if (heldState.y < heldPeakY) heldPeakY = heldState.y
        }

        var tapState = controller.step(
            start,
            PlayerInputFrame(jumpJustPressed = true, jumpHeld = true),
            level,
            0.016f
        ).first
        tapState = controller.step(
            tapState,
            PlayerInputFrame(jumpHeld = false, jumpJustReleased = true),
            level,
            0.016f
        ).first
        var tapPeakY = tapState.y
        repeat(20) {
            tapState = controller.step(tapState, PlayerInputFrame(jumpHeld = false), level, 0.016f).first
            if (tapState.y < tapPeakY) tapPeakY = tapState.y
        }

        assertTrue("Held jump should reach higher (lower Y) than tapped jump", heldPeakY < tapPeakY - 12f)
    }

    @Test
    fun `coyote time allows jumping shortly after walking off ground`() {
        // Place Kael just off the edge of the ground at x = 832 with coyoteTimer active
        val justLeftLedge = KaelPhysicsState(
            x = 842f,
            y = 296f,
            onGround = false,
            coyoteTimer = 0.09f,
            state = KaelState.FALL
        )
        val afterJump = controller.step(
            justLeftLedge,
            PlayerInputFrame(jumpJustPressed = true, jumpHeld = true),
            level,
            0.016f
        ).first

        assertEquals(KaelState.JUMP, afterJump.state)
        assertTrue(afterJump.vy < -200f)
    }

    @Test
    fun `jump buffer triggers jump immediately upon landing`() {
        val fallingNearGround = KaelPhysicsState(
            x = 220f,
            y = 292f,
            vy = 200f,
            onGround = false,
            coyoteTimer = 0f,
            state = KaelState.FALL
        )
        // Press jump 1 frame before touching ground
        val buffered = controller.step(
            fallingNearGround,
            PlayerInputFrame(jumpJustPressed = true, jumpHeld = true),
            level,
            0.016f
        ).first
        // Next frame hits ground -> jump buffer fires
        val nextFrame = controller.step(
            buffered,
            PlayerInputFrame(jumpHeld = true),
            level,
            0.016f
        ).first

        assertEquals(KaelState.JUMP, nextFrame.state)
        assertTrue(nextFrame.vy < -200f)
    }

    @Test
    fun `dodge consumes stamina and triggers invulnerability`() {
        val initial = KaelPhysicsState(stamina = 100f)
        val dodged = controller.step(
            initial,
            PlayerInputFrame(dodgeJustPressed = true),
            level,
            0.016f
        ).first

        assertEquals(KaelState.DODGE, dodged.state)
        assertTrue(dodged.stamina < initial.stamina)
        assertTrue(dodged.invulnTimer > 0.1f)
        assertFalse(dodged.state == KaelState.IDLE)
    }

    @Test
    fun `hazard damage kills and respawns Kael at active checkpoint`() {
        var state = KaelPhysicsState(
            x = 860f,
            y = 334f,
            hp = 20f,
            checkpointX = 180f,
            checkpointY = 296f,
            onGround = false
        )
        val (hurtOrDead, events) = controller.step(state, PlayerInputFrame(), level, 0.016f)
        assertTrue(events.tookDamage)
        assertEquals(KaelState.DEAD, hurtOrDead.state)

        state = hurtOrDead
        var respawned = false
        repeat(80) {
            val res = controller.step(state, PlayerInputFrame(), level, 0.016f)
            state = res.first
            if (res.second.respawned) respawned = true
        }
        assertTrue(respawned)
        assertEquals(180f, state.x, 0.1f)
        assertEquals(KaelState.IDLE, state.state)
        assertEquals(state.maxHp, state.hp, 0.1f)
    }
}
