package com.example.engine

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

@Composable
fun PixelViewportSurface(
    frameBuffer: ImageBitmap,
    frameTick: Long,
    integerScalingEnabled: Boolean,
    onTransformComputed: (ViewportTransform) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val availWidthPx = constraints.maxWidth
        val availHeightPx = constraints.maxHeight
        val transform = computeViewportTransform(
            availableWidthPx = availWidthPx,
            availableHeightPx = availHeightPx,
            preferIntegerScaling = integerScalingEnabled
        )
        LaunchedEffect(transform) {
            onTransformComputed(transform)
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Compose invalidates cleanly each rendered frame
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            drawImage(
                image = frameBuffer,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(PixelViewportConfig.VIRTUAL_WIDTH, PixelViewportConfig.VIRTUAL_HEIGHT),
                dstOffset = IntOffset(transform.offsetX, transform.offsetY),
                dstSize = IntSize(transform.destWidth, transform.destHeight),
                filterQuality = FilterQuality.None
            )
        }
    }
}
