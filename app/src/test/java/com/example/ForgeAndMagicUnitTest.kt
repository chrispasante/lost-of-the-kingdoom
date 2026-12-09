package com.example

import com.example.data.GameSaveRepository
import com.example.data.SaveGameSnapshot
import com.example.data.toCombatWorldState
import com.example.engine.CombatSimulation
import com.example.engine.CombatWorldState
import com.example.engine.EldoriaEnemyFactory
import com.example.engine.EldoriaForestLevelFactory
import com.example.engine.EldoriaRpgCatalog
import com.example.engine.ForgeCatalog
import com.example.engine.KaelPhysicsState
import com.example.engine.KaelState
import com.example.engine.MagicElement
import com.example.engine.PixelViewportConfig
import com.example.engine.PlayerInputFrame
import com.example.engine.ProjectileKind
import com.example.engine.SkillNodeId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class ForgeAndMagicUnitTest {

    private val level = EldoriaForestLevelFactory.createAwakeningClearing()

    @Test
    fun `forging weapon and shield consumes gold respects cap and boosts combat stats`() {
        val sim = CombatSimulation(random = Random(1))
        var world = CombatWorldState(gold = 600)

        val baseAtk = world.effectiveWeaponAttackBonus()
        val baseDef = world.effectiveShieldDefenseBonus()

        // Upgrade weapon twice (+0 -> +2)
        world = sim.forgeItem(world, EldoriaRpgCatalog.ironSword)
        world = sim.forgeItem(world, EldoriaRpgCatalog.ironSword)
        assertEquals(2, world.weaponUpgradeLevel(EldoriaRpgCatalog.ironSword.id))
        assertEquals(600 - 35 - 60, world.gold)
        assertEquals(baseAtk + 8f, world.effectiveWeaponAttackBonus(), 0.01f)

        // Upgrade shield to max cap (+5) and ensure extra forge calls don't exceed cap or spend gold
        repeat(7) {
            world = sim.forgeItem(world, EldoriaRpgCatalog.dawnShield)
        }
        assertEquals(ForgeCatalog.MAX_UPGRADE_LEVEL, world.shieldUpgradeLevel(EldoriaRpgCatalog.dawnShield.id))
        assertEquals(600 - 95 - 425, world.gold)
        assertEquals(baseDef + 0.30f, world.effectiveShieldDefenseBonus(), 0.01f)
    }

    @Test
    fun `unlocking skill tree nodes updates vitality mana spell cost and crit`() {
        val sim = CombatSimulation(random = Random(2))
        var world = CombatWorldState(skillPoints = 4)

        val startMaxHp = world.kael.maxHp
        val startMaxMana = world.kael.maxMana
        val startCrit = world.effectiveCritBonus()
        val startAshDmg = world.effectiveSpellDamage(MagicElement.ASH)
        val startAshCost = world.effectiveManaCost(MagicElement.ASH)

        world = sim.unlockSkillNode(world, SkillNodeId.IRON_VITALITY)
        world = sim.unlockSkillNode(world, SkillNodeId.ARCANE_RESERVOIR)
        world = sim.unlockSkillNode(world, SkillNodeId.LETHAL_PRECISION)
        world = sim.unlockSkillNode(world, SkillNodeId.ELEMENTAL_SURGE)

        assertEquals(0, world.skillPoints)
        assertEquals(4, world.unlockedSkills.size)
        assertEquals(startMaxHp + 25f, world.kael.maxHp, 0.01f)
        assertEquals(startMaxMana + 30f, world.kael.maxMana, 0.01f)
        assertEquals(startCrit + 0.08f, world.effectiveCritBonus(), 0.001f)
        assertEquals(startAshCost - 3f, world.effectiveManaCost(MagicElement.ASH), 0.01f)
        assertTrue(world.effectiveSpellDamage(MagicElement.ASH) > startAshDmg)
    }

    @Test
    fun `unlocking and casting magic elements consumes mana heals with forest and damages enemies`() {
        val sim = CombatSimulation(random = Random(3))
        val baseEnemy = EldoriaEnemyFactory.createEldoriaForestEnemies().first()
        val targetEnemy = baseEnemy.copy(
            id = "test_target",
            x = 270f,
            y = PixelViewportConfig.GROUND_Y,
            facing = -1,
            hp = 70f,
            poise = 40f
        )
        var world = CombatWorldState(
            kael = KaelPhysicsState(x = 180f, y = PixelViewportConfig.GROUND_Y, facing = 1, hp = 60f, mana = 60f),
            enemies = listOf(targetEnemy),
            gold = 200
        )

        // Initially FOREST & CRYSTAL are unlocked; ASH is locked
        assertEquals(setOf(MagicElement.FOREST, MagicElement.CRYSTAL), world.unlockedElements)
        assertEquals(7, MagicElement.entries.size)

        // Cast FOREST spell (heals +10 HP & spawns projectile)
        val (afterCast, _) = sim.step(world, PlayerInputFrame(castSpellJustPressed = true), level, 0.016f)
        assertEquals(KaelState.CAST_SPELL, afterCast.kael.state)
        assertEquals(70f, afterCast.kael.hp, 0.5f)
        assertTrue(afterCast.kael.mana < 60f)
        assertTrue(afterCast.projectiles.any { it.isPlayerOwned && it.kind == ProjectileKind.ELEMENTAL_SPELL })

        // Step forward until projectile hits target enemy
        var current = afterCast
        repeat(30) {
            current = sim.step(current, PlayerInputFrame(), level, 0.02f).first
        }
        val enemyAfter = current.enemies.first { it.id == "test_target" }
        assertTrue("Elemental spell should damage enemy", enemyAfter.hp < 70f)

        // Unlock ASH with gold and reject casting when mana is insufficient
        val withAsh = sim.unlockElement(current, MagicElement.ASH, payWithSkillPoint = false)
        assertTrue(withAsh.unlockedElements.contains(MagicElement.ASH))
        assertEquals(MagicElement.ASH, withAsh.equippedElement)

        val lowManaWorld = withAsh.copy(kael = withAsh.kael.copy(mana = 4f, state = KaelState.IDLE))
        val unchanged = sim.castEquippedSpell(lowManaWorld)
        assertEquals(KaelState.IDLE, unchanged.kael.state)
        assertFalse(unchanged.projectiles.any { it.element == MagicElement.ASH })
    }

    @Test
    fun `json save v3 persists forge upgrades skill tree and unlocked elements`() = runBlocking {
        val tempFile = File.createTempFile("eldoria_v3_test", ".json")
        tempFile.deleteOnExit()
        val repo = GameSaveRepository(tempFile)
        val sim = CombatSimulation(random = Random(9))

        var world = CombatWorldState(gold = 350, skillPoints = 3)
        world = sim.forgeItem(world, EldoriaRpgCatalog.ironSword)
        world = sim.forgeItem(world, EldoriaRpgCatalog.dawnShield)
        world = sim.unlockSkillNode(world, SkillNodeId.IRON_VITALITY)
        world = sim.unlockSkillNode(world, SkillNodeId.ARCANE_RESERVOIR)
        world = sim.unlockElement(world, MagicElement.SHADOW, payWithSkillPoint = false)

        val snapshot = SaveGameSnapshot.fromWorld(world, checkpointName = "Claro del Despertar", playtimeSeconds = 300L)
        assertTrue(snapshot.saveVersion >= 3)
        repo.saveSnapshot(snapshot).getOrThrow()

        val loaded = repo.loadSnapshot()!!
        val restored = loaded.toCombatWorldState()

        assertEquals(1, restored.weaponUpgradeLevel(EldoriaRpgCatalog.ironSword.id))
        assertEquals(1, restored.shieldUpgradeLevel(EldoriaRpgCatalog.dawnShield.id))
        assertEquals(1, restored.skillPoints)
        assertTrue(restored.unlockedSkills.containsAll(setOf(SkillNodeId.IRON_VITALITY, SkillNodeId.ARCANE_RESERVOIR)))
        assertTrue(restored.unlockedElements.contains(MagicElement.SHADOW))
        assertEquals(MagicElement.SHADOW, restored.equippedElement)
    }
}
