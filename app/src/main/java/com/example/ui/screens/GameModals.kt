package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameSettings
import com.example.ui.components.PixelFramePanel
import com.example.ui.components.PixelMenuButton
import com.example.ui.components.PixelSliderRow
import com.example.ui.components.PixelToggleRow
import com.example.ui.theme.BoneText
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EldoriaEmerald
import com.example.ui.theme.MutedMist
import com.example.ui.theme.ObsidianNight

@Composable
fun SettingsModal(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.82f))
            .clickable(enabled = false) {}
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelFramePanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            borderColor = CrownGold
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = CrownGold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PixelSliderRow(
                    label = stringResource(R.string.settings_master_volume),
                    value = settings.masterVolume,
                    onValueChange = { onUpdateSettings(settings.copy(masterVolume = it)) },
                    testTag = "slider_master_volume"
                )
                PixelSliderRow(
                    label = stringResource(R.string.settings_music_volume),
                    value = settings.musicVolume,
                    onValueChange = { onUpdateSettings(settings.copy(musicVolume = it)) },
                    testTag = "slider_music_volume"
                )
                PixelSliderRow(
                    label = stringResource(R.string.settings_sfx_volume),
                    value = settings.sfxVolume,
                    onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) },
                    testTag = "slider_sfx_volume"
                )
                PixelSliderRow(
                    label = stringResource(R.string.settings_touch_opacity),
                    value = settings.touchOpacity,
                    valueRange = 0.25f..1f,
                    onValueChange = { onUpdateSettings(settings.copy(touchOpacity = it)) },
                    testTag = "slider_touch_opacity"
                )
                PixelSliderRow(
                    label = "Tamaño Controles Táctiles",
                    value = settings.touchControlScale,
                    valueRange = 0.75f..1.35f,
                    onValueChange = { onUpdateSettings(settings.copy(touchControlScale = it)) },
                    testTag = "slider_touch_scale"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf("Estándar", "Compacto", "Alto")
                    presets.forEachIndexed { idx, title ->
                        val selected = settings.touchLayoutPreset == idx
                        PixelMenuButton(
                            text = title,
                            icon = Icons.Filled.Check,
                            testTag = "touch_preset_$idx",
                            highlighted = selected,
                            modifier = Modifier.weight(1f),
                            onClick = { onUpdateSettings(settings.copy(touchLayoutPreset = idx)) }
                        )
                    }
                }
                PixelToggleRow(
                    label = stringResource(R.string.settings_pixel_scaling),
                    subtitle = "Escalado entero estricto 640×360 (Nearest)",
                    checked = settings.integerScalingEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(integerScalingEnabled = it)) },
                    testTag = "toggle_integer_scaling"
                )
                PixelToggleRow(
                    label = stringResource(R.string.settings_show_hud_debug),
                    subtitle = "Muestra estado de Kael, Camera2D y FPS",
                    checked = settings.showCameraTelemetry,
                    onCheckedChange = { onUpdateSettings(settings.copy(showCameraTelemetry = it)) },
                    testTag = "toggle_telemetry"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            PixelMenuButton(
                text = stringResource(R.string.settings_close),
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                testTag = "close_settings_button",
                highlighted = true,
                onClick = onDismiss
            )
        }
    }
}

@Composable
fun ChronicleModal(onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    val regions = listOf(
        "1. Bosque de Eldoria" to "ACTIVA — Claro del Despertar, Lyra y Jefe Sylvarion (Primer Cristal)",
        "2. Minas de Cristal" to "ACTIVA — Cavernas de cuarzo resonante y Bóveda de Geoda (Segundo Cristal)",
        "3. Pantano de las Almas" to "ACTIVA — Ciénaga espectral y Altar de la Cripta (Tercer Cristal)",
        "4. Montañas Heladas" to "ACTIVA — Cumbres boreales y Jefe Glacius (Cuarto Cristal)",
        "5. Reino de Ceniza" to "ACTIVA — Ciudadela volcánica y Jefe Ignis (Quinto Cristal)",
        "6. Castillo de las Sombras" to "ACTIVA — Salón del Eclipse y Jefe Nyx (Sexto Cristal)",
        "7. El Reino Perdido" to "ACTIVA — Sagrario Dorado y Jefe Final Aethelgard (Séptimo Cristal)"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.84f))
            .clickable(enabled = false) {}
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelFramePanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            borderColor = CrystalCyan
        ) {
            Text(
                text = "CRÓNICA DE ELDORIA",
                style = MaterialTheme.typography.headlineMedium,
                color = CrownGold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Kael despierta sin memoria entre las ruinas de Eldoria. Siete cristales protegían el reino antes de su fractura.",
                style = MaterialTheme.typography.bodyMedium,
                color = BoneText
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                regions.forEachIndexed { idx, (name, desc) ->
                    Column {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (idx == 0) CrystalCyan else CrownGold
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedMist
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            PixelMenuButton(
                text = stringResource(R.string.settings_close),
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                testTag = "close_chronicle_button",
                highlighted = true,
                onClick = onDismiss
            )
        }
    }
}

@Composable
fun ConfirmNewGameModal(
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.84f))
            .clickable(enabled = false) {}
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelFramePanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            borderColor = CrownGold
        ) {
            Text(
                text = stringResource(R.string.confirm_new_game_title),
                style = MaterialTheme.typography.headlineMedium,
                color = CrownGold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.confirm_new_game_body),
                style = MaterialTheme.typography.bodyMedium,
                color = BoneText
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelMenuButton(
                    text = stringResource(R.string.action_cancel),
                    icon = Icons.Filled.Close,
                    testTag = "cancel_new_game_button",
                    modifier = Modifier.weight(1f),
                    onClick = onCancel
                )
                Spacer(modifier = Modifier.width(2.dp))
                PixelMenuButton(
                    text = stringResource(R.string.action_confirm),
                    icon = Icons.Filled.Check,
                    testTag = "confirm_new_game_button",
                    highlighted = true,
                    modifier = Modifier.weight(1f),
                    onClick = onConfirm
                )
            }
        }
    }
}

@Composable
fun VictoryEpilogueModal(
    playerLevel: Int,
    shardsCollected: Int,
    bossesPurified: Int,
    gold: Int,
    onContinueExploring: () -> Unit,
    onReturnToMenu: () -> Unit
) {
    BackHandler(onBack = onContinueExploring)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.88f))
            .clickable(enabled = false) {}
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelFramePanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            borderColor = CrownGold
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Cristales Restaurados",
                    tint = CrystalCyan
                )
                Text(
                    text = "ELDORIA RESTAURADA · EPÍLOGO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrownGold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Con Aethelgard purificado y el Séptimo Cristal en su altar, la luz vuelve a unir las siete regiones del Reino Perdido. Kael recuerda por fin su juramento como Guardián de la Corona.",
                style = MaterialTheme.typography.bodyMedium,
                color = BoneText
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Nivel Final: $playerLevel · Cristales: $shardsCollected/7 · Jefes Purificados: $bossesPurified/5 · Oro: $gold",
                style = MaterialTheme.typography.labelMedium,
                color = EldoriaEmerald
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelMenuButton(
                    text = "SEGUIR EXPLORANDO",
                    icon = Icons.Filled.PlayArrow,
                    testTag = "epilogue_continue_button",
                    highlighted = true,
                    modifier = Modifier.weight(1f),
                    onClick = onContinueExploring
                )
                PixelMenuButton(
                    text = stringResource(R.string.pause_return_menu),
                    icon = Icons.Filled.Home,
                    testTag = "epilogue_menu_button",
                    modifier = Modifier.weight(1f),
                    onClick = onReturnToMenu
                )
            }
        }
    }
}

