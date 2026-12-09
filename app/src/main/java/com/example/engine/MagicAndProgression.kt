package com.example.engine

enum class MagicElement(
    val displayName: String,
    val spellName: String,
    val regionOrigin: String,
    val manaCost: Float,
    val damage: Float,
    val staggerPower: Float,
    val projectileSpeed: Float,
    val healOnCast: Float,
    val critBonus: Float,
    val primaryColorHex: Long,
    val glowColorHex: Long,
    val unlockCostGold: Int
) {
    FOREST(
        displayName = "Bosque",
        spellName = "Espora de Eldoria",
        regionOrigin = "Eldoria Forest",
        manaCost = 14f,
        damage = 24f,
        staggerPower = 20f,
        projectileSpeed = 235f,
        healOnCast = 10f,
        critBonus = 0.12f,
        primaryColorHex = 0xFF3FD982,
        glowColorHex = 0xFFA6FFCC,
        unlockCostGold = 0
    ),
    CRYSTAL(
        displayName = "Cristal",
        spellName = "Lanza de Cuarzo",
        regionOrigin = "Crystal Mines",
        manaCost = 16f,
        damage = 28f,
        staggerPower = 38f,
        projectileSpeed = 315f,
        healOnCast = 0f,
        critBonus = 0.16f,
        primaryColorHex = 0xFF47E5FF,
        glowColorHex = 0xFFD9FBFF,
        unlockCostGold = 0
    ),
    SOUL(
        displayName = "Alma",
        spellName = "Orbe Espectral",
        regionOrigin = "Swamp of Souls",
        manaCost = 18f,
        damage = 30f,
        staggerPower = 24f,
        projectileSpeed = 210f,
        healOnCast = 8f,
        critBonus = 0.18f,
        primaryColorHex = 0xFF8C6EFF,
        glowColorHex = 0xFFD4C8FF,
        unlockCostGold = 45
    ),
    ICE(
        displayName = "Hielo",
        spellName = "Estaca Glacial",
        regionOrigin = "Frozen Mountains",
        manaCost = 16f,
        damage = 27f,
        staggerPower = 48f,
        projectileSpeed = 265f,
        healOnCast = 0f,
        critBonus = 0.14f,
        primaryColorHex = 0xFF7AD7FF,
        glowColorHex = 0xFFEBF9FF,
        unlockCostGold = 45
    ),
    ASH(
        displayName = "Ceniza",
        spellName = "Llama de Ceniza",
        regionOrigin = "Ashen Kingdom",
        manaCost = 20f,
        damage = 42f,
        staggerPower = 32f,
        projectileSpeed = 250f,
        healOnCast = 0f,
        critBonus = 0.22f,
        primaryColorHex = 0xFFFF6B3D,
        glowColorHex = 0xFFFFD15C,
        unlockCostGold = 55
    ),
    SHADOW(
        displayName = "Sombra",
        spellName = "Filo Umbrío",
        regionOrigin = "Castle of Shadows",
        manaCost = 18f,
        damage = 34f,
        staggerPower = 28f,
        projectileSpeed = 300f,
        healOnCast = 0f,
        critBonus = 0.35f,
        primaryColorHex = 0xFFB84DFF,
        glowColorHex = 0xFFF2C6FF,
        unlockCostGold = 65
    ),
    ARCANE(
        displayName = "Arcano",
        spellName = "Nova del Reino",
        regionOrigin = "The Lost Kingdom",
        manaCost = 24f,
        damage = 52f,
        staggerPower = 56f,
        projectileSpeed = 280f,
        healOnCast = 12f,
        critBonus = 0.28f,
        primaryColorHex = 0xFFE0B454,
        glowColorHex = 0xFFFFF4C8,
        unlockCostGold = 80
    );

    companion object {
        fun initialUnlocked(): Set<MagicElement> = setOf(FOREST, CRYSTAL)
    }
}

enum class SkillBranch(val label: String) {
    COMBAT("Combate"),
    ARCANE("Magia"),
    SURVIVAL("Supervivencia")
}

enum class SkillNodeId(
    val title: String,
    val description: String,
    val branch: SkillBranch,
    val spCost: Int
) {
    IRON_VITALITY(
        title = "Vitalidad de Hierro",
        description = "+25 Vida Máxima permanente para resistir asaltos de jefes.",
        branch = SkillBranch.SURVIVAL,
        spCost = 1
    ),
    ENDURANCE_FLOW(
        title = "Flujo Incansable",
        description = "+20 Stamina Máxima y mejor control en combos largos.",
        branch = SkillBranch.SURVIVAL,
        spCost = 1
    ),
    LETHAL_PRECISION(
        title = "Precisión Letal",
        description = "+8% de probabilidad Crítica en todos los golpes y hechizos.",
        branch = SkillBranch.COMBAT,
        spCost = 1
    ),
    PARRY_MASTERY(
        title = "Maestro del Desvío",
        description = "+20% daño en ataques pesados y contraataques tras Parry.",
        branch = SkillBranch.COMBAT,
        spCost = 1
    ),
    ARCANE_RESERVOIR(
        title = "Reserva Arcana",
        description = "+30 Maná Máximo y -3 de costo de Maná en todos los hechizos.",
        branch = SkillBranch.ARCANE,
        spCost = 1
    ),
    ELEMENTAL_SURGE(
        title = "Pulso Elemental",
        description = "+25% de daño mágico en los 7 elementos.",
        branch = SkillBranch.ARCANE,
        spCost = 1
    )
}

object ForgeCatalog {
    const val MAX_UPGRADE_LEVEL = 5

    fun upgradeCostGold(currentLevel: Int): Int = 35 + currentLevel * 25

    fun weaponAttackBonus(level: Int): Float = level.coerceIn(0, MAX_UPGRADE_LEVEL) * 4f

    fun weaponCritBonus(level: Int): Float = level.coerceIn(0, MAX_UPGRADE_LEVEL) * 0.02f

    fun shieldDefenseBonus(level: Int): Float = level.coerceIn(0, MAX_UPGRADE_LEVEL) * 0.06f
}
