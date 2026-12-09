package com.example.data

import com.example.engine.CombatWorldState
import com.example.engine.EldoriaBossState
import com.example.engine.EldoriaEnemyFactory
import com.example.engine.EldoriaRpgCatalog
import com.example.engine.EnemyAiState
import com.example.engine.EnemyArchetype
import com.example.engine.InventoryEntry
import com.example.engine.KaelPhysicsState
import com.example.engine.PixelViewportConfig
import com.example.engine.QuestStatus
import com.example.engine.BossAiState
import com.example.engine.MagicElement
import com.example.engine.RegionId
import com.example.engine.RegionalBossFactory
import com.example.engine.SkillNodeId
import com.example.engine.WorldRegionRegistry

data class SavedInventoryItem(
    val itemId: String,
    val quantity: Int
)

data class SaveGameSnapshot(
    val saveVersion: Int = 4,
    val savedAtEpochMs: Long = System.currentTimeMillis(),
    val regionId: String = RegionId.ELDORIA_FOREST.id,
    val regionName: String = RegionId.ELDORIA_FOREST.displayName,
    val checkpointId: String = "cp_awakening",
    val checkpointName: String = "Claro del Despertar",
    val discoveredObelisks: Set<String> = setOf("cp_awakening"),
    val playtimeSeconds: Long = 0L,
    val kaelX: Float = 160f,
    val kaelY: Float = PixelViewportConfig.GROUND_Y,
    val kaelFacing: Int = 1,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val mana: Float = 60f,
    val maxMana: Float = 60f,
    val specialEnergy: Float = 0f,
    val playerLevel: Int = 1,
    val xpTotal: Int = 0,
    val gold: Int = 15,
    val skillPoints: Int = 1,
    val unlockedSkills: Set<SkillNodeId> = emptySet(),
    val unlockedElements: Set<MagicElement> = MagicElement.initialUnlocked(),
    val equippedElement: MagicElement = MagicElement.FOREST,
    val weaponUpgrades: Map<String, Int> = emptyMap(),
    val shieldUpgrades: Map<String, Int> = emptyMap(),
    val equippedWeaponId: String = EldoriaRpgCatalog.ironSword.id,
    val equippedShieldId: String = EldoriaRpgCatalog.dawnShield.id,
    val inventory: List<SavedInventoryItem> = EldoriaRpgCatalog.initialInventory().map {
        SavedInventoryItem(it.item.id, it.quantity)
    },
    val openedChests: Set<String> = emptySet(),
    val brokenWalls: Set<String> = emptySet(),
    val defeatedUniqueIds: Set<String> = emptySet(),
    val mainQuestStatus: QuestStatus = QuestStatus.NOT_STARTED,
    val wardenDefeated: Boolean = false,
    val shrineChestOpened: Boolean = false,
    val bossDefeated: Boolean = false
) {
    fun shardsCount(): Int {
        var count = 0
        if (mainQuestStatus == QuestStatus.COMPLETED ||
            inventory.any { it.itemId == EldoriaRpgCatalog.forestCrystalShard.id }
        ) {
            count++
        }
        if (bossDefeated ||
            defeatedUniqueIds.contains("boss_sylvarion") ||
            inventory.any { it.itemId == EldoriaRpgCatalog.sylvarionHeart.id }
        ) {
            count++
        }
        if (inventory.any { it.itemId == EldoriaRpgCatalog.crystalMinesShard.id }) {
            count++
        }
        if (inventory.any { it.itemId == EldoriaRpgCatalog.swampSoulShard.id }) {
            count++
        }
        if (inventory.any { it.itemId == EldoriaRpgCatalog.frozenMountainsShard.id }) {
            count++
        }
        if (inventory.any { it.itemId == EldoriaRpgCatalog.ashenKingdomShard.id }) {
            count++
        }
        if (inventory.any { it.itemId == EldoriaRpgCatalog.castleShadowsShard.id }) {
            count++
        }
        if (inventory.any { it.itemId == EldoriaRpgCatalog.lostKingdomShard.id }) {
            count++
        }
        return count
    }

    companion object {
        fun fromWorld(
            world: CombatWorldState,
            checkpointName: String,
            playtimeSeconds: Long,
            nowMs: Long = System.currentTimeMillis()
        ): SaveGameSnapshot {
            val defeatedUnique = buildSet {
                addAll(world.defeatedUniqueIds)
                world.enemies.filter { !it.isAlive && it.def.archetype == EnemyArchetype.ELITE }
                    .forEach { add(it.id) }
                if (world.mainQuest.wardenDefeated ||
                    world.enemies.firstOrNull { it.id == "elite_warden" }?.isAlive == false
                ) {
                    add("elite_warden")
                }
                if (RegionalBossFactory.hasBoss(world.currentRegion) && !world.boss.isAlive) {
                    add(world.boss.id)
                }
            }
            val brokenWallIds = world.brokenWallIds + world.walls.filter { it.isBroken }.map { it.id }

            // Avoid saving mid-boss-arena position if a regional boss encounter is active
            val inActiveBossFight = RegionalBossFactory.hasBoss(world.currentRegion) &&
                world.boss.encounterActive &&
                world.boss.isAlive
            val safeX = if (inActiveBossFight) {
                world.kael.checkpointX
            } else {
                world.kael.x
            }
            val safeY = if (inActiveBossFight) {
                world.kael.checkpointY
            } else {
                world.kael.y
            }

            return SaveGameSnapshot(
                saveVersion = 4,
                savedAtEpochMs = nowMs,
                regionId = world.currentRegion.id,
                regionName = world.currentRegion.displayName,
                checkpointId = world.kael.activeCheckpointId,
                checkpointName = checkpointName,
                discoveredObelisks = world.discoveredObelisks.ifEmpty { setOf("cp_awakening") },
                playtimeSeconds = playtimeSeconds,
                kaelX = safeX,
                kaelY = safeY,
                kaelFacing = world.kael.facing,
                hp = world.kael.hp.coerceAtLeast(1f),
                maxHp = world.kael.maxHp,
                stamina = world.kael.stamina,
                maxStamina = world.kael.maxStamina,
                mana = world.kael.mana,
                maxMana = world.kael.maxMana,
                specialEnergy = world.kael.specialEnergy,
                playerLevel = world.playerLevel,
                xpTotal = world.xpTotal,
                gold = world.gold,
                skillPoints = world.skillPoints,
                unlockedSkills = world.unlockedSkills,
                unlockedElements = world.unlockedElements,
                equippedElement = world.equippedElement,
                weaponUpgrades = world.weaponUpgrades,
                shieldUpgrades = world.shieldUpgrades,
                equippedWeaponId = world.equippedWeaponId,
                equippedShieldId = world.equippedShieldId,
                inventory = world.inventory.map { SavedInventoryItem(it.item.id, it.quantity) },
                openedChests = world.openedChests,
                brokenWalls = brokenWallIds,
                defeatedUniqueIds = defeatedUnique,
                mainQuestStatus = world.mainQuest.status,
                wardenDefeated = world.mainQuest.wardenDefeated,
                shrineChestOpened = world.mainQuest.shrineChestOpened,
                bossDefeated = (world.currentRegion == RegionId.ELDORIA_FOREST && !world.boss.isAlive) ||
                    defeatedUnique.contains("boss_sylvarion")
            )
        }
    }
}

fun SaveGameSnapshot.toCombatWorldState(): CombatWorldState {
    val targetRegion = RegionId.fromId(regionId)
    val level = WorldRegionRegistry.createLevel(targetRegion)
    val checkpointObj = WorldRegionRegistry.findObelisk(checkpointId)
    val cpX = checkpointObj?.x ?: 180f
    val cpY = checkpointObj?.y ?: PixelViewportConfig.GROUND_Y

    val restoredInventory = inventory.mapNotNull { saved ->
        val def = EldoriaRpgCatalog.allItems[saved.itemId]
        if (def != null && saved.quantity > 0) InventoryEntry(def, saved.quantity) else null
    }.ifEmpty { EldoriaRpgCatalog.initialInventory() }

    val restoredWalls = level.breakableWalls.map { wall ->
        if (brokenWalls.contains(wall.id)) wall.copy(hp = 0f, isBroken = true) else wall
    }

    val restoredEnemies = EldoriaEnemyFactory.createEnemiesForRegion(targetRegion).map { enemy ->
        if (defeatedUniqueIds.contains(enemy.id) || (enemy.id == "elite_warden" && wardenDefeated)) {
            enemy.copy(hp = 0f, aiState = EnemyAiState.DEATH)
        } else {
            enemy
        }
    }

    val regionalBoss = RegionalBossFactory.createBossForRegion(targetRegion)
    val isRegionalBossDefeated = if (!RegionalBossFactory.hasBoss(targetRegion)) {
        true
    } else {
        defeatedUniqueIds.contains(regionalBoss.id) ||
            (targetRegion == RegionId.ELDORIA_FOREST && bossDefeated)
    }
    val restoredBoss = if (isRegionalBossDefeated) {
        regionalBoss.copy(
            hp = 0f,
            aiState = BossAiState.DEFEATED,
            encounterActive = false
        )
    } else {
        regionalBoss
    }

    val restoredWeapon = if (restoredInventory.any { it.item.id == equippedWeaponId }) {
        equippedWeaponId
    } else {
        EldoriaRpgCatalog.ironSword.id
    }
    val restoredShield = if (restoredInventory.any { it.item.id == equippedShieldId }) {
        equippedShieldId
    } else {
        EldoriaRpgCatalog.dawnShield.id
    }

    val restoredElements = unlockedElements.ifEmpty { MagicElement.initialUnlocked() }
    val restoredEquippedElement = if (restoredElements.contains(equippedElement)) {
        equippedElement
    } else {
        restoredElements.first()
    }
    val restoredDiscovered = (discoveredObelisks + setOfNotNull(checkpointObj?.id))
        .ifEmpty { setOf("cp_awakening") }

    return CombatWorldState(
        currentRegion = targetRegion,
        discoveredObelisks = restoredDiscovered,
        brokenWallIds = brokenWalls,
        defeatedUniqueIds = defeatedUniqueIds,
        kael = KaelPhysicsState(
            x = kaelX.coerceIn(24f, level.worldWidth - 24f),
            y = kaelY.coerceIn(64f, PixelViewportConfig.GROUND_Y),
            facing = if (kaelFacing >= 0) 1 else -1,
            hp = hp.coerceIn(1f, maxHp),
            maxHp = maxHp,
            stamina = stamina.coerceIn(0f, maxStamina),
            maxStamina = maxStamina,
            mana = mana.coerceIn(0f, maxMana),
            maxMana = maxMana,
            specialEnergy = specialEnergy.coerceIn(0f, 100f),
            activeCheckpointId = checkpointId,
            checkpointX = cpX,
            checkpointY = cpY
        ),
        enemies = restoredEnemies,
        boss = restoredBoss,
        walls = restoredWalls,
        openedChests = openedChests,
        inventory = restoredInventory,
        equippedWeaponId = restoredWeapon,
        equippedShieldId = restoredShield,
        mainQuest = EldoriaRpgCatalog.initialMainQuest().copy(
            status = mainQuestStatus,
            wardenDefeated = wardenDefeated,
            shrineChestOpened = shrineChestOpened
        ),
        playerLevel = playerLevel.coerceAtLeast(1),
        xpTotal = xpTotal.coerceAtLeast(0),
        gold = gold.coerceAtLeast(0),
        skillPoints = skillPoints.coerceAtLeast(0),
        unlockedSkills = unlockedSkills,
        unlockedElements = restoredElements,
        equippedElement = restoredEquippedElement,
        weaponUpgrades = weaponUpgrades,
        shieldUpgrades = shieldUpgrades
    )
}
