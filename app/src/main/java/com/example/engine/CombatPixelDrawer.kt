package com.example.engine

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.roundToInt
import kotlin.math.sin

object CombatPixelDrawer {

    private val textPaint = Paint().apply {
        isAntiAlias = false
        textSize = 9f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private fun px(canvas: Canvas, paint: Paint, x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint)
    }

    fun drawEnemies(
        canvas: Canvas,
        paint: Paint,
        cameraX: Int,
        cameraY: Int,
        enemies: List<EnemyInstance>,
        timeSec: Float,
        regionId: RegionId = RegionId.ELDORIA_FOREST
    ) {
        for (enemy in enemies) {
            val sx = enemy.x.roundToInt() - cameraX
            val sy = enemy.y.roundToInt() - cameraY
            if (sx < -60 || sx > 700) continue

            if (!enemy.isAlive) {
                // Fallen remains
                px(canvas, paint, sx - 12, sy - 6, 24, 6, 0x991C2230.toInt())
                px(canvas, paint, sx - 6, sy - 8, 12, 3, 0x997D8A9E.toInt())
                continue
            }

            val isFlashing = enemy.hitFlashTimer > 0f
            val isTelegraph = enemy.aiState == EnemyAiState.ATTACK && enemy.stateTimer < enemy.def.attackWindup
            val stride = if (kotlin.math.abs(enemy.vx) > 5f) (sin(enemy.animTimer * 12f) * 3f).roundToInt() else 0

            when (enemy.def.archetype) {
                EnemyArchetype.MELEE_CREATURE -> drawCorruptWolf(canvas, paint, sx, sy, enemy, stride, isFlashing, isTelegraph)
                EnemyArchetype.SKELETON_WARRIOR -> drawHollowSentinel(canvas, paint, sx, sy, enemy, stride, isFlashing, isTelegraph)
                EnemyArchetype.ARCHER -> drawBrambleArcher(canvas, paint, sx, sy, enemy, stride, isFlashing, isTelegraph)
                EnemyArchetype.ELITE -> drawRootWarden(canvas, paint, sx, sy, enemy, stride, isFlashing, isTelegraph, timeSec)
            }

            if (!isFlashing && regionId != RegionId.ELDORIA_FOREST) {
                val biomeAccent = BiomeBackdropDrawer.paletteFor(regionId).enemyAccent
                px(canvas, paint, sx - 4, sy - enemy.def.height.roundToInt() + 2, 8, 3, biomeAccent)
            }

            // Telegraph warning spark above head
            if (isTelegraph) {
                val pulse = if (((enemy.stateTimer * 18f).toInt() % 2) == 0) 0xFFFFD15C.toInt() else 0xFFFF4F5E.toInt()
                px(canvas, paint, sx - 1, sy - enemy.def.height.roundToInt() - 14, 3, 6, pulse)
                px(canvas, paint, sx - 1, sy - enemy.def.height.roundToInt() - 6, 3, 2, pulse)
            }

            // Stagger stars
            if (enemy.aiState == EnemyAiState.STAGGER) {
                val orb = (sin(timeSec * 12f) * 6f).roundToInt()
                px(canvas, paint, sx + orb - 2, sy - enemy.def.height.roundToInt() - 10, 4, 4, 0xFFE0B454.toInt())
                px(canvas, paint, sx - orb - 2, sy - enemy.def.height.roundToInt() - 10, 4, 4, 0xFF47E5FF.toInt())
            }

            // Floating HP & Poise bar when damaged or Elite
            if (enemy.hp < enemy.def.maxHp || enemy.def.archetype == EnemyArchetype.ELITE) {
                val barW = if (enemy.def.archetype == EnemyArchetype.ELITE) 34 else 24
                val barX = sx - barW / 2
                val barY = sy - enemy.def.height.roundToInt() - 8
                px(canvas, paint, barX - 1, barY - 1, barW + 2, 5, 0xFF0C0F18.toInt())
                val hpRatio = (enemy.hp / enemy.def.maxHp).coerceIn(0f, 1f)
                px(canvas, paint, barX, barY, (barW * hpRatio).roundToInt(), 3, 0xFFD94A4A.toInt())
                val poiseRatio = (enemy.poise / enemy.def.maxPoise).coerceIn(0f, 1f)
                px(canvas, paint, barX, barY + 3, (barW * poiseRatio).roundToInt(), 1, 0xFFE0B454.toInt())
            }
        }
    }

    private fun drawCorruptWolf(
        canvas: Canvas, paint: Paint, sx: Int, sy: Int,
        e: EnemyInstance, stride: Int, flash: Boolean, telegraph: Boolean
    ) {
        val body = if (flash) 0xFFFFFFFF.toInt() else 0xFF2B2238.toInt()
        val fur = if (flash) 0xFFFFFFFF.toInt() else 0xFF4A355C.toInt()
        val f = e.facing
        px(canvas, paint, sx - 12, sy - 16, 24, 10, body)
        px(canvas, paint, sx - 10, sy - 19, 14, 6, fur)
        // Legs
        px(canvas, paint, sx - 10 + stride, sy - 6, 4, 6, body)
        px(canvas, paint, sx + 6 - stride, sy - 6, 4, 6, body)
        // Head & glowing eye
        px(canvas, paint, sx + f * 9 - 4, sy - 21, 9, 8, fur)
        px(canvas, paint, sx + f * 12, sy - 18, 2, 2, if (telegraph) 0xFFFFD15C.toInt() else 0xFFFF4A60.toInt())
    }

    private fun drawHollowSentinel(
        canvas: Canvas, paint: Paint, sx: Int, sy: Int,
        e: EnemyInstance, stride: Int, flash: Boolean, telegraph: Boolean
    ) {
        val bone = if (flash) 0xFFFFFFFF.toInt() else 0xFFD4CCB8.toInt()
        val armor = if (flash) 0xFFFFFFFF.toInt() else 0xFF465268.toInt()
        val f = e.facing
        // Legs
        px(canvas, paint, sx - 5 + stride, sy - 14, 4, 14, bone)
        px(canvas, paint, sx + 2 - stride, sy - 14, 4, 14, bone)
        // Ribcage / Armor
        px(canvas, paint, sx - 7, sy - 30, 14, 16, armor)
        px(canvas, paint, sx - 4, sy - 27, 8, 8, bone)
        // Skull & Helm
        px(canvas, paint, sx - 5, sy - 40, 10, 10, armor)
        px(canvas, paint, sx + f * 1, sy - 36, 2, 2, if (telegraph) 0xFFFFD15C.toInt() else 0xFFD94A4A.toInt())

        // Shield when defending
        if (e.aiState == EnemyAiState.DEFEND) {
            px(canvas, paint, sx + f * 8 - 3, sy - 32, 6, 20, 0xFF7B8AA4.toInt())
            px(canvas, paint, sx + f * 8 - 2, sy - 30, 4, 16, 0xFFE0B454.toInt())
        } else {
            // Sword
            val swingY = if (e.aiState == EnemyAiState.ATTACK && !telegraph) sy - 24 else sy - 38
            px(canvas, paint, sx + f * 8, swingY, if (e.aiState == EnemyAiState.ATTACK && !telegraph) f * 16 else 3, 4, 0xFF9AA8BE.toInt())
        }
    }

    private fun drawBrambleArcher(
        canvas: Canvas, paint: Paint, sx: Int, sy: Int,
        e: EnemyInstance, stride: Int, flash: Boolean, telegraph: Boolean
    ) {
        val cloak = if (flash) 0xFFFFFFFF.toInt() else 0xFF214D3C.toInt()
        val hood = if (flash) 0xFFFFFFFF.toInt() else 0xFF17362A.toInt()
        val f = e.facing
        px(canvas, paint, sx - 4 + stride, sy - 13, 4, 13, 0xFF28201C.toInt())
        px(canvas, paint, sx + 1 - stride, sy - 13, 4, 13, 0xFF28201C.toInt())
        px(canvas, paint, sx - 6, sy - 30, 12, 18, cloak)
        px(canvas, paint, sx - 5, sy - 38, 10, 9, hood)
        px(canvas, paint, sx + f * 2, sy - 35, 2, 2, if (telegraph) 0xFFFFD15C.toInt() else 0xFF47E5FF.toInt())
        // Curved Bow
        px(canvas, paint, sx + f * 8, sy - 32, 3, 18, 0xFF9C7228.toInt())
        if (telegraph) {
            px(canvas, paint, sx + f * 4, sy - 24, f * 9, 2, 0xFFE0B454.toInt())
        }
    }

    private fun drawRootWarden(
        canvas: Canvas, paint: Paint, sx: Int, sy: Int,
        e: EnemyInstance, stride: Int, flash: Boolean, telegraph: Boolean, timeSec: Float
    ) {
        val bark = if (flash) 0xFFFFFFFF.toInt() else 0xFF3E2D24.toInt()
        val moss = if (flash) 0xFFFFFFFF.toInt() else 0xFF2E6B4B.toInt()
        val f = e.facing
        // Heavy Legs
        px(canvas, paint, sx - 10 + stride, sy - 18, 8, 18, bark)
        px(canvas, paint, sx + 2 - stride, sy - 18, 8, 18, bark)
        // Massive Torso & Moss Shoulders
        px(canvas, paint, sx - 14, sy - 44, 28, 26, bark)
        px(canvas, paint, sx - 16, sy - 46, 32, 9, moss)
        // Glowing Core
        val coreColor = if (telegraph || sin(timeSec * 5f) > 0.2f) 0xFFE0B454.toInt() else 0xFF47E5FF.toInt()
        px(canvas, paint, sx - 3, sy - 35, 6, 8, coreColor)
        // Crowned Head
        px(canvas, paint, sx - 7, sy - 55, 14, 11, bark)
        px(canvas, paint, sx + f * 2, sy - 50, 3, 3, if (telegraph) 0xFFFF4A60.toInt() else 0xFFE0B454.toInt())
        // Great Cleaver
        val cleaveX = if (e.aiState == EnemyAiState.ATTACK && !telegraph) sx + f * 14 else sx - f * 14
        val cleaveY = if (e.aiState == EnemyAiState.ATTACK && !telegraph) sy - 26 else sy - 52
        px(canvas, paint, cleaveX, cleaveY, 6, 26, 0xFF6B7990.toInt())
    }

    fun drawProjectiles(canvas: Canvas, paint: Paint, cameraX: Int, cameraY: Int, projectiles: List<ProjectileState>) {
        for (p in projectiles) {
            val sx = p.x.roundToInt() - cameraX
            val sy = p.y.roundToInt() - cameraY
            val dir = if (p.vx >= 0f) 1 else -1
            when (p.kind) {
                ProjectileKind.ARROW -> {
                    px(canvas, paint, sx - 5, sy - 1, 10, 2, 0xFFE0B454.toInt())
                    px(canvas, paint, sx + dir * 4, sy - 2, 3, 4, 0xFF47E5FF.toInt())
                }
                ProjectileKind.THORN_BOLT -> {
                    px(canvas, paint, sx - 6, sy - 3, 12, 6, 0xFF4F2B3F.toInt())
                    px(canvas, paint, sx - 4, sy - 2, 8, 4, 0xFFFF4A60.toInt())
                    px(canvas, paint, sx + dir * 3, sy - 1, 4, 2, 0xFFE0B454.toInt())
                }
                ProjectileKind.SHOCKWAVE -> {
                    px(canvas, paint, sx - 9, sy - 8, 18, 16, 0xFF235D43.toInt())
                    px(canvas, paint, sx - 6, sy - 11, 12, 18, 0xFF47E5FF.toInt())
                    px(canvas, paint, sx - 3, sy - 6, 6, 10, 0xFFD9FBFF.toInt())
                }
                ProjectileKind.ROOT_SPIKE -> {
                    px(canvas, paint, sx - 7, sy - 18, 14, 34, 0xFF3E2D24.toInt())
                    px(canvas, paint, sx - 4, sy - 24, 8, 36, 0xFF5D1D2C.toInt())
                    px(canvas, paint, sx - 2, sy - 26, 4, 16, 0xFFFF4A60.toInt())
                }
                ProjectileKind.ELEMENTAL_SPELL -> {
                    val primary = (p.element?.primaryColorHex ?: 0xFF47E5FF).toInt()
                    val glow = (p.element?.glowColorHex ?: 0xFFD9FBFF).toInt()
                    px(canvas, paint, sx - dir * 10, sy - 2, 10, 4, primary)
                    px(canvas, paint, sx - 6, sy - 5, 12, 10, primary)
                    px(canvas, paint, sx - 3, sy - 3, 7, 6, glow)
                }
            }
        }
    }

    fun drawKaelCombatGear(
        canvas: Canvas,
        paint: Paint,
        screenX: Int,
        screenY: Int,
        kael: KaelPhysicsState,
        equippedElement: MagicElement = MagicElement.FOREST
    ) {
        val f = kael.facing
        // Draw raised Shield during BLOCK
        if (kael.state == KaelState.BLOCK) {
            val parryActive = kael.parryWindowTimer > 0f
            val shieldBorder = if (parryActive) 0xFF47E5FF.toInt() else 0xFFE0B454.toInt()
            val shieldFill = if (parryActive) 0xFFD9FBFF.toInt() else 0xFF4C5970.toInt()
            val sx = screenX + f * 8 - 3
            px(canvas, paint, sx, screenY - 38, 6, 22, shieldBorder)
            px(canvas, paint, sx + 1, screenY - 36, 4, 18, shieldFill)
            if (parryActive) {
                px(canvas, paint, sx - 2, screenY - 40, 10, 2, 0xFF47E5FF.toInt())
            }
        }

        // Draw healing vial & emerald particles during HEALING
        if (kael.state == KaelState.HEALING) {
            px(canvas, paint, screenX + f * 6, screenY - 36, 4, 6, 0xFF5EE896.toInt())
            px(canvas, paint, screenX + f * 7, screenY - 38, 2, 2, 0xFFD9FBFF.toInt())
            val lift = (kael.stateTimer * 36f).roundToInt()
            px(canvas, paint, screenX - 10, screenY - 22 - lift, 3, 3, 0xFF5EE896.toInt())
            px(canvas, paint, screenX + 9, screenY - 28 - lift, 3, 3, 0xFF47E5FF.toInt())
        }

        // Draw elemental sigil burst during CAST_SPELL
        if (kael.state == KaelState.CAST_SPELL) {
            val primary = equippedElement.primaryColorHex.toInt()
            val glow = equippedElement.glowColorHex.toInt()
            val castX = screenX + f * 12
            px(canvas, paint, screenX + f * 5, screenY - 34, f * 7, 4, 0xFF7B8AA4.toInt())
            px(canvas, paint, castX - 4, screenY - 38, 8, 8, primary)
            px(canvas, paint, castX - 2, screenY - 36, 4, 4, glow)
        }

        // Draw extended sword blade during attack states
        if (kael.isAttacking) {
            val bladeColor = when (kael.state) {
                KaelState.SPECIAL_ARCANE, KaelState.COUNTER_ATTACK -> 0xFF47E5FF.toInt()
                KaelState.ATTACK_HEAVY -> 0xFFE0B454.toInt()
                else -> 0xFFE8F1FF.toInt()
            }
            if (kael.state == KaelState.ATTACK_DOWNWARD) {
                px(canvas, paint, screenX - 2, screenY - 12, 4, 22, bladeColor)
            } else {
                val len = if (kael.state == KaelState.SPECIAL_ARCANE) 34 else 24
                val bx = if (f > 0) screenX + 6 else screenX - 6 - len
                px(canvas, paint, bx, screenY - 28, len, 4, bladeColor)
            }
        }
    }

    fun drawSlashVfxs(canvas: Canvas, paint: Paint, cameraX: Int, cameraY: Int, vfxs: List<SlashVfx>) {
        for (vfx in vfxs) {
            val progress = (vfx.timer / vfx.duration).coerceIn(0f, 1f)
            val sx = vfx.x.roundToInt() - cameraX
            val sy = vfx.y.roundToInt() - cameraY
            val color = when (vfx.kind) {
                AttackKind.HEAVY -> 0xFFE0B454.toInt()
                AttackKind.COUNTER, AttackKind.SPECIAL_ARCANE -> 0xFF47E5FF.toInt()
                else -> 0xFFE8F5FF.toInt()
            }
            if (vfx.kind == AttackKind.DOWNWARD) {
                px(canvas, paint, sx - vfx.facing * 18 - 12, sy + 14, 24, 4, color)
                px(canvas, paint, sx - vfx.facing * 18 - 8, sy + 18, 16, 3, 0x9947E5FF.toInt())
            } else {
                val arcW = if (vfx.kind == AttackKind.SPECIAL_ARCANE) 36 else 22
                val arcH = ((1f - progress) * 24f).roundToInt().coerceAtLeast(4)
                val ax = if (vfx.facing > 0) sx else sx - arcW
                px(canvas, paint, ax, sy - arcH / 2, arcW, 3, color)
                px(canvas, paint, ax + vfx.facing * 4, sy - arcH / 2 + 5, arcW - 6, 2, 0xAA47E5FF.toInt())
            }
        }
    }

    fun drawFloatingTexts(canvas: Canvas, cameraX: Int, cameraY: Int, texts: List<FloatingCombatText>) {
        for (t in texts) {
            val sx = t.x - cameraX
            val sy = t.y - cameraY
            textPaint.color = 0xFF0C0F18.toInt()
            canvas.drawText(t.text, sx + 1f, sy + 1f, textPaint)
            textPaint.color = when {
                t.isParry -> 0xFF47E5FF.toInt()
                t.isCrit -> 0xFFE0B454.toInt()
                t.isHeal -> 0xFF5EE896.toInt()
                else -> 0xFFEDE6D6.toInt()
            }
            canvas.drawText(t.text, sx, sy, textPaint)
        }
    }
}
