package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameSettings
import com.example.data.SaveSummary
import com.example.engine.EldoriaForestLevelFactory
import com.example.engine.EldoriaPixelRenderer
import com.example.engine.PixelCamera2D
import com.example.engine.PixelViewportSurface
import com.example.ui.components.PixelFramePanel
import com.example.ui.components.PixelMenuButton
import com.example.ui.theme.BoneText
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.MutedMist
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StoneBorder
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    settings: GameSettings,
    saveSummary: SaveSummary,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onOpenViewportLab: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChronicle: () -> Unit
) {
    val renderer = remember { EldoriaPixelRenderer() }
    val level = remember { EldoriaForestLevelFactory.createAwakeningClearing() }
    val camera = remember { PixelCamera2D(x = 120f) }
    var elapsedTime by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val delta = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedTime += delta
                    val panX = 520f + sin(elapsedTime * 0.14f) * 440f
                    camera.setImmediate(panX)
                    renderer.renderFrame(
                        cameraX = camera.snappedX,
                        cameraY = camera.snappedY,
                        timeSec = elapsedTime,
                        level = level,
                        kael = null,
                        showParallaxGridOverlay = false
                    )
                    frameTick++
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Live 640x360 pixel-perfect Eldoria parallax background
        PixelViewportSurface(
            frameBuffer = renderer.imageBitmap,
            frameTick = frameTick,
            integerScalingEnabled = settings.integerScalingEnabled
        )

        // Atmospheric readability gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ObsidianNight.copy(alpha = 0.88f),
                            ObsidianNight.copy(alpha = 0.52f),
                            ObsidianNight.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Game Title & Primary Navigation
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.game_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = CrystalCyan
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.game_title),
                    style = MaterialTheme.typography.displayLarge,
                    color = CrownGold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "FASE 8 · 7 REGIONES, JEFES Y MAGIA ELEMENTAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedMist
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier.widthIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (saveSummary.hasSaveData) {
                        PixelMenuButton(
                            text = stringResource(R.string.menu_continue),
                            icon = Icons.Filled.Restore,
                            testTag = "continue_button",
                            highlighted = true,
                            onClick = onContinue
                        )
                    }
                    PixelMenuButton(
                        text = stringResource(R.string.menu_new_game),
                        icon = Icons.Filled.PlayArrow,
                        testTag = "new_game_button",
                        highlighted = !saveSummary.hasSaveData,
                        onClick = onNewGame
                    )
                    PixelMenuButton(
                        text = stringResource(R.string.menu_viewport_lab),
                        icon = Icons.Filled.AspectRatio,
                        testTag = "viewport_lab_button",
                        onClick = onOpenViewportLab
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PixelMenuButton(
                            text = stringResource(R.string.menu_settings),
                            icon = Icons.Filled.Settings,
                            testTag = "settings_button",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenSettings
                        )
                        PixelMenuButton(
                            text = stringResource(R.string.menu_credits),
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            testTag = "chronicle_button",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenChronicle
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(18.dp))

            // Right Column: Kael Crest & Active Save / Region Card
            PixelFramePanel(
                modifier = Modifier
                    .weight(0.85f)
                    .widthIn(max = 310.dp),
                borderColor = CrownGold.copy(alpha = 0.7f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kael_portrait_1796760947229),
                        contentDescription = "Retrato de Kael",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(MaterialTheme.shapes.small)
                            .border(2.dp, CrystalCyan.copy(alpha = 0.8f), MaterialTheme.shapes.small)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "KAEL",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrownGold
                        )
                        Text(
                            text = if (saveSummary.hasSaveData) {
                                "Nivel ${saveSummary.playerLevel} · ${saveSummary.shardsFound}/7 Cristales · ${saveSummary.gold} Oro"
                            } else {
                                "Sin memoria · Claro del Despertar"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = CrystalCyan
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                saveSummary.hasSaveData && saveSummary.shardsFound >= 7 ->
                                    "${saveSummary.regionName} · Reino Restaurado"
                                saveSummary.hasSaveData ->
                                    "${saveSummary.regionName} · ${saveSummary.shardsFound}/7 Cristales"
                                else -> saveSummary.regionName
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = BoneText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Image(
                    painter = painterResource(id = R.drawable.img_eldoria_backdrop_1796760944765),
                    contentDescription = "Vista previa de Eldoria Forest",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .clip(MaterialTheme.shapes.small)
                        .border(1.dp, StoneBorder, MaterialTheme.shapes.small)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (saveSummary.hasSaveData) {
                        "JSON: ${saveSummary.checkpointName} · Tiempo: ${formatDuration(saveSummary.playtimeSeconds)}"
                    } else {
                        "Pulsa Nueva Partida para inicializar Eldoria Forest y el guardado JSON offline."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedMist
                )
            }
        }
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
