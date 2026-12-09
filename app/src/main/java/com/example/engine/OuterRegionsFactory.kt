package com.example.engine

object OuterRegionsFactory {

    fun createFrozenMountainsLevel(): EldoriaLevel {
        val groundY = PixelViewportConfig.GROUND_Y
        val platforms = listOf(
            PlatformRect(x = 0f, y = groundY, width = 700f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 804f, y = groundY, width = 620f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 1520f, y = groundY, width = 800f, height = 64f, isOneWay = false, allowsLedgeGrab = false),

            PlatformRect(x = 290f, y = 244f, width = 104f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 468f, y = 198f, width = 114f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 720f, y = 258f, width = 68f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 980f, y = 232f, width = 132f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 1440f, y = 258f, width = 66f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1830f, y = 236f, width = 92f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 2120f, y = 236f, width = 92f, height = 14f, isOneWay = true, allowsLedgeGrab = true)
        )

        val hazards = listOf(
            HazardRect(x = 700f, y = 326f, width = 104f, height = 34f, damage = 32),
            HazardRect(x = 1424f, y = 326f, width = 96f, height = 34f, damage = 34)
        )

        val breakableWalls = listOf(
            BreakableWall(id = "wall_mountains_ice", x = 1550f, y = 240f, width = 22f, height = 56f, hp = 56f, maxHp = 56f)
        )

        val interactables = listOf(
            WorldInteractable(
                id = "portal_mountains_to_swamp",
                type = InteractableType.REGION_PORTAL,
                x = 64f,
                y = groundY,
                title = "Portal al Pantano de las Almas",
                message = "Desciendes hacia el Pantano de las Almas.",
                targetRegionId = RegionId.SWAMP_OF_SOULS,
                targetSpawnX = 2080f,
                targetCheckpointId = "cp_swamp_sanctum"
            ),
            WorldInteractable(
                id = "cp_mountains_pass",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 160f,
                y = groundY,
                title = "Obelisco del Paso Boreal",
                message = "Obelisco sintonizado para Viaje Rápido: Montañas Heladas."
            ),
            WorldInteractable(
                id = "tablet_mountains_boreal",
                type = InteractableType.LORE_TABLET,
                x = 524f,
                y = 198f,
                title = "Estela del Viento Blanco",
                message = "«Glacius custodia el Cuarto Cristal en la cima. Su maza congela hasta la memoria.»"
            ),
            WorldInteractable(
                id = "chest_mountains_frost",
                type = InteractableType.TREASURE_CHEST,
                x = 1046f,
                y = 232f,
                title = "Cofre del Glaciar",
                message = "¡Obtienes Escudo de Escarcha (+38% Mitigación), 1 Poción y 110 Oro!"
            ),
            WorldInteractable(
                id = "cp_mountains_peak",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 1640f,
                y = groundY,
                title = "Obelisco de la Cumbre Eterna",
                message = "Obelisco de la Cumbre activado. Cámara de Glacius adelante."
            ),
            WorldInteractable(
                id = "altar_mountains_crystal",
                type = InteractableType.CRYSTAL_ALTAR,
                x = 2200f,
                y = groundY,
                title = "Altar del Cuarto Cristal",
                message = "El Cuarto Cristal brilla libre del hielo eterno."
            ),
            WorldInteractable(
                id = "portal_mountains_to_ashen",
                type = InteractableType.REGION_PORTAL,
                x = 2270f,
                y = groundY,
                title = "Portal al Reino de Ceniza",
                message = "Cruzas hacia las tierras ardientes del Reino de Ceniza.",
                targetRegionId = RegionId.ASHEN_KINGDOM,
                targetSpawnX = 160f,
                targetCheckpointId = "cp_ashen_gate"
            )
        )

        return EldoriaLevel(
            platforms = platforms,
            hazards = hazards,
            interactables = interactables,
            breakableWalls = breakableWalls,
            regionId = RegionId.FROZEN_MOUNTAINS,
            worldWidth = RegionId.FROZEN_MOUNTAINS.worldWidth
        )
    }

    fun createAshenKingdomLevel(): EldoriaLevel {
        val groundY = PixelViewportConfig.GROUND_Y
        val platforms = listOf(
            PlatformRect(x = 0f, y = groundY, width = 720f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 824f, y = groundY, width = 620f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 1544f, y = groundY, width = 816f, height = 64f, isOneWay = false, allowsLedgeGrab = false),

            PlatformRect(x = 300f, y = 242f, width = 104f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 480f, y = 196f, width = 114f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 738f, y = 256f, width = 68f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1010f, y = 230f, width = 130f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 1462f, y = 256f, width = 66f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1870f, y = 236f, width = 92f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 2160f, y = 236f, width = 92f, height = 14f, isOneWay = true, allowsLedgeGrab = true)
        )

        val hazards = listOf(
            HazardRect(x = 720f, y = 326f, width = 104f, height = 34f, damage = 36),
            HazardRect(x = 1444f, y = 326f, width = 100f, height = 34f, damage = 36)
        )

        val breakableWalls = listOf(
            BreakableWall(id = "wall_ashen_obsidian", x = 1570f, y = 240f, width = 22f, height = 56f, hp = 60f, maxHp = 60f)
        )

        val interactables = listOf(
            WorldInteractable(
                id = "portal_ashen_to_mountains",
                type = InteractableType.REGION_PORTAL,
                x = 64f,
                y = groundY,
                title = "Portal a Montañas Heladas",
                message = "Regresas a las Montañas Heladas.",
                targetRegionId = RegionId.FROZEN_MOUNTAINS,
                targetSpawnX = 2180f,
                targetCheckpointId = "cp_mountains_peak"
            ),
            WorldInteractable(
                id = "cp_ashen_gate",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 160f,
                y = groundY,
                title = "Obelisco de la Puerta de Brasas",
                message = "Obelisco sintonizado para Viaje Rápido: Reino de Ceniza."
            ),
            WorldInteractable(
                id = "tablet_ashen_pyre",
                type = InteractableType.LORE_TABLET,
                x = 536f,
                y = 196f,
                title = "Crónica de la Pira Real",
                message = "«Ignis quemó los estandartes de Eldoria buscando forjar un solo trono de ceniza.»"
            ),
            WorldInteractable(
                id = "chest_ashen_ember",
                type = InteractableType.TREASURE_CHEST,
                x = 1075f,
                y = 230f,
                title = "Cofre de la Fragua Ardiente",
                message = "¡Obtienes 1 Poción de Vitalidad y 145 Oro!"
            ),
            WorldInteractable(
                id = "cp_ashen_citadel",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 1660f,
                y = groundY,
                title = "Obelisco de la Ciudadela Ígnea",
                message = "Obelisco de la Ciudadela activado. Trono de Ignis adelante."
            ),
            WorldInteractable(
                id = "altar_ashen_crystal",
                type = InteractableType.CRYSTAL_ALTAR,
                x = 2240f,
                y = groundY,
                title = "Altar del Quinto Cristal",
                message = "Las brasas del Quinto Cristal vuelven a arder en equilibrio."
            ),
            WorldInteractable(
                id = "portal_ashen_to_castle",
                type = InteractableType.REGION_PORTAL,
                x = 2310f,
                y = groundY,
                title = "Portal al Castillo de las Sombras",
                message = "Te adentras en los dominios del Castillo de las Sombras.",
                targetRegionId = RegionId.CASTLE_OF_SHADOWS,
                targetSpawnX = 160f,
                targetCheckpointId = "cp_castle_hall"
            )
        )

        return EldoriaLevel(
            platforms = platforms,
            hazards = hazards,
            interactables = interactables,
            breakableWalls = breakableWalls,
            regionId = RegionId.ASHEN_KINGDOM,
            worldWidth = RegionId.ASHEN_KINGDOM.worldWidth
        )
    }

    fun createCastleOfShadowsLevel(): EldoriaLevel {
        val groundY = PixelViewportConfig.GROUND_Y
        val platforms = listOf(
            PlatformRect(x = 0f, y = groundY, width = 740f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 844f, y = groundY, width = 620f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 1564f, y = groundY, width = 836f, height = 64f, isOneWay = false, allowsLedgeGrab = false),

            PlatformRect(x = 320f, y = 240f, width = 104f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 500f, y = 194f, width = 114f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 758f, y = 256f, width = 68f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1040f, y = 228f, width = 130f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 1482f, y = 256f, width = 66f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1910f, y = 236f, width = 92f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 2200f, y = 236f, width = 92f, height = 14f, isOneWay = true, allowsLedgeGrab = true)
        )

        val hazards = listOf(
            HazardRect(x = 740f, y = 326f, width = 104f, height = 34f, damage = 38),
            HazardRect(x = 1464f, y = 326f, width = 100f, height = 34f, damage = 40)
        )

        val breakableWalls = listOf(
            BreakableWall(id = "wall_castle_crypt", x = 1590f, y = 240f, width = 22f, height = 56f, hp = 64f, maxHp = 64f)
        )

        val interactables = listOf(
            WorldInteractable(
                id = "portal_castle_to_ashen",
                type = InteractableType.REGION_PORTAL,
                x = 64f,
                y = groundY,
                title = "Portal al Reino de Ceniza",
                message = "Regresas al Reino de Ceniza.",
                targetRegionId = RegionId.ASHEN_KINGDOM,
                targetSpawnX = 2220f,
                targetCheckpointId = "cp_ashen_citadel"
            ),
            WorldInteractable(
                id = "cp_castle_hall",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 160f,
                y = groundY,
                title = "Obelisco del Vestíbulo Sombrío",
                message = "Obelisco sintonizado para Viaje Rápido: Castillo de las Sombras."
            ),
            WorldInteractable(
                id = "tablet_castle_umbra",
                type = InteractableType.LORE_TABLET,
                x = 556f,
                y = 194f,
                title = "Edicto del Eclipse",
                message = "«Nyx juró custodiar el paso al Reino Perdido hasta que el legítimo heredero regresara.»"
            ),
            WorldInteractable(
                id = "chest_castle_umbra",
                type = InteractableType.TREASURE_CHEST,
                x = 1105f,
                y = 228f,
                title = "Cofre del Salón Real",
                message = "¡Obtienes Égida Sombría (+45% Mitigación), 1 Poción y 180 Oro!"
            ),
            WorldInteractable(
                id = "cp_castle_throne",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 1680f,
                y = groundY,
                title = "Obelisco de la Antesala del Trono",
                message = "Obelisco del Trono activado. Nyx aguarda en la galería este."
            ),
            WorldInteractable(
                id = "altar_castle_crystal",
                type = InteractableType.CRYSTAL_ALTAR,
                x = 2280f,
                y = groundY,
                title = "Altar del Sexto Cristal",
                message = "El Sexto Cristal disipa las sombras del castillo."
            ),
            WorldInteractable(
                id = "portal_castle_to_lost",
                type = InteractableType.REGION_PORTAL,
                x = 2350f,
                y = groundY,
                title = "Portal a El Reino Perdido",
                message = "Atraviesas el umbral dorado hacia El Reino Perdido.",
                targetRegionId = RegionId.THE_LOST_KINGDOM,
                targetSpawnX = 160f,
                targetCheckpointId = "cp_lost_sanctum"
            )
        )

        return EldoriaLevel(
            platforms = platforms,
            hazards = hazards,
            interactables = interactables,
            breakableWalls = breakableWalls,
            regionId = RegionId.CASTLE_OF_SHADOWS,
            worldWidth = RegionId.CASTLE_OF_SHADOWS.worldWidth
        )
    }

    fun createLostKingdomLevel(): EldoriaLevel {
        val groundY = PixelViewportConfig.GROUND_Y
        val platforms = listOf(
            PlatformRect(x = 0f, y = groundY, width = 760f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 864f, y = groundY, width = 620f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 1584f, y = groundY, width = 896f, height = 64f, isOneWay = false, allowsLedgeGrab = false),

            PlatformRect(x = 340f, y = 240f, width = 104f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 520f, y = 192f, width = 116f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 778f, y = 256f, width = 68f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1060f, y = 226f, width = 136f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 1502f, y = 256f, width = 66f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 1960f, y = 236f, width = 96f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 2260f, y = 236f, width = 96f, height = 14f, isOneWay = true, allowsLedgeGrab = true)
        )

        val hazards = listOf(
            HazardRect(x = 760f, y = 326f, width = 104f, height = 34f, damage = 42),
            HazardRect(x = 1484f, y = 326f, width = 100f, height = 34f, damage = 42)
        )

        val breakableWalls = listOf(
            BreakableWall(id = "wall_lost_vault", x = 1610f, y = 240f, width = 22f, height = 56f, hp = 70f, maxHp = 70f)
        )

        val interactables = listOf(
            WorldInteractable(
                id = "portal_lost_to_castle",
                type = InteractableType.REGION_PORTAL,
                x = 64f,
                y = groundY,
                title = "Portal al Castillo de las Sombras",
                message = "Regresas al Castillo de las Sombras.",
                targetRegionId = RegionId.CASTLE_OF_SHADOWS,
                targetSpawnX = 2260f,
                targetCheckpointId = "cp_castle_throne"
            ),
            WorldInteractable(
                id = "cp_lost_sanctum",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 160f,
                y = groundY,
                title = "Obelisco de la Calzada Dorada",
                message = "Obelisco sintonizado para Viaje Rápido: El Reino Perdido."
            ),
            WorldInteractable(
                id = "tablet_lost_truth",
                type = InteractableType.LORE_TABLET,
                x = 578f,
                y = 192f,
                title = "Testamento de Eldoria",
                message = "«Kael fue el último Guardián de la Corona. Al derrotar a Aethelgard, los Siete Cristales volverán a unirse.»"
            ),
            WorldInteractable(
                id = "chest_lost_crown",
                type = InteractableType.TREASURE_CHEST,
                x = 1128f,
                y = 226f,
                title = "Relicario del Alba Perdida",
                message = "¡Obtienes 2 Pociones de Vitalidad y 250 Oro!"
            ),
            WorldInteractable(
                id = "cp_lost_crown",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 1720f,
                y = groundY,
                title = "Obelisco del Sagrario Final",
                message = "Obelisco Final activado. Aethelgard espera en el Trono del Eclipse."
            ),
            WorldInteractable(
                id = "altar_lost_crystal",
                type = InteractableType.CRYSTAL_ALTAR,
                x = 2380f,
                y = groundY,
                title = "Altar del Séptimo Cristal",
                message = "¡Los Siete Cristales de Eldoria brillan en armonía! Has salvado el Reino."
            )
        )

        return EldoriaLevel(
            platforms = platforms,
            hazards = hazards,
            interactables = interactables,
            breakableWalls = breakableWalls,
            regionId = RegionId.THE_LOST_KINGDOM,
            worldWidth = RegionId.THE_LOST_KINGDOM.worldWidth
        )
    }
}
