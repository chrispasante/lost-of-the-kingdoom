package com.example.engine

import kotlin.math.abs
import kotlin.math.sign

enum class EnemyArchetype {
    MELEE_CREATURE,   // Corrupt Forest Wolf / Stalker
    SKELETON_WARRIOR, // Hollow Sentinel with Shield
    ARCHER,           // Bramble Ranger
    ELITE             // Elder Root Warden
}

enum class EnemyAiState {
    IDLE,
    PATROL,
    DETECT,
    CHASE,
    ATTACK,
    DEFEND,
    STAGGER,
    RETREAT,
    DEATH
}

data class EnemyDefinition(
    val archetype: EnemyArchetype,
    val displayName: String,
    val maxHp: Float,
    val maxPoise: Float,
    val moveSpeed: Float,
    val patrolSpeed: Float,
    val detectRange: Float,
    val attackRange: Float,
    val preferredMinRange: Float,
    val attackWindup: Float,
    val attackActive: Float,
    val attackRecovery: Float,
    val attackDamage: Float,
    val width: Float,
    val height: Float,
    val xpReward: Int
)

data class EnemyInstance(
    val id: String,
    val def: EnemyDefinition,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Int = -1,
    val aiState: EnemyAiState = EnemyAiState.PATROL,
    val stateTimer: Float = 0f,
    val animTimer: Float = 0f,
    val hp: Float = def.maxHp,
    val poise: Float = def.maxPoise,
    val attackCooldown: Float = 0f,
    val hitFlashTimer: Float = 0f,
    val hasDealtAttackHit: Boolean = false,
    val hasFiredProjectile: Boolean = false,
    val patrolOriginX: Float = x,
    val patrolRadius: Float = 68f,
    val patrolDir: Int = -1
) {
    val isAlive: Boolean get() = aiState != EnemyAiState.DEATH

    fun hurtbox(): CombatRect {
        val hw = def.width * 0.5f
        return CombatRect(x - hw, y - def.height, def.width, def.height)
    }

    fun activeMeleeHitbox(): CombatRect? {
        if (aiState != EnemyAiState.ATTACK || def.archetype == EnemyArchetype.ARCHER) return null
        val inActiveWindow = stateTimer >= def.attackWindup && stateTimer < (def.attackWindup + def.attackActive)
        if (!inActiveWindow || hasDealtAttackHit) return null

        val reach = if (def.archetype == EnemyArchetype.ELITE) 34f else 24f
        val hitY = y - def.height * 0.78f
        val hitH = def.height * 0.65f
        val hitX = if (facing > 0) x + 4f else x - 4f - reach
        return CombatRect(hitX, hitY, reach, hitH)
    }
}

object EldoriaEnemyFactory {

    private val wolfDef = EnemyDefinition(
        archetype = EnemyArchetype.MELEE_CREATURE,
        displayName = "Lobo Corrupto",
        maxHp = 65f,
        maxPoise = 35f,
        moveSpeed = 104f,
        patrolSpeed = 42f,
        detectRange = 175f,
        attackRange = 30f,
        preferredMinRange = 0f,
        attackWindup = 0.28f,
        attackActive = 0.14f,
        attackRecovery = 0.36f,
        attackDamage = 14f,
        width = 26f,
        height = 24f,
        xpReward = 25
    )

    private val skeletonDef = EnemyDefinition(
        archetype = EnemyArchetype.SKELETON_WARRIOR,
        displayName = "Centinela Hueco",
        maxHp = 95f,
        maxPoise = 55f,
        moveSpeed = 68f,
        patrolSpeed = 32f,
        detectRange = 165f,
        attackRange = 32f,
        preferredMinRange = 0f,
        attackWindup = 0.40f,
        attackActive = 0.14f,
        attackRecovery = 0.45f,
        attackDamage = 18f,
        width = 20f,
        height = 40f,
        xpReward = 40
    )

    private val archerDef = EnemyDefinition(
        archetype = EnemyArchetype.ARCHER,
        displayName = "Arquero de Zarza",
        maxHp = 60f,
        maxPoise = 30f,
        moveSpeed = 74f,
        patrolSpeed = 28f,
        detectRange = 235f,
        attackRange = 195f,
        preferredMinRange = 76f,
        attackWindup = 0.52f,
        attackActive = 0.10f,
        attackRecovery = 0.55f,
        attackDamage = 13f,
        width = 18f,
        height = 38f,
        xpReward = 35
    )

    private val eliteDef = EnemyDefinition(
        archetype = EnemyArchetype.ELITE,
        displayName = "Guardián de Raíz",
        maxHp = 185f,
        maxPoise = 95f,
        moveSpeed = 58f,
        patrolSpeed = 24f,
        detectRange = 195f,
        attackRange = 42f,
        preferredMinRange = 0f,
        attackWindup = 0.56f,
        attackActive = 0.18f,
        attackRecovery = 0.62f,
        attackDamage = 26f,
        width = 30f,
        height = 54f,
        xpReward = 95
    )

    fun createEldoriaForestEnemies(): List<EnemyInstance> {
        val groundY = PixelViewportConfig.GROUND_Y
        return listOf(
            EnemyInstance(
                id = "wolf_1",
                def = wolfDef,
                x = 420f,
                y = groundY,
                patrolRadius = 72f
            ),
            EnemyInstance(
                id = "skeleton_1",
                def = skeletonDef,
                x = 710f,
                y = groundY,
                patrolRadius = 64f
            ),
            EnemyInstance(
                id = "archer_1",
                def = archerDef,
                x = 1040f,
                y = groundY,
                patrolRadius = 46f
            ),
            EnemyInstance(
                id = "elite_warden",
                def = eliteDef,
                x = 1360f,
                y = groundY,
                patrolRadius = 56f
            )
        )
    }

    fun createEnemiesForRegion(regionId: RegionId): List<EnemyInstance> = when (regionId) {
        RegionId.ELDORIA_FOREST -> createEldoriaForestEnemies()
        RegionId.CRYSTAL_MINES -> createCrystalMinesEnemies()
        RegionId.SWAMP_OF_SOULS -> createSwampOfSoulsEnemies()
        RegionId.FROZEN_MOUNTAINS -> createFrozenMountainsEnemies()
        RegionId.ASHEN_KINGDOM -> createAshenKingdomEnemies()
        RegionId.CASTLE_OF_SHADOWS -> createCastleOfShadowsEnemies()
        RegionId.THE_LOST_KINGDOM -> createLostKingdomEnemies()
    }

    private fun createCrystalMinesEnemies(): List<EnemyInstance> {
        val groundY = PixelViewportConfig.GROUND_Y
        val stalker = wolfDef.copy(displayName = "Acechador de Cuarzo", maxHp = 85f, maxPoise = 42f, attackDamage = 18f, xpReward = 35)
        val golem = skeletonDef.copy(displayName = "Gólem de Cristal", maxHp = 125f, maxPoise = 70f, attackDamage = 22f, xpReward = 55)
        val prismArcher = archerDef.copy(displayName = "Tirador Prismático", maxHp = 78f, attackDamage = 16f, xpReward = 45)
        val geodeElite = eliteDef.copy(displayName = "Coloso de Geoda", maxHp = 235f, maxPoise = 115f, attackDamage = 31f, xpReward = 130)
        return listOf(
            EnemyInstance(id = "mine_stalker_1", def = stalker, x = 420f, y = groundY, patrolRadius = 70f),
            EnemyInstance(id = "mine_sentinel_1", def = golem, x = 980f, y = groundY, patrolRadius = 66f),
            EnemyInstance(id = "mine_archer_1", def = prismArcher, x = 1360f, y = groundY, patrolRadius = 48f),
            EnemyInstance(id = "mine_elite_warden", def = geodeElite, x = 1890f, y = groundY, patrolRadius = 58f)
        )
    }

    private fun createSwampOfSoulsEnemies(): List<EnemyInstance> {
        val groundY = PixelViewportConfig.GROUND_Y
        val ghoul = wolfDef.copy(displayName = "Bestia del Fango", maxHp = 105f, maxPoise = 48f, attackDamage = 21f, xpReward = 45)
        val drownedKnight = skeletonDef.copy(displayName = "Caballero Ahogado", maxHp = 150f, maxPoise = 82f, attackDamage = 25f, xpReward = 68)
        val soulWarlock = archerDef.copy(displayName = "Brujo de Almas", maxHp = 92f, attackDamage = 20f, xpReward = 58)
        val mireReaper = eliteDef.copy(displayName = "Segador del Cieno", maxHp = 275f, maxPoise = 125f, attackDamage = 35f, xpReward = 165)
        return listOf(
            EnemyInstance(id = "swamp_ghoul_1", def = ghoul, x = 410f, y = groundY, patrolRadius = 68f),
            EnemyInstance(id = "swamp_knight_1", def = drownedKnight, x = 940f, y = groundY, patrolRadius = 66f),
            EnemyInstance(id = "swamp_archer_1", def = soulWarlock, x = 1320f, y = groundY, patrolRadius = 48f),
            EnemyInstance(id = "swamp_elite_warden", def = mireReaper, x = 1950f, y = groundY, patrolRadius = 62f)
        )
    }

    private fun createFrozenMountainsEnemies(): List<EnemyInstance> {
        val groundY = PixelViewportConfig.GROUND_Y
        val frostWolf = wolfDef.copy(displayName = "Lobo Glacial", maxHp = 120f, maxPoise = 52f, attackDamage = 24f, xpReward = 55)
        val iceGuard = skeletonDef.copy(displayName = "Valkiria de Escarcha", maxHp = 175f, maxPoise = 90f, attackDamage = 28f, xpReward = 80)
        val frostArcher = archerDef.copy(displayName = "Cazador Boreal", maxHp = 105f, attackDamage = 23f, xpReward = 65)
        val frostElite = eliteDef.copy(displayName = "Yeti Acorazado", maxHp = 310f, maxPoise = 135f, attackDamage = 38f, xpReward = 195)
        return listOf(
            EnemyInstance(id = "ice_wolf_1", def = frostWolf, x = 420f, y = groundY, patrolRadius = 68f),
            EnemyInstance(id = "ice_guard_1", def = iceGuard, x = 960f, y = groundY, patrolRadius = 66f),
            EnemyInstance(id = "ice_archer_1", def = frostArcher, x = 1300f, y = groundY, patrolRadius = 48f),
            EnemyInstance(id = "ice_elite_warden", def = frostElite, x = 1580f, y = groundY, patrolRadius = 40f)
        )
    }

    private fun createAshenKingdomEnemies(): List<EnemyInstance> {
        val groundY = PixelViewportConfig.GROUND_Y
        val hound = wolfDef.copy(displayName = "Sabueso de Brasas", maxHp = 140f, maxPoise = 58f, attackDamage = 27f, xpReward = 68)
        val pyroGuard = skeletonDef.copy(displayName = "Centinela de Obsidiana", maxHp = 200f, maxPoise = 98f, attackDamage = 31f, xpReward = 95)
        val cinderMage = archerDef.copy(displayName = "Piromante Caído", maxHp = 120f, attackDamage = 26f, xpReward = 78)
        val ashElite = eliteDef.copy(displayName = "Campeón de Ceniza", maxHp = 350f, maxPoise = 145f, attackDamage = 42f, xpReward = 230)
        return listOf(
            EnemyInstance(id = "ash_hound_1", def = hound, x = 440f, y = groundY, patrolRadius = 68f),
            EnemyInstance(id = "ash_guard_1", def = pyroGuard, x = 980f, y = groundY, patrolRadius = 66f),
            EnemyInstance(id = "ash_archer_1", def = cinderMage, x = 1330f, y = groundY, patrolRadius = 48f),
            EnemyInstance(id = "ash_elite_warden", def = ashElite, x = 1600f, y = groundY, patrolRadius = 40f)
        )
    }

    private fun createCastleOfShadowsEnemies(): List<EnemyInstance> {
        val groundY = PixelViewportConfig.GROUND_Y
        val shadeBeast = wolfDef.copy(displayName = "Acechador Umbrío", maxHp = 165f, maxPoise = 64f, attackDamage = 30f, xpReward = 82)
        val darkTemplar = skeletonDef.copy(displayName = "Templario del Eclipse", maxHp = 235f, maxPoise = 110f, attackDamage = 35f, xpReward = 115)
        val voidSniper = archerDef.copy(displayName = "Ballestero Nocturno", maxHp = 138f, attackDamage = 29f, xpReward = 92)
        val shadowElite = eliteDef.copy(displayName = "Verdugo de Nyx", maxHp = 395f, maxPoise = 155f, attackDamage = 46f, xpReward = 265)
        return listOf(
            EnemyInstance(id = "castle_beast_1", def = shadeBeast, x = 450f, y = groundY, patrolRadius = 68f),
            EnemyInstance(id = "castle_guard_1", def = darkTemplar, x = 1000f, y = groundY, patrolRadius = 66f),
            EnemyInstance(id = "castle_archer_1", def = voidSniper, x = 1360f, y = groundY, patrolRadius = 48f),
            EnemyInstance(id = "castle_elite_warden", def = shadowElite, x = 1620f, y = groundY, patrolRadius = 40f)
        )
    }

    private fun createLostKingdomEnemies(): List<EnemyInstance> {
        val groundY = PixelViewportConfig.GROUND_Y
        val royalHound = wolfDef.copy(displayName = "León de Piedra Viva", maxHp = 190f, maxPoise = 72f, attackDamage = 33f, xpReward = 96)
        val royalPaladin = skeletonDef.copy(displayName = "Paladín del Reino Perdido", maxHp = 270f, maxPoise = 120f, attackDamage = 38f, xpReward = 135)
        val arcaneArcher = archerDef.copy(displayName = "Vigilante Astral", maxHp = 158f, attackDamage = 32f, xpReward = 110)
        val lostElite = eliteDef.copy(displayName = "Preboste de la Corona", maxHp = 440f, maxPoise = 170f, attackDamage = 50f, xpReward = 310)
        return listOf(
            EnemyInstance(id = "lost_beast_1", def = royalHound, x = 460f, y = groundY, patrolRadius = 68f),
            EnemyInstance(id = "lost_guard_1", def = royalPaladin, x = 1020f, y = groundY, patrolRadius = 66f),
            EnemyInstance(id = "lost_archer_1", def = arcaneArcher, x = 1380f, y = groundY, patrolRadius = 48f),
            EnemyInstance(id = "lost_elite_warden", def = lostElite, x = 1650f, y = groundY, patrolRadius = 40f)
        )
    }
}

class EnemyAiSystem {

    data class EnemyStepResult(
        val enemy: EnemyInstance,
        val spawnedProjectile: ProjectileState? = null
    )

    fun stepEnemy(
        enemy: EnemyInstance,
        kaelX: Float,
        kaelY: Float,
        kaelIsAttacking: Boolean,
        kaelAlive: Boolean,
        level: EldoriaLevel,
        nextProjectileId: Long,
        dt: Float
    ): EnemyStepResult {
        var e = enemy.copy(
            animTimer = enemy.animTimer + dt,
            stateTimer = enemy.stateTimer + dt,
            attackCooldown = (enemy.attackCooldown - dt).coerceAtLeast(0f),
            hitFlashTimer = (enemy.hitFlashTimer - dt).coerceAtLeast(0f)
        )

        if (e.aiState == EnemyAiState.DEATH) {
            return EnemyStepResult(e.copy(vx = 0f))
        }

        // Poise slowly recovers when not staggered
        if (e.aiState != EnemyAiState.STAGGER && e.poise < e.def.maxPoise) {
            e = e.copy(poise = (e.poise + 10f * dt).coerceAtMost(e.def.maxPoise))
        }

        val dx = kaelX - e.x
        val dy = abs(kaelY - e.y)
        val dist = abs(dx)
        val dirToPlayer = if (dx >= 0f) 1 else -1
        var spawnedProjectile: ProjectileState? = null

        when (e.aiState) {
            EnemyAiState.DEATH -> Unit
            EnemyAiState.STAGGER -> {
                e = e.copy(vx = moveToward(e.vx, 0f, 380f * dt))
                if (e.stateTimer >= 0.72f) {
                    e = e.copy(
                        aiState = EnemyAiState.CHASE,
                        stateTimer = 0f,
                        poise = e.def.maxPoise
                    )
                }
            }

            EnemyAiState.DEFEND -> {
                e = e.copy(vx = 0f, facing = dirToPlayer)
                if (e.stateTimer >= 0.65f || dist > e.def.attackRange + 32f) {
                    e = e.copy(aiState = EnemyAiState.CHASE, stateTimer = 0f)
                }
            }

            EnemyAiState.ATTACK -> {
                val totalAttackTime = e.def.attackWindup + e.def.attackActive + e.def.attackRecovery
                // Forward lunge during active melee frames
                val lungeVx = if (e.def.archetype != EnemyArchetype.ARCHER &&
                    e.stateTimer >= e.def.attackWindup &&
                    e.stateTimer < e.def.attackWindup + e.def.attackActive
                ) {
                    e.facing * (if (e.def.archetype == EnemyArchetype.MELEE_CREATURE) 145f else 65f)
                } else {
                    0f
                }
                e = e.copy(vx = lungeVx)

                // Archer fires arrow right when windup completes
                if (e.def.archetype == EnemyArchetype.ARCHER &&
                    !e.hasFiredProjectile &&
                    e.stateTimer >= e.def.attackWindup
                ) {
                    spawnedProjectile = ProjectileState(
                        id = nextProjectileId,
                        ownerId = e.id,
                        x = e.x + e.facing * 12f,
                        y = e.y - 26f,
                        vx = e.facing * 205f,
                        damage = e.def.attackDamage
                    )
                    e = e.copy(hasFiredProjectile = true)
                }

                if (e.stateTimer >= totalAttackTime) {
                    e = e.copy(
                        aiState = if (e.def.archetype == EnemyArchetype.ARCHER && dist < e.def.preferredMinRange) {
                            EnemyAiState.RETREAT
                        } else {
                            EnemyAiState.CHASE
                        },
                        stateTimer = 0f,
                        attackCooldown = if (e.def.archetype == EnemyArchetype.ELITE) 0.95f else 0.75f,
                        hasDealtAttackHit = false,
                        hasFiredProjectile = false
                    )
                }
            }

            EnemyAiState.IDLE -> {
                e = e.copy(vx = 0f)
                if (kaelAlive && dist <= e.def.detectRange && dy < 72f) {
                    e = e.copy(aiState = EnemyAiState.DETECT, stateTimer = 0f, facing = dirToPlayer)
                } else if (e.stateTimer >= 1.1f) {
                    e = e.copy(aiState = EnemyAiState.PATROL, stateTimer = 0f)
                }
            }

            EnemyAiState.PATROL -> {
                if (kaelAlive && dist <= e.def.detectRange && dy < 72f) {
                    e = e.copy(aiState = EnemyAiState.DETECT, stateTimer = 0f, facing = dirToPlayer, vx = 0f)
                } else {
                    var pDir = e.patrolDir
                    if (e.x <= e.patrolOriginX - e.patrolRadius) pDir = 1
                    else if (e.x >= e.patrolOriginX + e.patrolRadius) pDir = -1
                    if (!hasFloorAhead(e.x + pDir * 14f, e.y, level)) {
                        pDir = -pDir
                    }
                    e = e.copy(
                        patrolDir = pDir,
                        facing = pDir,
                        vx = pDir * e.def.patrolSpeed
                    )
                    if (e.stateTimer >= 3.2f) {
                        e = e.copy(aiState = EnemyAiState.IDLE, stateTimer = 0f, vx = 0f)
                    }
                }
            }

            EnemyAiState.DETECT -> {
                e = e.copy(vx = 0f, facing = dirToPlayer)
                if (e.stateTimer >= 0.24f) {
                    e = e.copy(aiState = EnemyAiState.CHASE, stateTimer = 0f)
                }
            }

            EnemyAiState.RETREAT -> {
                val retreatDir = -dirToPlayer
                val canStepBack = hasFloorAhead(e.x + retreatDir * 14f, e.y, level)
                e = e.copy(
                    facing = dirToPlayer,
                    vx = if (canStepBack) retreatDir * e.def.moveSpeed else 0f
                )
                if (dist >= e.def.preferredMinRange + 28f || !canStepBack || e.stateTimer >= 0.85f) {
                    e = e.copy(aiState = EnemyAiState.CHASE, stateTimer = 0f)
                }
            }

            EnemyAiState.CHASE -> {
                if (!kaelAlive || dist > e.def.detectRange * 1.45f) {
                    e = e.copy(aiState = EnemyAiState.PATROL, stateTimer = 0f, vx = 0f)
                } else if (e.def.archetype == EnemyArchetype.SKELETON_WARRIOR &&
                    kaelIsAttacking &&
                    dist <= e.def.attackRange + 22f &&
                    e.attackCooldown <= 0.2f
                ) {
                    e = e.copy(aiState = EnemyAiState.DEFEND, stateTimer = 0f, vx = 0f, facing = dirToPlayer)
                } else if (e.def.archetype == EnemyArchetype.ARCHER && dist < e.def.preferredMinRange) {
                    e = e.copy(aiState = EnemyAiState.RETREAT, stateTimer = 0f)
                } else if (dist <= e.def.attackRange && dy < 48f && e.attackCooldown <= 0f) {
                    e = e.copy(
                        aiState = EnemyAiState.ATTACK,
                        stateTimer = 0f,
                        vx = 0f,
                        facing = dirToPlayer,
                        hasDealtAttackHit = false,
                        hasFiredProjectile = false
                    )
                } else {
                    val moveDir = if (dist > 6f) dirToPlayer else 0
                    val floorOk = moveDir == 0 || hasFloorAhead(e.x + moveDir * 14f, e.y, level)
                    e = e.copy(
                        facing = dirToPlayer,
                        vx = if (floorOk) moveDir * e.def.moveSpeed else 0f
                    )
                }
            }
        }

        // Apply horizontal movement constrained to platform surface
        val nextX = (e.x + e.vx * dt).coerceIn(24f, level.worldWidth - 24f)
        if (hasFloorAhead(nextX, e.y, level)) {
            e = e.copy(x = nextX)
        } else {
            e = e.copy(vx = 0f)
        }

        return EnemyStepResult(enemy = e, spawnedProjectile = spawnedProjectile)
    }

    fun applyHitToEnemy(
        enemy: EnemyInstance,
        payload: AttackPayload,
        attackerX: Float
    ): Pair<EnemyInstance, Boolean> {
        if (!enemy.isAlive) return enemy to false

        val attackFromFront = (attackerX < enemy.x && enemy.facing == -1) ||
            (attackerX > enemy.x && enemy.facing == 1)

        // Skeleton Warrior blocks frontal light hits when in DEFEND state
        if (enemy.aiState == EnemyAiState.DEFEND && attackFromFront && !payload.isHeavyOrUnblockable) {
            val chipPoise = (enemy.poise - payload.staggerPower * 0.45f).coerceAtLeast(0f)
            val broken = chipPoise <= 0f
            val updated = if (broken) {
                enemy.copy(
                    poise = 0f,
                    aiState = EnemyAiState.STAGGER,
                    stateTimer = 0f,
                    hitFlashTimer = 0.16f
                )
            } else {
                enemy.copy(
                    poise = chipPoise,
                    vx = (if (attackerX < enemy.x) 1 else -1) * 45f,
                    hitFlashTimer = 0.10f
                )
            }
            return updated to false
        }

        val newHp = (enemy.hp - payload.damage).coerceAtLeast(0f)
        val newPoise = (enemy.poise - payload.staggerPower).coerceAtLeast(0f)
        val knockDir = if (attackerX <= enemy.x) 1f else -1f

        val nextState = when {
            newHp <= 0f -> EnemyAiState.DEATH
            newPoise <= 0f -> EnemyAiState.STAGGER
            else -> enemy.aiState
        }

        val updated = enemy.copy(
            hp = newHp,
            poise = if (nextState == EnemyAiState.STAGGER) 0f else newPoise,
            vx = knockDir * payload.knockbackX,
            aiState = nextState,
            stateTimer = if (nextState != enemy.aiState) 0f else enemy.stateTimer,
            hitFlashTimer = 0.16f,
            hasDealtAttackHit = if (nextState == EnemyAiState.STAGGER || nextState == EnemyAiState.DEATH) true else enemy.hasDealtAttackHit
        )
        return updated to true
    }

    private fun hasFloorAhead(probeX: Float, footY: Float, level: EldoriaLevel): Boolean {
        return level.platforms.any { plat ->
            !plat.isOneWay &&
                abs(footY - plat.y) <= 4f &&
                probeX >= plat.x + 8f &&
                probeX <= plat.right - 8f
        }
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        return when {
            abs(target - current) <= maxDelta -> target
            target > current -> current + maxDelta
            else -> current - maxDelta
        }
    }
}
