package com.example

import com.example.data.GameSaveRepository
import com.example.data.SaveGameSnapshot
import com.example.data.toCombatWorldState
import com.example.engine.BossAiState
import com.example.engine.CombatSimulation
import com.example.engine.CombatWorldState
import com.example.engine.EldoriaEnemyFactory
import com.example.engine.EldoriaRpgCatalog
import com.example.engine.GameSoundEffect
import com.example.engine.InteractableType
import com.example.engine.KaelPhysicsState
import com.example.engine.KaelState
import com.example.engine.PixelViewportConfig
import com.example.engine.PlayerInputFrame
import com.example.engine.RegionId
import com.example.engine.RegionalBossFactory
import com.example.engine.WorldRegionRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class AllRegionsAndBossesUnitTest {

    @Test
    fun `all seven regions have valid geometry 14 obelisks scaled enemies and portal chain`() {
        assertEquals(7, RegionId.entries.size)
        assertEquals(14, WorldRegionRegistry.allObelisks.size)

        val expectedChain = listOf(
            RegionId.ELDORIA_FOREST to RegionId.CRYSTAL_MINES,
            RegionId.CRYSTAL_MINES to RegionId.SWAMP_OF_SOULS,
            RegionId.SWAMP_OF_SOULS to RegionId.FROZEN_MOUNTAINS,
            RegionId.FROZEN_MOUNTAINS to RegionId.ASHEN_KINGDOM,
            RegionId.ASHEN_KINGDOM to RegionId.CASTLE_OF_SHADOWS,
            RegionId.CASTLE_OF_SHADOWS to RegionId.THE_LOST_KINGDOM
        )

        RegionId.entries.forEach { region ->
            val level = WorldRegionRegistry.createLevel(region)
            assertEquals(region, level.regionId)
            assertTrue("$region needs platforms", level.platforms.isNotEmpty())
            assertEquals(
                "$region should have 2 obelisks",
                2,
                level.interactables.count { it.type == InteractableType.CHECKPOINT_OBELISK }
            )
            assertTrue(
                "$region needs regional portals",
                level.interactables.any { it.type == InteractableType.REGION_PORTAL }
            )
            val enemies = EldoriaEnemyFactory.createEnemiesForRegion(region)
            assertTrue("$region should spawn at least 4 enemies", enemies.size >= 4)
        }

        expectedChain.forEach { (fromRegion, toRegion) ->
            val fromLevel = WorldRegionRegistry.createLevel(fromRegion)
            val forwardPortal = fromLevel.interactables.firstOrNull {
                it.type == InteractableType.REGION_PORTAL && it.targetRegionId == toRegion
            }
            assertTrue("Missing forward portal from $fromRegion to $toRegion", forwardPortal != null)

            val toLevel = WorldRegionRegistry.createLevel(toRegion)
            val backPortal = toLevel.interactables.firstOrNull {
                it.type == InteractableType.REGION_PORTAL && it.targetRegionId == fromRegion
            }
            assertTrue("Missing return portal from $toRegion to $fromRegion", backPortal != null)
        }
    }

    @Test
    fun `crossing portal to frozen mountains activates glacius locks gate and awards frost loot`() {
        val sim = CombatSimulation(random = Random(21))
        val swampLevel = WorldRegionRegistry.createLevel(RegionId.SWAMP_OF_SOULS)
        val portal = swampLevel.interactables.first { it.id == "portal_swamp_to_mountains" }

        var world = sim.travelToRegion(
            world = CombatWorldState(),
            targetRegion = RegionId.SWAMP_OF_SOULS,
            spawnX = portal.x,
            checkpointId = "cp_swamp_sanctum"
        )
        val (inMountains, portalSig) = sim.step(
            world = world,
            input = PlayerInputFrame(interactJustPressed = true),
            level = swampLevel,
            deltaSec = 0.016f
        )
        world = inMountains

        assertEquals(RegionId.FROZEN_MOUNTAINS, portalSig.traveledToRegion)
        assertEquals(RegionId.FROZEN_MOUNTAINS, world.currentRegion)
        assertEquals("boss_glacius", world.boss.id)
        assertTrue(world.discoveredObelisks.contains("cp_mountains_pass"))

        val mountainsLevel = WorldRegionRegistry.createLevel(RegionId.FROZEN_MOUNTAINS)
        // Enter Glacius arena trigger
        world = world.copy(
            kael = world.kael.copy(
                x = world.boss.arenaTriggerX + 8f,
                y = PixelViewportConfig.GROUND_Y,
                facing = 1
            ),
            enemies = emptyList()
        )
        val (engaged, engageSig) = sim.step(world, PlayerInputFrame(), mountainsLevel, 0.016f)
        world = engaged
        assertTrue(world.boss.encounterActive)
        assertEquals(BossAiState.INTRO_ROAR, world.boss.aiState)
        assertTrue(engageSig.customBannerTitle?.contains("GLACIUS") == true)

        // Verify gate blocks retreat while Glacius is alive
        val gateBlocked = sim.step(
            world.copy(kael = world.kael.copy(x = world.boss.arenaGateX - 18f)),
            PlayerInputFrame(moveX = -1f),
            mountainsLevel,
            0.016f
        ).first
        assertTrue(gateBlocked.kael.x >= world.boss.arenaGateX)

        // Defeat Glacius with Special Slash
        val goldBefore = world.gold
        world = world.copy(
            boss = world.boss.copy(hp = 30f, aiState = BossAiState.IDLE_STALK, encounterActive = true),
            kael = world.kael.copy(
                x = world.boss.x - 36f,
                y = PixelViewportConfig.GROUND_Y,
                facing = 1,
                state = KaelState.IDLE,
                specialEnergy = 100f
            ),
            hitstopTimer = 0f
        )
        world = sim.step(world, PlayerInputFrame(specialJustPressed = true), mountainsLevel, 0.016f).first
        repeat(15) {
            world = sim.step(world, PlayerInputFrame(), mountainsLevel, 0.016f).first
        }

        assertFalse("Glacius should be defeated", world.boss.isAlive)
        assertFalse("Boss encounter should end after victory", world.boss.encounterActive)
        assertTrue(world.defeatedUniqueIds.contains("boss_glacius"))
        assertEquals(goldBefore + world.boss.rewardGold, world.gold)
        assertTrue(world.inventory.any { it.item.id == EldoriaRpgCatalog.frozenMountainsShard.id })
        assertTrue(world.inventory.any { it.item.id == EldoriaRpgCatalog.glacialBlade.id })
    }

    @Test
    fun `defeating aethelgard in the lost kingdom awards final crystal and stays independent from sylvarion`() {
        val sim = CombatSimulation(random = Random(31))
        var world = sim.travelToRegion(
            world = CombatWorldState(),
            targetRegion = RegionId.THE_LOST_KINGDOM,
            spawnX = 2150f,
            checkpointId = "cp_lost_crown"
        )
        assertEquals("boss_aethel", world.boss.id)
        assertTrue(RegionalBossFactory.hasBoss(RegionId.THE_LOST_KINGDOM))

        val lostLevel = WorldRegionRegistry.createLevel(RegionId.THE_LOST_KINGDOM)
        world = world.copy(
            enemies = emptyList(),
            boss = world.boss.copy(hp = 25f, aiState = BossAiState.IDLE_STALK, encounterActive = true),
            kael = world.kael.copy(
                x = world.boss.x - 34f,
                y = PixelViewportConfig.GROUND_Y,
                facing = 1,
                state = KaelState.IDLE,
                specialEnergy = 100f
            ),
            hitstopTimer = 0f
        )

        world = sim.step(world, PlayerInputFrame(specialJustPressed = true), lostLevel, 0.016f).first
        repeat(15) {
            world = sim.step(world, PlayerInputFrame(), lostLevel, 0.016f).first
        }

        assertFalse(world.boss.isAlive)
        assertTrue(world.defeatedUniqueIds.contains("boss_aethel"))
        assertTrue(world.inventory.any { it.item.id == EldoriaRpgCatalog.lostKingdomShard.id })
        assertTrue(world.inventory.any { it.item.id == EldoriaRpgCatalog.lostDawnGreatsword.id })

        // Travel to Eldoria Forest -> Sylvarion must still be alive & independent
        val inForest = sim.fastTravelToObelisk(world, "cp_awakening")
        assertEquals(RegionId.ELDORIA_FOREST, inForest.currentRegion)
        assertEquals("boss_sylvarion", inForest.boss.id)
        assertTrue("Sylvarion must remain alive when only Aethelgard was defeated", inForest.boss.isAlive)

        // Travel back to The Lost Kingdom -> Aethelgard remains defeated
        val backInLost = sim.fastTravelToObelisk(inForest, "cp_lost_crown")
        assertEquals(RegionId.THE_LOST_KINGDOM, backInLost.currentRegion)
        assertEquals("boss_aethel", backInLost.boss.id)
        assertFalse("Aethelgard must stay defeated across region transitions", backInLost.boss.isAlive)
    }

    @Test
    fun `json save restores the lost kingdom defeated outer bosses and shard counts without cross contamination`() = runBlocking {
        val tempFile = File.createTempFile("eldoria_phase8_test", ".json")
        tempFile.deleteOnExit()
        val repo = GameSaveRepository(tempFile)
        val sim = CombatSimulation(random = Random(42))

        var world = sim.travelToRegion(
            world = CombatWorldState(),
            targetRegion = RegionId.THE_LOST_KINGDOM,
            spawnX = 1720f,
            checkpointId = "cp_lost_crown"
        )
        world = world.copy(
            discoveredObelisks = setOf("cp_awakening", "cp_mountains_pass", "cp_lost_sanctum", "cp_lost_crown"),
            defeatedUniqueIds = setOf("boss_glacius", "boss_aethel"),
            boss = world.boss.copy(hp = 0f, aiState = BossAiState.DEFEATED, encounterActive = false),
            inventory = world.inventory + listOf(
                com.example.engine.InventoryEntry(EldoriaRpgCatalog.frozenMountainsShard, 1),
                com.example.engine.InventoryEntry(EldoriaRpgCatalog.ashenKingdomShard, 1),
                com.example.engine.InventoryEntry(EldoriaRpgCatalog.castleShadowsShard, 1),
                com.example.engine.InventoryEntry(EldoriaRpgCatalog.lostKingdomShard, 1)
            )
        )

        val snapshot = SaveGameSnapshot.fromWorld(world, "Obelisco del Sagrario Final", 960L)
        assertFalse("Sylvarion flag must remain false when only outer bosses were defeated", snapshot.bossDefeated)
        assertEquals(4, snapshot.shardsCount())
        assertTrue(snapshot.defeatedUniqueIds.containsAll(listOf("boss_glacius", "boss_aethel")))

        repo.saveSnapshot(snapshot).getOrThrow()
        val restored = repo.loadSnapshot()!!.toCombatWorldState()

        assertEquals(RegionId.THE_LOST_KINGDOM, restored.currentRegion)
        assertEquals("boss_aethel", restored.boss.id)
        assertFalse("Aethelgard should restore as defeated", restored.boss.isAlive)
        assertTrue(restored.inventory.any { it.item.id == EldoriaRpgCatalog.lostKingdomShard.id })

        // Fast-travel to Frozen Mountains -> Glacius also restores defeated
        val inMountains = sim.fastTravelToObelisk(restored, "cp_mountains_pass")
        assertEquals("boss_glacius", inMountains.boss.id)
        assertFalse("Glacius should remain defeated", inMountains.boss.isAlive)

        // Fast-travel to Eldoria Forest -> Sylvarion restores alive
        val inForest = sim.fastTravelToObelisk(inMountains, "cp_awakening")
        assertEquals("boss_sylvarion", inForest.boss.id)
        assertTrue("Sylvarion should remain alive", inForest.boss.isAlive)
    }

    @Test
    fun `lost crystal altar unlocks ending epilogue after aethelgard defeat and emits sound cues`() {
        val sim = CombatSimulation(random = Random(99))
        val lostLevel = WorldRegionRegistry.createLevel(RegionId.THE_LOST_KINGDOM)
        val altar = lostLevel.interactables.first { it.id == "altar_lost_crystal" }

        // While Aethelgard is alive, altar stays sealed
        var world = sim.travelToRegion(
            world = CombatWorldState(),
            targetRegion = RegionId.THE_LOST_KINGDOM,
            spawnX = altar.x,
            checkpointId = "cp_lost_crown"
        ).copy(enemies = emptyList())

        val (afterSealed, sealedSig) = sim.step(world, PlayerInputFrame(interactJustPressed = true), lostLevel, 0.016f)
        assertFalse(sealedSig.showEndingEpilogue)
        assertTrue(sealedSig.soundEvents.contains(GameSoundEffect.BLOCK_SHIELD))

        // Attack from IDLE triggers SLASH_LIGHT sound event
        val idleForAttack = afterSealed.copy(kael = afterSealed.kael.copy(state = KaelState.IDLE))
        val (_, slashSig) = sim.step(idleForAttack, PlayerInputFrame(lightAttackJustPressed = true), lostLevel, 0.016f)
        assertTrue(slashSig.soundEvents.contains(GameSoundEffect.SLASH_LIGHT))

        // After Aethelgard is defeated, activating altar_lost_crystal triggers Victory Epilogue & BOSS_VICTORY cue
        val defeatedWorld = afterSealed.copy(
            boss = afterSealed.boss.copy(hp = 0f, aiState = BossAiState.DEFEATED, encounterActive = false),
            defeatedUniqueIds = afterSealed.defeatedUniqueIds + "boss_aethel",
            kael = afterSealed.kael.copy(x = altar.x, y = PixelViewportConfig.GROUND_Y, state = KaelState.IDLE)
        )
        val (_, epilogueSig) = sim.step(defeatedWorld, PlayerInputFrame(interactJustPressed = true), lostLevel, 0.016f)
        assertTrue(epilogueSig.showEndingEpilogue)
        assertTrue(epilogueSig.soundEvents.contains(GameSoundEffect.HEAL_CHIME))
        assertTrue(epilogueSig.soundEvents.contains(GameSoundEffect.BOSS_VICTORY))
    }
}
