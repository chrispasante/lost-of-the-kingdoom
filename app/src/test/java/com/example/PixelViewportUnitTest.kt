package com.example

import com.example.engine.PixelCamera2D
import com.example.engine.PixelViewportConfig
import com.example.engine.computeViewportTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelViewportUnitTest {

    @Test
    fun `integer scaling computes exact 3x on 1920x1080`() {
        val transform = computeViewportTransform(
            availableWidthPx = 1920,
            availableHeightPx = 1080,
            preferIntegerScaling = true
        )
        assertTrue(transform.isIntegerScale)
        assertEquals(3f, transform.scale, 0.001f)
        assertEquals(1920, transform.destWidth)
        assertEquals(1080, transform.destHeight)
        assertEquals(0, transform.offsetX)
        assertEquals(0, transform.offsetY)
    }

    @Test
    fun `integer scaling centers 2x inside 2400x1080 screen`() {
        val transform = computeViewportTransform(
            availableWidthPx = 2400,
            availableHeightPx = 1080,
            preferIntegerScaling = true
        )
        assertTrue(transform.isIntegerScale)
        assertEquals(3f, transform.scale, 0.001f)
        assertEquals(1920, transform.destWidth)
        assertEquals(1080, transform.destHeight)
        assertEquals(240, transform.offsetX)
        assertEquals(0, transform.offsetY)
    }

    @Test
    fun `camera clamps within world bounds`() {
        val camera = PixelCamera2D()
        camera.setImmediate(-500f)
        assertEquals(0, camera.snappedX)

        camera.setImmediate(9999f)
        val expectedMax = (PixelViewportConfig.WORLD_WIDTH - PixelViewportConfig.VIRTUAL_WIDTH).toInt()
        assertEquals(expectedMax, camera.snappedX)
    }
}
