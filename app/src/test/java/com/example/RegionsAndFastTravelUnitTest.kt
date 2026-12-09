package com.example

import com.example.data.GameSaveRepository
import com.example.data.SaveGameSnapshot
import com.example.data.toCombatWorldState
import com.example.engine.CombatSimulation
import com.example.engine.CombatWorldState
import com.example.engine.EldoriaRpgCatalog
import com.example.engine.EnemyAiState
import com.example.engine.InteractableType
import com.example.engine.KaelPhysicsState
import com.example.engine.PixelViewportConfig
import com.example.engine.PlayerInputFrame
import com.example.engine.RegionId
import com.example.engine.WorldRegionRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class RegionsAndFastTravelUnitTest {

    @Test
    fun `all three regions have valid geometry obelisks portals and scaled enemies`() {
        RegionId.entries.forEach { region ->
            val level = WorldRegionRegistry.createLevel(region)
            assertEquals(region, level.regionId)
            assertTrue("Region $region must have ground platforms", level.platforms.isNotEmpty())
            assertTrue("Region $region must have at least 2 obelisks",
                level.interactables.count { it.type == InteractableType.CHECKPOINT_OBELISK } >= 2)
            assertTrue("Region $region must have at least 1 portal",
                level.interactables.any { it.type == InteractableType.REGION_PORTAL })

            val enemies = com.example.engine.EldoriaEnemyFactory.createEnemiesForRegion(region)
            assertTrue("Region $region must spawn regional enemies", enemies.size >= 4)
        }
        assertEquals(14, WorldRegionRegistry.allObelisks.size)
    }

    @Test
    fun `interacting with region portal transitions kael to crystal mines and scopes boss`() {
        val sim = CombatSimulation(random = Random(11))
        val forestLevel = WorldRegionRegistry.createLevel(RegionId.ELDORIA_FOREST)
        val portal = forestLevel.interactables.first { it.id == "portal_to_mines" }

        val startWorld = CombatWorldState(
            currentRegion = RegionId.ELDORIA_FOREST,
            kael = KaelPhysicsState(x = portal.x, y = PixelViewportConfig.GROUND_Y, facing = 1)
        )

        val (afterStep, signals) = sim.step(
            world = startWorld,
            input = PlayerInputFrame(interactJustPressed = true),
            level = forestLevel,
            deltaSec = 0.016f
        )

        assertEquals(RegionId.CRYSTAL_MINES, signals.traveledToRegion)
        assertEquals(RegionId.CRYSTAL_MINES, afterStep.currentRegion)
        assertTrue(afterStep.discoveredObelisks.contains("cp_mines_entry"))
        assertTrue(afterStep.enemies.any { it.id == "mine_stalker_1" })
        assertFalse("Boss encounter must remain inactive outside Eldoria Forest", afterStep.boss.encounterActive)
    }

    @Test
    fun `fast travel moves kael between discovered obelisks and preserves broken walls and defeated elites`() {
        val sim = CombatSimulation(random = Random(12))
        val minesLevel = WorldRegionRegistry.createLevel(RegionId.CRYSTAL_MINES)

        // Start in Crystal Mines with wall broken, elite defeated, and both Mines & Swamp obelisks discovered
        var world = sim.travelToRegion(
            world = CombatWorldState(),
            targetRegion = RegionId.CRYSTAL_MINES,
            spawnX = 160f,
            checkpointId = "cp_mines_entry"
        )
        world = world.copy(
            discoveredObelisks = world.discoveredObelisks + "cp_swamp_edge",
            walls = minesLevel.breakableWalls.map { it.copy(hp = 0f, isBroken = true) },
            enemies = world.enemies.map {
                if (it.id == "mine_elite_warden") it.copy(hp = 0f, aiState = EnemyAiState.DEATH) else it
            }
        )

        // Undiscovered obelisk cannot be used for fast travel
        val blocked = sim.fastTravelToObelisk(world, "cp_swamp_sanctum")
        assertEquals(RegionId.CRYSTAL_MINES, blocked.currentRegion)

        // Travel to Swamp of Souls via discovered obelisk
        val inSwamp = sim.fastTravelToObelisk(world, "cp_swamp_edge")
        assertEquals(RegionId.SWAMP_OF_SOULS, inSwamp.currentRegion)
        assertEquals("cp_swamp_edge", inSwamp.kael.activeCheckpointId)
        assertTrue(inSwamp.enemies.any { it.id == "swamp_ghoul_1" })

        // Travel back to Crystal Mines and verify persistent broken wall & defeated elite
        val backInMines = sim.fastTravelToObelisk(inSwamp, "cp_mines_entry")
        assertEquals(RegionId.CRYSTAL_MINES, backInMines.currentRegion)
        assertTrue(backInMines.walls.first { it.id == "wall_mines_crystal" }.isBroken)
        assertFalse(backInMines.enemies.first { it.id == "mine_elite_warden" }.isAlive)
    }

    @Test
    fun `json save v4 persists region discovered obelisks and multi-region crystal shards`() = runBlocking {
        val tempFile = File.createTempFile("eldoria_v4_test", ".json")
        tempFile.deleteOnExit()
        val repo = GameSaveRepository(tempFile)
        val sim = CombatSimulation(random = Random(15))

        var world = sim.travelToRegion(
            world = CombatWorldState(),
            targetRegion = RegionId.SWAMP_OF_SOULS,
            spawnX = 1660f,
            checkpointId = "cp_swamp_sanctum"
        )
        world = world.copy(
            discoveredObelisks = setOf("cp_awakening", "cp_mines_entry", "cp_swamp_sanctum"),
            brokenWallIds = setOf("wall_mines_crystal", "wall_swamp_crypt"),
            defeatedUniqueIds = setOf("mine_elite_warden"),
            inventory = world.inventory + listOf(
                com.example.engine.InventoryEntry(EldoriaRpgCatalog.crystalMinesShard, 1),
                com.example.engine.InventoryEntry(EldoriaRpgCatalog.swampSoulShard, 1)
            )
        )

        val snapshot = SaveGameSnapshot.fromWorld(
            world = world,
            checkpointName = "Obelisco del Santuario Espectral",
            playtimeSeconds = 520L
        )
        assertEquals(4, snapshot.saveVersion)
        assertEquals(2, snapshot.shardsCount())
        repo.saveSnapshot(snapshot).getOrThrow()

        val loaded = repo.loadSnapshot()!!
        val restored = loaded.toCombatWorldState()

        assertEquals(RegionId.SWAMP_OF_SOULS, restored.currentRegion)
        assertEquals(1660f, restored.kael.x, 0.5f)
        assertTrue(restored.discoveredObelisks.containsAll(listOf("cp_awakening", "cp_mines_entry", "cp_swamp_sanctum")))
        assertTrue(restored.brokenWallIds.contains("wall_mines_crystal"))
        assertTrue(restored.walls.first { it.id == "wall_swamp_crypt" }.isBroken)
        assertTrue(restored.defeatedUniqueIds.contains("mine_elite_warden"))
        assertTrue(restored.inventory.any { it.item.id == EldoriaRpgCatalog.swampSoulShard.id })
    }
}
