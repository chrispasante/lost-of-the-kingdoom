package com.example.engine

import kotlin.math.abs
import kotlin.math.sign

enum class KaelState {
    IDLE,
    WALK,
    RUN,
    JUMP,
    FALL,
    LAND,
    LEDGE_GRAB,
    DODGE,
    ATTACK_LIGHT_1,
    ATTACK_LIGHT_2,
    ATTACK_LIGHT_3,
    ATTACK_HEAVY,
    ATTACK_AERIAL,
    ATTACK_DOWNWARD,
    BLOCK,
    COUNTER_ATTACK,
    SPECIAL_ARCANE,
    HURT,
    DEAD,
    INTERACT,
    HEALING,
    CAST_SPELL
}

data class AfterimageGhost(
    val x: Float,
    val y: Float,
    val facing: Int,
    val alpha: Float
)

data class PlayerInputFrame(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val jumpJustPressed: Boolean = false,
    val jumpHeld: Boolean = false,
    val jumpJustReleased: Boolean = false,
    val dodgeJustPressed: Boolean = false,
    val interactJustPressed: Boolean = false,
    val lightAttackJustPressed: Boolean = false,
    val heavyAttackJustPressed: Boolean = false,
    val blockHeld: Boolean = false,
    val blockJustPressed: Boolean = false,
    val specialJustPressed: Boolean = false,
    val healJustPressed: Boolean = false,
    val castSpellJustPressed: Boolean = false
)

data class KaelPhysicsState(
    val x: Float = 180f,
    val y: Float = PixelViewportConfig.GROUND_Y,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Int = 1,
    val state: KaelState = KaelState.IDLE,
    val stateTimer: Float = 0f,
    val animTimer: Float = 0f,
    val onGround: Boolean = true,
    val coyoteTimer: Float = 0f,
    val jumpBufferTimer: Float = 0f,
    val dropThroughTimer: Float = 0f,
    val ledgeCooldownTimer: Float = 0f,
    val dodgeCooldownTimer: Float = 0f,
    val attackCooldownTimer: Float = 0f,
    val parryWindowTimer: Float = 0f,
    val counterWindowTimer: Float = 0f,
    val comboQueued: Boolean = false,
    val attackSwingId: Long = 0L,
    val invulnTimer: Float = 0f,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val staminaRegenDelay: Float = 0f,
    val mana: Float = 60f,
    val maxMana: Float = 60f,
    val specialEnergy: Float = 0f,
    val maxSpecialEnergy: Float = 100f,
    val checkpointX: Float = 180f,
    val checkpointY: Float = PixelViewportConfig.GROUND_Y,
    val activeCheckpointId: String = "cp_awakening",
    val nearbyInteractable: WorldInteractable? = null,
    val afterimages: List<AfterimageGhost> = emptyList()
) {
    val isAttacking: Boolean
        get() = state == KaelState.ATTACK_LIGHT_1 ||
            state == KaelState.ATTACK_LIGHT_2 ||
            state == KaelState.ATTACK_LIGHT_3 ||
            state == KaelState.ATTACK_HEAVY ||
            state == KaelState.ATTACK_AERIAL ||
            state == KaelState.ATTACK_DOWNWARD ||
            state == KaelState.COUNTER_ATTACK ||
            state == KaelState.SPECIAL_ARCANE

    fun hurtbox(): CombatRect {
        return CombatRect(
            x = x - KaelController.HALF_WIDTH,
            y = y - KaelController.HEIGHT,
            width = KaelController.HALF_WIDTH * 2f,
            height = KaelController.HEIGHT
        )
    }

    fun activeAttackHitbox(): Pair<CombatRect, AttackPayload>? {
        val (startWin, endWin, payload, rect) = when (state) {
            KaelState.ATTACK_LIGHT_1 -> Quad(
                0.05f, 0.16f,
                AttackPayload("kael", AttackKind.LIGHT_1, 18f, 18f, 75f, 0f, 0.12f),
                CombatRect(if (facing > 0) x + 4f else x - 34f, y - 38f, 30f, 26f)
            )
            KaelState.ATTACK_LIGHT_2 -> Quad(
                0.05f, 0.17f,
                AttackPayload("kael", AttackKind.LIGHT_2, 22f, 22f, 85f, 0f, 0.15f),
                CombatRect(if (facing > 0) x + 4f else x - 36f, y - 40f, 32f, 28f)
            )
            KaelState.ATTACK_LIGHT_3 -> Quad(
                0.08f, 0.22f,
                AttackPayload("kael", AttackKind.LIGHT_3, 32f, 36f, 155f, 0f, 0.25f),
                CombatRect(if (facing > 0) x + 4f else x - 42f, y - 42f, 38f, 32f)
            )
            KaelState.ATTACK_HEAVY -> Quad(
                0.18f, 0.34f,
                AttackPayload("kael", AttackKind.HEAVY, 44f, 62f, 190f, 0f, 0.28f, isHeavyOrUnblockable = true),
                CombatRect(if (facing > 0) x + 4f else x - 44f, y - 44f, 40f, 36f)
            )
            KaelState.ATTACK_AERIAL -> Quad(
                0.04f, 0.18f,
                AttackPayload("kael", AttackKind.AERIAL, 22f, 20f, 90f, 0f, 0.15f),
                CombatRect(if (facing > 0) x + 4f else x - 36f, y - 40f, 32f, 30f)
            )
            KaelState.ATTACK_DOWNWARD -> Quad(
                0.04f, 0.20f,
                AttackPayload("kael", AttackKind.DOWNWARD, 24f, 24f, 60f, 0f, 0.18f),
                CombatRect(x - 16f, y - 8f, 32f, 24f)
            )
            KaelState.COUNTER_ATTACK -> Quad(
                0.03f, 0.18f,
                AttackPayload("kael", AttackKind.COUNTER, 48f, 70f, 175f, 0f, 0.85f, isHeavyOrUnblockable = true),
                CombatRect(if (facing > 0) x + 2f else x - 44f, y - 42f, 42f, 34f)
            )
            KaelState.SPECIAL_ARCANE -> Quad(
                0.08f, 0.26f,
                AttackPayload("kael", AttackKind.SPECIAL_ARCANE, 68f, 95f, 220f, 0f, 0.50f, isHeavyOrUnblockable = true),
                CombatRect(if (facing > 0) x - 8f else x - 64f, y - 48f, 72f, 44f)
            )
            else -> return null
        }
        return if (stateTimer in startWin..endWin) rect to payload else null
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

data class KaelStepEvents(
    val landedHard: Boolean = false,
    val tookDamage: Boolean = false,
    val respawned: Boolean = false,
    val interactedWith: WorldInteractable? = null,
    val startedAttack: AttackKind? = null
)

sealed interface IncomingHitOutcome {
    data class Parried(val updatedKael: KaelPhysicsState) : IncomingHitOutcome
    data class Blocked(val updatedKael: KaelPhysicsState) : IncomingHitOutcome
    data class Damaged(val updatedKael: KaelPhysicsState, val lethal: Boolean) : IncomingHitOutcome
    data object Ignored : IncomingHitOutcome
}

class KaelController {

    companion object {
        const val HALF_WIDTH = 8f
        const val HEIGHT = 44f
        const val WALK_SPEED = 92f
        const val RUN_SPEED = 156f
        const val RUN_THRESHOLD = 0.72f
        const val DEADZONE = 0.14f

        const val GROUND_ACCEL = 980f
        const val GROUND_DECEL = 1180f
        const val AIR_ACCEL = 660f
        const val AIR_DECEL = 420f

        const val JUMP_VELOCITY = -290f
        const val POGO_BOUNCE_VELOCITY = -245f
        const val GRAVITY_UP = 740f
        const val GRAVITY_DOWN = 1080f
        const val MAX_FALL_SPEED = 340f

        const val COYOTE_DURATION = 0.12f
        const val JUMP_BUFFER_DURATION = 0.12f

        const val DODGE_COST = 25f
        const val HEAVY_ATTACK_COST = 20f
        const val DODGE_SPEED = 255f
        const val DODGE_DURATION = 0.22f
        const val DODGE_COOLDOWN = 0.22f

        const val PARRY_WINDOW = 0.18f
        const val STAMINA_REGEN_RATE = 34f
        const val STAMINA_REGEN_DELAY = 0.55f
    }

    private var ledgeTargetPlatform: PlatformRect? = null
    private var ledgeHangSide: Int = 0

    fun resolveIncomingHit(
        kael: KaelPhysicsState,
        damage: Float,
        stagger: Float,
        sourceX: Float,
        shieldDefenseBonus: Float = 0f
    ): IncomingHitOutcome {
        if (kael.state == KaelState.DEAD || kael.invulnTimer > 0f) {
            return IncomingHitOutcome.Ignored
        }

        val attackFromFront = (sourceX >= kael.x && kael.facing == 1) || (sourceX <= kael.x && kael.facing == -1)

        // Perfect Parry inside opening block window
        if (kael.state == KaelState.BLOCK && attackFromFront && kael.parryWindowTimer > 0f) {
            val updated = kael.copy(
                specialEnergy = (kael.specialEnergy + 28f).coerceAtMost(kael.maxSpecialEnergy),
                counterWindowTimer = 0.85f,
                invulnTimer = 0.35f,
                parryWindowTimer = 0f
            )
            return IncomingHitOutcome.Parried(updated)
        }

        // Standard Shield Block
        if (kael.state == KaelState.BLOCK && attackFromFront) {
            val staminaDrain = stagger * (0.65f * (1f - shieldDefenseBonus).coerceIn(0.3f, 1f))
            val remainingStamina = kael.stamina - staminaDrain
            if (remainingStamina > 0f) {
                val chipRatio = (0.15f * (1f - shieldDefenseBonus)).coerceIn(0.04f, 0.20f)
                val chipDamage = (damage * chipRatio).coerceAtLeast(1f)
                val updated = kael.copy(
                    hp = (kael.hp - chipDamage).coerceAtLeast(1f),
                    stamina = remainingStamina,
                    staminaRegenDelay = STAMINA_REGEN_DELAY,
                    vx = (if (sourceX < kael.x) 1 else -1) * 75f,
                    invulnTimer = 0.22f
                )
                return IncomingHitOutcome.Blocked(updated)
            }
        }

        // Direct Hit
        val mitigatedDamage = (damage * (1f - shieldDefenseBonus * 0.35f)).coerceAtLeast(1f)
        val newHp = (kael.hp - mitigatedDamage).coerceAtLeast(0f)
        val knockDir = if (sourceX < kael.x) 1f else -1f
        return if (newHp <= 0f) {
            IncomingHitOutcome.Damaged(
                kael.copy(
                    hp = 0f,
                    vx = knockDir * 90f,
                    vy = -120f,
                    state = KaelState.DEAD,
                    stateTimer = 0f,
                    comboQueued = false
                ),
                lethal = true
            )
        } else {
            IncomingHitOutcome.Damaged(
                kael.copy(
                    hp = newHp,
                    vx = knockDir * 135f,
                    vy = -170f,
                    onGround = false,
                    invulnTimer = 0.85f,
                    state = KaelState.HURT,
                    stateTimer = 0f,
                    comboQueued = false
                ),
                lethal = false
            )
        }
    }

    fun step(
        current: KaelPhysicsState,
        input: PlayerInputFrame,
        level: EldoriaLevel,
        deltaSec: Float,
        activeWalls: List<BreakableWall> = level.breakableWalls
    ): Pair<KaelPhysicsState, KaelStepEvents> {
        val dt = deltaSec.coerceIn(0.001f, 0.04f)
        var s = current.copy(
            animTimer = current.animTimer + dt,
            stateTimer = current.stateTimer + dt,
            coyoteTimer = (current.coyoteTimer - dt).coerceAtLeast(0f),
            jumpBufferTimer = (current.jumpBufferTimer - dt).coerceAtLeast(0f),
            dropThroughTimer = (current.dropThroughTimer - dt).coerceAtLeast(0f),
            ledgeCooldownTimer = (current.ledgeCooldownTimer - dt).coerceAtLeast(0f),
            dodgeCooldownTimer = (current.dodgeCooldownTimer - dt).coerceAtLeast(0f),
            attackCooldownTimer = (current.attackCooldownTimer - dt).coerceAtLeast(0f),
            parryWindowTimer = (current.parryWindowTimer - dt).coerceAtLeast(0f),
            counterWindowTimer = (current.counterWindowTimer - dt).coerceAtLeast(0f),
            invulnTimer = (current.invulnTimer - dt).coerceAtLeast(0f),
            staminaRegenDelay = (current.staminaRegenDelay - dt).coerceAtLeast(0f),
            afterimages = current.afterimages.mapNotNull { ghost ->
                val nextAlpha = ghost.alpha - dt * 3.8f
                if (nextAlpha > 0.05f) ghost.copy(alpha = nextAlpha) else null
            }
        )
        var events = KaelStepEvents()

        val regenRate = if (s.state == KaelState.BLOCK) STAMINA_REGEN_RATE * 0.30f else STAMINA_REGEN_RATE
        if (s.state != KaelState.DODGE && s.state != KaelState.ATTACK_HEAVY && s.staminaRegenDelay <= 0f && s.stamina < s.maxStamina) {
            s = s.copy(stamina = (s.stamina + regenRate * dt).coerceAtMost(s.maxStamina))
        }
        if (s.state != KaelState.DEAD && s.state != KaelState.CAST_SPELL && s.mana < s.maxMana) {
            s = s.copy(mana = (s.mana + 3.0f * dt).coerceAtMost(s.maxMana))
        }

        if (input.jumpJustPressed) {
            s = s.copy(jumpBufferTimer = JUMP_BUFFER_DURATION)
        }

        if (s.state == KaelState.DEAD) {
            if (s.stateTimer >= 1.15f) {
                s = s.copy(
                    x = s.checkpointX,
                    y = s.checkpointY,
                    vx = 0f,
                    vy = 0f,
                    hp = s.maxHp,
                    stamina = s.maxStamina,
                    state = KaelState.IDLE,
                    stateTimer = 0f,
                    invulnTimer = 1.0f,
                    onGround = true
                )
                events = events.copy(respawned = true)
            }
            return s to events
        }

        if (s.state == KaelState.HURT) {
            s = applyGravityAndCollisions(s, level, activeWalls, dt)
            if (s.stateTimer >= 0.34f) {
                s = s.copy(state = if (s.onGround) KaelState.IDLE else KaelState.FALL, stateTimer = 0f)
            }
            return s to events
        }

        if (s.state == KaelState.LEDGE_GRAB) {
            val plat = ledgeTargetPlatform ?: return s.copy(state = KaelState.FALL, stateTimer = 0f) to events
            if (input.jumpJustPressed || input.moveY < -0.55f) {
                val mantleX = if (ledgeHangSide > 0) plat.x + HALF_WIDTH + 3f else plat.right - HALF_WIDTH - 3f
                ledgeTargetPlatform = null
                return s.copy(
                    x = mantleX,
                    y = plat.y,
                    vx = 0f,
                    vy = 0f,
                    onGround = true,
                    state = KaelState.LAND,
                    stateTimer = 0f,
                    ledgeCooldownTimer = 0.25f
                ) to events
            }
            if (input.moveY > 0.55f || (abs(input.moveX) > 0.5f && sign(input.moveX).toInt() != ledgeHangSide)) {
                ledgeTargetPlatform = null
                return s.copy(state = KaelState.FALL, stateTimer = 0f, vy = 40f, ledgeCooldownTimer = 0.30f) to events
            }
            return s to events
        }

        if (s.state == KaelState.DODGE) {
            if (s.stateTimer < DODGE_DURATION) {
                val nextGhosts = if ((s.stateTimer * 30f).toInt() != ((s.stateTimer - dt) * 30f).toInt()) {
                    (s.afterimages + AfterimageGhost(s.x, s.y, s.facing, 0.72f)).takeLast(4)
                } else s.afterimages
                s = applyGravityAndCollisions(
                    s.copy(vx = s.facing * DODGE_SPEED, vy = if (s.onGround) 0f else s.vy * 0.85f, afterimages = nextGhosts),
                    level,
                    activeWalls,
                    dt
                )
                return s to events
            } else {
                s = s.copy(
                    vx = s.facing * 55f,
                    state = if (s.onGround) KaelState.IDLE else KaelState.FALL,
                    stateTimer = 0f,
                    dodgeCooldownTimer = DODGE_COOLDOWN
                )
            }
        }

        if (s.state == KaelState.INTERACT || s.state == KaelState.HEALING || s.state == KaelState.CAST_SPELL) {
            val dur = when (s.state) {
                KaelState.HEALING -> 0.45f
                KaelState.CAST_SPELL -> 0.26f
                else -> 0.35f
            }
            s = applyGravityAndCollisions(s.copy(vx = moveToward(s.vx, 0f, GROUND_DECEL * dt)), level, activeWalls, dt)
            if (s.stateTimer >= dur) {
                s = s.copy(state = if (s.onGround) KaelState.IDLE else KaelState.FALL, stateTimer = 0f)
            }
            return s to events
        }

        // Handle active Attack States (3-hit combo, heavy, aerial, downward, counter, special)
        if (s.isAttacking) {
            if (input.lightAttackJustPressed && (s.state == KaelState.ATTACK_LIGHT_1 || s.state == KaelState.ATTACK_LIGHT_2)) {
                s = s.copy(comboQueued = true)
            }

            // Allow Dodge cancel during late recovery of Light attacks
            if (input.dodgeJustPressed && s.stateTimer > 0.14f && s.dodgeCooldownTimer <= 0f && s.stamina >= DODGE_COST) {
                val dodgeDir = if (abs(input.moveX) > DEADZONE) sign(input.moveX).toInt() else s.facing
                return s.copy(
                    facing = dodgeDir,
                    vx = dodgeDir * DODGE_SPEED,
                    stamina = (s.stamina - DODGE_COST).coerceAtLeast(0f),
                    staminaRegenDelay = STAMINA_REGEN_DELAY,
                    invulnTimer = DODGE_DURATION + 0.04f,
                    state = KaelState.DODGE,
                    stateTimer = 0f,
                    comboQueued = false
                ) to events
            }

            val duration = when (s.state) {
                KaelState.ATTACK_LIGHT_1 -> 0.25f
                KaelState.ATTACK_LIGHT_2 -> 0.27f
                KaelState.ATTACK_LIGHT_3 -> 0.36f
                KaelState.ATTACK_HEAVY -> 0.48f
                KaelState.ATTACK_AERIAL -> 0.26f
                KaelState.ATTACK_DOWNWARD -> 0.28f
                KaelState.COUNTER_ATTACK -> 0.30f
                KaelState.SPECIAL_ARCANE -> 0.40f
                else -> 0.25f
            }

            // Slight forward step impulse during ground swings
            if (s.onGround) {
                val stepSpeed = if (s.stateTimer < 0.10f) s.facing * 48f else 0f
                s = s.copy(vx = moveToward(s.vx, stepSpeed, GROUND_DECEL * dt))
            } else {
                val airInput = if (abs(input.moveX) > DEADZONE) sign(input.moveX) * WALK_SPEED else 0f
                s = s.copy(vx = moveToward(s.vx, airInput, AIR_ACCEL * dt))
            }

            s = applyGravityAndCollisions(s, level, activeWalls, dt)

            // Cancel aerial attacks into IDLE/LAND on touchdown
            if (s.onGround && (s.state == KaelState.ATTACK_AERIAL || s.state == KaelState.ATTACK_DOWNWARD)) {
                return s.copy(state = KaelState.LAND, stateTimer = 0f, comboQueued = false) to events
            }

            if (s.stateTimer >= duration) {
                if (s.comboQueued && s.state == KaelState.ATTACK_LIGHT_1) {
                    val dir = if (abs(input.moveX) > DEADZONE) sign(input.moveX).toInt() else s.facing
                    return s.copy(
                        facing = dir,
                        state = KaelState.ATTACK_LIGHT_2,
                        stateTimer = 0f,
                        comboQueued = false,
                        attackSwingId = s.attackSwingId + 1L
                    ) to events.copy(startedAttack = AttackKind.LIGHT_2)
                }
                if (s.comboQueued && s.state == KaelState.ATTACK_LIGHT_2) {
                    val dir = if (abs(input.moveX) > DEADZONE) sign(input.moveX).toInt() else s.facing
                    return s.copy(
                        facing = dir,
                        state = KaelState.ATTACK_LIGHT_3,
                        stateTimer = 0f,
                        comboQueued = false,
                        attackSwingId = s.attackSwingId + 1L
                    ) to events.copy(startedAttack = AttackKind.LIGHT_3)
                }
                return s.copy(
                    state = if (s.onGround) KaelState.IDLE else KaelState.FALL,
                    stateTimer = 0f,
                    comboQueued = false,
                    attackCooldownTimer = 0.08f
                ) to events
            }
            return s to events
        }

        // Dodge trigger
        if (input.dodgeJustPressed && s.dodgeCooldownTimer <= 0f && s.stamina >= DODGE_COST) {
            val dodgeDir = if (abs(input.moveX) > DEADZONE) sign(input.moveX).toInt() else s.facing
            return s.copy(
                facing = dodgeDir,
                vx = dodgeDir * DODGE_SPEED,
                stamina = (s.stamina - DODGE_COST).coerceAtLeast(0f),
                staminaRegenDelay = STAMINA_REGEN_DELAY,
                invulnTimer = DODGE_DURATION + 0.04f,
                state = KaelState.DODGE,
                stateTimer = 0f
            ) to events
        }

        // Special Arcane Burst (requires 100 Special Energy)
        if (input.specialJustPressed && s.specialEnergy >= s.maxSpecialEnergy) {
            val dir = if (abs(input.moveX) > DEADZONE) sign(input.moveX).toInt() else s.facing
            return s.copy(
                facing = dir,
                specialEnergy = 0f,
                invulnTimer = 0.30f,
                state = KaelState.SPECIAL_ARCANE,
                stateTimer = 0f,
                attackSwingId = s.attackSwingId + 1L
            ) to events.copy(startedAttack = AttackKind.SPECIAL_ARCANE)
        }

        // Block & Parry
        if (input.blockHeld && s.onGround) {
            val enteredBlock = s.state != KaelState.BLOCK
            val facingDir = if (abs(input.moveX) > DEADZONE) sign(input.moveX).toInt() else s.facing
            var blockState = s.copy(
                facing = facingDir,
                vx = moveToward(s.vx, 0f, GROUND_DECEL * dt),
                state = KaelState.BLOCK,
                stateTimer = if (enteredBlock) 0f else s.stateTimer,
                parryWindowTimer = if (enteredBlock || input.blockJustPressed) PARRY_WINDOW else s.parryWindowTimer
            )
            blockState = applyGravityAndCollisions(blockState, level, activeWalls, dt)
            return blockState to events
        }

        // Counterattack / Light Attack / Heavy Attack / Aerial / Downward
        if (input.lightAttackJustPressed && s.attackCooldownTimer <= 0f) {
            val dir = if (abs(input.moveX) > DEADZONE) sign(input.moveX).toInt() else s.facing
            val nextAttackState = when {
                s.counterWindowTimer > 0f && s.onGround -> KaelState.COUNTER_ATTACK
                !s.onGround && input.moveY > 0.45f -> KaelState.ATTACK_DOWNWARD
                !s.onGround -> KaelState.ATTACK_AERIAL
                else -> KaelState.ATTACK_LIGHT_1
            }
            val kind = when (nextAttackState) {
                KaelState.COUNTER_ATTACK -> AttackKind.COUNTER
                KaelState.ATTACK_DOWNWARD -> AttackKind.DOWNWARD
                KaelState.ATTACK_AERIAL -> AttackKind.AERIAL
                else -> AttackKind.LIGHT_1
            }
            return s.copy(
                facing = dir,
                state = nextAttackState,
                stateTimer = 0f,
                counterWindowTimer = 0f,
                comboQueued = false,
                attackSwingId = s.attackSwingId + 1L
            ) to events.copy(startedAttack = kind)
        }

        if (input.heavyAttackJustPressed && s.onGround && s.attackCooldownTimer <= 0f && s.stamina >= HEAVY_ATTACK_COST) {
            val dir = if (abs(input.moveX) > DEADZONE) sign(input.moveX).toInt() else s.facing
            return s.copy(
                facing = dir,
                stamina = (s.stamina - HEAVY_ATTACK_COST).coerceAtLeast(0f),
                staminaRegenDelay = STAMINA_REGEN_DELAY,
                state = KaelState.ATTACK_HEAVY,
                stateTimer = 0f,
                comboQueued = false,
                attackSwingId = s.attackSwingId + 1L
            ) to events.copy(startedAttack = AttackKind.HEAVY)
        }

        // Interaction trigger
        val nearby = findNearestInteractable(s, level)
        s = s.copy(nearbyInteractable = nearby)
        if (input.interactJustPressed && s.onGround && nearby != null) {
            var updated = s.copy(vx = 0f, state = KaelState.INTERACT, stateTimer = 0f)
            if (nearby.type == InteractableType.CHECKPOINT_OBELISK) {
                updated = updated.copy(
                    checkpointX = nearby.x,
                    checkpointY = nearby.y,
                    activeCheckpointId = nearby.id,
                    hp = updated.maxHp,
                    stamina = updated.maxStamina,
                    mana = updated.maxMana
                )
            }
            events = events.copy(interactedWith = nearby)
            return updated to events
        }

        // Normal Horizontal Locomotion
        val rawX = if (abs(input.moveX) < DEADZONE) 0f else input.moveX.coerceIn(-1f, 1f)
        val newFacing = if (rawX != 0f) sign(rawX).toInt() else s.facing
        val targetSpeed = when {
            rawX == 0f -> 0f
            abs(rawX) >= RUN_THRESHOLD -> sign(rawX) * RUN_SPEED
            else -> sign(rawX) * WALK_SPEED
        }
        val accel = if (s.onGround) {
            if (targetSpeed != 0f) GROUND_ACCEL else GROUND_DECEL
        } else {
            if (targetSpeed != 0f) AIR_ACCEL else AIR_DECEL
        }
        s = s.copy(vx = moveToward(s.vx, targetSpeed, accel * dt), facing = newFacing)

        if (s.onGround && input.moveY > 0.65f && input.jumpJustPressed) {
            val standingOneWay = level.platforms.any { plat ->
                plat.isOneWay && abs(s.y - plat.y) <= 2f && s.x + HALF_WIDTH > plat.x && s.x - HALF_WIDTH < plat.right
            }
            if (standingOneWay) {
                s = s.copy(
                    y = s.y + 3f,
                    onGround = false,
                    coyoteTimer = 0f,
                    jumpBufferTimer = 0f,
                    dropThroughTimer = 0.22f,
                    state = KaelState.FALL,
                    stateTimer = 0f
                )
            }
        }

        if (s.jumpBufferTimer > 0f && (s.onGround || s.coyoteTimer > 0f)) {
            s = s.copy(
                vy = JUMP_VELOCITY,
                onGround = false,
                coyoteTimer = 0f,
                jumpBufferTimer = 0f,
                state = KaelState.JUMP,
                stateTimer = 0f
            )
        }

        if (input.jumpJustReleased && s.vy < -85f) {
            s = s.copy(vy = s.vy * 0.52f)
        }

        val wasOnGround = s.onGround
        val fallSpeedBeforeImpact = s.vy
        s = applyGravityAndCollisions(s, level, activeWalls, dt)

        if (!wasOnGround && s.onGround && s.jumpBufferTimer > 0f) {
            s = s.copy(
                vy = JUMP_VELOCITY,
                onGround = false,
                coyoteTimer = 0f,
                jumpBufferTimer = 0f,
                state = KaelState.JUMP,
                stateTimer = 0f
            )
        }

        if (!s.onGround && s.vy > 0f && s.ledgeCooldownTimer <= 0f) {
            val grabbed = detectLedgeGrab(s, rawX, level)
            if (grabbed != null) {
                val (plat, side) = grabbed
                ledgeTargetPlatform = plat
                ledgeHangSide = side
                val snapX = if (side > 0) plat.x - HALF_WIDTH - 1f else plat.right + HALF_WIDTH + 1f
                return s.copy(
                    x = snapX,
                    y = plat.y + HEIGHT - 6f,
                    vx = 0f,
                    vy = 0f,
                    facing = side,
                    state = KaelState.LEDGE_GRAB,
                    stateTimer = 0f
                ) to events
            }
        }

        val hazardHit = checkHazards(s, level)
        if (hazardHit != null && s.invulnTimer <= 0f) {
            val outcome = resolveIncomingHit(s, hazardHit.damage.toFloat(), 30f, hazardHit.x + hazardHit.width * 0.5f)
            if (outcome is IncomingHitOutcome.Damaged) {
                return outcome.updatedKael to events.copy(tookDamage = true)
            }
        }

        val landedHard = !wasOnGround && s.onGround && fallSpeedBeforeImpact > 140f
        if (landedHard) events = events.copy(landedHard = true)

        val nextLocomotionState = when {
            landedHard -> KaelState.LAND
            s.state == KaelState.LAND && s.stateTimer < 0.09f && rawX == 0f -> KaelState.LAND
            !s.onGround && s.vy < 0f -> KaelState.JUMP
            !s.onGround && s.vy >= 0f -> KaelState.FALL
            abs(s.vx) > WALK_SPEED + 14f -> KaelState.RUN
            abs(s.vx) > 6f -> KaelState.WALK
            else -> KaelState.IDLE
        }

        if (nextLocomotionState != s.state) {
            s = s.copy(state = nextLocomotionState, stateTimer = 0f)
        }

        return s to events
    }

    private fun applyGravityAndCollisions(
        state: KaelPhysicsState,
        level: EldoriaLevel,
        activeWalls: List<BreakableWall>,
        dt: Float
    ): KaelPhysicsState {
        val gravity = if (state.vy < 0f) GRAVITY_UP else GRAVITY_DOWN
        var nextVy = (state.vy + gravity * dt).coerceAtMost(MAX_FALL_SPEED)

        var nextX = (state.x + state.vx * dt).coerceIn(HALF_WIDTH + 4f, level.worldWidth - HALF_WIDTH - 4f)
        var nextVx = state.vx

        val kTop = state.y - HEIGHT
        val kBottom = state.y - 2f
        for (plat in level.platforms) {
            if (plat.isOneWay) continue
            if (kBottom > plat.y && kTop < plat.bottom) {
                if (nextVx > 0f && state.x + HALF_WIDTH <= plat.x + 2f && nextX + HALF_WIDTH > plat.x) {
                    nextX = plat.x - HALF_WIDTH
                    nextVx = 0f
                } else if (nextVx < 0f && state.x - HALF_WIDTH >= plat.right - 2f && nextX - HALF_WIDTH < plat.right) {
                    nextX = plat.right + HALF_WIDTH
                    nextVx = 0f
                }
            }
        }
        for (wall in activeWalls) {
            if (wall.isBroken) continue
            if (kBottom > wall.y && kTop < wall.bottom) {
                if (nextVx > 0f && state.x + HALF_WIDTH <= wall.x + 2f && nextX + HALF_WIDTH > wall.x) {
                    nextX = wall.x - HALF_WIDTH
                    nextVx = 0f
                } else if (nextVx < 0f && state.x - HALF_WIDTH >= wall.right - 2f && nextX - HALF_WIDTH < wall.right) {
                    nextX = wall.right + HALF_WIDTH
                    nextVx = 0f
                }
            }
        }

        var nextY = state.y + nextVy * dt
        var landed = false

        for (plat in level.platforms) {
            val overlapsX = (nextX + HALF_WIDTH - 1f) > plat.x && (nextX - HALF_WIDTH + 1f) < plat.right
            if (!overlapsX) continue

            if (plat.isOneWay) {
                if (state.dropThroughTimer <= 0f && nextVy >= 0f && state.y <= plat.y + 4f && nextY >= plat.y) {
                    nextY = plat.y
                    nextVy = 0f
                    landed = true
                }
            } else {
                if (nextVy >= 0f && state.y <= plat.y + 5f && nextY >= plat.y) {
                    nextY = plat.y
                    nextVy = 0f
                    landed = true
                } else if (nextVy < 0f && (state.y - HEIGHT) >= plat.bottom - 5f && (nextY - HEIGHT) < plat.bottom) {
                    nextY = plat.bottom + HEIGHT
                    nextVy = 0f
                }
            }
        }

        val nextCoyote = when {
            landed -> COYOTE_DURATION
            state.onGround && !landed && nextVy >= 0f -> COYOTE_DURATION
            else -> state.coyoteTimer
        }

        return state.copy(x = nextX, y = nextY, vx = nextVx, vy = nextVy, onGround = landed, coyoteTimer = nextCoyote)
    }

    private fun detectLedgeGrab(s: KaelPhysicsState, moveInputX: Float, level: EldoriaLevel): Pair<PlatformRect, Int>? {
        val handsY = s.y - HEIGHT + 6f
        for (plat in level.platforms) {
            if (plat.isOneWay || !plat.allowsLedgeGrab) continue
            if (abs(handsY - plat.y) > 9f) continue

            if (abs((s.x + HALF_WIDTH) - plat.x) <= 5f && (moveInputX > 0.25f || s.facing == 1)) return plat to 1
            if (abs((s.x - HALF_WIDTH) - plat.right) <= 5f && (moveInputX < -0.25f || s.facing == -1)) return plat to -1
        }
        return null
    }

    private fun checkHazards(s: KaelPhysicsState, level: EldoriaLevel): HazardRect? {
        if (s.y > 356f) return HazardRect(s.x - 16f, 340f, 32f, 20f, 35)
        for (hazard in level.hazards) {
            val overlapsX = (s.x + HALF_WIDTH - 2f) > hazard.x && (s.x - HALF_WIDTH + 2f) < hazard.right
            val overlapsY = s.y > hazard.y + 4f && (s.y - HEIGHT) < hazard.bottom
            if (overlapsX && overlapsY) return hazard
        }
        return null
    }

    private fun findNearestInteractable(s: KaelPhysicsState, level: EldoriaLevel): WorldInteractable? {
        return level.interactables.firstOrNull { item ->
            abs(s.x - item.x) <= item.radius && abs(s.y - item.y) <= 28f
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
