package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class EldoriaPixelRenderer {

    private val bitmap: Bitmap = createBitmap(
        PixelViewportConfig.VIRTUAL_WIDTH,
        PixelViewportConfig.VIRTUAL_HEIGHT,
        Bitmap.Config.ARGB_8888
    )
    private val canvas = Canvas(bitmap)
    val imageBitmap: ImageBitmap = bitmap.asImageBitmap()

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        style = Paint.Style.FILL
    }

    private data class Firefly(val baseX: Float, val baseY: Float, val speed: Float, val phase: Float)

    private val fireflies = List(26) { index ->
        Firefly(
            baseX = ((index * 79) % 1880).toFloat(),
            baseY = (120 + (index * 37) % 165).toFloat(),
            speed = 0.6f + (index % 5) * 0.22f,
            phase = index * 0.85f
        )
    }

    private val forestSkyBands = intArrayOf(
        0xFF0A0D18.toInt(),
        0xFF0E1324.toInt(),
        0xFF141B30.toInt(),
        0xFF1D243C.toInt(),
        0xFF282B42.toInt(),
        0xFF392E44.toInt(),
        0xFF4D3442.toInt()
    )
    private val caveBands = intArrayOf(
        0xFF070A14.toInt(),
        0xFF0A1020.toInt(),
        0xFF0E172E.toInt(),
        0xFF13203A.toInt(),
        0xFF182744.toInt()
    )
    private val swampSkyBands = intArrayOf(
        0xFF0B0B16.toInt(),
        0xFF121324.toInt(),
        0xFF1A1B32.toInt(),
        0xFF23253E.toInt(),
        0xFF1D2D34.toInt()
    )

    private val ridgeHeightsSeed3 = IntArray(512) { col ->
        ((sin((col * 0.09f + 3f).toDouble()) * 26.0) +
            (cos((col * 0.21f - 3f).toDouble()) * 14.0)).roundToInt()
    }
    private val ridgeHeightsSeed7 = IntArray(512) { col ->
        ((sin((col * 0.09f + 7f).toDouble()) * 26.0) +
            (cos((col * 0.21f - 7f).toDouble()) * 14.0)).roundToInt()
    }

    private val starX = IntArray(42) { idx -> (idx * 173 + 29) % 640 }
    private val starY = IntArray(42) { idx -> (idx * 53 + 11) % 135 }
    private val starTier = IntArray(42) { idx -> idx % 3 }

    fun renderFrame(
        cameraX: Int,
        cameraY: Int,
        timeSec: Float,
        level: EldoriaLevel,
        kael: KaelPhysicsState?,
        enemies: List<EnemyInstance> = emptyList(),
        boss: EldoriaBossState? = null,
        walls: List<BreakableWall> = level.breakableWalls,
        openedChests: Set<String> = emptySet(),
        questStatus: QuestStatus = QuestStatus.NOT_STARTED,
        equippedElement: MagicElement = MagicElement.FOREST,
        projectiles: List<ProjectileState> = emptyList(),
        slashVfxs: List<SlashVfx> = emptyList(),
        floatingTexts: List<FloatingCombatText> = emptyList(),
        showParallaxGridOverlay: Boolean = false
    ) {
        when (level.regionId) {
            RegionId.ELDORIA_FOREST -> {
                drawSkyAndMoon(timeSec)
                drawMountainRidge(cameraX, factor = 0.14f, baseColor = 0xFF1A2236.toInt(), ridgeBaseY = 195, seed = 3)
                drawMountainRidge(cameraX, factor = 0.26f, baseColor = 0xFF152934.toInt(), ridgeBaseY = 222, seed = 7)
                drawDistantRuinsAndPines(cameraX, factor = 0.42f, timeSec = timeSec)
                drawMidgroundForest(cameraX, factor = 0.68f, timeSec = timeSec)
            }
            RegionId.CRYSTAL_MINES -> drawCrystalMinesBackdrop(cameraX, timeSec)
            RegionId.SWAMP_OF_SOULS -> drawSwampBackdrop(cameraX, timeSec)
            RegionId.FROZEN_MOUNTAINS -> BiomeBackdropDrawer.drawFrozenMountainsBackdrop(canvas, paint, cameraX, timeSec)
            RegionId.ASHEN_KINGDOM -> BiomeBackdropDrawer.drawAshenKingdomBackdrop(canvas, paint, cameraX, timeSec)
            RegionId.CASTLE_OF_SHADOWS -> BiomeBackdropDrawer.drawCastleOfShadowsBackdrop(canvas, paint, cameraX, timeSec)
            RegionId.THE_LOST_KINGDOM -> BiomeBackdropDrawer.drawLostKingdomBackdrop(canvas, paint, cameraX, timeSec)
        }
        drawLevelGeometryAndInteractables(cameraX, cameraY, timeSec, level, kael, walls, openedChests, questStatus, boss)

        if (enemies.isNotEmpty()) {
            CombatPixelDrawer.drawEnemies(canvas, paint, cameraX, cameraY, enemies, timeSec, level.regionId)
        }
        if (boss != null && RegionalBossFactory.hasBoss(level.regionId)) {
            BossPixelDrawer.drawBossAndArenaGate(canvas, paint, cameraX, cameraY, boss, timeSec)
        }

        if (kael != null) {
            for (ghost in kael.afterimages) {
                drawKaelAfterimage(
                    screenX = ghost.x.roundToInt() - cameraX,
                    screenY = ghost.y.roundToInt() - cameraY,
                    facing = ghost.facing,
                    alpha = ghost.alpha
                )
            }

            val blinkVisible = kael.invulnTimer <= 0f || kael.state == KaelState.DEAD ||
                ((kael.invulnTimer * 18f).toInt() % 2 == 0)
            if (blinkVisible) {
                val sx = kael.x.roundToInt() - cameraX
                val sy = kael.y.roundToInt() - cameraY
                drawKaelAnimated(screenX = sx, screenY = sy, kael = kael, timeSec = timeSec)
                CombatPixelDrawer.drawKaelCombatGear(canvas, paint, sx, sy, kael, equippedElement)
            }

            val nearby = kael.nearbyInteractable
            if (nearby != null && kael.state != KaelState.DEAD) {
                val bob = (sin(timeSec * 5f) * 2f).roundToInt()
                val pxX = nearby.x.roundToInt() - cameraX
                val pxY = nearby.y.roundToInt() - cameraY - 78 + bob
                if (pxX in -20..660) {
                    px(pxX - 9, pxY - 9, 18, 16, 0xE6141926.toInt())
                    px(pxX - 9, pxY - 9, 18, 2, 0xFFE0B454.toInt())
                    px(pxX - 9, pxY + 5, 18, 2, 0xFFE0B454.toInt())
                    px(pxX - 9, pxY - 9, 2, 16, 0xFFE0B454.toInt())
                    px(pxX + 7, pxY - 9, 2, 16, 0xFFE0B454.toInt())
                    px(pxX - 2, pxY - 4, 4, 6, 0xFF47E5FF.toInt())
                    px(pxX - 1, pxY - 5, 2, 8, 0xFFD9FBFF.toInt())
                }
            }
        }

        if (projectiles.isNotEmpty()) {
            CombatPixelDrawer.drawProjectiles(canvas, paint, cameraX, cameraY, projectiles)
        }
        if (slashVfxs.isNotEmpty()) {
            CombatPixelDrawer.drawSlashVfxs(canvas, paint, cameraX, cameraY, slashVfxs)
        }
        drawForegroundMistAndFireflies(cameraX, timeSec, level.regionId)
        if (floatingTexts.isNotEmpty()) {
            CombatPixelDrawer.drawFloatingTexts(canvas, cameraX, cameraY, floatingTexts)
        }

        if (showParallaxGridOverlay) {
            drawTileGridOverlay(cameraX)
        }
    }

    private fun px(x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint)
    }

    private fun drawSkyAndMoon(timeSec: Float) {
        val bandHeight = 28
        for (i in forestSkyBands.indices) {
            px(0, i * bandHeight, 640, bandHeight + 2, forestSkyBands[i])
        }
        px(0, forestSkyBands.size * bandHeight, 640, 360 - forestSkyBands.size * bandHeight, 0xFF19242D.toInt())

        for (i in starX.indices) {
            val sx = starX[i]
            val tier = starTier[i]
            val twinkle = sin(timeSec * (1.5f + tier) + sx * 0.1f)
            val color = when {
                twinkle > 0.6f -> 0xFFE8F5FF.toInt()
                tier == 0 -> 0xFF8AA4C8.toInt()
                else -> 0xFF4F6488.toInt()
            }
            px(sx, starY[i], 1, 1, color)
        }

        val moonX = 524
        val moonY = 44
        px(moonX + 4, moonY, 12, 2, 0xFFF2E6C8.toInt())
        px(moonX + 2, moonY + 2, 16, 4, 0xFFF2E6C8.toInt())
        px(moonX, moonY + 6, 18, 8, 0xFFF2E6C8.toInt())
        px(moonX + 2, moonY + 14, 16, 4, 0xFFF2E6C8.toInt())
        px(moonX + 4, moonY + 18, 12, 2, 0xFFF2E6C8.toInt())
        px(moonX + 6, moonY + 3, 10, 12, 0xFF0E1324.toInt())
        px(moonX + 8, moonY + 2, 8, 14, 0xFF0E1324.toInt())
    }

    private fun drawMountainRidge(cameraX: Int, factor: Float, baseColor: Int, ridgeBaseY: Int, seed: Int) {
        val scroll = (cameraX * factor).roundToInt()
        val lut = if (seed == 3) ridgeHeightsSeed3 else ridgeHeightsSeed7
        val span = 48
        for (screenX in 0 until 640 step 4) {
            val worldCol = (screenX + scroll) / 4
            val h1 = lut[worldCol and 511]
            val peakY = (ridgeBaseY - h1).coerceIn(90, 290)
            px(screenX, peakY, 4, 360 - peakY, baseColor)
            if (worldCol % span < 8) {
                px(screenX, peakY, 4, 2, 0xFF2B3A54.toInt())
            }
        }
    }

    private fun drawDistantRuinsAndPines(cameraX: Int, factor: Float, timeSec: Float) {
        val scroll = (cameraX * factor).roundToInt()
        val repeatW = 320
        val startTile = (scroll / repeatW) - 1
        for (tile in startTile..(startTile + 3)) {
            val baseX = tile * repeatW - scroll
            px(baseX + 52, 178, 14, 118, 0xFF1A2A34.toInt())
            px(baseX + 106, 188, 14, 108, 0xFF1A2A34.toInt())
            px(baseX + 48, 170, 76, 10, 0xFF20343E.toInt())
            drawPineSilhouette(baseX + 180, 296, 116, 0xFF122628.toInt())
            drawPineSilhouette(baseX + 230, 296, 134, 0xFF0F2023.toInt())
            drawPineSilhouette(baseX + 282, 296, 98, 0xFF122628.toInt())

            val pulse = if (sin(timeSec * 2f + tile) > 0f) 0xFF39D8F0.toInt() else 0xFF1E7E94.toInt()
            px(baseX + 82, 162, 4, 8, pulse)
        }
    }

    private fun drawPineSilhouette(centerX: Int, groundY: Int, height: Int, color: Int) {
        px(centerX - 3, groundY - height / 3, 6, height / 3, color)
        val tiers = 5
        for (t in 0 until tiers) {
            val tierY = groundY - height + (t * (height * 0.65f / tiers)).roundToInt()
            val halfW = 8 + t * 6
            px(centerX - halfW, tierY, halfW * 2, 14, color)
            px(centerX - halfW / 2, tierY - 6, halfW, 6, color)
        }
    }

    private fun drawMidgroundForest(cameraX: Int, factor: Float, timeSec: Float) {
        val scroll = (cameraX * factor).roundToInt()
        val repeatW = 240
        val startTile = (scroll / repeatW) - 1
        for (tile in startTile..(startTile + 4)) {
            val baseX = tile * repeatW - scroll
            val tx = baseX + 44
            px(tx, 108, 18, 188, 0xFF1F1B24.toInt())
            px(tx + 3, 108, 5, 188, 0xFF332933.toInt())
            for (tier in 0 until 5) {
                val y = 78 + tier * 30
                val w = 22 + tier * 10
                px(tx + 9 - w, y, w * 2, 18, 0xFF173D35.toInt())
                px(tx + 9 - w + 4, y + 2, (w * 2) - 12, 6, 0xFF235948.toInt())
            }

            val mx = baseX + 156
            px(mx, 206, 26, 90, 0xFF2A3442.toInt())
            px(mx + 2, 208, 8, 86, 0xFF3B4859.toInt())
            px(mx - 2, 204, 30, 6, 0xFF326D4D.toInt())
            val runeColor = if (sin((timeSec * 2.6f + tile).toDouble()) > 0.1) 0xFF47E5FF.toInt() else 0xFF1D7A90.toInt()
            px(mx + 11, 224, 4, 10, runeColor)
            px(mx + 9, 240, 8, 4, runeColor)
        }
    }

    private fun drawLevelGeometryAndInteractables(
        cameraX: Int,
        cameraY: Int,
        timeSec: Float,
        level: EldoriaLevel,
        kael: KaelPhysicsState?,
        walls: List<BreakableWall>,
        openedChests: Set<String>,
        questStatus: QuestStatus,
        boss: EldoriaBossState?
    ) {
        // Decorative Archway behind center ruins in Eldoria Forest
        if (level.regionId == RegionId.ELDORIA_FOREST) {
            drawStoneArchway(640 - cameraX, PixelViewportConfig.GROUND_Y.roundToInt() - cameraY)
        }

        val biome = BiomeBackdropDrawer.paletteFor(level.regionId)
        val topTrimColor = biome.topTrim
        val topHighlightColor = biome.topHighlight
        val subTrimColor = biome.subTrim

        // Render all platforms
        for (plat in level.platforms) {
            val sx = plat.x.roundToInt() - cameraX
            val sy = plat.y.roundToInt() - cameraY
            val pw = plat.width.roundToInt()
            val ph = plat.height.roundToInt()
            if (sx + pw < -16 || sx > 656) continue

            if (plat.isOneWay) {
                px(sx, sy, pw, ph, 0xFF3A4458.toInt())
                px(sx, sy, pw, 3, topTrimColor)
                px(sx + 2, sy + 4, pw - 4, 4, 0xFF4C5970.toInt())
                for (bx in 0 until pw step 16) {
                    px(sx + bx, sy + 3, 1, ph - 3, 0xFF1E2430.toInt())
                    if ((bx / 16) % 2 == 0) {
                        px(sx + bx + 4, sy + ph, 4, 4, subTrimColor)
                    }
                }
            } else {
                val tileSize = 16
                val cols = (pw / tileSize).coerceAtLeast(1)
                for (c in 0 until cols) {
                    val tx = sx + c * tileSize
                    if (tx + tileSize < -16 || tx > 656) continue
                    px(tx, sy, tileSize, 4, topTrimColor)
                    px(tx + ((c * 3) % 6), sy - 2, 2, 2, topHighlightColor)
                    px(tx, sy + 4, tileSize, 3, subTrimColor)

                    val alt = (c % 2 == 0)
                    px(tx, sy + 7, tileSize, (ph - 7).coerceAtLeast(8), if (alt) 0xFF282F3D.toInt() else 0xFF232936.toInt())
                    px(tx + 1, sy + 8, tileSize - 3, 4, 0xFF384254.toInt())
                    if (ph > 24) {
                        px(tx, sy + 21, tileSize, ph - 21, 0xFF161B26.toInt())
                        px(tx + 2, sy + 23, 6, 6, 0xFF1E2534.toInt())
                    }
                }
            }
        }

        // Render Region-Themed Pit Hazards
        for (hazard in level.hazards) {
            val sx = hazard.x.roundToInt() - cameraX
            val sy = hazard.y.roundToInt() - cameraY
            val hw = hazard.width.roundToInt()
            if (sx + hw < -16 || sx > 656) continue

            px(sx, sy + 8, hw, 36, biome.pitBg)
            for (tx in 0 until hw step 10) {
                px(sx + tx + 2, sy, 6, 12, biome.spikeBase)
                px(sx + tx + 4, sy - 4, 2, 6, biome.spikeTip)
            }
        }

        // Render Breakable Secret Walls
        for (wall in walls) {
            val sx = wall.x.roundToInt() - cameraX
            val sy = wall.y.roundToInt() - cameraY
            val ww = wall.width.roundToInt()
            val wh = wall.height.roundToInt()
            if (sx + ww < -20 || sx > 660) continue

            if (wall.isBroken) {
                px(sx, sy + wh - 6, ww, 6, 0xFF282F3D.toInt())
                px(sx + 4, sy + wh - 9, 6, 3, 0xFF3A4458.toInt())
            } else {
                px(sx, sy, ww, wh, 0xFF2B3446.toInt())
                px(sx + 2, sy + 2, ww - 4, wh - 4, 0xFF39455B.toInt())
                val crackColor = if (sin(timeSec * 3.5f) > 0f) topHighlightColor else topTrimColor
                px(sx + ww / 2 - 1, sy + 8, 2, 16, crackColor)
                px(sx + ww / 2 - 3, sy + 22, 6, 3, crackColor)
                px(sx + ww / 2 + 1, sy + 25, 2, 18, crackColor)
            }
        }

        // Render Interactables
        for (item in level.interactables) {
            val sx = item.x.roundToInt() - cameraX
            val sy = item.y.roundToInt() - cameraY
            if (sx < -60 || sx > 700) continue
            when (item.type) {
                InteractableType.CHECKPOINT_OBELISK -> {
                    val isActive = kael?.activeCheckpointId == item.id
                    drawSanctuaryObelisk(sx, sy, timeSec, isActive)
                }
                InteractableType.LORE_TABLET -> drawLoreTablet(sx, sy, timeSec)
                InteractableType.TREASURE_CHEST -> drawCrystalShrine(sx, sy, timeSec, openedChests.contains(item.id))
                InteractableType.NPC_LYRA -> drawNpcLyra(sx, sy, timeSec, questStatus)
                InteractableType.CRYSTAL_ALTAR -> {
                    val isPurified = if (RegionalBossFactory.hasBoss(level.regionId)) {
                        boss?.isAlive == false
                    } else true
                    drawCrystalAltar(sx, sy, timeSec, isPurified)
                }
                InteractableType.REGION_PORTAL -> drawRegionPortal(sx, sy, timeSec, item.targetRegionId)
            }
        }
    }

    private fun drawCrystalMinesBackdrop(cameraX: Int, timeSec: Float) {
        val bandH = 44
        for (i in caveBands.indices) {
            px(0, i * bandH, 640, bandH + 2, caveBands[i])
        }
        px(0, caveBands.size * bandH, 640, 360 - caveBands.size * bandH, 0xFF111B2E.toInt())

        // Subterranean stalactites & ceiling crystal clusters (parallax 0.20)
        val scrollFar = (cameraX * 0.20f).roundToInt()
        val spanFar = 160
        val startFar = (scrollFar / spanFar) - 1
        for (tile in startFar..(startFar + 5)) {
            val bx = tile * spanFar - scrollFar
            px(bx + 18, 0, 18, 42, 0xFF090D18.toInt())
            px(bx + 24, 42, 6, 18, 0xFF090D18.toInt())
            px(bx + 92, 0, 24, 54, 0xFF0B1120.toInt())
            px(bx + 100, 54, 8, 22, 0xFF1A5A7A.toInt())
            val glint = if (sin(timeSec * 3f + tile) > 0.2f) 0xFF47E5FF.toInt() else 0xFF1E7E9A.toInt()
            px(bx + 102, 58, 4, 14, glint)
        }

        // Midground cavern pillars & glowing quartz veins (parallax 0.55)
        val scrollMid = (cameraX * 0.55f).roundToInt()
        val spanMid = 220
        val startMid = (scrollMid / spanMid) - 1
        for (tile in startMid..(startMid + 4)) {
            val bx = tile * spanMid - scrollMid
            px(bx + 36, 56, 28, 240, 0xFF162138.toInt())
            px(bx + 40, 56, 8, 240, 0xFF21314F.toInt())
            val vein = if (sin(timeSec * 2.4f + tile) > 0f) 0xFF47E5FF.toInt() else 0xFF7B5CFF.toInt()
            px(bx + 44, 128, 6, 26, vein)
            px(bx + 48, 188, 10, 18, vein)
            px(bx + 148, 232, 16, 64, 0xFF1D4F72.toInt())
            px(bx + 152, 220, 8, 76, 0xFF47E5FF.toInt())
        }
    }

    private fun drawSwampBackdrop(cameraX: Int, timeSec: Float) {
        val bandH = 44
        for (i in swampSkyBands.indices) {
            px(0, i * bandH, 640, bandH + 2, swampSkyBands[i])
        }
        px(0, swampSkyBands.size * bandH, 640, 360 - swampSkyBands.size * bandH, 0xFF152328.toInt())

        // Eerie ghostly moon halo
        px(468, 36, 24, 24, 0x338C6EFF)
        px(474, 42, 12, 12, 0xFFD4C8FF.toInt())

        // Distant crooked marsh silhouettes (parallax 0.35)
        val scrollFar = (cameraX * 0.35f).roundToInt()
        val spanFar = 200
        val startFar = (scrollFar / spanFar) - 1
        for (tile in startFar..(startFar + 4)) {
            val bx = tile * spanFar - scrollFar
            px(bx + 40, 124, 12, 172, 0xFF161E24.toInt())
            px(bx + 20, 140, 52, 10, 0xFF1B272D.toInt())
            px(bx + 130, 152, 16, 144, 0xFF151C22.toInt())
            px(bx + 114, 166, 48, 8, 0xFF1D2B2F.toInt())
        }

        // Midground hanging moss & sunken crypt spires (parallax 0.65)
        val scrollMid = (cameraX * 0.65f).roundToInt()
        val spanMid = 240
        val startMid = (scrollMid / spanMid) - 1
        for (tile in startMid..(startMid + 4)) {
            val bx = tile * spanMid - scrollMid
            px(bx + 62, 178, 22, 118, 0xFF242336.toInt())
            px(bx + 58, 174, 30, 6, 0xFF393654.toInt())
            val wisp = if (sin(timeSec * 3.1f + tile) > 0f) 0xFF8C6EFF.toInt() else 0xFF3FD982.toInt()
            px(bx + 70, 206, 6, 10, wisp)
            px(bx + 178, 130, 14, 166, 0xFF1E2626.toInt())
            px(bx + 162, 144, 6, 42, 0xFF2B4D3E.toInt())
            px(bx + 194, 150, 6, 34, 0xFF2B4D3E.toInt())
        }
    }

    private fun drawRegionPortal(sx: Int, groundY: Int, timeSec: Float, targetRegion: RegionId?) {
        val outerColor = (targetRegion?.accentColorHex ?: 0xFF47E5FF).toInt()
        val innerGlow = targetRegion?.let { BiomeBackdropDrawer.paletteFor(it).portalGlow } ?: 0xFFD9FBFF.toInt()
        // Stone portal pillars & lintel
        px(sx - 20, groundY - 68, 8, 68, 0xFF2A3244.toInt())
        px(sx + 12, groundY - 68, 8, 68, 0xFF2A3244.toInt())
        px(sx - 22, groundY - 76, 44, 10, 0xFF3A4458.toInt())
        // Swirling energy core
        val pulse = (sin(timeSec * 5f) * 2f).roundToInt()
        px(sx - 11, groundY - 64, 22, 62, outerColor)
        px(sx - 6 + pulse / 2, groundY - 56, 12, 48, innerGlow)
        px(sx - 2, groundY - 46 - pulse, 4, 28, 0xFFFFFFFF.toInt())
    }

    private fun drawCrystalAltar(sx: Int, groundY: Int, timeSec: Float, purified: Boolean) {
        px(sx - 24, groundY - 12, 48, 12, 0xFF363F52.toInt())
        px(sx - 16, groundY - 22, 32, 10, 0xFF47546C.toInt())
        val floatY = (sin(timeSec * 3.4f) * 4f).roundToInt()
        val cy = groundY - 58 + floatY
        val outer = if (purified) 0xFF47E5FF.toInt() else 0xFF5D2134.toInt()
        val inner = if (purified) 0xFFD9FBFF.toInt() else 0xFFFF4A60.toInt()
        px(sx - 7, cy, 14, 24, outer)
        px(sx - 4, cy - 4, 8, 32, inner)
        px(sx - 10, groundY - 24, 20, 3, if (purified) 0xFFE0B454.toInt() else 0xFF7D243C.toInt())
    }

    private fun drawSanctuaryObelisk(sx: Int, groundY: Int, timeSec: Float, isActive: Boolean) {
        px(sx - 18, groundY - 12, 36, 12, 0xFF363F52.toInt())
        px(sx - 12, groundY - 62, 24, 50, 0xFF2A3244.toInt())
        px(sx - 10, groundY - 60, 6, 46, 0xFF3D4960.toInt())
        px(sx - 14, groundY - 14, 28, 3, 0xFF3B7D4F.toInt())

        val floatY = (sin(timeSec * 3.0f) * 3f).roundToInt()
        val cy = groundY - 82 + floatY
        val outerColor = if (isActive) 0xFF1995B5.toInt() else 0xFF425068.toInt()
        val innerColor = if (isActive) 0xFF47E5FF.toInt() else 0xFF7D8FA8.toInt()
        px(sx - 4, cy, 8, 14, outerColor)
        px(sx - 2, cy - 3, 4, 20, innerColor)
        if (isActive) {
            px(sx - 1, cy + 2, 2, 8, 0xFFD9FBFF.toInt())
            px(sx - 3, groundY - 40, 6, 8, 0xFF47E5FF.toInt())
        }
    }

    private fun drawLoreTablet(sx: Int, groundY: Int, timeSec: Float) {
        px(sx - 12, groundY - 34, 24, 34, 0xFF2F384A.toInt())
        px(sx - 10, groundY - 36, 20, 4, 0xFF445269.toInt())
        val glow = if (sin(timeSec * 2.5f) > 0f) 0xFFE0B454.toInt() else 0xFF9C7228.toInt()
        px(sx - 6, groundY - 26, 12, 2, glow)
        px(sx - 6, groundY - 20, 10, 2, glow)
        px(sx - 6, groundY - 14, 12, 2, glow)
    }

    private fun drawStoneArchway(sx: Int, groundY: Int) {
        if (sx < -120 || sx > 760) return
        px(sx, groundY - 96, 18, 96, 0xFF2C3444.toInt())
        px(sx + 68, groundY - 88, 18, 88, 0xFF2C3444.toInt())
        px(sx - 6, groundY - 106, 96, 12, 0xFF3A4458.toInt())
        px(sx + 4, groundY - 108, 22, 4, 0xFF4EA260.toInt())
        px(sx + 54, groundY - 108, 18, 4, 0xFF3B7D4F.toInt())
    }

    private fun drawCrystalShrine(sx: Int, groundY: Int, timeSec: Float, isOpened: Boolean) {
        px(sx - 20, groundY - 8, 40, 8, 0xFF353E50.toInt())
        if (isOpened) {
            px(sx - 10, groundY - 17, 20, 9, 0xFF5A391E.toInt())
            px(sx - 10, groundY - 25, 20, 4, 0xFFE0B454.toInt())
            px(sx - 6, groundY - 19, 12, 3, 0xFF47E5FF.toInt())
        } else {
            px(sx - 10, groundY - 22, 20, 14, 0xFF7B4F28.toInt())
            px(sx - 10, groundY - 22, 20, 3, 0xFFE0B454.toInt())
            px(sx - 2, groundY - 19, 4, 5, 0xFFE0B454.toInt())
        }
        val glow = if (sin(timeSec * 4f) > 0f) 0xFF47E5FF.toInt() else 0xFF24B5D4.toInt()
        px(sx + 16, groundY - 18, 5, 18, glow)
        px(sx + 22, groundY - 12, 4, 12, 0xFF1E7B94.toInt())
    }

    private fun drawNpcLyra(sx: Int, groundY: Int, timeSec: Float, questStatus: QuestStatus) {
        val breath = if (sin(timeSec * 2.8f) > 0.25f) 1 else 0
        px(sx - 8, groundY - 2, 16, 2, 0x88090C14.toInt())
        // Emerald forest ranger cloak & tunic
        px(sx - 5, groundY - 14, 4, 14, 0xFF2A211D.toInt())
        px(sx + 1, groundY - 14, 4, 14, 0xFF2A211D.toInt())
        px(sx - 7, groundY - 36 + breath, 14, 24, 0xFF245E48.toInt())
        px(sx - 5, groundY - 34 + breath, 10, 10, 0xFFE0B454.toInt())
        // Hood & face
        px(sx - 5, groundY - 46 + breath, 10, 10, 0xFFD9B99B.toInt())
        px(sx - 6, groundY - 48 + breath, 12, 6, 0xFF1C4738.toInt())
        px(sx - 3, groundY - 42 + breath, 2, 2, 0xFF47E5FF.toInt())
        // Staff
        px(sx + 8, groundY - 44 + breath, 2, 44, 0xFF7B4F28.toInt())
        px(sx + 7, groundY - 48 + breath, 4, 5, 0xFF47E5FF.toInt())

        // Quest indicator (! or ?)
        if (questStatus == QuestStatus.NOT_STARTED || questStatus == QuestStatus.READY_TO_TURN_IN) {
            val bob = (sin(timeSec * 4.5f) * 2f).roundToInt()
            val qColor = if (questStatus == QuestStatus.READY_TO_TURN_IN) 0xFF47E5FF.toInt() else 0xFFE0B454.toInt()
            px(sx - 2, groundY - 64 + bob, 4, 7, qColor)
            px(sx - 2, groundY - 55 + bob, 4, 3, qColor)
        }
    }

    private fun drawKaelAfterimage(screenX: Int, screenY: Int, facing: Int, alpha: Float) {
        val aByte = (alpha.coerceIn(0f, 1f) * 180f).roundToInt()
        val ghostColor = (aByte shl 24) or 0x47E5FF
        px(screenX - 7, screenY - 38, 14, 34, ghostColor)
        px(screenX - 5, screenY - 52, 10, 14, ghostColor)
        px(screenX - facing * 9, screenY - 36, 8, 22, ghostColor)
    }

    private fun drawKaelAnimated(
        screenX: Int,
        screenY: Int,
        kael: KaelPhysicsState,
        timeSec: Float
    ) {
        val facing = kael.facing
        val capeDir = -facing

        if (kael.state == KaelState.DEAD) {
            // Fallen cloak & sword on ground
            px(screenX - 18, screenY - 10, 34, 10, 0xFF1A202D.toInt())
            px(screenX - 14, screenY - 13, 18, 6, 0xFF47372B.toInt())
            px(screenX + 6, screenY - 12, 10, 8, 0xFFC8D2E0.toInt())
            px(screenX - 24, screenY - 4, 22, 3, 0xFF9AA8BE.toInt())
            return
        }

        val squashY = when (kael.state) {
            KaelState.LAND -> 4
            KaelState.DODGE -> 6
            else -> 0
        }
        val breath = if (kael.state == KaelState.IDLE && sin(timeSec * 3.5f) > 0.3f) 1 else 0
        val stride = when (kael.state) {
            KaelState.WALK -> (sin(kael.animTimer * 10f) * 4f).roundToInt()
            KaelState.RUN -> (sin(kael.animTimer * 17f) * 6f).roundToInt()
            KaelState.JUMP -> -3
            KaelState.FALL -> 2
            else -> 0
        }
        val bob = when (kael.state) {
            KaelState.WALK -> kotlin.math.abs(sin(kael.animTimer * 10f) * 2f).roundToInt()
            KaelState.RUN -> kotlin.math.abs(sin(kael.animTimer * 17f) * 3f).roundToInt()
            else -> 0
        }

        val lean = when (kael.state) {
            KaelState.RUN -> facing * 3
            KaelState.DODGE -> facing * 5
            KaelState.HURT -> -facing * 4
            else -> 0
        }

        val baseX = screenX + lean
        val baseY = screenY - bob + squashY

        // Ground shadow (smaller when airborne)
        if (kael.onGround) {
            px(screenX - 10, screenY - 2, 20, 3, 0x88090C14.toInt())
        }

        val armorTint = if (kael.state == KaelState.HURT) 0xFFD94A4A.toInt() else 0xFF5D6A80.toInt()
        val cloakTint = if (kael.state == KaelState.HURT) 0xFF88333C.toInt() else 0xFF1F2735.toInt()

        // Legs
        val legHeight = if (kael.state == KaelState.JUMP) 10 else 14
        px(baseX - 6 + stride, baseY - legHeight, 5, legHeight, 0xFF1F2430.toInt())
        px(baseX + 2 - stride, baseY - legHeight, 5, legHeight, 0xFF171B24.toInt())
        px(baseX - 6 + stride, baseY - 4, 6, 4, 0xFF3C2D28.toInt())
        px(baseX + 2 - stride, baseY - 4, 6, 4, 0xFF312420.toInt())

        // Fluttering cloak
        val capeWave = when (kael.state) {
            KaelState.RUN, KaelState.DODGE -> capeDir * 6 + (sin(kael.animTimer * 22f) * 2f).roundToInt()
            KaelState.FALL -> -2
            else -> (sin(timeSec * 4.5f) * 2f).roundToInt()
        }
        val capeLift = if (kael.state == KaelState.FALL) -8 else 0
        px(baseX + capeDir * 8 + capeWave, baseY - 38 + breath + capeLift, 10, 26, cloakTint)
        px(baseX + capeDir * 12 + capeWave, baseY - 32 + breath + capeLift, 6, 18, 0xFF161C27.toInt())

        // Torso & Steel Chestplate
        px(baseX - 7, baseY - 38 + breath, 14, 24 - squashY / 2, 0xFF47372B.toInt())
        px(baseX - 6, baseY - 36 + breath, 12, 10, armorTint)

        // Cyan Rune Amulet
        px(baseX + facing * 1, baseY - 31 + breath, 3, 4, 0xFF47E5FF.toInt())

        // Pauldrons
        px(baseX - 9, baseY - 39 + breath, 6, 7, 0xFF7B8AA4.toInt())
        px(baseX + 3, baseY - 39 + breath, 6, 7, 0xFF64738C.toInt())

        // Raised arm for LEDGE_GRAB or INTERACT
        if (kael.state == KaelState.LEDGE_GRAB) {
            px(baseX + facing * 6, baseY - 52, 4, 14, 0xFF7B8AA4.toInt())
        } else if (kael.state == KaelState.INTERACT) {
            px(baseX + facing * 6, baseY - 36, 9, 4, 0xFF47E5FF.toInt())
        }

        // Sword hilt on back
        px(baseX + capeDir * 9, baseY - 46 + breath, 3, 12, 0xFFE0B454.toInt())
        px(baseX + capeDir * 11, baseY - 42 + breath, 7, 2, 0xFF9AA8BE.toInt())

        // Head & silver hair
        px(baseX - 5, baseY - 52 + breath, 10, 12, 0xFFD2B298.toInt())
        px(baseX - 6, baseY - 56 + breath, 12, 7, 0xFFC8D2E0.toInt())
        px(baseX + capeDir * 5, baseY - 53 + breath, 4, 7, 0xFFA2AEC0.toInt())
        px(baseX + (if (facing > 0) 2 else -4), baseY - 47 + breath, 2, 2, 0xFF47E5FF.toInt())
    }

    private fun drawForegroundMistAndFireflies(cameraX: Int, timeSec: Float, regionId: RegionId) {
        val fgScroll = (cameraX * 1.18f).roundToInt()
        val biome = BiomeBackdropDrawer.paletteFor(regionId)
        val haloColor = biome.haloColor
        val dotColor = biome.dotColor
        for (firefly in fireflies) {
            val wx = ((firefly.baseX + sin(timeSec * firefly.speed + firefly.phase) * 14f) - fgScroll)
            val wrappedX = (((wx % 680f) + 680f) % 680f - 20f).roundToInt()
            val wy = (firefly.baseY + cos(timeSec * firefly.speed * 1.3f + firefly.phase) * 8f).roundToInt()
            if (wrappedX in 0..638 && wy in 0..358) {
                px(wrappedX - 1, wy - 1, 3, 3, haloColor)
                px(wrappedX, wy, 1, 1, dotColor)
            }
        }
    }

    private fun drawTileGridOverlay(cameraX: Int) {
        val offset = -(cameraX % 32)
        for (gx in offset..640 step 32) {
            px(gx, 0, 1, 360, 0x2647E5FF)
        }
        for (gy in 0..360 step 32) {
            px(0, gy, 640, 1, 0x2647E5FF)
        }
    }
}
