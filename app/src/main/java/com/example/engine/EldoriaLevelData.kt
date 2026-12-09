package com.example.engine

data class PlatformRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val isOneWay: Boolean = false,
    val allowsLedgeGrab: Boolean = true
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

data class HazardRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val damage: Int = 25
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

data class BreakableWall(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val hp: Float = 36f,
    val maxHp: Float = 36f,
    val isBroken: Boolean = false
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height

    fun bounds(): CombatRect = CombatRect(x, y, width, height)
}

enum class InteractableType {
    CHECKPOINT_OBELISK,
    LORE_TABLET,
    TREASURE_CHEST,
    NPC_LYRA,
    CRYSTAL_ALTAR,
    REGION_PORTAL
}

data class WorldInteractable(
    val id: String,
    val type: InteractableType,
    val x: Float,
    val y: Float,
    val title: String,
    val message: String,
    val radius: Float = 38f,
    val targetRegionId: RegionId? = null,
    val targetSpawnX: Float = 160f,
    val targetCheckpointId: String? = null
)

data class EldoriaLevel(
    val platforms: List<PlatformRect>,
    val hazards: List<HazardRect>,
    val interactables: List<WorldInteractable>,
    val breakableWalls: List<BreakableWall>,
    val regionId: RegionId = RegionId.ELDORIA_FOREST,
    val worldWidth: Float = PixelViewportConfig.WORLD_WIDTH
)

object EldoriaForestLevelFactory {
    const val BOSS_ARENA_TRIGGER_X = 1835f
    const val BOSS_ARENA_GATE_X = 1775f
    const val BOSS_ARENA_MAX_X = 2404f

    fun createAwakeningClearing(): EldoriaLevel {
        val groundY = PixelViewportConfig.GROUND_Y
        val platforms = listOf(
            PlatformRect(x = 0f, y = groundY, width = 832f, height = 64f, isOneWay = false, allowsLedgeGrab = false),
            PlatformRect(x = 944f, y = groundY, width = 1496f, height = 64f, isOneWay = false, allowsLedgeGrab = false),

            PlatformRect(x = 340f, y = 248f, width = 96f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 468f, y = 204f, width = 112f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 640f, y = 188f, width = 96f, height = 16f, isOneWay = false, allowsLedgeGrab = true),

            PlatformRect(x = 856f, y = 264f, width = 64f, height = 14f, isOneWay = true, allowsLedgeGrab = true),

            // Elevated Crystal Shrine terrace
            PlatformRect(x = 1072f, y = 236f, width = 128f, height = 16f, isOneWay = false, allowsLedgeGrab = true),
            PlatformRect(x = 1248f, y = 192f, width = 112f, height = 14f, isOneWay = true, allowsLedgeGrab = true),

            // Eastern Sentinel Ruin roof above secret alcove
            PlatformRect(x = 1468f, y = 224f, width = 96f, height = 16f, isOneWay = false, allowsLedgeGrab = true),

            // Boss Arena elevated tactical ledges (Cámara de Sylvarion)
            PlatformRect(x = 1860f, y = 236f, width = 88f, height = 14f, isOneWay = true, allowsLedgeGrab = true),
            PlatformRect(x = 2200f, y = 236f, width = 88f, height = 14f, isOneWay = true, allowsLedgeGrab = true)
        )

        val hazards = listOf(
            HazardRect(x = 832f, y = 326f, width = 112f, height = 34f, damage = 25)
        )

        val breakableWalls = listOf(
            BreakableWall(
                id = "wall_secret_alcove",
                x = 1472f,
                y = 240f,
                width = 20f,
                height = 56f
            )
        )

        val interactables = listOf(
            WorldInteractable(
                id = "cp_awakening",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 180f,
                y = groundY,
                title = "Obelisco del Despertar",
                message = "Punto de control activado. Tu vitalidad y progreso han sido guardados."
            ),
            WorldInteractable(
                id = "npc_lyra",
                type = InteractableType.NPC_LYRA,
                x = 264f,
                y = groundY,
                title = "Lyra, Guardiana del Claro",
                message = "Hablar con Lyra"
            ),
            WorldInteractable(
                id = "tablet_cataclysm",
                type = InteractableType.LORE_TABLET,
                x = 524f,
                y = 204f,
                title = "Estela de Eldoria",
                message = "«Cuando los Siete Cristales se quebraron, el Bosque de Eldoria selló sus caminos bajo la niebla.»"
            ),
            WorldInteractable(
                id = "chest_shrine",
                type = InteractableType.TREASURE_CHEST,
                x = 1120f,
                y = 236f,
                title = "Relicario del Santuario",
                message = "¡Has obtenido Espada Rúnica de Eldoria y 45 Oro!"
            ),
            WorldInteractable(
                id = "chest_secret",
                type = InteractableType.TREASURE_CHEST,
                x = 1528f,
                y = groundY,
                title = "Cofre Secreto del Muro",
                message = "¡Has descubierto Escudo de Corteza Ancestral y 1 Poción de Vitalidad!"
            ),
            WorldInteractable(
                id = "cp_east_gate",
                type = InteractableType.CHECKPOINT_OBELISK,
                x = 1660f,
                y = groundY,
                title = "Portal del Este",
                message = "Punto de control guardado: Portal del Este. Cámara de Sylvarion adelante."
            ),
            WorldInteractable(
                id = "altar_forest_crystal",
                type = InteractableType.CRYSTAL_ALTAR,
                x = 2320f,
                y = groundY,
                title = "Altar del Primer Cristal",
                message = "El eco del Bosque de Eldoria resuena en paz. Partida guardada."
            ),
            WorldInteractable(
                id = "portal_to_mines",
                type = InteractableType.REGION_PORTAL,
                x = 2394f,
                y = groundY,
                title = "Portal a Minas de Cristal",
                message = "Desciendes hacia las Minas de Cristal.",
                targetRegionId = RegionId.CRYSTAL_MINES,
                targetSpawnX = 160f,
                targetCheckpointId = "cp_mines_entry"
            )
        )

        return EldoriaLevel(
            platforms = platforms,
            hazards = hazards,
            interactables = interactables,
            breakableWalls = breakableWalls,
            regionId = RegionId.ELDORIA_FOREST,
            worldWidth = PixelViewportConfig.WORLD_WIDTH
        )
    }
}
