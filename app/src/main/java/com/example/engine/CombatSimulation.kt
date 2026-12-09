package com.example.engine

import kotlin.math.roundToInt
import kotlin.random.Random

data class CombatWorldState(
    val currentRegion: RegionId = RegionId.ELDORIA_FOREST,
    val discoveredObelisks: Set<String> = setOf("cp_awakening"),
    val brokenWallIds: Set<String> = emptySet(),
    val defeatedUniqueIds: Set<String> = emptySet(),
    val kael: KaelPhysicsState = KaelPhysicsState(),
    val enemies: List<EnemyInstance> = EldoriaEnemyFactory.createEldoriaForestEnemies(),
    val boss: EldoriaBossState = EldoriaBossState(),
    val walls: List<BreakableWall> = EldoriaForestLevelFactory.createAwakeningClearing().breakableWalls,
    val openedChests: Set<String> = emptySet(),
    val inventory: List<InventoryEntry> = EldoriaRpgCatalog.initialInventory(),
    val equippedWeaponId: String = EldoriaRpgCatalog.ironSword.id,
    val equippedShieldId: String = EldoriaRpgCatalog.dawnShield.id,
    val mainQuest: QuestState = EldoriaRpgCatalog.initialMainQuest(),
    val playerLevel: Int = 1,
    val xpTotal: Int = 0,
    val gold: Int = 15,
    val skillPoints: Int = 1,
    val unlockedSkills: Set<SkillNodeId> = emptySet(),
    val unlockedElements: Set<MagicElement> = MagicElement.initialUnlocked(),
    val equippedElement: MagicElement = MagicElement.FOREST,
    val weaponUpgrades: Map<String, Int> = emptyMap(),
    val shieldUpgrades: Map<String, Int> = emptyMap(),
    val projectiles: List<ProjectileState> = emptyList(),
    val slashVfxs: List<SlashVfx> = emptyList(),
    val floatingTexts: List<FloatingCombatText> = emptyList(),
    val hitstopTimer: Float = 0f,
    val nextId: Long = 1L,
    val defeatedCount: Int = 0
) {
    val equippedWeapon: ItemDefinition
        get() = EldoriaRpgCatalog.allItems[equippedWeaponId] ?: EldoriaRpgCatalog.ironSword

    val equippedShield: ItemDefinition
        get() = EldoriaRpgCatalog.allItems[equippedShieldId] ?: EldoriaRpgCatalog.dawnShield

    val potionCount: Int
        get() = inventory.firstOrNull { it.item.id == EldoriaRpgCatalog.vitalityPotion.id }?.quantity ?: 0

    fun weaponUpgradeLevel(itemId: String = equippedWeaponId): Int =
        (weaponUpgrades[itemId] ?: 0).coerceIn(0, ForgeCatalog.MAX_UPGRADE_LEVEL)

    fun shieldUpgradeLevel(itemId: String = equippedShieldId): Int =
        (shieldUpgrades[itemId] ?: 0).coerceIn(0, ForgeCatalog.MAX_UPGRADE_LEVEL)

    fun effectiveWeaponAttackBonus(weapon: ItemDefinition = equippedWeapon): Float =
        weapon.attackBonus + ForgeCatalog.weaponAttackBonus(weaponUpgradeLevel(weapon.id))

    fun effectiveCritBonus(weapon: ItemDefinition = equippedWeapon): Float {
        val skillCrit = if (unlockedSkills.contains(SkillNodeId.LETHAL_PRECISION)) 0.08f else 0f
        return weapon.critBonus + ForgeCatalog.weaponCritBonus(weaponUpgradeLevel(weapon.id)) + skillCrit
    }

    fun effectiveShieldDefenseBonus(shield: ItemDefinition = equippedShield): Float =
        shield.defenseBonus + ForgeCatalog.shieldDefenseBonus(shieldUpgradeLevel(shield.id))

    fun effectiveManaCost(element: MagicElement = equippedElement): Float {
        val reduction = if (unlockedSkills.contains(SkillNodeId.ARCANE_RESERVOIR)) 3f else 0f
        return (element.manaCost - reduction).coerceAtLeast(6f)
    }

    fun effectiveSpellDamage(element: MagicElement = equippedElement): Float {
        val mult = if (unlockedSkills.contains(SkillNodeId.ELEMENTAL_SURGE)) 1.25f else 1f
        return (element.damage * mult).roundToInt().toFloat()
    }
}

data class CombatTickSignals(
    val cameraShakeAmplitude: Float = 0f,
    val cameraShakeDuration: Float = 0f,
    val interactedWith: WorldInteractable? = null,
    val openLyraDialogue: Boolean = false,
    val customBannerTitle: String? = null,
    val customBannerMessage: String? = null,
    val respawned: Boolean = false,
    val progressDirty: Boolean = false,
    val traveledToRegion: RegionId? = null,
    val showEndingEpilogue: Boolean = false,
    val soundEvents: List<GameSoundEffect> = emptyList()
)

class CombatSimulation(
    private val kaelController: KaelController = KaelController(),
    private val enemyAiSystem: EnemyAiSystem = EnemyAiSystem(),
    private val bossAiSystem: BossAiSystem = BossAiSystem(),
    private val random: Random = Random(42)
) {
    private val swingHitRegistry = HashMap<Long, MutableSet<String>>()

    fun useHealingPotion(world: CombatWorldState): CombatWorldState {
        if (world.kael.state == KaelState.DEAD || world.kael.hp >= world.kael.maxHp) return world
        if (world.potionCount <= 0) return world

        val potion = EldoriaRpgCatalog.vitalityPotion
        val updatedInv = consumeItem(world.inventory, potion.id, 1)
        val newHp = (world.kael.hp + potion.healAmount).coerceAtMost(world.kael.maxHp)
        val healedAmount = (newHp - world.kael.hp).roundToInt()

        return world.copy(
            kael = world.kael.copy(
                hp = newHp,
                state = KaelState.HEALING,
                stateTimer = 0f,
                vx = 0f
            ),
            inventory = updatedInv,
            floatingTexts = world.floatingTexts + FloatingCombatText(
                id = world.nextId,
                x = world.kael.x,
                y = world.kael.y - 52f,
                text = "+$healedAmount HP",
                isHeal = true
            ),
            nextId = world.nextId + 1L
        )
    }

    fun equipItem(world: CombatWorldState, item: ItemDefinition): CombatWorldState {
        if (!world.inventory.any { it.item.id == item.id }) return world
        return when (item.category) {
            ItemCategory.WEAPON -> world.copy(equippedWeaponId = item.id)
            ItemCategory.SHIELD -> world.copy(equippedShieldId = item.id)
            ItemCategory.CONSUMABLE -> useHealingPotion(world)
            ItemCategory.KEY_ITEM -> world
        }
    }

    fun forgeItem(world: CombatWorldState, item: ItemDefinition): CombatWorldState {
        if (!world.inventory.any { it.item.id == item.id }) return world
        if (item.category != ItemCategory.WEAPON && item.category != ItemCategory.SHIELD) return world
        val currentLvl = if (item.category == ItemCategory.WEAPON) {
            world.weaponUpgradeLevel(item.id)
        } else {
            world.shieldUpgradeLevel(item.id)
        }
        if (currentLvl >= ForgeCatalog.MAX_UPGRADE_LEVEL) return world
        val cost = ForgeCatalog.upgradeCostGold(currentLvl)
        if (world.gold < cost) return world

        return if (item.category == ItemCategory.WEAPON) {
            world.copy(
                gold = world.gold - cost,
                weaponUpgrades = world.weaponUpgrades + (item.id to (currentLvl + 1))
            )
        } else {
            world.copy(
                gold = world.gold - cost,
                shieldUpgrades = world.shieldUpgrades + (item.id to (currentLvl + 1))
            )
        }
    }

    fun unlockSkillNode(world: CombatWorldState, node: SkillNodeId): CombatWorldState {
        if (world.unlockedSkills.contains(node) || world.skillPoints < node.spCost) return world
        var updatedKael = world.kael
        when (node) {
            SkillNodeId.IRON_VITALITY -> updatedKael = updatedKael.copy(
                maxHp = updatedKael.maxHp + 25f,
                hp = (updatedKael.hp + 25f).coerceAtMost(updatedKael.maxHp + 25f)
            )
            SkillNodeId.ENDURANCE_FLOW -> updatedKael = updatedKael.copy(
                maxStamina = updatedKael.maxStamina + 20f,
                stamina = (updatedKael.stamina + 20f).coerceAtMost(updatedKael.maxStamina + 20f)
            )
            SkillNodeId.ARCANE_RESERVOIR -> updatedKael = updatedKael.copy(
                maxMana = updatedKael.maxMana + 30f,
                mana = (updatedKael.mana + 30f).coerceAtMost(updatedKael.maxMana + 30f)
            )
            else -> Unit
        }
        return world.copy(
            kael = updatedKael,
            skillPoints = world.skillPoints - node.spCost,
            unlockedSkills = world.unlockedSkills + node
        )
    }

    fun unlockElement(world: CombatWorldState, element: MagicElement, payWithSkillPoint: Boolean = false): CombatWorldState {
        if (world.unlockedElements.contains(element)) return world.copy(equippedElement = element)
        return if (payWithSkillPoint) {
            if (world.skillPoints < 1) return world
            world.copy(
                skillPoints = world.skillPoints - 1,
                unlockedElements = world.unlockedElements + element,
                equippedElement = element
            )
        } else {
            if (world.gold < element.unlockCostGold) return world
            world.copy(
                gold = world.gold - element.unlockCostGold,
                unlockedElements = world.unlockedElements + element,
                equippedElement = element
            )
        }
    }

    fun selectElement(world: CombatWorldState, element: MagicElement): CombatWorldState {
        if (!world.unlockedElements.contains(element)) return world
        return world.copy(equippedElement = element)
    }

    fun cycleEquippedElement(world: CombatWorldState): CombatWorldState {
        val ordered = MagicElement.entries.filter { world.unlockedElements.contains(it) }
        if (ordered.size <= 1) return world
        val idx = ordered.indexOf(world.equippedElement)
        val next = ordered[(idx + 1) % ordered.size]
        return world.copy(equippedElement = next)
    }

    fun castEquippedSpell(world: CombatWorldState): CombatWorldState {
        val kael = world.kael
        if (kael.state == KaelState.DEAD || kael.state == KaelState.HURT || kael.state == KaelState.CAST_SPELL) {
            return world
        }
        val element = world.equippedElement
        if (!world.unlockedElements.contains(element)) return world
        val cost = world.effectiveManaCost(element)
        if (kael.mana < cost) return world

        val healedHp = if (element.healOnCast > 0f) {
            (kael.hp + element.healOnCast).coerceAtMost(kael.maxHp)
        } else kael.hp
        val spellDmg = world.effectiveSpellDamage(element)
        val spellCrit = (element.critBonus + (if (world.unlockedSkills.contains(SkillNodeId.LETHAL_PRECISION)) 0.08f else 0f))
            .coerceAtMost(0.95f)

        val proj = ProjectileState(
            id = world.nextId,
            ownerId = "kael",
            x = kael.x + kael.facing * 16f,
            y = kael.y - 28f,
            vx = kael.facing * element.projectileSpeed,
            vy = 0f,
            damage = spellDmg,
            staggerPower = element.staggerPower,
            lifetime = 1.85f,
            kind = ProjectileKind.ELEMENTAL_SPELL,
            halfW = 7f,
            halfH = 6f,
            isPlayerOwned = true,
            element = element,
            critChance = spellCrit
        )
        val texts = buildList {
            addAll(world.floatingTexts)
            add(
                FloatingCombatText(
                    id = world.nextId + 1L,
                    x = kael.x,
                    y = kael.y - 54f,
                    text = element.spellName.uppercase(),
                    isParry = true
                )
            )
            if (healedHp > kael.hp) {
                add(
                    FloatingCombatText(
                        id = world.nextId + 2L,
                        x = kael.x + 12f,
                        y = kael.y - 44f,
                        text = "+${(healedHp - kael.hp).roundToInt()} HP",
                        isHeal = true
                    )
                )
            }
        }

        return world.copy(
            kael = kael.copy(
                mana = (kael.mana - cost).coerceAtLeast(0f),
                hp = healedHp,
                state = KaelState.CAST_SPELL,
                stateTimer = 0f
            ),
            projectiles = world.projectiles + proj,
            floatingTexts = texts,
            nextId = world.nextId + 3L
        )
    }

    fun fastTravelToObelisk(world: CombatWorldState, obeliskId: String): CombatWorldState {
        if (!world.discoveredObelisks.contains(obeliskId)) return world
        val dest = WorldRegionRegistry.findObelisk(obeliskId) ?: return world
        return travelToRegion(
            world = world,
            targetRegion = dest.regionId,
            spawnX = dest.x,
            checkpointId = dest.id,
            restoreResources = true
        )
    }

    fun travelToRegion(
        world: CombatWorldState,
        targetRegion: RegionId,
        spawnX: Float,
        checkpointId: String? = null,
        restoreResources: Boolean = false
    ): CombatWorldState {
        val mergedBroken = world.brokenWallIds + world.walls.filter { it.isBroken }.map { it.id }
        val mergedDefeated = world.defeatedUniqueIds +
            world.enemies.filter { !it.isAlive && it.def.archetype == EnemyArchetype.ELITE }.map { it.id } +
            (if (!world.boss.isAlive) setOf(world.boss.id) else emptySet())

        val targetLevel = WorldRegionRegistry.createLevel(targetRegion)
        val clampedX = spawnX.coerceIn(48f, targetLevel.worldWidth - 48f)
        val restoredWalls = targetLevel.breakableWalls.map { wall ->
            if (mergedBroken.contains(wall.id)) wall.copy(hp = 0f, isBroken = true) else wall
        }
        val restoredEnemies = EldoriaEnemyFactory.createEnemiesForRegion(targetRegion).map { enemy ->
            val isDead = mergedDefeated.contains(enemy.id) ||
                (enemy.id == "elite_warden" && world.mainQuest.wardenDefeated)
            if (isDead) enemy.copy(hp = 0f, aiState = EnemyAiState.DEATH) else enemy
        }
        val regionalBoss = RegionalBossFactory.createBossForRegion(targetRegion)
        val restoredBoss = if (RegionalBossFactory.hasBoss(targetRegion) && mergedDefeated.contains(regionalBoss.id)) {
            regionalBoss.copy(hp = 0f, aiState = BossAiState.DEFEATED, encounterActive = false)
        } else {
            regionalBoss
        }

        val obelisk = checkpointId?.let { WorldRegionRegistry.findObelisk(it) }
        val nextDiscovered = if (obelisk != null) {
            world.discoveredObelisks + obelisk.id
        } else {
            world.discoveredObelisks
        }

        val updatedKael = world.kael.copy(
            x = clampedX,
            y = obelisk?.y ?: PixelViewportConfig.GROUND_Y,
            vx = 0f,
            vy = 0f,
            onGround = true,
            state = KaelState.IDLE,
            stateTimer = 0f,
            hp = if (restoreResources) world.kael.maxHp else world.kael.hp.coerceAtLeast(1f),
            stamina = if (restoreResources) world.kael.maxStamina else world.kael.stamina,
            mana = if (restoreResources) world.kael.maxMana else world.kael.mana,
            activeCheckpointId = obelisk?.id ?: world.kael.activeCheckpointId,
            checkpointX = obelisk?.x ?: world.kael.checkpointX,
            checkpointY = obelisk?.y ?: world.kael.checkpointY,
            nearbyInteractable = null
        )

        return world.copy(
            currentRegion = targetRegion,
            discoveredObelisks = nextDiscovered,
            brokenWallIds = mergedBroken,
            defeatedUniqueIds = mergedDefeated,
            kael = updatedKael,
            enemies = restoredEnemies,
            boss = restoredBoss,
            walls = restoredWalls,
            projectiles = emptyList(),
            slashVfxs = emptyList(),
            floatingTexts = listOf(
                FloatingCombatText(
                    id = world.nextId,
                    x = clampedX,
                    y = PixelViewportConfig.GROUND_Y - 56f,
                    text = targetRegion.displayName.uppercase(),
                    isParry = true
                )
            ),
            nextId = world.nextId + 1L
        )
    }

    fun applyDialogueAction(world: CombatWorldState, actionTag: String): CombatWorldState {
        return when (actionTag) {
            "ACCEPT_QUEST" -> {
                if (world.mainQuest.status != QuestStatus.NOT_STARTED) return world
                val inv = addItem(world.inventory, EldoriaRpgCatalog.vitalityPotion, 1)
                val alreadyWardenDead = world.enemies.firstOrNull { it.id == "elite_warden" }?.isAlive == false
                val alreadyChestOpened = world.openedChests.contains("chest_shrine")
                val nextStatus = if (alreadyWardenDead && alreadyChestOpened) QuestStatus.READY_TO_TURN_IN else QuestStatus.IN_PROGRESS
                world.copy(
                    inventory = inv,
                    mainQuest = world.mainQuest.copy(
                        status = nextStatus,
                        wardenDefeated = alreadyWardenDead,
                        shrineChestOpened = alreadyChestOpened
                    )
                )
            }
            "COMPLETE_QUEST" -> {
                if (world.mainQuest.status != QuestStatus.READY_TO_TURN_IN) return world
                val inv = addItem(world.inventory, EldoriaRpgCatalog.forestCrystalShard, 1)
                val afterXp = grantXp(
                    world.copy(
                        inventory = inv,
                        gold = world.gold + world.mainQuest.rewardGold,
                        mainQuest = world.mainQuest.copy(status = QuestStatus.COMPLETED)
                    ),
                    world.mainQuest.rewardXp
                )
                afterXp.copy(
                    floatingTexts = afterXp.floatingTexts + FloatingCombatText(
                        id = afterXp.nextId,
                        x = afterXp.kael.x,
                        y = afterXp.kael.y - 58f,
                        text = "¡CRISTAL DE ELDORIA!",
                        isParry = true
                    ),
                    nextId = afterXp.nextId + 1L
                )
            }
            else -> world
        }
    }

    fun step(
        world: CombatWorldState,
        input: PlayerInputFrame,
        level: EldoriaLevel,
        deltaSec: Float
    ): Pair<CombatWorldState, CombatTickSignals> {
        val dt = deltaSec.coerceIn(0.001f, 0.04f)
        var nextId = world.nextId
        var shakeAmp = 0f
        var shakeDur = 0f
        var progressDirty = false
        var showEndingEpilogue = false
        val soundEvents = mutableListOf<GameSoundEffect>()

        val updatedTexts = if (world.floatingTexts.isEmpty()) {
            emptyList()
        } else {
            world.floatingTexts.mapNotNull { txt ->
                val rem = txt.timer - dt
                if (rem > 0f) txt.copy(y = txt.y - 22f * dt, timer = rem) else null
            }
        }
        val updatedVfx = if (world.slashVfxs.isEmpty()) {
            emptyList()
        } else {
            world.slashVfxs.mapNotNull { vfx ->
                val nextT = vfx.timer + dt
                if (nextT < vfx.duration) vfx.copy(timer = nextT) else null
            }
        }

        if (world.hitstopTimer > 0f) {
            return world.copy(
                hitstopTimer = (world.hitstopTimer - dt).coerceAtLeast(0f),
                floatingTexts = updatedTexts,
                slashVfxs = updatedVfx
            ) to CombatTickSignals()
        }

        if (input.healJustPressed) {
            val healed = useHealingPotion(world)
            if (healed !== world) {
                val healText = healed.floatingTexts.lastOrNull()
                val nextTexts = if (healText != null) updatedTexts + healText else updatedTexts
                return healed.copy(floatingTexts = nextTexts, slashVfxs = updatedVfx) to CombatTickSignals(
                    soundEvents = listOf(GameSoundEffect.HEAL_CHIME)
                )
            }
        }

        var preStepWorld = world
        if (input.castSpellJustPressed) {
            val cast = castEquippedSpell(world)
            if (cast !== world) {
                preStepWorld = cast
                nextId = cast.nextId
                shakeAmp = 1.8f; shakeDur = 0.12f
                soundEvents += GameSoundEffect.SPELL_CAST
            }
        }

        val (steppedKael, kaelEvents) = kaelController.step(preStepWorld.kael, input, level, dt, preStepWorld.walls)
        var kael = steppedKael
        if (RegionalBossFactory.hasBoss(preStepWorld.currentRegion) &&
            preStepWorld.boss.encounterActive &&
            preStepWorld.boss.isAlive &&
            kael.state != KaelState.DEAD
        ) {
            val minGateX = preStepWorld.boss.arenaGateX + KaelController.HALF_WIDTH + 2f
            if (kael.x < minGateX) {
                kael = kael.copy(x = minGateX, vx = kael.vx.coerceAtLeast(0f))
            }
        }
        if (kaelEvents.tookDamage) {
            shakeAmp = 4.5f; shakeDur = 0.25f
        } else if (kaelEvents.landedHard) {
            shakeAmp = 2.0f; shakeDur = 0.12f
        }

        val newVfxs = updatedVfx.toMutableList()
        if (kaelEvents.startedAttack != null) {
            val dur = when (kaelEvents.startedAttack) {
                AttackKind.HEAVY, AttackKind.SPECIAL_ARCANE -> 0.24f
                else -> 0.18f
            }
            soundEvents += when (kaelEvents.startedAttack) {
                AttackKind.HEAVY, AttackKind.SPECIAL_ARCANE -> GameSoundEffect.SLASH_HEAVY
                else -> GameSoundEffect.SLASH_LIGHT
            }
            newVfxs += SlashVfx(
                x = kael.x + kael.facing * 18f,
                y = kael.y - 24f,
                facing = kael.facing,
                kind = kaelEvents.startedAttack,
                timer = 0f,
                duration = dur
            )
            if (swingHitRegistry.size > 12) swingHitRegistry.clear()
        }

        val newTexts = updatedTexts.toMutableList()
        var hitstop = 0f
        var defeatedCount = preStepWorld.defeatedCount
        var workingWorld = preStepWorld

        // Handle Interactables (NPC Lyra, Chests, Checkpoints, Altars, Region Portals)
        var openLyraDialogue = false
        var customBannerTitle: String? = null
        var customBannerMessage: String? = null

        kaelEvents.interactedWith?.let { obj ->
            when (obj.type) {
                InteractableType.NPC_LYRA -> openLyraDialogue = true
                InteractableType.TREASURE_CHEST -> {
                    if (workingWorld.openedChests.contains(obj.id)) {
                        customBannerTitle = obj.title
                        customBannerMessage = "Este cofre ya fue saqueado."
                    } else {
                        val updatedChests = workingWorld.openedChests + obj.id
                        var inv = workingWorld.inventory
                        var goldGain = 0
                        var spGain = 0
                        var quest = workingWorld.mainQuest
                        when (obj.id) {
                            "chest_shrine" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.eldoriaRunicSword, 1)
                                goldGain = 45
                                if (quest.status == QuestStatus.IN_PROGRESS) {
                                    val nextStatus = if (quest.wardenDefeated) QuestStatus.READY_TO_TURN_IN else QuestStatus.IN_PROGRESS
                                    quest = quest.copy(shrineChestOpened = true, status = nextStatus)
                                } else {
                                    quest = quest.copy(shrineChestOpened = true)
                                }
                            }
                            "chest_secret" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.barkGuardShield, 1)
                                inv = addItem(inv, EldoriaRpgCatalog.vitalityPotion, 1)
                                goldGain = 30
                            }
                            "chest_mines_prism" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.prismCrystalSword, 1)
                                goldGain = 70
                            }
                            "chest_mines_bastion" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.quartzBastionShield, 1)
                                inv = addItem(inv, EldoriaRpgCatalog.crystalMinesShard, 1)
                                inv = addItem(inv, EldoriaRpgCatalog.vitalityPotion, 1)
                                goldGain = 55
                                spGain = 1
                            }
                            "chest_swamp_relic" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.soulReaperBlade, 1)
                                inv = addItem(inv, EldoriaRpgCatalog.vitalityPotion, 1)
                                goldGain = 95
                            }
                            "chest_mountains_frost" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.frostGuardShield, 1)
                                inv = addItem(inv, EldoriaRpgCatalog.vitalityPotion, 1)
                                goldGain = 110
                            }
                            "chest_ashen_ember" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.vitalityPotion, 1)
                                goldGain = 145
                            }
                            "chest_castle_umbra" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.shadowAegisShield, 1)
                                inv = addItem(inv, EldoriaRpgCatalog.vitalityPotion, 1)
                                goldGain = 180
                            }
                            "chest_lost_crown" -> {
                                inv = addItem(inv, EldoriaRpgCatalog.vitalityPotion, 2)
                                goldGain = 250
                            }
                        }
                        workingWorld = workingWorld.copy(
                            openedChests = updatedChests,
                            inventory = inv,
                            gold = workingWorld.gold + goldGain,
                            skillPoints = workingWorld.skillPoints + spGain,
                            mainQuest = quest
                        )
                        customBannerTitle = obj.title
                        customBannerMessage = obj.message
                        progressDirty = true
                        soundEvents += GameSoundEffect.CHEST_LOOT
                        newTexts += FloatingCombatText(nextId++, obj.x, obj.y - 36f, "+$goldGain ORO", isCrit = true)
                    }
                }
                InteractableType.CHECKPOINT_OBELISK -> {
                    workingWorld = workingWorld.copy(
                        discoveredObelisks = workingWorld.discoveredObelisks + obj.id
                    )
                    customBannerTitle = obj.title
                    customBannerMessage = "${obj.message} Disponible en Viaje Rápido."
                    progressDirty = true
                    soundEvents += GameSoundEffect.HEAL_CHIME
                }
                InteractableType.LORE_TABLET -> {
                    customBannerTitle = obj.title
                    customBannerMessage = obj.message
                }
                InteractableType.CRYSTAL_ALTAR -> {
                    if (obj.id == "altar_swamp_crystal") {
                        val alreadyHasSwamp = workingWorld.inventory.any { it.item.id == EldoriaRpgCatalog.swampSoulShard.id }
                        if (alreadyHasSwamp) {
                            customBannerTitle = "Altar del Tercer Cristal"
                            customBannerMessage = "La ciénaga ha quedado purificada por tu luz."
                            soundEvents += GameSoundEffect.HEAL_CHIME
                        } else {
                            val prevLevel = workingWorld.playerLevel
                            val inv = addItem(workingWorld.inventory, EldoriaRpgCatalog.swampSoulShard, 1)
                            workingWorld = grantXp(
                                workingWorld.copy(
                                    inventory = inv,
                                    gold = workingWorld.gold + 120,
                                    skillPoints = workingWorld.skillPoints + 1
                                ),
                                200
                            )
                            kael = kael.copy(
                                hp = workingWorld.kael.maxHp,
                                mana = kael.maxMana,
                                maxHp = workingWorld.kael.maxHp,
                                maxStamina = workingWorld.kael.maxStamina
                            )
                            customBannerTitle = obj.title
                            customBannerMessage = obj.message
                            progressDirty = true
                            soundEvents += if (workingWorld.playerLevel > prevLevel) GameSoundEffect.LEVEL_UP else GameSoundEffect.HEAL_CHIME
                        }
                    } else if (RegionalBossFactory.hasBoss(workingWorld.currentRegion) && workingWorld.boss.isAlive) {
                        customBannerTitle = "Altar Sellado"
                        customBannerMessage = "Derrota a ${workingWorld.boss.shortName} para purificar este cristal."
                        soundEvents += GameSoundEffect.BLOCK_SHIELD
                    } else {
                        kael = kael.copy(hp = kael.maxHp, stamina = kael.maxStamina, mana = kael.maxMana)
                        customBannerTitle = obj.title
                        customBannerMessage = obj.message
                        progressDirty = true
                        soundEvents += GameSoundEffect.HEAL_CHIME
                        if (obj.id == "altar_lost_crystal") {
                            showEndingEpilogue = true
                            soundEvents += GameSoundEffect.BOSS_VICTORY
                        }
                    }
                }
                InteractableType.REGION_PORTAL -> {
                    val destRegion = obj.targetRegionId
                    if (destRegion != null) {
                        val transitioned = travelToRegion(
                            world = workingWorld.copy(kael = kael),
                            targetRegion = destRegion,
                            spawnX = obj.targetSpawnX,
                            checkpointId = obj.targetCheckpointId,
                            restoreResources = false
                        )
                        return transitioned to CombatTickSignals(
                            customBannerTitle = destRegion.displayName.uppercase(),
                            customBannerMessage = obj.message,
                            progressDirty = true,
                            traveledToRegion = destRegion,
                            soundEvents = listOf(GameSoundEffect.PORTAL_WARP)
                        )
                    }
                }
            }
        }

        // Step Enemies & Boss
        val spawnedProjectiles = mutableListOf<ProjectileState>()
        val steppedEnemies = workingWorld.enemies.map { enemy ->
            val res = enemyAiSystem.stepEnemy(
                enemy = enemy,
                kaelX = kael.x,
                kaelY = kael.y,
                kaelIsAttacking = kael.isAttacking,
                kaelAlive = kael.state != KaelState.DEAD,
                level = level,
                nextProjectileId = nextId,
                dt = dt
            )
            if (res.spawnedProjectile != null) {
                nextId++
                spawnedProjectiles += res.spawnedProjectile
            }
            res.enemy
        }.toMutableList()

        var steppedBoss = workingWorld.boss
        if (RegionalBossFactory.hasBoss(workingWorld.currentRegion)) {
            val bossStep = bossAiSystem.stepBoss(
                boss = workingWorld.boss,
                kaelX = kael.x,
                kaelAlive = kael.state != KaelState.DEAD,
                nextProjectileId = nextId,
                dt = dt
            )
            steppedBoss = bossStep.boss
            if (bossStep.spawnedProjectiles.isNotEmpty()) {
                spawnedProjectiles += bossStep.spawnedProjectiles
                nextId += bossStep.spawnedProjectiles.size
            }
            if (bossStep.shakeAmplitude > 0f) {
                shakeAmp = maxOf(shakeAmp, bossStep.shakeAmplitude)
                shakeDur = maxOf(shakeDur, bossStep.shakeDuration)
            }
            if (bossStep.phaseAnnouncement != null) {
                customBannerTitle = steppedBoss.displayName.uppercase()
                customBannerMessage = bossStep.phaseAnnouncement
                soundEvents += GameSoundEffect.BOSS_ROAR
            }
        }

        // Resolve Kael Active Hitbox vs Breakable Walls & Enemies
        val updatedWalls = workingWorld.walls.toMutableList()
        val activeKaelHit = kael.activeAttackHitbox()
        if (activeKaelHit != null) {
            val (attackRect, rawPayload) = activeKaelHit
            val weapon = workingWorld.equippedWeapon
            val parryMasteryBonus = if (workingWorld.unlockedSkills.contains(SkillNodeId.PARRY_MASTERY) &&
                (rawPayload.kind == AttackKind.COUNTER || rawPayload.kind == AttackKind.HEAVY)
            ) 1.20f else 1f
            val basePayload = rawPayload.copy(
                damage = (rawPayload.damage + workingWorld.effectiveWeaponAttackBonus(weapon)) * parryMasteryBonus,
                critChance = (rawPayload.critChance + workingWorld.effectiveCritBonus(weapon)).coerceAtMost(0.95f)
            )
            val alreadyHit = swingHitRegistry.getOrPut(kael.attackSwingId) { mutableSetOf() }

            // Breakable walls check
            for (wi in updatedWalls.indices) {
                val wall = updatedWalls[wi]
                if (wall.isBroken || alreadyHit.contains(wall.id)) continue
                if (!attackRect.overlaps(wall.bounds())) continue
                alreadyHit.add(wall.id)
                soundEvents += GameSoundEffect.HIT_ENEMY
                val remHp = (wall.hp - basePayload.damage).coerceAtLeast(0f)
                val broken = remHp <= 0f
                updatedWalls[wi] = wall.copy(hp = remHp, isBroken = broken)
                if (broken) {
                    workingWorld = workingWorld.copy(brokenWallIds = workingWorld.brokenWallIds + wall.id)
                    progressDirty = true
                }
                shakeAmp = maxOf(shakeAmp, if (broken) 4.5f else 2.0f)
                shakeDur = maxOf(shakeDur, 0.18f)
                newTexts += FloatingCombatText(
                    id = nextId++,
                    x = wall.x + wall.width * 0.5f,
                    y = wall.y + 12f,
                    text = if (broken) "¡PASADIZO!" else "GRIETA",
                    isParry = broken
                )
            }

            // Enemies check
            for (i in steppedEnemies.indices) {
                val enemy = steppedEnemies[i]
                if (!enemy.isAlive || alreadyHit.contains(enemy.id)) continue
                if (!attackRect.overlaps(enemy.hurtbox())) continue

                alreadyHit.add(enemy.id)
                val isCrit = random.nextFloat() < basePayload.critChance
                val finalDamage = if (isCrit) (basePayload.damage * 1.55f).roundToInt().toFloat() else basePayload.damage
                val payload = basePayload.copy(damage = finalDamage)

                val (updatedEnemy, bypassedBlock) = enemyAiSystem.applyHitToEnemy(enemy, payload, kael.x)
                steppedEnemies[i] = updatedEnemy

                if (bypassedBlock) {
                    soundEvents += GameSoundEffect.HIT_ENEMY
                    kael = kael.copy(
                        specialEnergy = (kael.specialEnergy + 14f).coerceAtMost(kael.maxSpecialEnergy),
                        mana = (kael.mana + 5f).coerceAtMost(kael.maxMana)
                    )
                    newTexts += FloatingCombatText(
                        id = nextId++,
                        x = updatedEnemy.x,
                        y = updatedEnemy.y - updatedEnemy.def.height - 6f,
                        text = if (isCrit) "${finalDamage.roundToInt()}!" else "${finalDamage.roundToInt()}",
                        isCrit = isCrit
                    )
                    hitstop = if (basePayload.kind == AttackKind.HEAVY || basePayload.kind == AttackKind.SPECIAL_ARCANE) 0.055f else 0.032f
                    shakeAmp = maxOf(shakeAmp, if (isCrit || basePayload.kind == AttackKind.HEAVY) 4.2f else 2.2f)
                    shakeDur = maxOf(shakeDur, 0.16f)

                    if (basePayload.kind == AttackKind.DOWNWARD) {
                        kael = kael.copy(vy = KaelController.POGO_BOUNCE_VELOCITY, onGround = false)
                    }
                    if (!updatedEnemy.isAlive) {
                        defeatedCount++
                        val goldDrop = if (updatedEnemy.def.archetype == EnemyArchetype.ELITE) 35 else 10
                        val nextUnique = if (updatedEnemy.def.archetype == EnemyArchetype.ELITE) {
                            workingWorld.defeatedUniqueIds + updatedEnemy.id
                        } else workingWorld.defeatedUniqueIds
                        val prevLevel = workingWorld.playerLevel
                        workingWorld = grantXp(
                            workingWorld.copy(gold = workingWorld.gold + goldDrop, defeatedUniqueIds = nextUnique),
                            updatedEnemy.def.xpReward
                        )
                        if (workingWorld.playerLevel > prevLevel) {
                            soundEvents += GameSoundEffect.LEVEL_UP
                        }
                        kael = kael.copy(maxHp = workingWorld.kael.maxHp, maxStamina = workingWorld.kael.maxStamina)
                        progressDirty = true
                        if (updatedEnemy.id == "elite_warden") {
                            val q = workingWorld.mainQuest
                            val nextStatus = if (q.status == QuestStatus.IN_PROGRESS && q.shrineChestOpened) {
                                QuestStatus.READY_TO_TURN_IN
                            } else q.status
                            workingWorld = workingWorld.copy(mainQuest = q.copy(wardenDefeated = true, status = nextStatus))
                        }
                        newTexts += FloatingCombatText(
                            id = nextId++,
                            x = updatedEnemy.x,
                            y = updatedEnemy.y - updatedEnemy.def.height - 16f,
                            text = "+${updatedEnemy.def.xpReward} XP",
                            isHeal = true
                        )
                    }
                } else {
                    soundEvents += GameSoundEffect.BLOCK_SHIELD
                    newTexts += FloatingCombatText(nextId++, updatedEnemy.x, updatedEnemy.y - updatedEnemy.def.height - 6f, "BLOQ")
                }
            }

            // Boss check
            if (RegionalBossFactory.hasBoss(workingWorld.currentRegion) &&
                steppedBoss.isAlive &&
                !alreadyHit.contains(steppedBoss.id) &&
                attackRect.overlaps(steppedBoss.hurtbox())
            ) {
                alreadyHit.add(steppedBoss.id)
                soundEvents += GameSoundEffect.HIT_ENEMY
                val isCrit = random.nextFloat() < basePayload.critChance || steppedBoss.aiState == BossAiState.STAGGER
                val rawDmg = if (isCrit) (basePayload.damage * 1.45f).roundToInt().toFloat() else basePayload.damage
                val payload = basePayload.copy(damage = rawDmg)
                val (updatedBoss, dealtDmg, staggered) = bossAiSystem.applyHitToBoss(steppedBoss, payload)
                steppedBoss = updatedBoss

                kael = kael.copy(specialEnergy = (kael.specialEnergy + 12f).coerceAtMost(kael.maxSpecialEnergy))
                newTexts += FloatingCombatText(
                    id = nextId++,
                    x = steppedBoss.x,
                    y = steppedBoss.y - steppedBoss.height - 8f,
                    text = if (isCrit) "${dealtDmg.roundToInt()}!" else "${dealtDmg.roundToInt()}",
                    isCrit = isCrit
                )
                hitstop = if (basePayload.kind == AttackKind.HEAVY || basePayload.kind == AttackKind.SPECIAL_ARCANE) 0.055f else 0.028f
                shakeAmp = maxOf(shakeAmp, if (staggered || isCrit) 4.4f else 2.0f)
                shakeDur = maxOf(shakeDur, 0.16f)

                if (staggered) {
                    newTexts += FloatingCombatText(nextId++, steppedBoss.x, steppedBoss.y - steppedBoss.height - 20f, "¡ATURDIDO!", isParry = true)
                }
                if (basePayload.kind == AttackKind.DOWNWARD) {
                    kael = kael.copy(vy = KaelController.POGO_BOUNCE_VELOCITY, onGround = false)
                }
                if (!steppedBoss.isAlive) {
                    defeatedCount++
                    val (rewardedWorld, rewardMsg) = awardBossVictory(workingWorld, steppedBoss)
                    workingWorld = rewardedWorld
                    kael = kael.copy(maxHp = workingWorld.kael.maxHp, maxStamina = workingWorld.kael.maxStamina)
                    progressDirty = true
                    shakeAmp = 6.5f
                    shakeDur = 0.45f
                    customBannerTitle = "¡JEFE DERROTADO!"
                    customBannerMessage = rewardMsg
                    soundEvents += GameSoundEffect.BOSS_VICTORY
                    newTexts += FloatingCombatText(nextId++, steppedBoss.x, steppedBoss.y - 84f, "¡VICTORIA!", isParry = true)
                }
            }
        }

        // Enemy & Boss Melee Hitboxes vs Kael
        val shieldDef = workingWorld.effectiveShieldDefenseBonus()
        val kaelHurtbox = kael.hurtbox()
        for (i in steppedEnemies.indices) {
            val enemy = steppedEnemies[i]
            val meleeBox = enemy.activeMeleeHitbox() ?: continue
            if (!meleeBox.overlaps(kaelHurtbox)) continue

            steppedEnemies[i] = enemy.copy(hasDealtAttackHit = true)
            when (val outcome = kaelController.resolveIncomingHit(kael, enemy.def.attackDamage, 28f, enemy.x, shieldDef)) {
                is IncomingHitOutcome.Parried -> {
                    kael = outcome.updatedKael
                    steppedEnemies[i] = enemy.copy(
                        aiState = EnemyAiState.STAGGER,
                        stateTimer = 0f,
                        poise = 0f,
                        vx = -enemy.facing * 95f,
                        hasDealtAttackHit = true
                    )
                    newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 54f, "PARRY!", isParry = true)
                    hitstop = 0.065f; shakeAmp = 4.5f; shakeDur = 0.20f
                    soundEvents += GameSoundEffect.PARRY_CLANG
                }
                is IncomingHitOutcome.Blocked -> {
                    kael = outcome.updatedKael
                    newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 48f, "ESCUDO")
                    shakeAmp = maxOf(shakeAmp, 2.0f); shakeDur = maxOf(shakeDur, 0.12f)
                    soundEvents += GameSoundEffect.BLOCK_SHIELD
                }
                is IncomingHitOutcome.Damaged -> {
                    kael = outcome.updatedKael
                    newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 48f, "-${enemy.def.attackDamage.roundToInt()}", isCrit = true)
                    shakeAmp = 4.8f; shakeDur = 0.24f
                    soundEvents += GameSoundEffect.PLAYER_HURT
                }
                IncomingHitOutcome.Ignored -> Unit
            }
        }

        val bossMeleeBox = if (RegionalBossFactory.hasBoss(workingWorld.currentRegion)) steppedBoss.activeMeleeHitbox() else null
        if (bossMeleeBox != null && bossMeleeBox.overlaps(kael.hurtbox())) {
            val bossDmg = if (steppedBoss.phase == BossPhase.PHASE_3) steppedBoss.baseDamage + 6f else steppedBoss.baseDamage
            steppedBoss = steppedBoss.copy(hasDealtHit = true)
            when (val outcome = kaelController.resolveIncomingHit(kael, bossDmg, 42f, steppedBoss.x, shieldDef)) {
                is IncomingHitOutcome.Parried -> {
                    kael = outcome.updatedKael
                    val remPoise = (steppedBoss.poise - 75f).coerceAtLeast(0f)
                    val staggered = remPoise <= 0f
                    steppedBoss = steppedBoss.copy(
                        poise = remPoise,
                        aiState = if (staggered) BossAiState.STAGGER else steppedBoss.aiState,
                        stateTimer = if (staggered) 0f else steppedBoss.stateTimer,
                        vx = 0f
                    )
                    newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 54f, "PARRY!", isParry = true)
                    hitstop = 0.075f; shakeAmp = 5.0f; shakeDur = 0.24f
                    soundEvents += GameSoundEffect.PARRY_CLANG
                }
                is IncomingHitOutcome.Blocked -> {
                    kael = outcome.updatedKael
                    newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 48f, "ESCUDO")
                    shakeAmp = maxOf(shakeAmp, 2.8f); shakeDur = maxOf(shakeDur, 0.16f)
                    soundEvents += GameSoundEffect.BLOCK_SHIELD
                }
                is IncomingHitOutcome.Damaged -> {
                    kael = outcome.updatedKael
                    newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 48f, "-${bossDmg.roundToInt()}", isCrit = true)
                    shakeAmp = 5.8f; shakeDur = 0.28f
                    soundEvents += GameSoundEffect.PLAYER_HURT
                }
                IncomingHitOutcome.Ignored -> Unit
            }
        }

        // Projectiles: Player elemental spells vs Enemies/Boss/Walls & Enemy projectiles vs Kael
        val activeProjectiles = if (workingWorld.projectiles.isEmpty() && spawnedProjectiles.isEmpty()) {
            emptyList()
        } else {
            (workingWorld.projectiles + spawnedProjectiles).mapNotNull { proj ->
            val moved = proj.copy(x = proj.x + proj.vx * dt, y = proj.y + proj.vy * dt, lifetime = proj.lifetime - dt)
            if (moved.lifetime <= 0f || moved.x < 0f || moved.x > level.worldWidth) return@mapNotNull null

            if (moved.isPlayerOwned) {
                val box = moved.hitbox()
                // Hit breakable wall
                for (wi in updatedWalls.indices) {
                    val wall = updatedWalls[wi]
                    if (!wall.isBroken && box.overlaps(wall.bounds())) {
                        val remHp = (wall.hp - moved.damage).coerceAtLeast(0f)
                        val broken = remHp <= 0f
                        updatedWalls[wi] = wall.copy(hp = remHp, isBroken = broken)
                        if (broken) {
                            workingWorld = workingWorld.copy(brokenWallIds = workingWorld.brokenWallIds + wall.id)
                            progressDirty = true
                        }
                        newTexts += FloatingCombatText(nextId++, wall.x + wall.width * 0.5f, wall.y + 12f, if (broken) "¡PASADIZO!" else "GRIETA", isParry = broken)
                        soundEvents += GameSoundEffect.HIT_ENEMY
                        return@mapNotNull null
                    }
                }
                // Hit enemies
                for (i in steppedEnemies.indices) {
                    val enemy = steppedEnemies[i]
                    if (!enemy.isAlive || !box.overlaps(enemy.hurtbox())) continue
                    val isCrit = random.nextFloat() < moved.critChance
                    val dmg = if (isCrit) (moved.damage * 1.5f).roundToInt().toFloat() else moved.damage
                    val spellPayload = AttackPayload("kael_spell", AttackKind.SPECIAL_ARCANE, dmg, moved.staggerPower, 90f, 0f, moved.critChance, isHeavyOrUnblockable = true)
                    val (updatedEnemy, _) = enemyAiSystem.applyHitToEnemy(enemy, spellPayload, kael.x)
                    steppedEnemies[i] = updatedEnemy
                    kael = kael.copy(specialEnergy = (kael.specialEnergy + 10f).coerceAtMost(kael.maxSpecialEnergy))
                    newTexts += FloatingCombatText(nextId++, updatedEnemy.x, updatedEnemy.y - updatedEnemy.def.height - 6f, "${dmg.roundToInt()}", isCrit = isCrit, isParry = !isCrit)
                    soundEvents += GameSoundEffect.HIT_ENEMY
                    if (!updatedEnemy.isAlive) {
                        defeatedCount++
                        val goldDrop = if (updatedEnemy.def.archetype == EnemyArchetype.ELITE) 35 else 10
                        val nextUnique = if (updatedEnemy.def.archetype == EnemyArchetype.ELITE) {
                            workingWorld.defeatedUniqueIds + updatedEnemy.id
                        } else workingWorld.defeatedUniqueIds
                        val prevLevel = workingWorld.playerLevel
                        workingWorld = grantXp(
                            workingWorld.copy(gold = workingWorld.gold + goldDrop, defeatedUniqueIds = nextUnique),
                            updatedEnemy.def.xpReward
                        )
                        if (workingWorld.playerLevel > prevLevel) {
                            soundEvents += GameSoundEffect.LEVEL_UP
                        }
                        kael = kael.copy(maxHp = workingWorld.kael.maxHp, maxStamina = workingWorld.kael.maxStamina)
                        progressDirty = true
                        if (updatedEnemy.id == "elite_warden") {
                            val q = workingWorld.mainQuest
                            val nextStatus = if (q.status == QuestStatus.IN_PROGRESS && q.shrineChestOpened) QuestStatus.READY_TO_TURN_IN else q.status
                            workingWorld = workingWorld.copy(mainQuest = q.copy(wardenDefeated = true, status = nextStatus))
                        }
                    }
                    return@mapNotNull null
                }
                // Hit Boss
                if (RegionalBossFactory.hasBoss(workingWorld.currentRegion) && steppedBoss.isAlive && box.overlaps(steppedBoss.hurtbox())) {
                    val isCrit = random.nextFloat() < moved.critChance || steppedBoss.aiState == BossAiState.STAGGER
                    val dmg = if (isCrit) (moved.damage * 1.45f).roundToInt().toFloat() else moved.damage
                    val spellPayload = AttackPayload("kael_spell", AttackKind.SPECIAL_ARCANE, dmg, moved.staggerPower, 0f, 0f, moved.critChance, isHeavyOrUnblockable = true)
                    val (updatedBoss, dealtDmg, staggered) = bossAiSystem.applyHitToBoss(steppedBoss, spellPayload)
                    steppedBoss = updatedBoss
                    kael = kael.copy(specialEnergy = (kael.specialEnergy + 10f).coerceAtMost(kael.maxSpecialEnergy))
                    newTexts += FloatingCombatText(nextId++, steppedBoss.x, steppedBoss.y - steppedBoss.height - 8f, "${dealtDmg.roundToInt()}", isCrit = isCrit, isParry = !isCrit)
                    soundEvents += GameSoundEffect.HIT_ENEMY
                    if (staggered) {
                        newTexts += FloatingCombatText(nextId++, steppedBoss.x, steppedBoss.y - steppedBoss.height - 20f, "¡ATURDIDO!", isParry = true)
                    }
                    if (!steppedBoss.isAlive) {
                        defeatedCount++
                        val (rewardedWorld, rewardMsg) = awardBossVictory(workingWorld, steppedBoss)
                        workingWorld = rewardedWorld
                        kael = kael.copy(maxHp = workingWorld.kael.maxHp, maxStamina = workingWorld.kael.maxStamina)
                        progressDirty = true
                        customBannerTitle = "¡JEFE DERROTADO!"
                        customBannerMessage = rewardMsg
                        soundEvents += GameSoundEffect.BOSS_VICTORY
                    }
                    return@mapNotNull null
                }
                return@mapNotNull moved
            }

            if (moved.hitbox().overlaps(kael.hurtbox())) {
                when (val outcome = kaelController.resolveIncomingHit(kael, moved.damage, moved.staggerPower, moved.x, shieldDef)) {
                    is IncomingHitOutcome.Parried -> {
                        kael = outcome.updatedKael
                        newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 54f, "PARRY!", isParry = true)
                        hitstop = 0.05f
                        soundEvents += GameSoundEffect.PARRY_CLANG
                        return@mapNotNull null
                    }
                    is IncomingHitOutcome.Blocked -> {
                        kael = outcome.updatedKael
                        newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 48f, "BLOQ")
                        soundEvents += GameSoundEffect.BLOCK_SHIELD
                        return@mapNotNull null
                    }
                    is IncomingHitOutcome.Damaged -> {
                        kael = outcome.updatedKael
                        newTexts += FloatingCombatText(nextId++, kael.x, kael.y - 48f, "-${moved.damage.roundToInt()}", isCrit = true)
                        shakeAmp = 3.8f; shakeDur = 0.20f
                        soundEvents += GameSoundEffect.PLAYER_HURT
                        return@mapNotNull null
                    }
                    IncomingHitOutcome.Ignored -> return@mapNotNull moved
                }
            }
            moved
        }
        }

        // On Kael respawn, preserve defeated elites & defeated Boss, reset active Boss encounter
        val finalEnemies = if (kaelEvents.respawned) {
            EldoriaEnemyFactory.createEnemiesForRegion(workingWorld.currentRegion).map { e ->
                val isDead = workingWorld.defeatedUniqueIds.contains(e.id) ||
                    (e.id == "elite_warden" && workingWorld.mainQuest.wardenDefeated)
                if (isDead) e.copy(hp = 0f, aiState = EnemyAiState.DEATH) else e
            }
        } else steppedEnemies

        val finalBoss = if (kaelEvents.respawned && RegionalBossFactory.hasBoss(workingWorld.currentRegion) && steppedBoss.isAlive) {
            RegionalBossFactory.createBossForRegion(workingWorld.currentRegion)
        } else steppedBoss

        return workingWorld.copy(
            kael = kael,
            enemies = finalEnemies,
            boss = finalBoss,
            walls = updatedWalls,
            projectiles = if (kaelEvents.respawned) emptyList() else activeProjectiles,
            slashVfxs = newVfxs,
            floatingTexts = newTexts,
            hitstopTimer = hitstop,
            nextId = nextId,
            defeatedCount = defeatedCount
        ) to CombatTickSignals(
            cameraShakeAmplitude = shakeAmp,
            cameraShakeDuration = shakeDur,
            interactedWith = kaelEvents.interactedWith,
            openLyraDialogue = openLyraDialogue,
            customBannerTitle = customBannerTitle,
            customBannerMessage = customBannerMessage,
            respawned = kaelEvents.respawned,
            progressDirty = progressDirty,
            showEndingEpilogue = showEndingEpilogue,
            soundEvents = soundEvents
        )
    }

    private fun awardBossVictory(
        world: CombatWorldState,
        boss: EldoriaBossState
    ): Pair<CombatWorldState, String> {
        var bossLootInv = world.inventory
        val shardItem = EldoriaRpgCatalog.allItems[boss.rewardShardId]
        if (shardItem != null) {
            bossLootInv = addItem(bossLootInv, shardItem, 1)
        }
        val weaponItem = EldoriaRpgCatalog.allItems[boss.rewardWeaponId]
        if (weaponItem != null) {
            bossLootInv = addItem(bossLootInv, weaponItem, 1)
        }
        val granted = grantXp(
            world.copy(
                inventory = bossLootInv,
                gold = world.gold + boss.rewardGold,
                skillPoints = world.skillPoints + 1,
                defeatedUniqueIds = world.defeatedUniqueIds + boss.id
            ),
            boss.rewardXp
        )
        val shardName = shardItem?.name ?: "Cristal"
        val weaponName = weaponItem?.name ?: "Reliquia"
        val msg = "Obtienes $shardName, $weaponName, +1 PH y +${boss.rewardGold} Oro."
        return granted to msg
    }

    private fun grantXp(world: CombatWorldState, amount: Int): CombatWorldState {
        var newXp = world.xpTotal + amount
        var lvl = world.playerLevel
        var sp = world.skillPoints
        var maxHp = world.kael.maxHp
        var maxStam = world.kael.maxStamina
        var leveledUp = false
        while (newXp >= lvl * 100) {
            newXp -= lvl * 100
            lvl++
            sp++
            maxHp += 15f
            maxStam += 10f
            leveledUp = true
        }
        val updatedKael = if (leveledUp) {
            world.kael.copy(maxHp = maxHp, hp = maxHp, maxStamina = maxStam, stamina = maxStam)
        } else world.kael
        val texts = if (leveledUp) {
            world.floatingTexts + FloatingCombatText(world.nextId, world.kael.x, world.kael.y - 62f, "¡NIVEL $lvl! (+1 PH)", isParry = true)
        } else world.floatingTexts
        return world.copy(
            kael = updatedKael,
            playerLevel = lvl,
            xpTotal = newXp,
            skillPoints = sp,
            floatingTexts = texts,
            nextId = if (leveledUp) world.nextId + 1L else world.nextId
        )
    }

    private fun addItem(inventory: List<InventoryEntry>, item: ItemDefinition, qty: Int): List<InventoryEntry> {
        val existing = inventory.indexOfFirst { it.item.id == item.id }
        return if (existing >= 0) {
            inventory.toMutableList().apply {
                this[existing] = this[existing].copy(quantity = this[existing].quantity + qty)
            }
        } else {
            inventory + InventoryEntry(item, qty)
        }
    }

    private fun consumeItem(inventory: List<InventoryEntry>, itemId: String, qty: Int): List<InventoryEntry> {
        return inventory.mapNotNull { entry ->
            if (entry.item.id != itemId) entry
            else {
                val rem = entry.quantity - qty
                if (rem > 0) entry.copy(quantity = rem) else null
            }
        }
    }
}
