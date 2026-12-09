package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.CombatWorldState
import com.example.engine.EldoriaRpgCatalog
import com.example.engine.ForgeCatalog
import com.example.engine.ItemCategory
import com.example.engine.ItemDefinition
import com.example.engine.MagicElement
import com.example.engine.NpcDialogueNode
import com.example.engine.QuestStatus
import com.example.engine.RegionId
import com.example.engine.RegionalBossFactory
import com.example.engine.SkillBranch
import com.example.engine.SkillNodeId
import com.example.engine.WorldRegionRegistry
import com.example.ui.components.PixelFramePanel
import com.example.ui.components.PixelMenuButton
import com.example.ui.theme.BoneText
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.EldoriaEmerald
import com.example.ui.theme.MutedMist
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.StonePanel
import kotlin.math.roundToInt

enum class RpgModalTab {
    INVENTORY,
    FORGE,
    SKILLS,
    MAP,
    QUESTS
}

@Composable
fun NpcDialogueOverlay(
    node: NpcDialogueNode,
    onSelectOption: (nextNodeId: String?, actionTag: String?) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.56f))
            .clickable(enabled = false) {}
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        PixelFramePanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            borderColor = CrownGold,
            backgroundColor = DeepSlate.copy(alpha = 0.96f)
        ) {
            Text(
                text = node.speaker,
                style = MaterialTheme.typography.titleMedium,
                color = CrownGold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = node.text,
                style = MaterialTheme.typography.bodyLarge,
                color = BoneText
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                node.options.forEachIndexed { idx, opt ->
                    PixelMenuButton(
                        text = opt.label,
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        testTag = "dialogue_option_$idx",
                        highlighted = idx == 0,
                        onClick = { onSelectOption(opt.nextNodeId, opt.actionTag) }
                    )
                }
            }
        }
    }
}

@Composable
fun RpgMenuModal(
    world: CombatWorldState,
    activeTab: RpgModalTab,
    onSelectTab: (RpgModalTab) -> Unit,
    onEquipOrUseItem: (ItemDefinition) -> Unit,
    onForgeItem: (ItemDefinition) -> Unit,
    onUnlockSkill: (SkillNodeId) -> Unit,
    onUnlockElement: (MagicElement, Boolean) -> Unit,
    onSelectElement: (MagicElement) -> Unit,
    onFastTravelObelisk: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.85f))
            .clickable(enabled = false) {}
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelFramePanel(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            borderColor = CrownGold
        ) {
            // Header tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RpgTabChip(
                    text = "EQUIPO",
                    icon = Icons.Filled.Backpack,
                    selected = activeTab == RpgModalTab.INVENTORY,
                    accent = CrownGold,
                    testTag = "tab_inventory",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(RpgModalTab.INVENTORY) }
                )
                RpgTabChip(
                    text = "FORJA",
                    icon = Icons.Filled.Build,
                    selected = activeTab == RpgModalTab.FORGE,
                    accent = CrimsonEmber,
                    testTag = "tab_forge",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(RpgModalTab.FORGE) }
                )
                RpgTabChip(
                    text = "MAGIA",
                    icon = Icons.Filled.AutoAwesome,
                    selected = activeTab == RpgModalTab.SKILLS,
                    accent = EldoriaEmerald,
                    testTag = "tab_skills",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(RpgModalTab.SKILLS) }
                )
                RpgTabChip(
                    text = "MAPA",
                    icon = Icons.Filled.Explore,
                    selected = activeTab == RpgModalTab.MAP,
                    accent = CrystalCyan,
                    testTag = "tab_map",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(RpgModalTab.MAP) }
                )
                RpgTabChip(
                    text = "MISIONES",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    selected = activeTab == RpgModalTab.QUESTS,
                    accent = CrownGold,
                    testTag = "tab_quests",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(RpgModalTab.QUESTS) }
                )
                RpgTabChip(
                    text = "VOLVER",
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    selected = false,
                    accent = BoneText,
                    testTag = "close_rpg_modal",
                    modifier = Modifier.width(102.dp),
                    onClick = onDismiss
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (activeTab) {
                RpgModalTab.INVENTORY -> InventoryTabContent(
                    world = world,
                    onEquipOrUseItem = onEquipOrUseItem,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                RpgModalTab.FORGE -> ForgeTabContent(
                    world = world,
                    onForgeItem = onForgeItem,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                RpgModalTab.SKILLS -> SkillsAndMagicTabContent(
                    world = world,
                    onUnlockSkill = onUnlockSkill,
                    onUnlockElement = onUnlockElement,
                    onSelectElement = onSelectElement,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                RpgModalTab.MAP -> MapAndFastTravelTabContent(
                    world = world,
                    onFastTravelObelisk = onFastTravelObelisk,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                RpgModalTab.QUESTS -> QuestsTabContent(
                    world = world,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RpgTabChip(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
            .background(
                color = if (selected) accent.copy(alpha = 0.22f) else StonePanel.copy(alpha = 0.86f),
                shape = MaterialTheme.shapes.small
            )
            .border(
                width = 2.dp,
                color = if (selected) accent else StoneBorder,
                shape = MaterialTheme.shapes.small
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = if (selected) accent else BoneText,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) accent else BoneText
        )
    }
}

@Composable
private fun InventoryTabContent(
    world: CombatWorldState,
    onEquipOrUseItem: (ItemDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Character Status & Equipped Gear
        PixelFramePanel(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight(),
            borderColor = StoneBorder,
            backgroundColor = StonePanel.copy(alpha = 0.65f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_kael_portrait_1796760947229),
                    contentDescription = "Kael",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .border(1.5.dp, CrystalCyan, MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "KAEL · NIVEL ${world.playerLevel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrownGold
                    )
                    Text(
                        text = "XP: ${world.xpTotal}/${world.playerLevel * 100} · Oro: ${world.gold} · PH: ${world.skillPoints}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrystalCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            val atkTotal = 18 + world.effectiveWeaponAttackBonus().roundToInt()
            val critPct = ((0.12f + world.effectiveCritBonus()) * 100f).roundToInt()
            val defPct = (world.effectiveShieldDefenseBonus() * 100f).roundToInt()
            Text(
                text = "Vida: ${world.kael.hp.roundToInt()}/${world.kael.maxHp.roundToInt()} · Stamina: ${world.kael.maxStamina.roundToInt()} · Maná: ${world.kael.maxMana.roundToInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = BoneText
            )
            Text(
                text = "Ataque: $atkTotal · Crítico: $critPct% · Mitigación: +$defPct%",
                style = MaterialTheme.typography.labelSmall,
                color = MutedMist
            )

            Spacer(modifier = Modifier.height(10.dp))
            val wpnLvl = world.weaponUpgradeLevel()
            val shdLvl = world.shieldUpgradeLevel()
            Text("ARMA EQUIPADA", style = MaterialTheme.typography.labelSmall, color = CrownGold)
            Text(
                text = if (wpnLvl > 0) "${world.equippedWeapon.name} +$wpnLvl" else world.equippedWeapon.name,
                style = MaterialTheme.typography.bodyMedium,
                color = BoneText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text("ESCUDO EQUIPADO", style = MaterialTheme.typography.labelSmall, color = CrystalCyan)
            Text(
                text = if (shdLvl > 0) "${world.equippedShield.name} +$shdLvl" else world.equippedShield.name,
                style = MaterialTheme.typography.bodyMedium,
                color = BoneText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text("MAGIA ACTIVA", style = MaterialTheme.typography.labelSmall, color = Color(world.equippedElement.primaryColorHex))
            Text(
                text = "${world.equippedElement.spellName} (${world.effectiveSpellDamage().roundToInt()} Daño · ${world.effectiveManaCost().roundToInt()}M)",
                style = MaterialTheme.typography.labelSmall,
                color = BoneText
            )
        }

        // Right: Bag Items List
        Column(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            world.inventory.forEach { entry ->
                val item = entry.item
                val isEquipped = item.id == world.equippedWeaponId || item.id == world.equippedShieldId
                val upgradeLvl = when (item.category) {
                    ItemCategory.WEAPON -> world.weaponUpgradeLevel(item.id)
                    ItemCategory.SHIELD -> world.shieldUpgradeLevel(item.id)
                    else -> 0
                }
                val itemName = buildString {
                    append(item.name)
                    if (upgradeLvl > 0) append(" +$upgradeLvl")
                    if (entry.quantity > 1) append(" (x${entry.quantity})")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StonePanel.copy(alpha = 0.85f), MaterialTheme.shapes.small)
                        .border(
                            width = 1.5.dp,
                            color = if (isEquipped) CrystalCyan else StoneBorder,
                            shape = MaterialTheme.shapes.small
                        )
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = itemName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isEquipped) CrystalCyan else CrownGold
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedMist
                        )
                    }

                    val actionText = when {
                        isEquipped -> "EQUIPADO"
                        item.category == ItemCategory.WEAPON || item.category == ItemCategory.SHIELD -> "EQUIPAR"
                        item.category == ItemCategory.CONSUMABLE -> "USAR"
                        else -> "CLAVE"
                    }
                    val canAct = !isEquipped && item.category != ItemCategory.KEY_ITEM
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("item_action_${item.id}")
                            .background(
                                color = if (canAct) CrownGold.copy(alpha = 0.22f) else ObsidianNight.copy(alpha = 0.5f),
                                shape = MaterialTheme.shapes.small
                            )
                            .border(
                                1.5.dp,
                                if (canAct) CrownGold else StoneBorder,
                                MaterialTheme.shapes.small
                            )
                            .clickable(enabled = canAct) { onEquipOrUseItem(item) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = actionText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (canAct) CrownGold else MutedMist
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgeTabContent(
    world: CombatWorldState,
    onForgeItem: (ItemDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    val forgeableItems = world.inventory
        .map { it.item }
        .filter { it.category == ItemCategory.WEAPON || it.category == ItemCategory.SHIELD }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PixelFramePanel(
            borderColor = CrownGold,
            backgroundColor = StonePanel.copy(alpha = 0.72f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YUNQUE DE ELDORIA · FORJA DE EQUIPO",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrownGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Templa tus armas (+4 Daño y +2% Crítico por nivel) y escudos (+6% Mitigación por nivel) hasta +${ForgeCatalog.MAX_UPGRADE_LEVEL}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = BoneText
                    )
                }
                Text(
                    text = "ORO: ${world.gold}",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrownGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        forgeableItems.forEach { item ->
            val isWeapon = item.category == ItemCategory.WEAPON
            val currentLvl = if (isWeapon) world.weaponUpgradeLevel(item.id) else world.shieldUpgradeLevel(item.id)
            val isMax = currentLvl >= ForgeCatalog.MAX_UPGRADE_LEVEL
            val cost = ForgeCatalog.upgradeCostGold(currentLvl)
            val canAfford = !isMax && world.gold >= cost
            val isEquipped = item.id == world.equippedWeaponId || item.id == world.equippedShieldId

            val statsSummary = if (isWeapon) {
                val atkNow = item.attackBonus + ForgeCatalog.weaponAttackBonus(currentLvl)
                val critNow = ((item.critBonus + ForgeCatalog.weaponCritBonus(currentLvl)) * 100f).roundToInt()
                if (isMax) {
                    "Bonificación máxima: +${atkNow.roundToInt()} Daño · +$critNow% Crítico"
                } else {
                    val atkNext = item.attackBonus + ForgeCatalog.weaponAttackBonus(currentLvl + 1)
                    val critNext = ((item.critBonus + ForgeCatalog.weaponCritBonus(currentLvl + 1)) * 100f).roundToInt()
                    "Actual: +${atkNow.roundToInt()} Daño (+$critNow% Crít) -> Siguiente: +${atkNext.roundToInt()} Daño (+$critNext% Crít)"
                }
            } else {
                val defNow = ((item.defenseBonus + ForgeCatalog.shieldDefenseBonus(currentLvl)) * 100f).roundToInt()
                if (isMax) {
                    "Mitigación máxima al bloquear: +$defNow%"
                } else {
                    val defNext = ((item.defenseBonus + ForgeCatalog.shieldDefenseBonus(currentLvl + 1)) * 100f).roundToInt()
                    "Actual: +$defNow% Mitigación -> Siguiente: +$defNext% Mitigación"
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StonePanel.copy(alpha = 0.85f), MaterialTheme.shapes.small)
                    .border(
                        width = 1.5.dp,
                        color = if (isEquipped) CrystalCyan else StoneBorder,
                        shape = MaterialTheme.shapes.small
                    )
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "${item.name} +$currentLvl" + if (isEquipped) " · EQUIPADO" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isEquipped) CrystalCyan else CrownGold
                    )
                    Text(
                        text = statsSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = BoneText
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("forge_item_${item.id}")
                        .background(
                            color = when {
                                isMax -> EldoriaEmerald.copy(alpha = 0.22f)
                                canAfford -> CrownGold.copy(alpha = 0.22f)
                                else -> ObsidianNight.copy(alpha = 0.55f)
                            },
                            shape = MaterialTheme.shapes.small
                        )
                        .border(
                            width = 1.5.dp,
                            color = when {
                                isMax -> EldoriaEmerald
                                canAfford -> CrownGold
                                else -> StoneBorder
                            },
                            shape = MaterialTheme.shapes.small
                        )
                        .clickable(enabled = canAfford) { onForgeItem(item) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isMax) "MÁXIMO (+5)" else "FORJAR +${currentLvl + 1} · $cost Oro",
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            isMax -> EldoriaEmerald
                            canAfford -> CrownGold
                            else -> MutedMist
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillsAndMagicTabContent(
    world: CombatWorldState,
    onUnlockSkill: (SkillNodeId) -> Unit,
    onUnlockElement: (MagicElement, Boolean) -> Unit,
    onSelectElement: (MagicElement) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left: Skill Tree (6 Passive Nodes)
        Column(
            modifier = Modifier
                .weight(0.47f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PixelFramePanel(
                borderColor = EldoriaEmerald,
                backgroundColor = StonePanel.copy(alpha = 0.72f)
            ) {
                Text(
                    text = "ÁRBOL DE HABILIDADES · ${world.skillPoints} PH",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrownGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Obtén Puntos de Habilidad (PH) al subir de nivel o derrotar jefes.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedMist
                )
            }

            SkillNodeId.entries.forEach { node ->
                val isUnlocked = world.unlockedSkills.contains(node)
                val canLearn = !isUnlocked && world.skillPoints >= node.spCost
                val branchColor = when (node.branch) {
                    SkillBranch.COMBAT -> CrimsonEmber
                    SkillBranch.ARCANE -> CrystalCyan
                    SkillBranch.SURVIVAL -> EldoriaEmerald
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StonePanel.copy(alpha = 0.85f), MaterialTheme.shapes.small)
                        .border(
                            width = 1.5.dp,
                            color = if (isUnlocked) branchColor else StoneBorder,
                            shape = MaterialTheme.shapes.small
                        )
                        .padding(9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "${node.branch.label.uppercase()} · ${node.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isUnlocked) branchColor else CrownGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = node.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = BoneText
                        )
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("skill_node_${node.name}")
                            .background(
                                color = when {
                                    isUnlocked -> branchColor.copy(alpha = 0.2f)
                                    canLearn -> CrownGold.copy(alpha = 0.22f)
                                    else -> ObsidianNight.copy(alpha = 0.55f)
                                },
                                shape = MaterialTheme.shapes.small
                            )
                            .border(
                                width = 1.5.dp,
                                color = when {
                                    isUnlocked -> branchColor
                                    canLearn -> CrownGold
                                    else -> StoneBorder
                                },
                                shape = MaterialTheme.shapes.small
                            )
                            .clickable(enabled = canLearn) { onUnlockSkill(node) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isUnlocked) "ACTIVA" else "${node.spCost} PH",
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isUnlocked -> branchColor
                                canLearn -> CrownGold
                                else -> MutedMist
                            }
                        )
                    }
                }
            }
        }

        // Right: 7 Magic Elements Grimoire
        Column(
            modifier = Modifier
                .weight(0.53f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PixelFramePanel(
                borderColor = CrystalCyan,
                backgroundColor = StonePanel.copy(alpha = 0.72f)
            ) {
                Text(
                    text = "LOS 7 ELEMENTOS · ORO ${world.gold} · ${world.skillPoints} PH",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrystalCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Desbloquea hechizos con Oro o 1 PH. Toca el botón elemental en combate para lanzarlos.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedMist
                )
            }

            MagicElement.entries.forEach { element ->
                val isUnlocked = world.unlockedElements.contains(element)
                val isEquipped = world.equippedElement == element
                val elemColor = Color(element.primaryColorHex)
                val effDmg = world.effectiveSpellDamage(element).roundToInt()
                val effCost = world.effectiveManaCost(element).roundToInt()
                val perkText = buildString {
                    append("$effDmg Daño · ${effCost}M · ${element.staggerPower.roundToInt()} Postura")
                    if (element.healOnCast > 0f) append(" · +${element.healOnCast.roundToInt()} HP")
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StonePanel.copy(alpha = 0.85f), MaterialTheme.shapes.small)
                        .border(
                            width = 1.5.dp,
                            color = if (isEquipped) elemColor else StoneBorder,
                            shape = MaterialTheme.shapes.small
                        )
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(elemColor, CircleShape)
                                    .border(1.dp, Color(element.glowColorHex), CircleShape)
                            )
                            Column {
                                Text(
                                    text = "${element.displayName.uppercase()} · ${element.spellName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = elemColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${element.regionOrigin} · $perkText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BoneText
                                )
                            }
                        }

                        if (isUnlocked) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("select_element_${element.name}")
                                    .background(
                                        color = if (isEquipped) elemColor.copy(alpha = 0.24f) else CrownGold.copy(alpha = 0.18f),
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .border(
                                        1.5.dp,
                                        if (isEquipped) elemColor else CrownGold,
                                        MaterialTheme.shapes.small
                                    )
                                    .clickable(enabled = !isEquipped) { onSelectElement(element) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isEquipped) "EQUIPADO" else "EQUIPAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEquipped) elemColor else CrownGold
                                )
                            }
                        }
                    }

                    if (!isUnlocked) {
                        val canGold = world.gold >= element.unlockCostGold
                        val canSp = world.skillPoints >= 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("unlock_element_gold_${element.name}")
                                    .background(
                                        color = if (canGold) CrownGold.copy(alpha = 0.20f) else ObsidianNight.copy(alpha = 0.55f),
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .border(1.5.dp, if (canGold) CrownGold else StoneBorder, MaterialTheme.shapes.small)
                                    .clickable(enabled = canGold) { onUnlockElement(element, false) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${element.unlockCostGold} Oro",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canGold) CrownGold else MutedMist
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("unlock_element_sp_${element.name}")
                                    .background(
                                        color = if (canSp) elemColor.copy(alpha = 0.20f) else ObsidianNight.copy(alpha = 0.55f),
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .border(1.5.dp, if (canSp) elemColor else StoneBorder, MaterialTheme.shapes.small)
                                    .clickable(enabled = canSp) { onUnlockElement(element, true) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Desbloquear (1 PH)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canSp) elemColor else MutedMist
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapAndFastTravelTabContent(
    world: CombatWorldState,
    onFastTravelObelisk: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shardsOwned = buildList {
        if (world.inventory.any { it.item.id == EldoriaRpgCatalog.forestCrystalShard.id } ||
            world.mainQuest.status == QuestStatus.COMPLETED
        ) {
            add("Bosque")
        }
        if (world.inventory.any { it.item.id == EldoriaRpgCatalog.sylvarionHeart.id } ||
            world.defeatedUniqueIds.contains("boss_sylvarion") ||
            (world.currentRegion == RegionId.ELDORIA_FOREST && !world.boss.isAlive)
        ) {
            add("Sylvarion")
        }
        if (world.inventory.any { it.item.id == EldoriaRpgCatalog.crystalMinesShard.id }) {
            add("Cuarzo")
        }
        if (world.inventory.any { it.item.id == EldoriaRpgCatalog.swampSoulShard.id }) {
            add("Pantano")
        }
        if (world.inventory.any { it.item.id == EldoriaRpgCatalog.frozenMountainsShard.id }) {
            add("Montañas")
        }
        if (world.inventory.any { it.item.id == EldoriaRpgCatalog.ashenKingdomShard.id }) {
            add("Ceniza")
        }
        if (world.inventory.any { it.item.id == EldoriaRpgCatalog.castleShadowsShard.id }) {
            add("Sombras")
        }
        if (world.inventory.any { it.item.id == EldoriaRpgCatalog.lostKingdomShard.id }) {
            add("Reino Perdido")
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PixelFramePanel(
            borderColor = CrystalCyan,
            backgroundColor = StonePanel.copy(alpha = 0.72f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ATLAS DE ELDORIA · VIAJE RÁPIDO",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrystalCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Activa obeliscos al explorar cada región o cruza portales para desbloquear nuevos destinos.",
                        style = MaterialTheme.typography.labelSmall,
                        color = BoneText
                    )
                }
                Text(
                    text = "OBELISCOS ${world.discoveredObelisks.size}/${WorldRegionRegistry.allObelisks.size} · FRAGMENTOS ${shardsOwned.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrownGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        RegionId.entries.forEach { region ->
            val accent = Color(region.accentColorHex)
            val isHere = world.currentRegion == region
            val regionObelisks = WorldRegionRegistry.allObelisks.filter { it.regionId == region }

            PixelFramePanel(
                borderColor = if (isHere) accent else StoneBorder,
                backgroundColor = StonePanel.copy(alpha = 0.78f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "${region.orderIndex + 1}. ${region.displayName.uppercase()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = region.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedMist
                        )
                    }
                    if (isHere) {
                        Text(
                            text = "REGIÓN ACTUAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    regionObelisks.forEach { obelisk ->
                        val isDiscovered = world.discoveredObelisks.contains(obelisk.id)
                        val isActiveCheckpoint = world.kael.activeCheckpointId == obelisk.id && isHere

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianNight.copy(alpha = 0.45f), MaterialTheme.shapes.small)
                                .border(
                                    width = 1.dp,
                                    color = if (isActiveCheckpoint) accent else StoneBorder,
                                    shape = MaterialTheme.shapes.small
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = obelisk.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDiscovered) BoneText else MutedMist
                                )
                                Text(
                                    text = if (isActiveCheckpoint) {
                                        "Posición actual de vinculación"
                                    } else if (isDiscovered) {
                                        "Obelisco sintonizado · Listo para viaje rápido"
                                    } else {
                                        "Explora ${region.displayName} para sintonizar este obelisco"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActiveCheckpoint) accent else MutedMist
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fast_travel_${obelisk.id}")
                                    .background(
                                        color = when {
                                            isActiveCheckpoint -> accent.copy(alpha = 0.18f)
                                            isDiscovered -> CrystalCyan.copy(alpha = 0.22f)
                                            else -> ObsidianNight.copy(alpha = 0.65f)
                                        },
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = when {
                                            isActiveCheckpoint -> accent
                                            isDiscovered -> CrystalCyan
                                            else -> StoneBorder
                                        },
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .clickable(enabled = isDiscovered && !isActiveCheckpoint) {
                                        onFastTravelObelisk(obelisk.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        isActiveCheckpoint -> "UBICACIÓN ACTUAL"
                                        isDiscovered -> "VIAJAR AQUÍ"
                                        else -> "NO DESCUBIERTO"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isActiveCheckpoint -> accent
                                        isDiscovered -> CrystalCyan
                                        else -> MutedMist
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestsTabContent(
    world: CombatWorldState,
    modifier: Modifier = Modifier
) {
    val q = world.mainQuest
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PixelFramePanel(
            borderColor = if (q.status == QuestStatus.COMPLETED) EldoriaEmerald else CrystalCyan,
            backgroundColor = StonePanel.copy(alpha = 0.72f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MISIÓN PRINCIPAL · ${q.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrownGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (q.status) {
                        QuestStatus.NOT_STARTED -> "DISPONIBLE"
                        QuestStatus.IN_PROGRESS -> "EN CURSO"
                        QuestStatus.READY_TO_TURN_IN -> "ENTREGAR"
                        QuestStatus.COMPLETED -> "COMPLETADA"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = CrystalCyan
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(q.description, style = MaterialTheme.typography.bodyMedium, color = BoneText)
            Spacer(modifier = Modifier.height(10.dp))

            QuestCheckRow("Hablar con Lyra en el Claro del Despertar", q.status != QuestStatus.NOT_STARTED)
            QuestCheckRow("Derrotar al Guardián de Raíz al este", q.wardenDefeated)
            QuestCheckRow("Abrir el Relicario del Santuario", q.shrineChestOpened)
            QuestCheckRow("Recibir el Fragmento del Bosque con Lyra", q.status == QuestStatus.COMPLETED)

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Recompensa: Fragmento del Bosque · ${q.rewardGold} Oro · ${q.rewardXp} XP",
                style = MaterialTheme.typography.labelSmall,
                color = CrownGold
            )
        }

        val bossRegions = listOf(
            RegionId.ELDORIA_FOREST,
            RegionId.FROZEN_MOUNTAINS,
            RegionId.ASHEN_KINGDOM,
            RegionId.CASTLE_OF_SHADOWS,
            RegionId.THE_LOST_KINGDOM
        )
        bossRegions.forEach { region ->
            val templateBoss = RegionalBossFactory.createBossForRegion(region)
            val isDefeated = world.defeatedUniqueIds.contains(templateBoss.id) ||
                (world.currentRegion == region && !world.boss.isAlive)
            val isActiveNow = world.currentRegion == region && world.boss.encounterActive && world.boss.isAlive
            val weaponName = EldoriaRpgCatalog.allItems[templateBoss.rewardWeaponId]?.name ?: "Arma Única"

            PixelFramePanel(
                borderColor = if (isDefeated) EldoriaEmerald else Color(region.accentColorHex),
                backgroundColor = StonePanel.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${region.displayName.uppercase()} · ${templateBoss.shortName.uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrownGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isDefeated -> "PURIFICADO"
                            isActiveNow -> "EN COMBATE"
                            else -> "ACTIVO"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDefeated) CrystalCyan else CrownGold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${templateBoss.displayName} (${templateBoss.subtitle}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BoneText
                )
                Spacer(modifier = Modifier.height(6.dp))
                QuestCheckRow("Derrotar a ${templateBoss.shortName}", isDefeated)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Recompensa: $weaponName · Cristal Regional · ${templateBoss.rewardGold} Oro · ${templateBoss.rewardXp} XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrownGold
                )
            }
        }
    }
}

@Composable
private fun QuestCheckRow(label: String, done: Boolean) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = label,
            tint = if (done) CrystalCyan else MutedMist,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) CrystalCyan else BoneText
        )
    }
}
