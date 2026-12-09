package com.example

import com.example.engine.CombatSimulation
import com.example.engine.CombatWorldState
import com.example.engine.EldoriaEnemyFactory
import com.example.engine.EldoriaForestLevelFactory
import com.example.engine.EnemyAiState
import com.example.engine.EnemyAiSystem
import com.example.engine.KaelController
import com.example.engine.KaelPhysicsState
import com.example.engine.KaelState
import com.example.engine.PixelViewportConfig
import com.example.engine.PlayerInputFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CombatAndEnemyUnitTest {

    private val level = EldoriaForestLevelFactory.createAwakeningClearing()

    @Test
    fun `three hit light combo chains cleanly when buffered`() {
        val controller = KaelController()
        var s = controller.step(KaelPhysicsState(), PlayerInputFrame(lightAttackJustPressed = true), level, 0.016f).first
        assertEquals(KaelState.ATTACK_LIGHT_1, s.state)

        // Active hitbox should be null on frame 1 (windup), non-null during active window
        assertNull(s.activeAttackHitbox())
        repeat(5) { s = controller.step(s, PlayerInputFrame(), level, 0.016f).first }
        assertNotNull(s.activeAttackHitbox())

        // Buffer second hit
        s = controller.step(s, PlayerInputFrame(lightAttackJustPressed = true), level, 0.016f).first
        repeat(15) { s = controller.step(s, PlayerInputFrame(), level, 0.016f).first }
        assertEquals(KaelState.ATTACK_LIGHT_2, s.state)

        // Buffer third hit
        s = controller.step(s, PlayerInputFrame(lightAttackJustPressed = true), level, 0.016f).first
        repeat(18) { s = controller.step(s, PlayerInputFrame(), level, 0.016f).first }
        assertEquals(KaelState.ATTACK_LIGHT_3, s.state)
    }

    @Test
    fun `perfect parry staggers enemy and opens counterattack window`() {
        val sim = CombatSimulation(random = Random(1))
        val wolf = EldoriaEnemyFactory.createEldoriaForestEnemies().first().copy(
            x = 200f,
            y = PixelViewportConfig.GROUND_Y,
            facing = -1,
            aiState = EnemyAiState.ATTACK,
            stateTimer = 0.28f // Right inside active melee window!
        )
        val kael = KaelPhysicsState(
            x = 180f,
            y = PixelViewportConfig.GROUND_Y,
            facing = 1,
            specialEnergy = 0f
        )
        val world = CombatWorldState(kael = kael, enemies = listOf(wolf))

        // Press Block on the exact attack frame -> Perfect Parry!
        val (nextWorld, _) = sim.step(
            world = world,
            input = PlayerInputFrame(blockHeld = true, blockJustPressed = true),
            level = level,
            deltaSec = 0.016f
        )

        assertEquals(EnemyAiState.STAGGER, nextWorld.enemies.first().aiState)
        assertTrue(nextWorld.kael.specialEnergy > 0f)
        assertTrue(nextWorld.kael.counterWindowTimer > 0.5f)
        assertEquals(kael.maxHp, nextWorld.kael.hp, 0.1f)
    }

    @Test
    fun `downward aerial attack bounces kael upward on hit`() {
        val sim = CombatSimulation(random = Random(1))
        val wolf = EldoriaEnemyFactory.createEldoriaForestEnemies().first().copy(
            x = 220f,
            y = PixelViewportConfig.GROUND_Y
        )
        val kael = KaelPhysicsState(
            x = 220f,
            y = PixelViewportConfig.GROUND_Y - 26f,
            vy = 40f,
            onGround = false,
            state = KaelState.FALL
        )
        var world = CombatWorldState(kael = kael, enemies = listOf(wolf))

        world = sim.step(
            world,
            PlayerInputFrame(moveY = 1f, lightAttackJustPressed = true),
            level,
            0.016f
        ).first
        assertEquals(KaelState.ATTACK_DOWNWARD, world.kael.state)

        // Advance into active downward frame -> pogo bounce triggers negative vy
        repeat(4) {
            world = sim.step(world, PlayerInputFrame(), level, 0.016f).first
        }
        assertTrue("Kael should pogo bounce upward", world.kael.vy < -150f)
        assertTrue("Wolf should have taken damage", world.enemies.first().hp < wolf.def.maxHp)
    }

    @Test
    fun `enemy AI transitions from patrol to detect to chase and archer spawns projectile`() {
        val ai = EnemyAiSystem()
        val archer = EldoriaEnemyFactory.createEldoriaForestEnemies()[2].copy(
            x = 1040f,
            y = PixelViewportConfig.GROUND_Y
        )

        // Detect Kael within range
        var e = ai.stepEnemy(archer, 1140f, PixelViewportConfig.GROUND_Y, false, true, level, 1L, 0.016f).enemy
        assertEquals(EnemyAiState.DETECT, e.aiState)

        // Advance past detect delay -> CHASE -> ATTACK
        repeat(20) {
            e = ai.stepEnemy(e, 1180f, PixelViewportConfig.GROUND_Y, false, true, level, 1L, 0.02f).enemy
        }
        assertEquals(EnemyAiState.ATTACK, e.aiState)

        // Advance through windup until projectile fires
        var spawnedArrow = false
        repeat(35) {
            val res = ai.stepEnemy(e, 1180f, PixelViewportConfig.GROUND_Y, false, true, level, 1L, 0.02f)
            e = res.enemy
            if (res.spawnedProjectile != null) spawnedArrow = true
        }
        assertTrue("Archer should spawn projectile after windup", spawnedArrow)
    }
}
