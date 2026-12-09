package com.example.engine

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object PixelViewportConfig {
    const val VIRTUAL_WIDTH = 640
    const val VIRTUAL_HEIGHT = 360
    const val WORLD_WIDTH = 2440f
    const val GROUND_Y = 296f
}

data class ViewportTransform(
    val scale: Float,
    val destWidth: Int,
    val destHeight: Int,
    val offsetX: Int,
    val offsetY: Int,
    val isIntegerScale: Boolean
)

fun computeViewportTransform(
    availableWidthPx: Int,
    availableHeightPx: Int,
    preferIntegerScaling: Boolean
): ViewportTransform {
    if (availableWidthPx <= 0 || availableHeightPx <= 0) {
        return ViewportTransform(1f, PixelViewportConfig.VIRTUAL_WIDTH, PixelViewportConfig.VIRTUAL_HEIGHT, 0, 0, true)
    }

    val rawScaleX = availableWidthPx.toFloat() / PixelViewportConfig.VIRTUAL_WIDTH
    val rawScaleY = availableHeightPx.toFloat() / PixelViewportConfig.VIRTUAL_HEIGHT
    val rawFitScale = min(rawScaleX, rawScaleY)

    val useInteger = preferIntegerScaling && rawFitScale >= 1f
    val finalScale = if (useInteger) {
        max(1f, floor(rawFitScale))
    } else {
        rawFitScale
    }

    val destW = (PixelViewportConfig.VIRTUAL_WIDTH * finalScale).roundToInt()
    val destH = (PixelViewportConfig.VIRTUAL_HEIGHT * finalScale).roundToInt()
    val offsetX = (availableWidthPx - destW) / 2
    val offsetY = (availableHeightPx - destH) / 2

    return ViewportTransform(
        scale = finalScale,
        destWidth = destW,
        destHeight = destH,
        offsetX = offsetX,
        offsetY = offsetY,
        isIntegerScale = useInteger
    )
}

class PixelCamera2D(
    var x: Float = 0f,
    var y: Float = 0f,
    var boundsMinX: Float = 0f,
    var boundsMaxX: Float = PixelViewportConfig.WORLD_WIDTH - PixelViewportConfig.VIRTUAL_WIDTH
) {
    private var shakeAmplitude: Float = 0f
    private var shakeDuration: Float = 0f
    private var shakeElapsed: Float = 0f

    var snappedX: Int = 0
        private set
    var snappedY: Int = 0
        private set

    fun triggerShake(amplitudePx: Float = 4f, durationSec: Float = 0.28f) {
        shakeAmplitude = amplitudePx
        shakeDuration = durationSec
        shakeElapsed = 0f
    }

    fun update(targetCenterX: Float, facingDir: Int, deltaSec: Float, lookAheadPx: Float = 42f) {
        val desiredX = (targetCenterX + facingDir * lookAheadPx) - (PixelViewportConfig.VIRTUAL_WIDTH * 0.5f)
        val clampedTargetX = desiredX.coerceIn(boundsMinX, boundsMaxX)

        val smoothing = 1f - kotlin.math.exp(-7.5f * deltaSec.coerceIn(0.001f, 0.05f))
        x += (clampedTargetX - x) * smoothing

        var shakeOffsetX = 0f
        var shakeOffsetY = 0f
        if (shakeElapsed < shakeDuration && shakeDuration > 0f) {
            shakeElapsed += deltaSec
            val decay = (1f - (shakeElapsed / shakeDuration)).coerceIn(0f, 1f)
            val wave = shakeElapsed * 68f
            shakeOffsetX = sin(wave) * shakeAmplitude * decay
            shakeOffsetY = sin(wave * 1.43f + 1.1f) * (shakeAmplitude * 0.7f) * decay
        }

        snappedX = (x + shakeOffsetX).roundToInt()
        snappedY = (y + shakeOffsetY).roundToInt()
    }

    fun setImmediate(worldX: Float) {
        x = worldX.coerceIn(boundsMinX, boundsMaxX)
        snappedX = x.roundToInt()
        snappedY = y.roundToInt()
    }

    fun updateBounds(worldWidth: Float) {
        boundsMinX = 0f
        boundsMaxX = (worldWidth - PixelViewportConfig.VIRTUAL_WIDTH).coerceAtLeast(0f)
        x = x.coerceIn(boundsMinX, boundsMaxX)
        snappedX = x.roundToInt()
    }
}
