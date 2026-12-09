package com.example.engine

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.roundToInt
import kotlin.math.sin

object BossPixelDrawer {

    private val ERUPTION_OFFSETS = intArrayOf(-44, 0, 44)

    private fun px(canvas: Canvas, paint: Paint, x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint)
    }

    fun drawBossAndArenaGate(
        canvas: Canvas,
        paint: Paint,
        cameraX: Int,
        cameraY: Int,
        boss: EldoriaBossState,
        timeSec: Float
    ) {
        // Arcane Barrier Gate at left entrance of Boss Sanctum when encounter is active
        if (boss.encounterActive && boss.isAlive) {
            val gx = boss.arenaGateX.roundToInt() - cameraX
            if (gx in -20..660) {
                val gateOuter = boss.elementTheme.primaryColorHex.toInt()
                val gateInner = boss.elementTheme.glowColorHex.toInt()
                val pulse = if (sin(timeSec * 8f) > 0f) gateOuter else (0x88000000.toInt() or (gateOuter and 0x00FFFFFF))
                px(canvas, paint, gx - 3, 120 - cameraY, 6, 176, pulse)
                px(canvas, paint, gx - 1, 120 - cameraY, 2, 176, gateInner)
            }
        }

        // Root Eruption ground fissure telegraph
        if (boss.isAlive && boss.aiState == BossAiState.ROOT_ERUPTION && !boss.hasTriggeredActionPayload) {
            val baseX = boss.eruptTargetX.roundToInt() - cameraX
            val gy = PixelViewportConfig.GROUND_Y.roundToInt() - cameraY
            val warnColor = if (((boss.stateTimer * 20f).toInt() % 2) == 0) 0xFFFF4A60.toInt() else 0xFFE0B454.toInt()
            for (off in ERUPTION_OFFSETS) {
                val tx = baseX + off
                if (tx in -24..664) {
                    px(canvas, paint, tx - 10, gy - 4, 20, 4, warnColor)
                    px(canvas, paint, tx - 2, gy - 10, 4, 6, 0xFFFFD15C.toInt())
                }
            }
        }

        val sx = boss.x.roundToInt() - cameraX
        val sy = boss.y.roundToInt() - cameraY
        if (sx < -120 || sx > 760) return

        if (!boss.isAlive) {
            // Defeated petrified colossus core & fallen antlers
            px(canvas, paint, sx - 28, sy - 14, 56, 14, 0xFF28201E.toInt())
            px(canvas, paint, sx - 20, sy - 20, 40, 8, 0xFF3E3129.toInt())
            px(canvas, paint, sx - 5, sy - 24, 10, 10, 0xFF47E5FF.toInt())
            px(canvas, paint, sx - 3, sy - 22, 6, 6, 0xFFD9FBFF.toInt())
            return
        }

        val flash = boss.hitFlashTimer > 0f
        val baseBody = when (boss.elementTheme) {
            MagicElement.ICE -> 0xFF1F3B57.toInt()
            MagicElement.ASH -> 0xFF2B1312.toInt()
            MagicElement.SHADOW -> 0xFF1A102A.toInt()
            MagicElement.ARCANE -> 0xFF2C223B.toInt()
            else -> 0xFF2E221D.toInt()
        }
        val baseLight = when (boss.elementTheme) {
            MagicElement.ICE -> 0xFF3E709C.toInt()
            MagicElement.ASH -> 0xFF52221C.toInt()
            MagicElement.SHADOW -> 0xFF352052.toInt()
            MagicElement.ARCANE -> 0xFF5C4775.toInt()
            else -> 0xFF4A362D.toInt()
        }
        val bark = if (flash) 0xFFFFFFFF.toInt() else baseBody
        val barkLight = if (flash) 0xFFFFFFFF.toInt() else baseLight
        val themePrimary = boss.elementTheme.primaryColorHex.toInt()
        val themeGlow = boss.elementTheme.glowColorHex.toInt()
        val moss = if (flash) 0xFFFFFFFF.toInt() else when (boss.phase) {
            BossPhase.PHASE_1 -> if (boss.elementTheme == MagicElement.FOREST) 0xFF235D43.toInt() else themePrimary
            BossPhase.PHASE_2 -> 0xFF4F2B3F.toInt()
            BossPhase.PHASE_3 -> 0xFF5D1D2C.toInt()
        }
        val coreGlow = when (boss.phase) {
            BossPhase.PHASE_1 -> if (sin(timeSec * 4f) > 0f) themeGlow else themePrimary
            BossPhase.PHASE_2 -> if (sin(timeSec * 7f) > 0f) 0xFFE0B454.toInt() else themePrimary
            BossPhase.PHASE_3 -> if (sin(timeSec * 11f) > 0f) 0xFFFF4A60.toInt() else themeGlow
        }

        val f = boss.facing
        val stride = if (kotlin.math.abs(boss.vx) > 4f) (sin(boss.animTimer * 8f) * 4f).roundToInt() else 0
        val breath = (sin(timeSec * 2.8f) * 2f).roundToInt()

        // Ground shadow
        if (boss.y >= PixelViewportConfig.GROUND_Y - 2f) {
            px(canvas, paint, sx - 28, sy - 3, 56, 4, 0x99080A12.toInt())
        }

        // Massive Root Legs
        px(canvas, paint, sx - 18 + stride, sy - 32, 12, 32, bark)
        px(canvas, paint, sx + 6 - stride, sy - 32, 12, 32, bark)
        px(canvas, paint, sx - 20 + stride, sy - 8, 15, 8, barkLight)
        px(canvas, paint, sx + 5 - stride, sy - 8, 15, 8, barkLight)

        // Towering Trunk & Armored Rib Plates
        px(canvas, paint, sx - 22, sy - 76 + breath, 44, 46, bark)
        px(canvas, paint, sx - 18, sy - 72 + breath, 36, 38, barkLight)
        px(canvas, paint, sx - 26, sy - 80 + breath, 52, 14, moss)

        // Glowing Arcane Rune Core inside chest
        px(canvas, paint, sx - 8, sy - 64 + breath, 16, 20, 0xFF121824.toInt())
        px(canvas, paint, sx - 6, sy - 61 + breath, 12, 14, coreGlow)
        px(canvas, paint, sx - 3, sy - 58 + breath, 6, 8, 0xFFFFFFFF.toInt())

        // Horned Head & Crowned Antlers (~104px total height)
        px(canvas, paint, sx - 12, sy - 94 + breath, 24, 18, bark)
        px(canvas, paint, sx - 20, sy - 104 + breath, 6, 14, moss)
        px(canvas, paint, sx + 14, sy - 104 + breath, 6, 14, moss)
        px(canvas, paint, sx - 6, sy - 102 + breath, 12, 6, 0xFFE0B454.toInt())
        // Glowing boss eyes
        px(canvas, paint, sx + f * 3 - 4, sy - 87 + breath, 4, 3, coreGlow)
        px(canvas, paint, sx + f * 3 + 2, sy - 87 + breath, 4, 3, coreGlow)

        // Great Root Cleaver Arm (Telegraph & Active Swing)
        val isTelegraph = (boss.aiState == BossAiState.CLEAVE_SWEEP && boss.stateTimer < 0.48f) ||
            (boss.aiState == BossAiState.LEAP_SLAM && boss.stateTimer < 0.34f)
        val isSwinging = boss.aiState == BossAiState.CLEAVE_SWEEP && !isTelegraph && boss.stateTimer < 0.72f

        if (isSwinging) {
            px(canvas, paint, sx + f * 16, sy - 54, f * 48, 12, 0xFF7D8FA8.toInt())
            px(canvas, paint, sx + f * 22, sy - 50, f * 40, 4, coreGlow)
        } else {
            val liftY = if (isTelegraph) sy - 106 else sy - 74 + breath
            val armX = if (f > 0) sx + 18 else sx - 28
            px(canvas, paint, armX, liftY, 10, 40, barkLight)
            px(canvas, paint, armX + 1, liftY + 18, 8, 28, if (isTelegraph) 0xFFFFD15C.toInt() else 0xFF6B7990.toInt())
        }

        // Stagger visual stars & Roar aura
        if (boss.aiState == BossAiState.STAGGER) {
            val orb = (sin(timeSec * 12f) * 12f).roundToInt()
            px(canvas, paint, sx + orb - 3, sy - 110, 6, 6, 0xFFE0B454.toInt())
            px(canvas, paint, sx - orb - 3, sy - 110, 6, 6, 0xFF47E5FF.toInt())
        } else if (boss.aiState == BossAiState.INTRO_ROAR || boss.aiState == BossAiState.PHASE_TRANSITION) {
            val pulseR = ((boss.stateTimer * 60f) % 24f).roundToInt()
            px(canvas, paint, sx - 28 - pulseR, sy - 70, 4, 40, coreGlow)
            px(canvas, paint, sx + 24 + pulseR, sy - 70, 4, 40, coreGlow)
        }
    }
}
