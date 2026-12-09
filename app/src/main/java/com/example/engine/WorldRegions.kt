package com.example.engine

enum class RegionId(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val worldWidth: Float,
    val accentColorHex: Long,
    val orderIndex: Int
) {
    ELDORIA_FOREST(
        id = "eldoria_forest",
        displayName = "Bosque de Eldoria",
        subtitle = "Ruinas del Despertar y Santuario de Sylvarion",
        worldWidth = 2440f,
        accentColorHex = 0xFF3FD982,
        orderIndex = 0
    ),
    CRYSTAL_MINES(
        id = "crystal_mines",
        displayName = "Minas de Cristal",
        subtitle = "Cavernas de Cuarzo Resonante y Geodas Antiguas",
        worldWidth = 2160f,
        accentColorHex = 0xFF47E5FF,
        orderIndex = 1
    ),
    SWAMP_OF_SOULS(
        id = "swamp_of_souls",
        displayName = "Pantano de las Almas",
        subtitle = "Ciénaga Espectral y Cripta de los Caídos",
        worldWidth = 2240f,
        accentColorHex = 0xFF8C6EFF,
        orderIndex = 2
    ),
    FROZEN_MOUNTAINS(
        id = "frozen_mountains",
        displayName = "Montañas Heladas",
        subtitle = "Cumbres Boreales y Trono de Glacius",
        worldWidth = 2320f,
        accentColorHex = 0xFF7AD7FF,
        orderIndex = 3
    ),
    ASHEN_KINGDOM(
        id = "ashen_kingdom",
        displayName = "Reino de Ceniza",
        subtitle = "Tierras Volcánicas y Ciudadela de Ignis",
        worldWidth = 2360f,
        accentColorHex = 0xFFFF6B3D,
        orderIndex = 4
    ),
    CASTLE_OF_SHADOWS(
        id = "castle_of_shadows",
        displayName = "Castillo de las Sombras",
        subtitle = "Salón del Eclipse y Guardia de Nyx",
        worldWidth = 2400f,
        accentColorHex = 0xFFB84DFF,
        orderIndex = 5
    ),
    THE_LOST_KINGDOM(
        id = "the_lost_kingdom",
        displayName = "El Reino Perdido",
        subtitle = "Sagrario Dorado de Eldoria y Trono Final",
        worldWidth = 2480f,
        accentColorHex = 0xFFE0B454,
        orderIndex = 6
    );

    companion object {
        fun fromId(raw: String?): RegionId =
            entries.firstOrNull { it.id == raw } ?: ELDORIA_FOREST
    }
}

data class ObeliskDestination(
    val id: String,
    val regionId: RegionId,
    val title: String,
    val x: Float,
    val y: Float
)

object WorldRegionRegistry {

    private val cachedLevels: Map<RegionId, EldoriaLevel> by lazy {
        mapOf(
            RegionId.ELDORIA_FOREST to EldoriaForestLevelFactory.createAwakeningClearing(),
            RegionId.CRYSTAL_MINES to createCrystalMinesLevel(),
            RegionId.SWAMP_OF_SOULS to createSwampOfSoulsLevel(),
            RegionId.FROZEN_MOUNTAINS to OuterRegionsFactory.createFrozenMountainsLevel(),
            RegionId.ASHEN_KINGDOM to OuterRegionsFactory.createAshenKingdomLevel(),
            RegionId.CASTLE_OF_SHADOWS to OuterRegionsFactory.createCastleOfShadowsLevel(),
            RegionId.THE_LOST_KINGDOM to OuterRegionsFactory.createLostKingdomLevel()
        )
    }

    val allObelisks: List<ObeliskDestination> by lazy {
        RegionId.entries.flatMap { region ->
            createLevel(region).interactables
                .filter { it.type == InteractableType.CHECKPOINT_OBELISK }
                .map { cp ->
                    ObeliskDestination(
                        id = cp.id,
                        regionId = region,
                        title = cp.title,
                        x = cp.x,
                        y = cp.y
                    )
                }
        }
    }

    fun createLevel(regionId: RegionId): EldoriaLevel {
        return cachedLevels[regionId] ?: EldoriaForestLevelFactory.createAwakeningClearing()
    }

    fun findObelisk(obeliskId: String): ObeliskDestination? =
        allObelisks.firstOrNull { it.id == obeliskId }

    fun findInteractable(interactableId: String): WorldInteractable? {
        for (region in RegionId.entries) {
            val found = createLevel(region).interactables.firstOrNull { it.id == interactableId }
            if (found != null) return found
        }
        return null
    }

    fun createCrystalMinesLevel(): EldoriaLevel {
        val groundY = PixelViewportConfig.GROUND_Y
        val platforms = listOf(
            // Main subterranean stone & crystal decks with two chasm gaps
            PlatformRect(x = 0f, y = groundY, width = 760f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 864f, y = groundY, width = 620f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 1580f, y = groundY, width = 580f, height = 64f, isOneWay = false, allowsLedgeGrab = false),

            // Elevated quartz mining bridges
            PlatformRect(x = 300f, y = 242f, width = 104f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 468f, y = 196f, width = 112f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 780f, y = 258f, width = 68f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1020f, y = 232f, width = 128f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 1220f, y = 186f, width = 104f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1500f, y = 256f, width = 64f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1712f, y = 224f, width = 110f, height = 16f, isOneWay = false, allowsLedgeGrab = true)
        )

        val hazards = listOf(
            HazardRect(x = 760f, y = 326f, width = 104f, height = 34f, damage = 28),
            HazardRect(x = 1484f, y = 326f, width = 96f, height = 34f, damage = 30)
        )

        val breakableWalls = listOf(
            BreakableWall(
                id = "wall_mines_crystal",
                x = 1720f,
                y = 240f,
                width = 22f,
                height = 56f,
                hp = 48f,
                maxHp = 48f
            )
        )

        val interactables = listOf(
            WorldInteractable(
                id = "portal_mines_to_forest",
                type = InteractableType.REGION_PORTAL,
                x = 64f,
                y = groundY,
                title = "Portal al Bosque de Eldoria",
                message = "Regresas al Santuario del Bosque de Eldoria.",
                targetRegionId = RegionId.ELDORIA_FOREST,
                targetSpawnX = 2320f,
                targetCheckpointId = "cp_east_gate"
            ),
            WorldInteractable(
                id = "cp_mines_entry",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 160f,
                y = groundY,
                title = "Obelisco de la Galería de Cuarzo",
                message = "Obelisco sintonizado para Viaje Rápido: Minas de Cristal."
            ),
            WorldInteractable(
                id = "tablet_mines_resonance",
                type = InteractableType.LORE_TABLET,
                x = 524f,
                y = 196f,
                title = "Inscripción de los Mineros",
                message = "«El Segundo Cristal canta bajo la piedra. Solo la fuerza elemental quiebra el cuarzo sellado.»"
            ),
            WorldInteractable(
                id = "chest_mines_prism",
                type = InteractableType.TREASURE_CHEST,
                x = 1084f,
                y = 232f,
                title = "Arca Prismática",
                message = "¡Obtienes Espada Prismática (+13 Daño) y 70 Oro!"
            ),
            WorldInteractable(
                id = "cp_mines_depths",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 1612f,
                y = groundY,
                title = "Obelisco de las Profundidades",
                message = "Obelisco profundo activado para Viaje Rápido."
            ),
            WorldInteractable(
                id = "chest_mines_bastion",
                type = InteractableType.TREASURE_CHEST,
                x = 1780f,
                y = groundY,
                title = "Bóveda de Geoda",
                message = "¡Descubres Égida de Cuarzo (+32% Mitigación), Fragmento de Cuarzo y 1 Poción!"
            ),
            WorldInteractable(
                id = "portal_mines_to_swamp",
                type = InteractableType.REGION_PORTAL,
                x = 2088f,
                y = groundY,
                title = "Portal al Pantano de las Almas",
                message = "Cruzas hacia la bruma del Pantano de las Almas.",
                targetRegionId = RegionId.SWAMP_OF_SOULS,
                targetSpawnX = 160f,
                targetCheckpointId = "cp_swamp_edge"
            )
        )

        return EldoriaLevel(
            platforms = platforms,
            hazards = hazards,
            interactables = interactables,
            breakableWalls = breakableWalls,
            regionId = RegionId.CRYSTAL_MINES,
            worldWidth = RegionId.CRYSTAL_MINES.worldWidth
        )
    }

    fun createSwampOfSoulsLevel(): EldoriaLevel {
        val groundY = PixelViewportConfig.GROUND_Y
        val platforms = listOf(
            PlatformRect(x = 0f, y = groundY, width = 680f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 790f, y = groundY, width = 660f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 1560f, y = groundY, width = 680f, height = 64f, isOneWay = false, allowsLedgeGrab = false),

            // Sunken marsh boardwalks & ruined crypt platforms
            PlatformRect(x = 280f, y = 248f, width = 100f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 460f, y = 206f, width = 110f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 702f, y = 258f, width = 72f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 960f, y = 236f, width = 132f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 1170f, y = 192f, width = 106f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1472f, y = 256f, width = 72f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1796f, y = 224f, width = 114f, height = 16f, isOneWay = false, allowsLedgeGrab = true)
        )

        val hazards = listOf(
            HazardRect(x = 680f, y = 326f, width = 110f, height = 34f, damage = 32),
            HazardRect(x = 1450f, y = 326f, width = 110f, height = 34f, damage = 32)
        )

        val breakableWalls = listOf(
            BreakableWall(
                id = "wall_swamp_crypt",
                x = 1804f,
                y = 240f,
                width = 22f,
                height = 56f,
                hp = 54f,
                maxHp = 54f
            )
        )

        val interactables = listOf(
            WorldInteractable(
                id = "portal_swamp_to_mines",
                type = InteractableType.REGION_PORTAL,
                x = 64f,
                y = groundY,
                title = "Portal a Minas de Cristal",
                message = "Regresas a las Minas de Cristal.",
                targetRegionId = RegionId.CRYSTAL_MINES,
                targetSpawnX = 2000f,
                targetCheckpointId = "cp_mines_depths"
            ),
            WorldInteractable(
                id = "cp_swamp_edge",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 160f,
                y = groundY,
                title = "Obelisco de la Orilla Espectral",
                message = "Obelisco sintonizado para Viaje Rápido: Pantano de las Almas."
            ),
            WorldInteractable(
                id = "tablet_swamp_souls",
                type = InteractableType.LORE_TABLET,
                x = 514f,
                y = 206f,
                title = "Epitafio de la Ciénaga",
                message = "«Aquí yacen quienes intentaron contener al Tercer Cristal con acero profano.»"
            ),
            WorldInteractable(
                id = "chest_swamp_relic",
                type = InteractableType.TREASURE_CHEST,
                x = 1864f,
                y = groundY,
                title = "Relicario del Segador",
                message = "¡Obtienes Hoja Espectral (+18 Daño, +22% Crítico), 1 Poción y 95 Oro!"
            ),
            WorldInteractable(
                id = "cp_swamp_sanctum",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 1680f,
                y = groundY,
                title = "Obelisco de la Cripta Sumergida",
                message = "Obelisco de la Cripta activado para Viaje Rápido."
            ),
            WorldInteractable(
                id = "altar_swamp_crystal",
                type = InteractableType.CRYSTAL_ALTAR,
                x = 2070f,
                y = groundY,
                title = "Altar del Tercer Cristal",
                message = "Purificas el Altar Espectral. ¡Obtienes el Fragmento del Pantano y +1 PH!"
            ),
            WorldInteractable(
                id = "portal_swamp_to_mountains",
                type = InteractableType.REGION_PORTAL,
                x = 2180f,
                y = groundY,
                title = "Portal a Montañas Heladas",
                message = "Asciendes hacia las cumbres nevadas de las Montañas Heladas.",
                targetRegionId = RegionId.FROZEN_MOUNTAINS,
                targetSpawnX = 160f,
                targetCheckpointId = "cp_mountains_pass"
            )
        )

        return EldoriaLevel(
            platforms = platforms,
            hazards = hazards,
            interactables = interactables,
            breakableWalls = breakableWalls,
            regionId = RegionId.SWAMP_OF_SOULS,
            worldWidth = RegionId.SWAMP_OF_SOULS.worldWidth
        )
    }
}
