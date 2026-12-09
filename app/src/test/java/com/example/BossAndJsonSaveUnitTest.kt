package com.example

import com.example.data.GameSaveRepository
import com.example.data.SaveGameSnapshot
import com.example.data.toCombatWorldState
import com.example.engine.BossAiState
import com.example.engine.BossAiSystem
import com.example.engine.BossPhase
import com.example.engine.CombatSimulation
import com.example.engine.CombatWorldState
import com.example.engine.EldoriaBossState
import com.example.engine.EldoriaForestLevelFactory
import com.example.engine.EldoriaRpgCatalog
import com.example.engine.KaelPhysicsState
import com.example.engine.KaelState
import com.example.engine.PixelViewportConfig
import com.example.engine.PlayerInputFrame
import com.example.engine.ProjectileKind
import com.example.engine.QuestStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class BossAndJsonSaveUnitTest {

    private val level = EldoriaForestLevelFactory.createAwakeningClearing()

    @Test
    fun `sylvarion activates at arena threshold locks gate and transitions across all three phases`() {
        val sim = CombatSimulation(random = Random(5))
        var world = CombatWorldState(
            kael = KaelPhysicsState(
                x = EldoriaForestLevelFactory.BOSS_ARENA_TRIGGER_X + 10f,
                y = PixelViewportConfig.GROUND_Y,
                facing = 1
            ),
            enemies = emptyList()
        )

        // Step once inside trigger zone -> boss wakes up into INTRO_ROAR & activates encounter
        val (w1, sig1) = sim.step(world, PlayerInputFrame(), level, 0.016f)
        world = w1
        assertTrue(world.boss.encounterActive)
        assertEquals(BossAiState.INTRO_ROAR, world.boss.aiState)
        assertEquals("SYLVARION, SEÑOR DE LAS RAÍCES", sig1.customBannerTitle)

        // Trying to walk back left past arena gate is blocked while boss is alive
        world = world.copy(kael = world.kael.copy(x = EldoriaForestLevelFactory.BOSS_ARENA_GATE_X - 20f))
        world = sim.step(world, PlayerInputFrame(moveX = -1f), level, 0.016f).first
        assertTrue(
            "Arcane barrier should keep Kael inside boss arena",
            world.kael.x >= EldoriaForestLevelFactory.BOSS_ARENA_GATE_X
        )

        // Drop boss HP below 65% -> Phase 2 transition
        world = world.copy(
            boss = world.boss.copy(
                hp = world.boss.maxHp * 0.60f,
                aiState = BossAiState.IDLE_STALK,
                stateTimer = 0f
            )
        )
        val (w2, sig2) = sim.step(world, PlayerInputFrame(), level, 0.016f)
        assertEquals(BossPhase.PHASE_2, w2.boss.phase)
        assertEquals(BossAiState.PHASE_TRANSITION, w2.boss.aiState)
        assertTrue(sig2.customBannerMessage?.contains("FASE II") == true)

        // Drop boss HP below 30% -> Phase 3 transition
        val w3Pre = w2.copy(
            boss = w2.boss.copy(
                hp = w2.boss.maxHp * 0.25f,
                aiState = BossAiState.IDLE_STALK,
                stateTimer = 0f
            )
        )
        val (w3, sig3) = sim.step(w3Pre, PlayerInputFrame(), level, 0.016f)
        assertEquals(BossPhase.PHASE_3, w3.boss.phase)
        assertEquals(BossAiState.PHASE_TRANSITION, w3.boss.aiState)
        assertTrue(sig3.customBannerMessage?.contains("FASE III") == true)
    }

    @Test
    fun `boss spawns shockwaves on leap slam and root spikes on phase 3 eruption`() {
        val bossAi = BossAiSystem()

        // Leap Slam landing should spawn 2 opposite ground shockwaves
        var leaping = EldoriaBossState(
            x = 2120f,
            y = PixelViewportConfig.GROUND_Y - 1f,
            vy = 180f,
            encounterActive = true,
            phase = BossPhase.PHASE_2,
            aiState = BossAiState.LEAP_SLAM,
            stateTimer = 0.60f
        )
        val slamRes = bossAi.stepBoss(leaping, kaelX = 2050f, kaelAlive = true, nextProjectileId = 10L, dt = 0.03f)
        assertEquals(2, slamRes.spawnedProjectiles.size)
        assertTrue(slamRes.spawnedProjectiles.all { it.kind == ProjectileKind.SHOCKWAVE })

        // Root Eruption in Phase 3 spawns 3 upward ROOT_SPIKE bursts
        val erupting = EldoriaBossState(
            x = 2200f,
            encounterActive = true,
            phase = BossPhase.PHASE_3,
            aiState = BossAiState.ROOT_ERUPTION,
            stateTimer = 0.57f,
            eruptTargetX = 2020f
        )
        val eruptRes = bossAi.stepBoss(erupting, kaelX = 2020f, kaelAlive = true, nextProjectileId = 20L, dt = 0.02f)
        assertEquals(3, eruptRes.spawnedProjectiles.size)
        assertTrue(eruptRes.spawnedProjectiles.all { it.kind == ProjectileKind.ROOT_SPIKE })
    }

    @Test
    fun `parrying boss cleave drains poise and defeating boss awards heart blade xp and gold`() {
        val sim = CombatSimulation(random = Random(4))
        var world = CombatWorldState(
            kael = KaelPhysicsState(
                x = 2070f,
                y = PixelViewportConfig.GROUND_Y,
                facing = 1,
                specialEnergy = 100f
            ),
            enemies = emptyList(),
            boss = EldoriaBossState(
                x = 2110f,
                y = PixelViewportConfig.GROUND_Y,
                facing = -1,
                poise = 60f,
                encounterActive = true,
                aiState = BossAiState.CLEAVE_SWEEP,
                stateTimer = 0.56f
            )
        )

        // Perfect Parry on Boss Cleave -> 75 poise drain staggers Boss immediately!
        world = sim.step(world, PlayerInputFrame(blockHeld = true, blockJustPressed = true), level, 0.016f).first
        assertEquals(BossAiState.STAGGER, world.boss.aiState)
        assertEquals(world.kael.maxHp, world.kael.hp, 0.1f)

        // Finish Boss at low HP with Special Arcane slash -> awards Heart, Fang Blade, Gold, and XP
        val goldBefore = world.gold
        world = world.copy(
            boss = world.boss.copy(hp = 40f),
            kael = world.kael.copy(state = KaelState.IDLE, specialEnergy = 100f),
            hitstopTimer = 0f
        )
        world = sim.step(world, PlayerInputFrame(specialJustPressed = true), level, 0.016f).first
        repeat(15) {
            world = sim.step(world, PlayerInputFrame(), level, 0.016f).first
        }

        assertFalse("Boss should be defeated", world.boss.isAlive)
        assertFalse("Encounter barrier should release on victory", world.boss.encounterActive)
        assertEquals(goldBefore + 150, world.gold)
        assertTrue(world.playerLevel >= 2)
        assertTrue(world.inventory.any { it.item.id == EldoriaRpgCatalog.sylvarionHeart.id })
        assertTrue(world.inventory.any { it.item.id == EldoriaRpgCatalog.sylvarionFangBlade.id })
    }

    @Test
    fun `json save repository persists and restores complete rpg world state`() = runBlocking {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "eldoria_save_test_${System.nanoTime()}")
        val saveFile = File(tempDir, "eldoria_slot_1.json")
        val repo = GameSaveRepository(saveFile)

        try {
            val initial = CombatWorldState(
                kael = KaelPhysicsState(
                    x = 1660f,
                    y = PixelViewportConfig.GROUND_Y,
                    hp = 88f,
                    maxHp = 115f,
                    activeCheckpointId = "cp_east_gate",
                    checkpointX = 1660f,
                    checkpointY = PixelViewportConfig.GROUND_Y
                ),
                boss = EldoriaBossState(hp = 0f, aiState = BossAiState.DEFEATED, encounterActive = false),
                walls = level.breakableWalls.map { it.copy(hp = 0f, isBroken = true) },
                openedChests = setOf("chest_shrine", "chest_secret"),
                inventory = EldoriaRpgCatalog.initialInventory() + listOf(
                    com.example.engine.InventoryEntry(EldoriaRpgCatalog.eldoriaRunicSword, 1),
                    com.example.engine.InventoryEntry(EldoriaRpgCatalog.forestCrystalShard, 1),
                    com.example.engine.InventoryEntry(EldoriaRpgCatalog.sylvarionHeart, 1)
                ),
                equippedWeaponId = EldoriaRpgCatalog.eldoriaRunicSword.id,
                equippedShieldId = EldoriaRpgCatalog.dawnShield.id,
                mainQuest = EldoriaRpgCatalog.initialMainQuest().copy(
                    status = QuestStatus.COMPLETED,
                    wardenDefeated = true,
                    shrineChestOpened = true
                ),
                playerLevel = 3,
                xpTotal = 45,
                gold = 260
            )

            val snapshot = SaveGameSnapshot.fromWorld(initial, "Portal del Este", 184L)
            val saveRes = repo.saveSnapshot(snapshot)
            assertTrue(saveRes.isSuccess)
            assertTrue(repo.hasSaveFile())

            val loaded = repo.loadSnapshot()!!
            assertEquals("Portal del Este", loaded.checkpointName)
            assertEquals(3, loaded.playerLevel)
            assertEquals(260, loaded.gold)
            assertEquals(2, loaded.shardsCount())
            assertTrue(loaded.bossDefeated)
            assertTrue(loaded.brokenWalls.contains("wall_secret_alcove"))
            assertTrue(loaded.openedChests.containsAll(listOf("chest_shrine", "chest_secret")))

            val restoredWorld = loaded.toCombatWorldState()
            assertEquals(1660f, restoredWorld.kael.x, 0.1f)
            assertEquals(EldoriaRpgCatalog.eldoriaRunicSword.id, restoredWorld.equippedWeaponId)
            assertEquals(QuestStatus.COMPLETED, restoredWorld.mainQuest.status)
            assertTrue(restoredWorld.walls.first().isBroken)
            assertFalse(restoredWorld.boss.isAlive)
            assertTrue(restoredWorld.inventory.any { it.item.id == EldoriaRpgCatalog.sylvarionHeart.id })
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
