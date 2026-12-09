package com.example.engine

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.roundToInt
import kotlin.math.sin

data class BiomeColors(
    val topTrim: Int,
    val topHighlight: Int,
    val subTrim: Int,
    val pitBg: Int,
    val spikeBase: Int,
    val spikeTip: Int,
    val haloColor: Int,
    val dotColor: Int,
    val portalGlow: Int,
    val enemyAccent: Int
)

object BiomeBackdropDrawer {

    private val eldoriaForestPalette = BiomeColors(
        topTrim = 0xFF3B7D4F.toInt(),
        topHighlight = 0xFF4EA260.toInt(),
        subTrim = 0xFF234D38.toInt(),
        pitBg = 0xFF110D18.toInt(),
        spikeBase = 0xFF5D2134.toInt(),
        spikeTip = 0xFFD94A4A.toInt(),
        haloColor = 0x4447E5FF,
        dotColor = 0xFFD9FBFF.toInt(),
        portalGlow = 0xFFA6FFCC.toInt(),
        enemyAccent = 0xFF3FD982.toInt()
    )
    private val crystalMinesPalette = BiomeColors(
        topTrim = 0xFF2882A4.toInt(),
        topHighlight = 0xFF47E5FF.toInt(),
        subTrim = 0xFF1A435C.toInt(),
        pitBg = 0xFF0A1424.toInt(),
        spikeBase = 0xFF1D6288.toInt(),
        spikeTip = 0xFF47E5FF.toInt(),
        haloColor = 0x557B5CFF,
        dotColor = 0xFF47E5FF.toInt(),
        portalGlow = 0xFFD9FBFF.toInt(),
        enemyAccent = 0xFF47E5FF.toInt()
    )
    private val swampOfSoulsPalette = BiomeColors(
        topTrim = 0xFF475E49.toInt(),
        topHighlight = 0xFF6B4EA8.toInt(),
        subTrim = 0xFF2B2846.toInt(),
        pitBg = 0xFF141B1A.toInt(),
        spikeBase = 0xFF3D2A5E.toInt(),
        spikeTip = 0xFF8C6EFF.toInt(),
        haloColor = 0x558C6EFF,
        dotColor = 0xFF3FD982.toInt(),
        portalGlow = 0xFFD4C8FF.toInt(),
        enemyAccent = 0xFF8C6EFF.toInt()
    )
    private val frozenMountainsPalette = BiomeColors(
        topTrim = 0xFF5FA8D3.toInt(),
        topHighlight = 0xFFEBF9FF.toInt(),
        subTrim = 0xFF2B587A.toInt(),
        pitBg = 0xFF081422.toInt(),
        spikeBase = 0xFF3D82B0.toInt(),
        spikeTip = 0xFFEBF9FF.toInt(),
        haloColor = 0x447AD7FF,
        dotColor = 0xFFEBF9FF.toInt(),
        portalGlow = 0xFFEBF9FF.toInt(),
        enemyAccent = 0xFF7AD7FF.toInt()
    )
    private val ashenKingdomPalette = BiomeColors(
        topTrim = 0xFF7C3E2F.toInt(),
        topHighlight = 0xFFFF6B3D.toInt(),
        subTrim = 0xFF3A1B1A.toInt(),
        pitBg = 0xFF1C0908.toInt(),
        spikeBase = 0xFF8C2A1B.toInt(),
        spikeTip = 0xFFFFD15C.toInt(),
        haloColor = 0x55FF6B3D,
        dotColor = 0xFFFFD15C.toInt(),
        portalGlow = 0xFFFFD15C.toInt(),
        enemyAccent = 0xFFFF6B3D.toInt()
    )
    private val castleShadowsPalette = BiomeColors(
        topTrim = 0xFF4A3B69.toInt(),
        topHighlight = 0xFFB84DFF.toInt(),
        subTrim = 0xFF241B38.toInt(),
        pitBg = 0xFF0A0614.toInt(),
        spikeBase = 0xFF4D1E6E.toInt(),
        spikeTip = 0xFFF2C6FF.toInt(),
        haloColor = 0x55B84DFF,
        dotColor = 0xFFF2C6FF.toInt(),
        portalGlow = 0xFFF2C6FF.toInt(),
        enemyAccent = 0xFFB84DFF.toInt()
    )
    private val lostKingdomPalette = BiomeColors(
        topTrim = 0xFF8C7238.toInt(),
        topHighlight = 0xFFE0B454.toInt(),
        subTrim = 0xFF3F3320.toInt(),
        pitBg = 0xFF120E18.toInt(),
        spikeBase = 0xFF7D5C22.toInt(),
        spikeTip = 0xFFFFF4C8.toInt(),
        haloColor = 0x55E0B454,
        dotColor = 0xFFFFF4C8.toInt(),
        portalGlow = 0xFFFFF4C8.toInt(),
        enemyAccent = 0xFFE0B454.toInt()
    )

    private val FROZEN_SKY_BANDS = intArrayOf(
        0xFF0B1626.toInt(),
        0xFF10223A.toInt(),
        0xFF183150.toInt(),
        0xFF214266.toInt(),
        0xFF2E547A.toInt()
    )
    private val ASHEN_SKY_BANDS = intArrayOf(
        0xFF14090A.toInt(),
        0xFF1E0D0D.toInt(),
        0xFF2C1311.toInt(),
        0xFF3E1914.toInt(),
        0xFF542218.toInt()
    )
    private val CASTLE_SKY_BANDS = intArrayOf(
        0xFF07050E.toInt(),
        0xFF0E091B.toInt(),
        0xFF160F29.toInt(),
        0xFF201638.toInt(),
        0xFF2B1C44.toInt()
    )
    private val LOST_SKY_BANDS = intArrayOf(
        0xFF0E0D1D.toInt(),
        0xFF18152E.toInt(),
        0xFF241E3E.toInt(),
        0xFF33284A.toInt(),
        0xFF473752.toInt()
    )

    fun paletteFor(regionId: RegionId): BiomeColors = when (regionId) {
        RegionId.ELDORIA_FOREST -> eldoriaForestPalette
        RegionId.CRYSTAL_MINES -> crystalMinesPalette
        RegionId.SWAMP_OF_SOULS -> swampOfSoulsPalette
        RegionId.FROZEN_MOUNTAINS -> frozenMountainsPalette
        RegionId.ASHEN_KINGDOM -> ashenKingdomPalette
        RegionId.CASTLE_OF_SHADOWS -> castleShadowsPalette
        RegionId.THE_LOST_KINGDOM -> lostKingdomPalette
    }

    private fun px(canvas: Canvas, paint: Paint, x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint)
    }

    fun drawFrozenMountainsBackdrop(canvas: Canvas, paint: Paint, cameraX: Int, timeSec: Float) {
        val bandH = 44
        for (i in FROZEN_SKY_BANDS.indices) {
            px(canvas, paint, 0, i * bandH, 640, bandH + 2, FROZEN_SKY_BANDS[i])
        }
        px(canvas, paint, 0, FROZEN_SKY_BANDS.size * bandH, 640, 360 - FROZEN_SKY_BANDS.size * bandH, 0xFF1A314A.toInt())

        // Aurora Borealis ribbon
        for (ax in 0 until 640 step 16) {
            val wave = (sin(timeSec * 1.4f + ax * 0.02f) * 8f).roundToInt()
            px(canvas, paint, ax, 38 + wave, 14, 14, 0x337AD7FF)
            px(canvas, paint, ax + 4, 42 + wave, 8, 6, 0x44A6FFCC)
        }

        // Snow peaks (parallax 0.22)
        val scrollFar = (cameraX * 0.22f).roundToInt()
        val spanFar = 160
        val startFar = (scrollFar / spanFar) - 1
        for (tile in startFar..(startFar + 5)) {
            val bx = tile * spanFar - scrollFar
            px(canvas, paint, bx + 20, 128, 74, 168, 0xFF1C3550.toInt())
            px(canvas, paint, bx + 38, 108, 38, 22, 0xFFC8E9FF.toInt())
            px(canvas, paint, bx + 98, 146, 62, 150, 0xFF182C44.toInt())
            px(canvas, paint, bx + 114, 132, 30, 18, 0xFFEBF9FF.toInt())
        }

        // Midground frozen spires (parallax 0.56)
        val scrollMid = (cameraX * 0.56f).roundToInt()
        val spanMid = 220
        val startMid = (scrollMid / spanMid) - 1
        for (tile in startMid..(startMid + 4)) {
            val bx = tile * spanMid - scrollMid
            px(canvas, paint, bx + 44, 156, 20, 140, 0xFF284D6E.toInt())
            px(canvas, paint, bx + 48, 142, 12, 14, 0xFF7AD7FF.toInt())
            px(canvas, paint, bx + 150, 186, 26, 110, 0xFF22425E.toInt())
            px(canvas, paint, bx + 154, 182, 18, 6, 0xFFEBF9FF.toInt())
        }
    }

    fun drawAshenKingdomBackdrop(canvas: Canvas, paint: Paint, cameraX: Int, timeSec: Float) {
        val bandH = 44
        for (i in ASHEN_SKY_BANDS.indices) {
            px(canvas, paint, 0, i * bandH, 640, bandH + 2, ASHEN_SKY_BANDS[i])
        }
        px(canvas, paint, 0, ASHEN_SKY_BANDS.size * bandH, 640, 360 - ASHEN_SKY_BANDS.size * bandH, 0xFF291210.toInt())

        // Distant volcanic craters & molten horizon glow (parallax 0.25)
        val scrollFar = (cameraX * 0.25f).roundToInt()
        val spanFar = 180
        val startFar = (scrollFar / spanFar) - 1
        for (tile in startFar..(startFar + 4)) {
            val bx = tile * spanFar - scrollFar
            px(canvas, paint, bx + 26, 132, 86, 164, 0xFF221010.toInt())
            val lavaGlow = if (sin(timeSec * 3f + tile) > 0f) 0xFFFF6B3D.toInt() else 0xFFD93C1A.toInt()
            px(canvas, paint, bx + 54, 128, 30, 8, lavaGlow)
            px(canvas, paint, bx + 64, 136, 8, 90, 0x99FF6B3D.toInt())
        }

        // Midground scorched citadel ruins (parallax 0.58)
        val scrollMid = (cameraX * 0.58f).roundToInt()
        val spanMid = 230
        val startMid = (scrollMid / spanMid) - 1
        for (tile in startMid..(startMid + 4)) {
            val bx = tile * spanMid - scrollMid
            px(canvas, paint, bx + 48, 164, 24, 132, 0xFF2E1A18.toInt())
            px(canvas, paint, bx + 44, 158, 32, 8, 0xFF472520.toInt())
            px(canvas, paint, bx + 158, 192, 18, 104, 0xFF281614.toInt())
            px(canvas, paint, bx + 162, 200, 6, 14, 0xFFFFD15C.toInt())
        }
    }

    fun drawCastleOfShadowsBackdrop(canvas: Canvas, paint: Paint, cameraX: Int, timeSec: Float) {
        val bandH = 44
        for (i in CASTLE_SKY_BANDS.indices) {
            px(canvas, paint, 0, i * bandH, 640, bandH + 2, CASTLE_SKY_BANDS[i])
        }
        px(canvas, paint, 0, CASTLE_SKY_BANDS.size * bandH, 640, 360 - CASTLE_SKY_BANDS.size * bandH, 0xFF140E22.toInt())

        // Eclipse orb
        px(canvas, paint, 502, 32, 28, 28, 0xFF8C3CD6.toInt())
        px(canvas, paint, 506, 36, 20, 20, 0xFF090612.toInt())

        // Distant gothic towers (parallax 0.28)
        val scrollFar = (cameraX * 0.28f).roundToInt()
        val spanFar = 190
        val startFar = (scrollFar / spanFar) - 1
        for (tile in startFar..(startFar + 4)) {
            val bx = tile * spanFar - scrollFar
            px(canvas, paint, bx + 32, 118, 34, 178, 0xFF161026.toInt())
            px(canvas, paint, bx + 42, 92, 14, 26, 0xFF1E1534.toInt())
            val winGlow = if (sin(timeSec * 2.5f + tile) > 0f) 0xFFB84DFF.toInt() else 0xFF6B2CA8.toInt()
            px(canvas, paint, bx + 46, 146, 6, 18, winGlow)
            px(canvas, paint, bx + 124, 140, 28, 156, 0xFF140F22.toInt())
        }

        // Midground arched cathedral pillars (parallax 0.60)
        val scrollMid = (cameraX * 0.60f).roundToInt()
        val spanMid = 220
        val startMid = (scrollMid / spanMid) - 1
        for (tile in startMid..(startMid + 4)) {
            val bx = tile * spanMid - scrollMid
            px(canvas, paint, bx + 40, 88, 20, 208, 0xFF211936.toInt())
            px(canvas, paint, bx + 148, 88, 20, 208, 0xFF211936.toInt())
            px(canvas, paint, bx + 60, 88, 88, 14, 0xFF2C2146.toInt())
            px(canvas, paint, bx + 100, 102, 8, 22, 0xFFB84DFF.toInt())
        }
    }

    fun drawLostKingdomBackdrop(canvas: Canvas, paint: Paint, cameraX: Int, timeSec: Float) {
        val bandH = 44
        for (i in LOST_SKY_BANDS.indices) {
            px(canvas, paint, 0, i * bandH, 640, bandH + 2, LOST_SKY_BANDS[i])
        }
        px(canvas, paint, 0, LOST_SKY_BANDS.size * bandH, 640, 360 - LOST_SKY_BANDS.size * bandH, 0xFF221D32.toInt())

        // Golden celestial rings in sky
        val shimmer = if (sin(timeSec * 2.2f) > 0f) 0xFFE0B454.toInt() else 0xFFA68032.toInt()
        px(canvas, paint, 286, 26, 68, 4, shimmer)
        px(canvas, paint, 304, 34, 32, 32, 0x33E0B454)
        px(canvas, paint, 314, 44, 12, 12, 0xFFFFF4C8.toInt())

        // Distant royal citadel skyline (parallax 0.26)
        val scrollFar = (cameraX * 0.26f).roundToInt()
        val spanFar = 200
        val startFar = (scrollFar / spanFar) - 1
        for (tile in startFar..(startFar + 4)) {
            val bx = tile * spanFar - scrollFar
            px(canvas, paint, bx + 26, 114, 42, 182, 0xFF262038.toInt())
            px(canvas, paint, bx + 38, 88, 18, 26, 0xFF342C4A.toInt())
            px(canvas, paint, bx + 44, 78, 6, 10, 0xFFE0B454.toInt())
            px(canvas, paint, bx + 116, 146, 56, 150, 0xFF221C32.toInt())
            px(canvas, paint, bx + 136, 138, 16, 8, 0xFFE0B454.toInt())
        }

        // Midground gilded marble colonnades (parallax 0.60)
        val scrollMid = (cameraX * 0.60f).roundToInt()
        val spanMid = 220
        val startMid = (scrollMid / spanMid) - 1
        for (tile in startMid..(startMid + 4)) {
            val bx = tile * spanMid - scrollMid
            px(canvas, paint, bx + 44, 124, 22, 172, 0xFF3A314A.toInt())
            px(canvas, paint, bx + 48, 124, 6, 172, 0xFF544868.toInt())
            px(canvas, paint, bx + 40, 118, 30, 8, 0xFFE0B454.toInt())
            px(canvas, paint, bx + 152, 164, 20, 132, 0xFF342B44.toInt())
            px(canvas, paint, bx + 148, 158, 28, 6, 0xFFE0B454.toInt())
        }
    }
}
