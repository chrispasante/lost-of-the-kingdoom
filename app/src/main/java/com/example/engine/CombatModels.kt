package com.example.engine

data class CombatRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height

    fun overlaps(other: CombatRect): Boolean {
        return x < other.right && right > other.x && y < other.bottom && bottom > other.y
    }
}

enum class AttackKind {
    LIGHT_1,
    LIGHT_2,
    LIGHT_3,
    HEAVY,
    AERIAL,
    DOWNWARD,
    COUNTER,
    SPECIAL_ARCANE
}

data class AttackPayload(
    val sourceId: String,
    val kind: AttackKind,
    val damage: Float,
    val staggerPower: Float,
    val knockbackX: Float,
    val knockbackY: Float,
    val critChance: Float = 0.12f,
    val isHeavyOrUnblockable: Boolean = false
)

data class SlashVfx(
    val x: Float,
    val y: Float,
    val facing: Int,
    val kind: AttackKind,
    val timer: Float,
    val duration: Float
)

data class FloatingCombatText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val isCrit: Boolean = false,
    val isParry: Boolean = false,
    val isHeal: Boolean = false,
    val timer: Float = 0.75f
)

enum class ProjectileKind {
    ARROW,
    THORN_BOLT,
    SHOCKWAVE,
    ROOT_SPIKE,
    ELEMENTAL_SPELL
}

data class ProjectileState(
    val id: Long,
    val ownerId: String,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float = 0f,
    val damage: Float = 14f,
    val staggerPower: Float = 18f,
    val lifetime: Float = 2.5f,
    val kind: ProjectileKind = ProjectileKind.ARROW,
    val halfW: Float = 5f,
    val halfH: Float = 3f,
    val isPlayerOwned: Boolean = false,
    val element: MagicElement? = null,
    val critChance: Float = 0.14f
) {
    fun hitbox(): CombatRect = CombatRect(x - halfW, y - halfH, halfW * 2f, halfH * 2f)
}
