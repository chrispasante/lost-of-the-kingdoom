package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.GameSettings
import com.example.engine.KaelController
import com.example.ui.theme.BoneText
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.StonePanel
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun TouchControlsOverlay(
    settings: GameSettings,
    canInteract: Boolean,
    specialReady: Boolean,
    counterReady: Boolean,
    canCastSpell: Boolean,
    elementLabel: String,
    elementColor: Color,
    interactLabel: String?,
    onJoystickAxis: (Float, Float) -> Unit,
    onJumpPressed: () -> Unit,
    onJumpReleased: () -> Unit,
    onDodgePressed: () -> Unit,
    onLightAttackPressed: () -> Unit,
    onHeavyAttackPressed: () -> Unit,
    onBlockPressed: () -> Unit,
    onBlockReleased: () -> Unit,
    onSpecialPressed: () -> Unit,
    onSpellPressed: () -> Unit,
    onInteractPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = settings.touchControlScale.coerceIn(0.75f, 1.35f)
    val alpha = settings.touchOpacity.coerceIn(0.25f, 1f)

    val bottomMargin = when (settings.touchLayoutPreset) {
        1 -> 6.dp
        2 -> 24.dp
        else -> 12.dp
    }
    val sideMargin = when (settings.touchLayoutPreset) {
        1 -> 8.dp
        else -> 14.dp
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Left: Analog-feel Virtual Joystick
        VirtualJoystick(
            sizeDp = (114f * scale).dp,
            alpha = alpha,
            onAxisChanged = onJoystickAxis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = sideMargin, bottom = bottomMargin)
        )

        // Right: Multi-Touch Action & Combat Arc
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = sideMargin, bottom = bottomMargin),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
        ) {
            // Contextual Top Row: Special Burst + Interact
            Row(
                horizontalArrangement = Arrangement.spacedBy((8f * scale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (specialReady) {
                    MultiTouchCircleButton(
                        icon = Icons.Filled.AutoAwesome,
                        label = "ARCANO",
                        accentColor = CrystalCyan,
                        sizeDp = (50f * scale).dp.coerceAtLeast(48.dp),
                        alpha = alpha,
                        testTag = "touch_special_button",
                        onPressStart = onSpecialPressed,
                        onPressEnd = {}
                    )
                }
                if (canInteract) {
                    MultiTouchCircleButton(
                        icon = Icons.Filled.PanTool,
                        label = interactLabel ?: "USAR",
                        accentColor = CrownGold,
                        sizeDp = (50f * scale).dp.coerceAtLeast(48.dp),
                        alpha = alpha,
                        testTag = "touch_interact_button",
                        onPressStart = onInteractPressed,
                        onPressEnd = {}
                    )
                }
            }

            // Upper Combat Row: Elemental Spell + Block/Parry + Heavy Attack
            Row(
                horizontalArrangement = Arrangement.spacedBy((10f * scale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MultiTouchCircleButton(
                    icon = Icons.Filled.Flare,
                    label = elementLabel.uppercase(),
                    accentColor = elementColor,
                    sizeDp = (50f * scale).dp.coerceAtLeast(48.dp),
                    alpha = if (canCastSpell) alpha else (alpha * 0.45f).coerceAtLeast(0.22f),
                    testTag = "touch_spell_button",
                    onPressStart = onSpellPressed,
                    onPressEnd = {}
                )
                MultiTouchCircleButton(
                    icon = Icons.Filled.Shield,
                    label = "ESCUDO",
                    accentColor = CrystalCyan,
                    sizeDp = (50f * scale).dp.coerceAtLeast(48.dp),
                    alpha = alpha,
                    testTag = "touch_block_button",
                    onPressStart = onBlockPressed,
                    onPressEnd = onBlockReleased
                )
                MultiTouchCircleButton(
                    icon = Icons.Filled.Gavel,
                    label = "PESADO",
                    accentColor = CrimsonEmber,
                    sizeDp = (52f * scale).dp.coerceAtLeast(48.dp),
                    alpha = alpha,
                    testTag = "touch_heavy_button",
                    onPressStart = onHeavyAttackPressed,
                    onPressEnd = {}
                )
            }

            // Primary Bottom Row: Dodge + Light Attack / Counter + Jump
            Row(
                horizontalArrangement = Arrangement.spacedBy((10f * scale).dp),
                verticalAlignment = Alignment.Bottom
            ) {
                MultiTouchCircleButton(
                    icon = Icons.Filled.Bolt,
                    label = "ESQUIVA",
                    accentColor = CrystalCyan,
                    sizeDp = (50f * scale).dp.coerceAtLeast(48.dp),
                    alpha = alpha,
                    testTag = "touch_dodge_button",
                    onPressStart = onDodgePressed,
                    onPressEnd = {}
                )
                MultiTouchCircleButton(
                    icon = Icons.Filled.FlashOn,
                    label = if (counterReady) "CONTRA!" else "ATAQUE",
                    accentColor = if (counterReady) CrystalCyan else CrownGold,
                    sizeDp = (60f * scale).dp.coerceAtLeast(48.dp),
                    alpha = alpha,
                    testTag = "touch_light_attack_button",
                    onPressStart = onLightAttackPressed,
                    onPressEnd = {}
                )
                MultiTouchCircleButton(
                    icon = Icons.Filled.ArrowUpward,
                    label = "SALTO",
                    accentColor = CrownGold,
                    sizeDp = (58f * scale).dp.coerceAtLeast(48.dp),
                    alpha = alpha,
                    testTag = "touch_jump_button",
                    onPressStart = onJumpPressed,
                    onPressEnd = onJumpReleased
                )
            }
        }
    }
}

@Composable
fun VirtualJoystick(
    sizeDp: Dp,
    alpha: Float,
    onAxisChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val radiusPx = with(density) { (sizeDp / 2f).toPx() }
    val maxKnobTravelPx = radiusPx * 0.62f

    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isPressed by remember { mutableStateOf(false) }

    val axisX = if (maxKnobTravelPx > 0f) (knobOffset.x / maxKnobTravelPx).coerceIn(-1f, 1f) else 0f
    val isRunning = abs(axisX) >= KaelController.RUN_THRESHOLD

    Box(
        modifier = modifier
            .size(sizeDp)
            .testTag("virtual_joystick")
            .semantics { contentDescription = "Joystick virtual de movimiento" }
            .pointerInput(maxKnobTravelPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    val center = Offset(size.width / 2f, size.height / 2f)

                    fun updateFromPosition(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxKnobTravelPx && dist > 0f) {
                            delta * (maxKnobTravelPx / dist)
                        } else delta
                        knobOffset = clamped
                        val nx = (clamped.x / maxKnobTravelPx).coerceIn(-1f, 1f)
                        val ny = (clamped.y / maxKnobTravelPx).coerceIn(-1f, 1f)
                        onAxisChanged(nx, ny)
                    }

                    isPressed = true
                    updateFromPosition(down.position)

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                        if (change == null || !change.pressed) break
                        updateFromPosition(change.position)
                    }

                    isPressed = false
                    knobOffset = Offset.Zero
                    onAxisChanged(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerRingColor = when {
                isRunning -> CrownGold.copy(alpha = alpha)
                isPressed -> CrystalCyan.copy(alpha = alpha)
                else -> StoneBorder.copy(alpha = alpha)
            }
            drawCircle(color = DeepSlate.copy(alpha = alpha * 0.58f), radius = radiusPx * 0.94f)
            drawCircle(color = outerRingColor, radius = radiusPx * 0.94f, style = Stroke(width = 2.5.dp.toPx()))
            drawCircle(
                color = StoneBorder.copy(alpha = alpha * 0.45f),
                radius = maxKnobTravelPx * KaelController.RUN_THRESHOLD,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(sizeDp * 0.38f)
                .background(
                    color = when {
                        isRunning -> CrownGold.copy(alpha = alpha * 0.85f)
                        isPressed -> CrystalCyan.copy(alpha = alpha * 0.85f)
                        else -> StonePanel.copy(alpha = alpha * 0.9f)
                    },
                    shape = CircleShape
                )
                .border(
                    width = 2.dp,
                    color = if (isPressed) BoneText.copy(alpha = alpha) else StoneBorder.copy(alpha = alpha),
                    shape = CircleShape
                )
        )
    }
}

@Composable
fun MultiTouchCircleButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    sizeDp: Dp,
    alpha: Float,
    testTag: String,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .testTag(testTag)
                .semantics { contentDescription = label }
                .background(
                    color = if (isPressed) {
                        accentColor.copy(alpha = (alpha * 0.45f).coerceIn(0.2f, 0.9f))
                    } else {
                        DeepSlate.copy(alpha = alpha * 0.72f)
                    },
                    shape = CircleShape
                )
                .border(
                    width = 2.dp,
                    color = if (isPressed) accentColor else StoneBorder.copy(alpha = alpha),
                    shape = CircleShape
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointerId = down.id
                        isPressed = true
                        onPressStart()

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null || !change.pressed) break
                        }

                        isPressed = false
                        onPressEnd()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isPressed) BoneText else accentColor.copy(alpha = alpha),
                modifier = Modifier.size(sizeDp * 0.46f)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isPressed) accentColor else BoneText.copy(alpha = alpha * 0.9f)
        )
    }
}
