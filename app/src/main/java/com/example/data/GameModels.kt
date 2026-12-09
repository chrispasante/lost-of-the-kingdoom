package com.example.data

data class GameSettings(
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.75f,
    val sfxVolume: Float = 0.90f,
    val integerScalingEnabled: Boolean = true,
    val touchOpacity: Float = 0.80f,
    val touchControlScale: Float = 1.0f,
    val touchLayoutPreset: Int = 0, // 0 = Estándar, 1 = Compacto, 2 = Ergonómico Alto
    val showCameraTelemetry: Boolean = true
)

data class SaveSummary(
    val hasSaveData: Boolean = false,
    val saveVersion: Int = 2,
    val regionName: String = "Eldoria Forest",
    val checkpointName: String = "Claro del Despertar",
    val playerLevel: Int = 1,
    val shardsFound: Int = 0,
    val gold: Int = 15,
    val bossDefeated: Boolean = false,
    val playtimeSeconds: Long = 0L
)
