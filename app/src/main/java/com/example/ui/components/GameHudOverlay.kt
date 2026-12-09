package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameSettings
import com.example.engine.CombatWorldState
import com.example.engine.RegionId
import com.example.engine.RegionalBossFactory
import com.example.engine.ViewportTransform
import com.example.ui.theme.BoneText
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.EldoriaEmerald
import com.example.ui.theme.MutedMist
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StoneBorder
import kotlin.math.roundToInt

@Composable
fun GameHudOverlay(
    world: CombatWorldState,
    cameraX: Int,
    cameraY: Int,
    fpsEstimate: Int,
    transform: ViewportTransform,
    settings: GameSettings,
    activeBannerTitle: String?,
    activeBannerMessage: String?,
    onCycleElement: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val kael = world.kael
    val weaponLvl = world.weaponUpgradeLevel()
    val weaponDisplay = if (weaponLvl > 0) "${world.equippedWeapon.name} +$weaponLvl" else world.equippedWeapon.name
    val elementColor = Color(world.equippedElement.primaryColorHex)
    val manaCostInt = world.effectiveManaCost().roundToInt()

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .background(DeepSlate.copy(alpha = 0.84f), MaterialTheme.shapes.small)
                    .border(2.dp, CrownGold.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_kael_portrait_1796760947229),
                    contentDescription = "Retrato HUD de Kael",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(MaterialTheme.shapes.small)
                        .border(1.5.dp, CrystalCyan.copy(alpha = 0.8f), MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ResourcePixelBar("VIDA", kael.hp, kael.maxHp, CrimsonEmber, 124)
                    ResourcePixelBar("STAM", kael.stamina, kael.maxStamina, CrownGold, 110)
                    ResourcePixelBar("MANÁ", kael.mana, kael.maxMana, CrystalCyan, 96)
                    ResourcePixelBar(
                        label = "ENER",
                        value = kael.specialEnergy,
                        maxValue = kael.maxSpecialEnergy,
                        fillColor = if (kael.specialEnergy >= kael.maxSpecialEnergy) CrystalCyan else EldoriaEmerald,
                        barWidth = 96
                    )
                    Text(
                        text = "${world.currentRegion.displayName} · Nv.${world.playerLevel} · $weaponDisplay · Oro: ${world.gold} · PH: ${world.skillPoints}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrownGold
                    )
                    Text(
                        text = when {
                            RegionalBossFactory.hasBoss(world.currentRegion) && world.boss.encounterActive && world.boss.isAlive ->
                                "Jefe: ${world.boss.displayName}"
                            world.currentRegion == RegionId.CRYSTAL_MINES ->
                                "Misión: Recupera el Fragmento de Cuarzo y abre el portal este."
                            world.currentRegion == RegionId.SWAMP_OF_SOULS ->
                                "Misión: Purifica el Altar del Pantano y cruza a Montañas Heladas."
                            world.currentRegion == RegionId.FROZEN_MOUNTAINS ->
                                if (world.boss.isAlive) {
                                    "Misión: Derrota a Glacius en la Cumbre Eterna."
                                } else {
                                    "Objetivo: Purifica el Cuarto Cristal y avanza al Reino de Ceniza."
                                }
                            world.currentRegion == RegionId.ASHEN_KINGDOM ->
                                if (world.boss.isAlive) {
                                    "Misión: Vence a Ignis, Soberano de Brasas."
                                } else {
                                    "Objetivo: Purifica el Quinto Cristal y entra al Castillo."
                                }
                            world.currentRegion == RegionId.CASTLE_OF_SHADOWS ->
                                if (world.boss.isAlive) {
                                    "Misión: Supera a Nyx, Sombra del Trono."
                                } else {
                                    "Objetivo: Purifica el Sexto Cristal y entra al Reino Perdido."
                                }
                            world.currentRegion == RegionId.THE_LOST_KINGDOM ->
                                if (world.boss.isAlive) {
                                    "Misión Final: Derrota a Aethelgard, Rey del Eclipse."
                                } else {
                                    "¡Reino Liberado! Activa el Altar del Séptimo Cristal."
                                }
                            world.boss.isAlive && world.mainQuest.status == com.example.engine.QuestStatus.COMPLETED ->
                                "Objetivo: Derrota a Sylvarion o cruza al portal este."
                            else -> "Misión: ${world.mainQuest.currentObjectiveText()}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = CrystalCyan
                    )
                    if (settings.showCameraTelemetry) {
                        val scaleLabel = if (transform.isIntegerScale) {
                            "${transform.scale.roundToInt()}x INT"
                        } else {
                            val scaledPct = (transform.scale * 100f).roundToInt()
                            "${scaledPct / 100}.${(scaledPct % 100).toString().padStart(2, '0')}x FIT"
                        }
                        Text(
                            text = "${kael.state.name} · 640×360 ($scaleLabel) · Cam($cameraX,$cameraY) · ${fpsEstimate}FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedMist
                        )
                    }
                }
            }

            // Interactive Magic Element Chip (48dp touch height, positioned cleanly under main HUD)
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("hud_cycle_element_button")
                    .background(DeepSlate.copy(alpha = 0.82f), MaterialTheme.shapes.small)
                    .border(1.5.dp, elementColor, MaterialTheme.shapes.small)
                    .clickable(onClick = onCycleElement)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(elementColor, CircleShape)
                        .border(1.dp, Color(world.equippedElement.glowColorHex), CircleShape)
                )
                Column {
                    Text(
                        text = "MAGIA: ${world.equippedElement.spellName.uppercase()} (${manaCostInt}M)",
                        style = MaterialTheme.typography.labelSmall,
                        color = elementColor
                    )
                    Text(
                        text = if (world.unlockedElements.size > 1) {
                            "Elemento ${world.equippedElement.displayName} · Toca para cambiar"
                        } else {
                            "Elemento ${world.equippedElement.displayName}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedMist
                    )
                }
            }
        }

        if (activeBannerTitle != null && activeBannerMessage != null) {
            PixelFramePanel(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .widthIn(min = 240.dp, max = 380.dp),
                borderColor = CrystalCyan,
                backgroundColor = DeepSlate.copy(alpha = 0.94f)
            ) {
                Text(
                    text = activeBannerTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = CrownGold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = activeBannerMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = BoneText
                )
            }
        }

        if (RegionalBossFactory.hasBoss(world.currentRegion) && world.boss.encounterActive && world.boss.isAlive) {
            BossHealthHudBar(
                boss = world.boss,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (activeBannerTitle != null) 66.dp else 4.dp)
            )
        }
    }
}

@Composable
private fun BossHealthHudBar(
    boss: com.example.engine.EldoriaBossState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(min = 230.dp, max = 310.dp)
            .background(DeepSlate.copy(alpha = 0.88f), MaterialTheme.shapes.small)
            .border(2.dp, CrimsonEmber, MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = boss.displayName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = CrownGold
            )
            Text(
                text = boss.phase.label,
                style = MaterialTheme.typography.labelSmall,
                color = CrystalCyan
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        // Boss HP Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .background(ObsidianNight, MaterialTheme.shapes.extraSmall)
                .border(1.dp, CrownGold.copy(alpha = 0.8f), MaterialTheme.shapes.extraSmall)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(boss.hpRatio)
                    .fillMaxHeight()
                    .background(CrimsonEmber)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        // Boss Poise/Stagger Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(ObsidianNight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(boss.poiseRatio)
                    .fillMaxHeight()
                    .background(CrownGold)
            )
        }
    }
}

@Composable
private fun ResourcePixelBar(
    label: String,
    value: Float,
    maxValue: Float,
    fillColor: Color,
    barWidth: Int
) {
    val ratio = if (maxValue > 0f) (value / maxValue).coerceIn(0f, 1f) else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedMist,
            modifier = Modifier.width(34.dp)
        )
        Box(
            modifier = Modifier
                .width(barWidth.dp)
                .height(7.dp)
                .background(ObsidianNight, MaterialTheme.shapes.extraSmall)
                .border(1.dp, StoneBorder, MaterialTheme.shapes.extraSmall)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .fillMaxHeight()
                    .background(fillColor)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "${value.roundToInt()}",
            style = MaterialTheme.typography.labelSmall,
            color = BoneText
        )
    }
}
