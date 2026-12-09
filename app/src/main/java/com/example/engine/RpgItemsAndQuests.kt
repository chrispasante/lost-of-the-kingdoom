package com.example.engine

enum class ItemCategory {
    WEAPON,
    SHIELD,
    CONSUMABLE,
    KEY_ITEM
}

data class ItemDefinition(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val description: String,
    val attackBonus: Float = 0f,
    val defenseBonus: Float = 0f,
    val critBonus: Float = 0f,
    val healAmount: Float = 0f
)

data class InventoryEntry(
    val item: ItemDefinition,
    val quantity: Int = 1
)

enum class QuestCategory {
    MAIN,
    SIDE
}

enum class QuestStatus {
    NOT_STARTED,
    IN_PROGRESS,
    READY_TO_TURN_IN,
    COMPLETED
}

data class QuestState(
    val id: String,
    val title: String,
    val category: QuestCategory,
    val description: String,
    val status: QuestStatus = QuestStatus.NOT_STARTED,
    val wardenDefeated: Boolean = false,
    val shrineChestOpened: Boolean = false,
    val rewardGold: Int = 80,
    val rewardXp: Int = 120
) {
    fun currentObjectiveText(): String = when (status) {
        QuestStatus.NOT_STARTED -> "Habla con Lyra junto al Obelisco del Despertar."
        QuestStatus.IN_PROGRESS -> when {
            !wardenDefeated -> "Derrota al Guardián de Raíz al este del Santuario (0/1)."
            !shrineChestOpened -> "Abre el Relicario del Santuario sobre la terraza (0/1)."
            else -> "Regresa con Lyra para entregar el hallazgo."
        }
        QuestStatus.READY_TO_TURN_IN -> "Vuelve con Lyra para completar la misión."
        QuestStatus.COMPLETED -> "Misión completada · Fragmento del Bosque asegurado."
    }
}

data class NpcDialogueOption(
    val label: String,
    val nextNodeId: String?,
    val actionTag: String? = null
)

data class NpcDialogueNode(
    val id: String,
    val speaker: String,
    val text: String,
    val options: List<NpcDialogueOption>
)

object EldoriaRpgCatalog {

    val ironSword = ItemDefinition(
        id = "wpn_iron_sword",
        name = "Espada de Hierro",
        category = ItemCategory.WEAPON,
        description = "Hoja templada de la guardia caída. Equilibrada y fiable.",
        attackBonus = 0f,
        critBonus = 0f
    )

    val eldoriaRunicSword = ItemDefinition(
        id = "wpn_eldoria_runic",
        name = "Espada Rúnica de Eldoria",
        category = ItemCategory.WEAPON,
        description = "Acero antiguo grabado con runas cian. +10 Daño, +12% Crítico.",
        attackBonus = 10f,
        critBonus = 0.12f
    )

    val dawnShield = ItemDefinition(
        id = "shd_dawn_shield",
        name = "Escudo del Alba",
        category = ItemCategory.SHIELD,
        description = "Broquel ligero ideal para ejecutar parries precisos.",
        defenseBonus = 0f
    )

    val barkGuardShield = ItemDefinition(
        id = "shd_bark_guard",
        name = "Escudo de Corteza Ancestral",
        category = ItemCategory.SHIELD,
        description = "Reforzado con madera petrificada de Eldoria. +25% mitigación.",
        defenseBonus = 0.25f
    )

    val vitalityPotion = ItemDefinition(
        id = "cns_vitality_potion",
        name = "Poción de Vitalidad",
        category = ItemCategory.CONSUMABLE,
        description = "Elixir herbal del bosque. Restaura 50 puntos de Vida.",
        healAmount = 50f
    )

    val forestCrystalShard = ItemDefinition(
        id = "key_forest_shard",
        name = "Fragmento del Bosque",
        category = ItemCategory.KEY_ITEM,
        description = "Esquirla luminosa del Primer Cristal Protector de Eldoria."
    )

    val sylvarionFangBlade = ItemDefinition(
        id = "wpn_sylvarion_blade",
        name = "Hoja Viva de Sylvarion",
        category = ItemCategory.WEAPON,
        description = "Espada forjada con savia cristalina del Coloso. +16 Daño, +18% Crítico.",
        attackBonus = 16f,
        critBonus = 0.18f
    )

    val sylvarionHeart = ItemDefinition(
        id = "key_sylvarion_heart",
        name = "Corazón de Sylvarion",
        category = ItemCategory.KEY_ITEM,
        description = "Núcleo ancestral purificado que desbloquea la senda a las Minas de Cristal."
    )

    val prismCrystalSword = ItemDefinition(
        id = "wpn_prism_sword",
        name = "Espada Prismática",
        category = ItemCategory.WEAPON,
        description = "Filo tallado en cuarzo resonante de las Minas. +13 Daño, +15% Crítico.",
        attackBonus = 13f,
        critBonus = 0.15f
    )

    val quartzBastionShield = ItemDefinition(
        id = "shd_quartz_bastion",
        name = "Égida de Cuarzo",
        category = ItemCategory.SHIELD,
        description = "Escudo geódico de las profundidades mineras. +32% mitigación.",
        defenseBonus = 0.32f
    )

    val crystalMinesShard = ItemDefinition(
        id = "key_mines_shard",
        name = "Fragmento de Cuarzo",
        category = ItemCategory.KEY_ITEM,
        description = "Segundo Cristal Protector recuperado de la Bóveda de Geoda."
    )

    val soulReaperBlade = ItemDefinition(
        id = "wpn_soul_reaper",
        name = "Hoja Espectral",
        category = ItemCategory.WEAPON,
        description = "Espada forjada con esencia del Pantano de las Almas. +18 Daño, +22% Crítico.",
        attackBonus = 18f,
        critBonus = 0.22f
    )

    val swampSoulShard = ItemDefinition(
        id = "key_swamp_shard",
        name = "Fragmento del Pantano",
        category = ItemCategory.KEY_ITEM,
        description = "Tercer Cristal Protector purificado en el Altar de la Ciénaga."
    )

    val glacialBlade = ItemDefinition(
        id = "wpn_glacial_blade",
        name = "Espada Glacial",
        category = ItemCategory.WEAPON,
        description = "Acero boreal templado en las cumbres heladas. +21 Daño, +20% Crítico.",
        attackBonus = 21f,
        critBonus = 0.20f
    )

    val frostGuardShield = ItemDefinition(
        id = "shd_frost_guard",
        name = "Escudo de Escarcha",
        category = ItemCategory.SHIELD,
        description = "Muralla de hielo eterno de las Montañas Heladas. +38% mitigación.",
        defenseBonus = 0.38f
    )

    val frozenMountainsShard = ItemDefinition(
        id = "key_ice_shard",
        name = "Fragmento Glacial",
        category = ItemCategory.KEY_ITEM,
        description = "Cuarto Cristal Protector liberado tras derrotar a Glacius."
    )

    val ashenEmberBlade = ItemDefinition(
        id = "wpn_ashen_ember",
        name = "Hoja de Ceniza",
        category = ItemCategory.WEAPON,
        description = "Mandoble forjado en brasas volcánicas del Reino de Ceniza. +24 Daño, +25% Crítico.",
        attackBonus = 24f,
        critBonus = 0.25f
    )

    val ashenKingdomShard = ItemDefinition(
        id = "key_ash_shard",
        name = "Fragmento de Ceniza",
        category = ItemCategory.KEY_ITEM,
        description = "Quinto Cristal Protector recuperado de la Ciudadela de Ignis."
    )

    val shadowAegisShield = ItemDefinition(
        id = "shd_shadow_aegis",
        name = "Égida Sombría",
        category = ItemCategory.SHIELD,
        description = "Escudo real del Castillo de las Sombras. +45% mitigación.",
        defenseBonus = 0.45f
    )

    val nightfallKatana = ItemDefinition(
        id = "wpn_nightfall_blade",
        name = "Filo del Ocaso",
        category = ItemCategory.WEAPON,
        description = "Hoja umbría de la guardia real caída. +27 Daño, +28% Crítico.",
        attackBonus = 27f,
        critBonus = 0.28f
    )

    val castleShadowsShard = ItemDefinition(
        id = "key_shadow_shard",
        name = "Fragmento Umbrío",
        category = ItemCategory.KEY_ITEM,
        description = "Sexto Cristal Protector arrebatado a Nyx en el Salón del Trono."
    )

    val lostDawnGreatsword = ItemDefinition(
        id = "wpn_lost_dawn",
        name = "Espada del Alba Perdida",
        category = ItemCategory.WEAPON,
        description = "Reliquia suprema del Reino Perdido. +32 Daño, +32% Crítico.",
        attackBonus = 32f,
        critBonus = 0.32f
    )

    val lostKingdomShard = ItemDefinition(
        id = "key_arcane_shard",
        name = "Séptimo Cristal del Reino",
        category = ItemCategory.KEY_ITEM,
        description = "El Último Cristal Protector restaurado tras vencer a Aethelgard."
    )

    val allItems: Map<String, ItemDefinition> = listOf(
        ironSword,
        eldoriaRunicSword,
        prismCrystalSword,
        sylvarionFangBlade,
        soulReaperBlade,
        glacialBlade,
        ashenEmberBlade,
        nightfallKatana,
        lostDawnGreatsword,
        dawnShield,
        barkGuardShield,
        quartzBastionShield,
        frostGuardShield,
        shadowAegisShield,
        vitalityPotion,
        forestCrystalShard,
        sylvarionHeart,
        crystalMinesShard,
        swampSoulShard,
        frozenMountainsShard,
        ashenKingdomShard,
        castleShadowsShard,
        lostKingdomShard
    ).associateBy { it.id }

    fun initialInventory(): List<InventoryEntry> = listOf(
        InventoryEntry(ironSword, 1),
        InventoryEntry(dawnShield, 1),
        InventoryEntry(vitalityPotion, 2)
    )

    fun initialMainQuest(): QuestState = QuestState(
        id = "q_main_eldoria_echoes",
        title = "Ecos del Cristal Perdido",
        category = QuestCategory.MAIN,
        description = "Lyra busca señales de los siete cristales en las ruinas del Bosque de Eldoria."
    )

    fun buildLyraDialogue(quest: QuestState): Map<String, NpcDialogueNode> {
        return when (quest.status) {
            QuestStatus.NOT_STARTED -> mapOf(
                "start" to NpcDialogueNode(
                    id = "start",
                    speaker = "Lyra, Guardiana del Claro",
                    text = "Por fin despiertas, Kael. El sello de Eldoria se fracturó y las raíces han despertado a los antiguos guardianes.",
                    options = listOf(
                        NpcDialogueOption("¿Qué ha ocurrido en el reino?", "lore"),
                        NpcDialogueOption("Acepto ayudarte. ¿Qué debo hacer?", "accept", actionTag = "ACCEPT_QUEST")
                    )
                ),
                "lore" to NpcDialogueNode(
                    id = "lore",
                    speaker = "Lyra, Guardiana del Claro",
                    text = "Los Siete Cristales sostenían el equilibrio. Al este aguarda el Guardián de Raíz custodiando el Relicario del Santuario.",
                    options = listOf(
                        NpcDialogueOption("Recuperaré la reliquia.", "accept", actionTag = "ACCEPT_QUEST"),
                        NpcDialogueOption("Volveré luego.", null)
                    )
                ),
                "accept" to NpcDialogueNode(
                    id = "accept",
                    speaker = "Lyra, Guardiana del Claro",
                    text = "Toma esta Poción de Vitalidad. Derrota al Guardián de Raíz al este y abre el Relicario sobre la terraza.",
                    options = listOf(
                        NpcDialogueOption("En marcha.", null)
                    )
                )
            )

            QuestStatus.IN_PROGRESS -> mapOf(
                "start" to NpcDialogueNode(
                    id = "start",
                    speaker = "Lyra, Guardiana del Claro",
                    text = "Aún queda peligro en el bosque. Objetivo actual: ${quest.currentObjectiveText()}",
                    options = listOf(
                        NpcDialogueOption("¿Algún consejo de combate?", "tip"),
                        NpcDialogueOption("Seguiré explorando.", null)
                    )
                ),
                "tip" to NpcDialogueNode(
                    id = "tip",
                    speaker = "Lyra, Guardiana del Claro",
                    text = "Usa el Escudo justo antes de un golpe enemigo para ejecutar un Parry y romper su postura. Busca grietas brillantes en los muros del este.",
                    options = listOf(
                        NpcDialogueOption("Entendido.", null)
                    )
                )
            )

            QuestStatus.READY_TO_TURN_IN -> mapOf(
                "start" to NpcDialogueNode(
                    id = "start",
                    speaker = "Lyra, Guardiana del Claro",
                    text = "¡Has vencido al Guardián de Raíz y recuperado el Relicario! Toma este Fragmento del Bosque y el tesoro del santuario.",
                    options = listOf(
                        NpcDialogueOption("Recibir Fragmento y recompensa", "complete", actionTag = "COMPLETE_QUEST")
                    )
                ),
                "complete" to NpcDialogueNode(
                    id = "complete",
                    speaker = "Lyra, Guardiana del Claro",
                    text = "El primer eco responde a tu llamada, Kael. Más allá del Portal del Este aguardan las Minas de Cristal y el primer gran jefe.",
                    options = listOf(
                        NpcDialogueOption("Continuar aventura.", null)
                    )
                )
            )

            QuestStatus.COMPLETED -> mapOf(
                "start" to NpcDialogueNode(
                    id = "start",
                    speaker = "Lyra, Guardiana del Claro",
                    text = "El Fragmento del Bosque brilla contigo. Prepárate bien antes de cruzar hacia el corazón de Eldoria.",
                    options = listOf(
                        NpcDialogueOption("Hasta pronto, Lyra.", null)
                    )
                )
            )
        }
    }
}
