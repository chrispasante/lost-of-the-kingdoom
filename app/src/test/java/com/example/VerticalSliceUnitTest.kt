package com.example

import com.example.engine.CombatSimulation
import com.example.engine.CombatWorldState
import com.example.engine.EldoriaForestLevelFactory
import com.example.engine.EldoriaRpgCatalog
import com.example.engine.KaelPhysicsState
import com.example.engine.KaelState
import com.example.engine.PixelViewportConfig
import com.example.engine.PlayerInputFrame
import com.example.engine.QuestStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class VerticalSliceUnitTest {

    private val level = EldoriaForestLevelFactory.createAwakeningClearing()

    @Test
    fun `breakable secret wall blocks passage until shattered by kael attacks`() {
        val sim = CombatSimulation(random = Random(7))
        val wall = level.breakableWalls.first { it.id == "wall_secret_alcove" }
        // Place Kael just left of the secret wall on the ground
        var world = CombatWorldState(
            kael = KaelPhysicsState(
                x = wall.x - 16f,
                y = PixelViewportConfig.GROUND_Y,
                facing = 1
            ),
            enemies = emptyList()
        )

        // Try running right against intact wall -> Kael cannot pass wall.x
        repeat(20) {
            world = sim.step(world, PlayerInputFrame(moveX = 1.0f), level, 0.016f).first
        }
        assertFalse("Wall should still be intact before attacking", world.walls.first().isBroken)
        assertTrue("Intact wall should block Kael from passing", world.kael.x <= wall.x)

        // Execute Light Attack (18 dmg vs 36 wall HP) -> cracks wall, leaving 18 HP
        world = sim.step(world, PlayerInputFrame(lightAttackJustPressed = true), level, 0.016f).first
        repeat(20) {
            world = sim.step(world, PlayerInputFrame(), level, 0.016f).first
        }
        assertFalse("First light hit cracks wall but leaves 18 HP", world.walls.first().isBroken)
        assertTrue("Wall HP should decrease after first light hit", world.walls.first().hp < wall.maxHp)

        // Second attack shatters the cracked wall
        world = sim.step(world, PlayerInputFrame(heavyAttackJustPressed = true), level, 0.016f).first
        repeat(35) {
            world = sim.step(world, PlayerInputFrame(), level, 0.016f).first
        }
        assertTrue("Second hit should break wall_secret_alcove", world.walls.first().isBroken)

        // Now run right past the shattered wall toward the secret chest
        repeat(30) {
            world = sim.step(world, PlayerInputFrame(moveX = 1.0f), level, 0.016f).first
        }
        assertTrue("Kael should pass beyond broken wall into alcove", world.kael.x > wall.right)
    }

    @Test
    fun `opening shrine chest grants runic sword and equipping it boosts attack damage`() {
        val sim = CombatSimulation(random = Random(3))
        val shrineChest = level.interactables.first { it.id == "chest_shrine" }
        var world = CombatWorldState(
            kael = KaelPhysicsState(
                x = shrineChest.x,
                y = shrineChest.y,
                facing = 1
            ),
            enemies = emptyList()
        )
        val initialGold = world.gold

        // Interact with shrine chest
        val (lootedWorld, signals) = sim.step(
            world,
            PlayerInputFrame(interactJustPressed = true),
            level,
            0.016f
        )
        world = lootedWorld

        assertTrue(world.openedChests.contains("chest_shrine"))
        assertEquals(initialGold + 45, world.gold)
        assertEquals(shrineChest.title, signals.customBannerTitle)
        assertTrue(world.inventory.any { it.item.id == EldoriaRpgCatalog.eldoriaRunicSword.id })

        // Equip Runic Sword and verify damage increase against a wolf
        val equippedWorld = sim.equipItem(world, EldoriaRpgCatalog.eldoriaRunicSword)
        assertEquals(EldoriaRpgCatalog.eldoriaRunicSword.id, equippedWorld.equippedWeaponId)

        val wolf = com.example.engine.EldoriaEnemyFactory.createEldoriaForestEnemies().first().copy(
            x = 220f,
            y = PixelViewportConfig.GROUND_Y
        )
        var baseFight = CombatWorldState(
            kael = KaelPhysicsState(x = 196f, y = PixelViewportConfig.GROUND_Y, facing = 1),
            enemies = listOf(wolf)
        )
        var runicFight = baseFight.copy(
            inventory = equippedWorld.inventory,
            equippedWeaponId = EldoriaRpgCatalog.eldoriaRunicSword.id
        )

        baseFight = CombatSimulation(random = Random(10)).let { s ->
            var w = s.step(baseFight, PlayerInputFrame(lightAttackJustPressed = true), level, 0.016f).first
            repeat(8) { w = s.step(w, PlayerInputFrame(), level, 0.016f).first }
            w
        }
        runicFight = CombatSimulation(random = Random(10)).let { s ->
            var w = s.step(runicFight, PlayerInputFrame(lightAttackJustPressed = true), level, 0.016f).first
            repeat(8) { w = s.step(w, PlayerInputFrame(), level, 0.016f).first }
            w
        }

        assertTrue(
            "Runic sword should leave enemy with lower HP than iron sword",
            runicFight.enemies.first().hp < baseFight.enemies.first().hp
        )
    }

    @Test
    fun `healing potion restores kael hp enters healing state and consumes potion`() {
        val sim = CombatSimulation(random = Random(1))
        var world = CombatWorldState(
            kael = KaelPhysicsState(hp = 40f, maxHp = 100f),
            enemies = emptyList()
        )
        val initialPotions = world.potionCount
        assertTrue(initialPotions >= 1)

        world = sim.step(world, PlayerInputFrame(healJustPressed = true), level, 0.016f).first
        assertEquals(KaelState.HEALING, world.kael.state)
        assertEquals(90f, world.kael.hp, 0.1f)
        assertEquals(initialPotions - 1, world.potionCount)

        // Advance past 0.45s healing animation -> returns to IDLE
        repeat(35) {
            world = sim.step(world, PlayerInputFrame(), level, 0.016f).first
        }
        assertEquals(KaelState.IDLE, world.kael.state)
    }

    @Test
    fun `main quest progresses from acceptance through warden defeat and shrine chest to completion`() {
        val sim = CombatSimulation(random = Random(2))
        var world = CombatWorldState()
        assertEquals(QuestStatus.NOT_STARTED, world.mainQuest.status)

        // Accept quest from Lyra
        val potionsBefore = world.potionCount
        world = sim.applyDialogueAction(world, "ACCEPT_QUEST")
        assertEquals(QuestStatus.IN_PROGRESS, world.mainQuest.status)
        assertEquals(potionsBefore + 1, world.potionCount)

        // Defeat Elite Warden with an Arcane slash while standing next to him
        val warden = world.enemies.first { it.id == "elite_warden" }
        world = world.copy(
            kael = KaelPhysicsState(
                x = warden.x - 24f,
                y = warden.y,
                facing = 1,
                specialEnergy = 100f
            ),
            enemies = world.enemies.map {
                if (it.id == "elite_warden") it.copy(hp = 20f) else it
            }
        )
        world = sim.step(world, PlayerInputFrame(specialJustPressed = true), level, 0.016f).first
        repeat(15) {
            world = sim.step(world, PlayerInputFrame(), level, 0.016f).first
        }
        assertFalse("Elite warden should be defeated", world.enemies.first { it.id == "elite_warden" }.isAlive)
        assertTrue("Quest should track warden defeated", world.mainQuest.wardenDefeated)
        assertEquals(QuestStatus.IN_PROGRESS, world.mainQuest.status)

        // Open Shrine Chest -> Quest becomes READY_TO_TURN_IN
        val chest = level.interactables.first { it.id == "chest_shrine" }
        world = world.copy(kael = world.kael.copy(x = chest.x, y = chest.y, state = KaelState.IDLE))
        world = sim.step(world, PlayerInputFrame(interactJustPressed = true), level, 0.016f).first
        assertTrue(world.mainQuest.shrineChestOpened)
        assertEquals(QuestStatus.READY_TO_TURN_IN, world.mainQuest.status)

        // Complete quest with Lyra -> awards Forest Crystal Shard, gold, and levels up Kael
        val goldBeforeTurnIn = world.gold
        world = sim.applyDialogueAction(world, "COMPLETE_QUEST")
        assertEquals(QuestStatus.COMPLETED, world.mainQuest.status)
        assertTrue(world.inventory.any { it.item.id == EldoriaRpgCatalog.forestCrystalShard.id })
        assertEquals(goldBeforeTurnIn + world.mainQuest.rewardGold, world.gold)
        assertTrue("Completing quest with 120+ XP should level up Kael", world.playerLevel >= 2)
    }
}
