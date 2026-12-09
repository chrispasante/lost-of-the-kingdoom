package com.example.engine

import kotlin.math.abs

enum class BossPhase(val label: String) {
    PHASE_1("FASE I"),
    PHASE_2("FASE II · FURIA"),
    PHASE_3("FASE III · NÚCLEO")
}

enum class BossAiState {
    DORMANT,
    INTRO_ROAR,
    IDLE_STALK,
    CLEAVE_SWEEP,
    THORN_VOLLEY,
    LEAP_SLAM,
    ROOT_ERUPTION,
    PHASE_TRANSITION,
    STAGGER,
    DEFEATED
}

data class EldoriaBossState(
    val id: String = "boss_sylvarion",
    val displayName: String = "Sylvarion, Señor de las Raíces",
    val subtitle: String = "Coloso del Bosque Antiguo",
    val regionId: RegionId = RegionId.ELDORIA_FOREST,
    val elementTheme: MagicElement = MagicElement.FOREST,
    val arenaTriggerX: Float = EldoriaForestLevelFactory.BOSS_ARENA_TRIGGER_X,
    val arenaGateX: Float = EldoriaForestLevelFactory.BOSS_ARENA_GATE_X,
    val arenaMaxX: Float = EldoriaForestLevelFactory.BOSS_ARENA_MAX_X,
    val baseDamage: Float = 28f,
    val rewardWeaponId: String = EldoriaRpgCatalog.sylvarionFangBlade.id,
    val rewardShardId: String = EldoriaRpgCatalog.sylvarionHeart.id,
    val rewardGold: Int = 150,
    val rewardXp: Int = 250,
    val x: Float = 2160f,
    val y: Float = PixelViewportConfig.GROUND_Y,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Int = -1,
    val width: Float = 52f,
    val height: Float = 104f,
    val hp: Float = 460f,
    val maxHp: Float = 460f,
    val poise: Float = 140f,
    val maxPoise: Float = 140f,
    val phase: BossPhase = BossPhase.PHASE_1,
    val aiState: BossAiState = BossAiState.DORMANT,
    val encounterActive: Boolean = false,
    val stateTimer: Float = 0f,
    val animTimer: Float = 0f,
    val attackCooldown: Float = 0.6f,
    val hitFlashTimer: Float = 0f,
    val actionCounter: Int = 0,
    val hasDealtHit: Boolean = false,
    val hasTriggeredActionPayload: Boolean = false,
    val eruptTargetX: Float = 2100f
) {
    val shortName: String get() = displayName.substringBefore(',').trim()
    val isAlive: Boolean get() = aiState != BossAiState.DEFEATED && hp > 0f
    val hpRatio: Float get() = if (maxHp > 0f) (hp / maxHp).coerceIn(0f, 1f) else 0f
    val poiseRatio: Float get() = if (maxPoise > 0f) (poise / maxPoise).coerceIn(0f, 1f) else 0f

    fun hurtbox(): CombatRect {
        val hw = width * 0.5f
        return CombatRect(x - hw, y - height, width, height)
    }

    fun activeMeleeHitbox(): CombatRect? {
        if (!isAlive || hasDealtHit) return null
        return when (aiState) {
            BossAiState.CLEAVE_SWEEP -> {
                val windup = if (phase == BossPhase.PHASE_3) 0.44f else 0.54f
                val activeEnd = windup + 0.18f
                if (stateTimer in windup..activeEnd) {
                    val reach = 64f
                    val hx = if (facing > 0) x + 6f else x - 6f - reach
                    CombatRect(hx, y - 82f, reach, 74f)
                } else null
            }
            BossAiState.LEAP_SLAM -> {
                if (hasTriggeredActionPayload && stateTimer < 1.15f && y >= PixelViewportConfig.GROUND_Y - 4f) {
                    CombatRect(x - 48f, y - 40f, 96f, 40f)
                } else null
            }
            else -> null
        }
    }
}

data class BossStepResult(
    val boss: EldoriaBossState,
    val spawnedProjectiles: List<ProjectileState> = emptyList(),
    val shakeAmplitude: Float = 0f,
    val shakeDuration: Float = 0f,
    val phaseAnnouncement: String? = null
)

class BossAiSystem {

    fun stepBoss(
        boss: EldoriaBossState,
        kaelX: Float,
        kaelAlive: Boolean,
        nextProjectileId: Long,
        dt: Float
    ): BossStepResult {
        var b = boss.copy(
            animTimer = boss.animTimer + dt,
            stateTimer = boss.stateTimer + dt,
            attackCooldown = (boss.attackCooldown - dt).coerceAtLeast(0f),
            hitFlashTimer = (boss.hitFlashTimer - dt).coerceAtLeast(0f)
        )

        if (!b.isAlive) {
            return BossStepResult(b.copy(vx = 0f, vy = 0f, encounterActive = false))
        }

        var nextId = nextProjectileId
        val spawned = mutableListOf<ProjectileState>()
        var shakeAmp = 0f
        var shakeDur = 0f
        var phaseAnnouncement: String? = null

        val dx = kaelX - b.x
        val dist = abs(dx)
        val dirToKael = if (dx >= 0f) 1 else -1

        // Activate boss encounter when Kael crosses into the Sanctum
        if (b.aiState == BossAiState.DORMANT) {
            if (kaelAlive && kaelX >= b.arenaTriggerX) {
                return BossStepResult(
                    boss = b.copy(
                        encounterActive = true,
                        aiState = BossAiState.INTRO_ROAR,
                        stateTimer = 0f,
                        facing = -1
                    ),
                    shakeAmplitude = 3.8f,
                    shakeDuration = 0.45f,
                    phaseAnnouncement = "¡${b.shortName.uppercase()} DESPIERTA!"
                )
            }
            return BossStepResult(b)
        }

        // Check phase threshold transitions dynamically
        val targetPhase = when {
            b.hpRatio <= 0.30f -> BossPhase.PHASE_3
            b.hpRatio <= 0.65f -> BossPhase.PHASE_2
            else -> BossPhase.PHASE_1
        }
        if (targetPhase.ordinal > b.phase.ordinal && b.aiState != BossAiState.PHASE_TRANSITION) {
            val announce = if (targetPhase == BossPhase.PHASE_2) "¡FASE II: FURIA DE ZARZA!" else "¡FASE III: NÚCLEO DESATADO!"
            return BossStepResult(
                boss = b.copy(
                    phase = targetPhase,
                    aiState = BossAiState.PHASE_TRANSITION,
                    stateTimer = 0f,
                    vx = 0f,
                    vy = 0f,
                    y = PixelViewportConfig.GROUND_Y,
                    poise = b.maxPoise,
                    hasDealtHit = false,
                    hasTriggeredActionPayload = false
                ),
                shakeAmplitude = 5.5f,
                shakeDuration = 0.50f,
                phaseAnnouncement = announce
            )
        }

        // Recover poise slowly while not staggered
        if (b.aiState != BossAiState.STAGGER && b.poise < b.maxPoise) {
            b = b.copy(poise = (b.poise + 8f * dt).coerceAtMost(b.maxPoise))
        }

        when (b.aiState) {
            BossAiState.DORMANT, BossAiState.DEFEATED -> Unit

            BossAiState.INTRO_ROAR, BossAiState.PHASE_TRANSITION -> {
                b = b.copy(vx = 0f, facing = dirToKael)
                if (b.stateTimer >= 0.85f) {
                    b = b.copy(aiState = BossAiState.IDLE_STALK, stateTimer = 0f, attackCooldown = 0.35f)
                }
            }

            BossAiState.STAGGER -> {
                b = b.copy(vx = 0f)
                if (b.stateTimer >= 1.35f) {
                    b = b.copy(
                        aiState = BossAiState.IDLE_STALK,
                        stateTimer = 0f,
                        poise = b.maxPoise,
                        attackCooldown = 0.4f
                    )
                }
            }

            BossAiState.IDLE_STALK -> {
                val speed = when (b.phase) {
                    BossPhase.PHASE_1 -> 44f
                    BossPhase.PHASE_2 -> 62f
                    BossPhase.PHASE_3 -> 76f
                }
                val moveDir = if (dist > 46f) dirToKael else 0
                b = b.copy(
                    facing = dirToKael,
                    vx = moveDir * speed
                )

                if (kaelAlive && b.attackCooldown <= 0f) {
                    val chosen = selectNextAttack(b, dist)
                    b = b.copy(
                        aiState = chosen,
                        stateTimer = 0f,
                        vx = 0f,
                        facing = dirToKael,
                        actionCounter = b.actionCounter + 1,
                        hasDealtHit = false,
                        hasTriggeredActionPayload = false,
                        eruptTargetX = kaelX.coerceIn(
                            b.arenaGateX + 36f,
                            b.arenaMaxX - 36f
                        )
                    )
                }
            }

            BossAiState.CLEAVE_SWEEP -> {
                val windup = if (b.phase == BossPhase.PHASE_3) 0.44f else 0.54f
                val activeDur = 0.18f
                val totalDur = windup + activeDur + 0.42f
                val lunge = if (b.stateTimer in windup..(windup + activeDur)) b.facing * 95f else 0f
                b = b.copy(vx = lunge)
                if (b.stateTimer >= windup && !b.hasTriggeredActionPayload) {
                    b = b.copy(hasTriggeredActionPayload = true)
                    shakeAmp = 3.2f
                    shakeDur = 0.16f
                }
                if (b.stateTimer >= totalDur) {
                    b = b.copy(
                        aiState = BossAiState.IDLE_STALK,
                        stateTimer = 0f,
                        attackCooldown = if (b.phase == BossPhase.PHASE_3) 0.42f else 0.68f,
                        hasDealtHit = false,
                        hasTriggeredActionPayload = false
                    )
                }
            }

            BossAiState.THORN_VOLLEY -> {
                b = b.copy(vx = 0f, facing = dirToKael)
                val fireAt = 0.46f
                if (b.stateTimer >= fireAt && !b.hasTriggeredActionPayload) {
                    val speeds = if (b.phase == BossPhase.PHASE_1) listOf(-18f, 0f, 18f) else listOf(-32f, -10f, 12f, 34f)
                    for (vyOffset in speeds) {
                        spawned += ProjectileState(
                            id = nextId++,
                            ownerId = b.id,
                            x = b.x + b.facing * 24f,
                            y = b.y - 52f,
                            vx = b.facing * 195f,
                            vy = vyOffset,
                            damage = (b.baseDamage * 0.60f).toInt().toFloat(),
                            staggerPower = 20f,
                            lifetime = 2.6f,
                            kind = ProjectileKind.THORN_BOLT,
                            halfW = 6f,
                            halfH = 4f
                        )
                    }
                    b = b.copy(hasTriggeredActionPayload = true)
                    shakeAmp = 2.2f
                    shakeDur = 0.12f
                }
                if (b.stateTimer >= 0.92f) {
                    b = b.copy(
                        aiState = BossAiState.IDLE_STALK,
                        stateTimer = 0f,
                        attackCooldown = 0.72f,
                        hasTriggeredActionPayload = false
                    )
                }
            }

            BossAiState.LEAP_SLAM -> {
                if (b.stateTimer < 0.34f) {
                    b = b.copy(vx = 0f, facing = dirToKael)
                } else if (!b.hasTriggeredActionPayload) {
                    // Launch leap arc toward Kael
                    val jumpVx = if (b.vy == 0f && b.y >= PixelViewportConfig.GROUND_Y - 1f) {
                        (kaelX - b.x).coerceIn(-210f, 210f) * 1.45f
                    } else b.vx
                    val jumpVy = if (b.vy == 0f && b.y >= PixelViewportConfig.GROUND_Y - 1f) -265f else b.vy
                    val nextVy = jumpVy + 760f * dt
                    var nextY = b.y + nextVy * dt
                    var landed = false
                    if (nextY >= PixelViewportConfig.GROUND_Y) {
                        nextY = PixelViewportConfig.GROUND_Y
                        landed = true
                    }
                    b = b.copy(
                        vx = jumpVx,
                        vy = if (landed) 0f else nextVy,
                        y = nextY
                    )
                    if (landed) {
                        b = b.copy(hasTriggeredActionPayload = true, vx = 0f)
                        shakeAmp = 5.2f
                        shakeDur = 0.28f
                        spawned += ProjectileState(
                            id = nextId++,
                            ownerId = b.id,
                            x = b.x - 28f,
                            y = PixelViewportConfig.GROUND_Y - 10f,
                            vx = -215f,
                            vy = 0f,
                            damage = 20f,
                            staggerPower = 26f,
                            lifetime = 2.2f,
                            kind = ProjectileKind.SHOCKWAVE,
                            halfW = 9f,
                            halfH = 10f
                        )
                        spawned += ProjectileState(
                            id = nextId++,
                            ownerId = b.id,
                            x = b.x + 28f,
                            y = PixelViewportConfig.GROUND_Y - 10f,
                            vx = 215f,
                            vy = 0f,
                            damage = 20f,
                            staggerPower = 26f,
                            lifetime = 2.2f,
                            kind = ProjectileKind.SHOCKWAVE,
                            halfW = 9f,
                            halfH = 10f
                        )
                    }
                } else if (b.stateTimer >= 1.28f) {
                    b = b.copy(
                        aiState = BossAiState.IDLE_STALK,
                        stateTimer = 0f,
                        attackCooldown = 0.65f,
                        hasDealtHit = false,
                        hasTriggeredActionPayload = false
                    )
                }
            }

            BossAiState.ROOT_ERUPTION -> {
                b = b.copy(vx = 0f, facing = dirToKael)
                val eruptAt = 0.58f
                if (b.stateTimer >= eruptAt && !b.hasTriggeredActionPayload) {
                    val offsets = listOf(-44f, 0f, 44f)
                    for (off in offsets) {
                        val rx = (b.eruptTargetX + off).coerceIn(
                            b.arenaGateX + 20f,
                            b.arenaMaxX - 20f
                        )
                        spawned += ProjectileState(
                            id = nextId++,
                            ownerId = b.id,
                            x = rx,
                            y = PixelViewportConfig.GROUND_Y - 12f,
                            vx = 0f,
                            vy = -125f,
                            damage = (b.baseDamage * 0.80f).toInt().toFloat(),
                            staggerPower = 24f,
                            lifetime = 0.55f,
                            kind = ProjectileKind.ROOT_SPIKE,
                            halfW = 8f,
                            halfH = 18f
                        )
                    }
                    b = b.copy(hasTriggeredActionPayload = true)
                    shakeAmp = 4.6f
                    shakeDur = 0.24f
                }
                if (b.stateTimer >= 1.05f) {
                    b = b.copy(
                        aiState = BossAiState.IDLE_STALK,
                        stateTimer = 0f,
                        attackCooldown = 0.55f,
                        hasTriggeredActionPayload = false
                    )
                }
            }
        }

        // Clamp horizontal movement inside Boss Arena
        val minArenaX = b.arenaGateX + b.width * 0.5f + 12f
        val maxArenaX = b.arenaMaxX - b.width * 0.5f
        val clampedX = (b.x + b.vx * dt).coerceIn(minArenaX, maxArenaX)
        b = b.copy(x = clampedX)

        return BossStepResult(
            boss = b,
            spawnedProjectiles = spawned,
            shakeAmplitude = shakeAmp,
            shakeDuration = shakeDur,
            phaseAnnouncement = phaseAnnouncement
        )
    }

    private fun selectNextAttack(boss: EldoriaBossState, dist: Float): BossAiState {
        return when (boss.phase) {
            BossPhase.PHASE_1 -> {
                if (dist <= 78f && boss.actionCounter % 2 == 0) BossAiState.CLEAVE_SWEEP
                else if (boss.actionCounter % 3 == 2) BossAiState.THORN_VOLLEY
                else if (dist <= 92f) BossAiState.CLEAVE_SWEEP
                else BossAiState.THORN_VOLLEY
            }
            BossPhase.PHASE_2 -> when (boss.actionCounter % 3) {
                0 -> if (dist <= 84f) BossAiState.CLEAVE_SWEEP else BossAiState.LEAP_SLAM
                1 -> BossAiState.LEAP_SLAM
                else -> BossAiState.THORN_VOLLEY
            }
            BossPhase.PHASE_3 -> when (boss.actionCounter % 4) {
                0 -> BossAiState.ROOT_ERUPTION
                1 -> if (dist <= 88f) BossAiState.CLEAVE_SWEEP else BossAiState.LEAP_SLAM
                2 -> BossAiState.THORN_VOLLEY
                else -> BossAiState.LEAP_SLAM
            }
        }
    }

    fun applyHitToBoss(
        boss: EldoriaBossState,
        payload: AttackPayload
    ): Triple<EldoriaBossState, Float, Boolean> {
        if (!boss.isAlive) return Triple(boss, 0f, false)

        val staggerBonus = if (boss.aiState == BossAiState.STAGGER) 1.35f else 1f
        val finalDmg = payload.damage * staggerBonus
        val newHp = (boss.hp - finalDmg).coerceAtLeast(0f)
        val newPoise = (boss.poise - payload.staggerPower).coerceAtLeast(0f)

        val defeated = newHp <= 0f
        val staggered = !defeated && newPoise <= 0f && boss.aiState != BossAiState.STAGGER

        val nextState = when {
            defeated -> BossAiState.DEFEATED
            staggered -> BossAiState.STAGGER
            else -> boss.aiState
        }

        val updated = boss.copy(
            hp = newHp,
            poise = if (staggered) 0f else newPoise,
            aiState = nextState,
            stateTimer = if (nextState != boss.aiState) 0f else boss.stateTimer,
            y = if (defeated) PixelViewportConfig.GROUND_Y else boss.y,
            vy = if (defeated) 0f else boss.vy,
            vx = if (defeated || staggered) 0f else boss.vx,
            encounterActive = if (defeated) false else boss.encounterActive,
            hitFlashTimer = 0.14f,
            hasDealtHit = if (staggered || defeated) true else boss.hasDealtHit
        )
        return Triple(updated, finalDmg, staggered)
    }
}

object RegionalBossFactory {

    fun hasBoss(regionId: RegionId): Boolean = when (regionId) {
        RegionId.ELDORIA_FOREST,
        RegionId.FROZEN_MOUNTAINS,
        RegionId.ASHEN_KINGDOM,
        RegionId.CASTLE_OF_SHADOWS,
        RegionId.THE_LOST_KINGDOM -> true
        RegionId.CRYSTAL_MINES,
        RegionId.SWAMP_OF_SOULS -> false
    }

    fun createBossForRegion(regionId: RegionId): EldoriaBossState = when (regionId) {
        RegionId.ELDORIA_FOREST -> EldoriaBossState()
        RegionId.FROZEN_MOUNTAINS -> EldoriaBossState(
            id = "boss_glacius",
            displayName = "Glacius, Titán de Escarcha",
            subtitle = "Señor de las Cumbres Boreales",
            regionId = RegionId.FROZEN_MOUNTAINS,
            elementTheme = MagicElement.ICE,
            arenaTriggerX = 1800f,
            arenaGateX = 1740f,
            arenaMaxX = 2230f,
            baseDamage = 32f,
            rewardWeaponId = EldoriaRpgCatalog.glacialBlade.id,
            rewardShardId = EldoriaRpgCatalog.frozenMountainsShard.id,
            rewardGold = 190,
            rewardXp = 320,
            x = 2040f,
            hp = 560f,
            maxHp = 560f,
            poise = 160f,
            maxPoise = 160f
        )
        RegionId.ASHEN_KINGDOM -> EldoriaBossState(
            id = "boss_ignis",
            displayName = "Ignis, Soberano de Brasas",
            subtitle = "Emperador de la Ceniza",
            regionId = RegionId.ASHEN_KINGDOM,
            elementTheme = MagicElement.ASH,
            arenaTriggerX = 1835f,
            arenaGateX = 1775f,
            arenaMaxX = 2270f,
            baseDamage = 36f,
            rewardWeaponId = EldoriaRpgCatalog.ashenEmberBlade.id,
            rewardShardId = EldoriaRpgCatalog.ashenKingdomShard.id,
            rewardGold = 230,
            rewardXp = 390,
            x = 2090f,
            hp = 640f,
            maxHp = 640f,
            poise = 175f,
            maxPoise = 175f
        )
        RegionId.CASTLE_OF_SHADOWS -> EldoriaBossState(
            id = "boss_nyx",
            displayName = "Nyx, Sombra del Trono",
            subtitle = "Guardiana del Eclipse",
            regionId = RegionId.CASTLE_OF_SHADOWS,
            elementTheme = MagicElement.SHADOW,
            arenaTriggerX = 1865f,
            arenaGateX = 1805f,
            arenaMaxX = 2310f,
            baseDamage = 40f,
            rewardWeaponId = EldoriaRpgCatalog.nightfallKatana.id,
            rewardShardId = EldoriaRpgCatalog.castleShadowsShard.id,
            rewardGold = 270,
            rewardXp = 460,
            x = 2130f,
            hp = 720f,
            maxHp = 720f,
            poise = 185f,
            maxPoise = 185f
        )
        RegionId.THE_LOST_KINGDOM -> EldoriaBossState(
            id = "boss_aethel",
            displayName = "Aethelgard, Rey del Eclipse",
            subtitle = "Último Monarca del Reino Perdido",
            regionId = RegionId.THE_LOST_KINGDOM,
            elementTheme = MagicElement.ARCANE,
            arenaTriggerX = 1915f,
            arenaGateX = 1855f,
            arenaMaxX = 2430f,
            baseDamage = 44f,
            rewardWeaponId = EldoriaRpgCatalog.lostDawnGreatsword.id,
            rewardShardId = EldoriaRpgCatalog.lostKingdomShard.id,
            rewardGold = 400,
            rewardXp = 650,
            x = 2200f,
            hp = 860f,
            maxHp = 860f,
            poise = 210f,
            maxPoise = 210f
        )
        RegionId.CRYSTAL_MINES, RegionId.SWAMP_OF_SOULS -> EldoriaBossState(
            id = "none",
            regionId = regionId,
            hp = 0f,
            aiState = BossAiState.DEFEATED,
            encounterActive = false
        )
    }
}
