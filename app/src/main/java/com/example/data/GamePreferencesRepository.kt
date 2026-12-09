package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shadowsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shadows_kingdom_store"
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val INTEGER_SCALING = booleanPreferencesKey("integer_scaling")
        val TOUCH_OPACITY = floatPreferencesKey("touch_opacity")
        val TOUCH_SCALE = floatPreferencesKey("touch_scale")
        val TOUCH_LAYOUT_PRESET = intPreferencesKey("touch_layout_preset")
        val SHOW_TELEMETRY = booleanPreferencesKey("show_telemetry")

        val HAS_SAVE = booleanPreferencesKey("has_save")
        val SAVE_VERSION = intPreferencesKey("save_version")
        val REGION_NAME = stringPreferencesKey("region_name")
        val CHECKPOINT_NAME = stringPreferencesKey("checkpoint_name")
        val PLAYER_LEVEL = intPreferencesKey("player_level")
        val SHARDS_FOUND = intPreferencesKey("shards_found")
        val GOLD = intPreferencesKey("gold")
        val BOSS_DEFEATED = booleanPreferencesKey("boss_defeated")
        val PLAYTIME_SECONDS = longPreferencesKey("playtime_seconds")
    }

    val settingsFlow: Flow<GameSettings> = context.shadowsDataStore.data.map { prefs ->
        GameSettings(
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.85f,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.75f,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.90f,
            integerScalingEnabled = prefs[Keys.INTEGER_SCALING] ?: true,
            touchOpacity = prefs[Keys.TOUCH_OPACITY] ?: 0.80f,
            touchControlScale = prefs[Keys.TOUCH_SCALE] ?: 1.0f,
            touchLayoutPreset = prefs[Keys.TOUCH_LAYOUT_PRESET] ?: 0,
            showCameraTelemetry = prefs[Keys.SHOW_TELEMETRY] ?: true
        )
    }

    val saveSummaryFlow: Flow<SaveSummary> = context.shadowsDataStore.data.map { prefs ->
        SaveSummary(
            hasSaveData = prefs[Keys.HAS_SAVE] ?: false,
            saveVersion = prefs[Keys.SAVE_VERSION] ?: 2,
            regionName = prefs[Keys.REGION_NAME] ?: "Eldoria Forest",
            checkpointName = prefs[Keys.CHECKPOINT_NAME] ?: "Claro del Despertar",
            playerLevel = prefs[Keys.PLAYER_LEVEL] ?: 1,
            shardsFound = prefs[Keys.SHARDS_FOUND] ?: 0,
            gold = prefs[Keys.GOLD] ?: 15,
            bossDefeated = prefs[Keys.BOSS_DEFEATED] ?: false,
            playtimeSeconds = prefs[Keys.PLAYTIME_SECONDS] ?: 0L
        )
    }

    suspend fun updateSettings(settings: GameSettings) {
        context.shadowsDataStore.edit { prefs ->
            prefs[Keys.MASTER_VOLUME] = settings.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_VOLUME] = settings.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOLUME] = settings.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.INTEGER_SCALING] = settings.integerScalingEnabled
            prefs[Keys.TOUCH_OPACITY] = settings.touchOpacity.coerceIn(0.25f, 1f)
            prefs[Keys.TOUCH_SCALE] = settings.touchControlScale.coerceIn(0.75f, 1.35f)
            prefs[Keys.TOUCH_LAYOUT_PRESET] = settings.touchLayoutPreset.coerceIn(0, 2)
            prefs[Keys.SHOW_TELEMETRY] = settings.showCameraTelemetry
        }
    }

    suspend fun createNewSaveSlot() {
        context.shadowsDataStore.edit { prefs ->
            prefs[Keys.HAS_SAVE] = true
            prefs[Keys.SAVE_VERSION] = 2
            prefs[Keys.REGION_NAME] = "Eldoria Forest"
            prefs[Keys.CHECKPOINT_NAME] = "Claro del Despertar"
            prefs[Keys.PLAYER_LEVEL] = 1
            prefs[Keys.SHARDS_FOUND] = 0
            prefs[Keys.GOLD] = 15
            prefs[Keys.BOSS_DEFEATED] = false
            prefs[Keys.PLAYTIME_SECONDS] = 0L
        }
    }

    suspend fun syncSummaryFromSnapshot(snapshot: SaveGameSnapshot) {
        context.shadowsDataStore.edit { prefs ->
            prefs[Keys.HAS_SAVE] = true
            prefs[Keys.SAVE_VERSION] = snapshot.saveVersion
            prefs[Keys.REGION_NAME] = snapshot.regionName
            prefs[Keys.CHECKPOINT_NAME] = snapshot.checkpointName
            prefs[Keys.PLAYER_LEVEL] = snapshot.playerLevel
            prefs[Keys.SHARDS_FOUND] = snapshot.shardsCount()
            prefs[Keys.GOLD] = snapshot.gold
            prefs[Keys.BOSS_DEFEATED] = snapshot.bossDefeated
            prefs[Keys.PLAYTIME_SECONDS] = snapshot.playtimeSeconds
        }
    }

    suspend fun updateCheckpoint(checkpointName: String) {
        context.shadowsDataStore.edit { prefs ->
            prefs[Keys.HAS_SAVE] = true
            prefs[Keys.CHECKPOINT_NAME] = checkpointName
        }
    }

    suspend fun updateRpgProgress(playerLevel: Int, shardsFound: Int) {
        context.shadowsDataStore.edit { prefs ->
            prefs[Keys.HAS_SAVE] = true
            prefs[Keys.PLAYER_LEVEL] = playerLevel.coerceAtLeast(1)
            prefs[Keys.SHARDS_FOUND] = shardsFound.coerceAtLeast(0)
        }
    }

    suspend fun addPlaytimeSeconds(deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        context.shadowsDataStore.edit { prefs ->
            if (prefs[Keys.HAS_SAVE] == true) {
                val current = prefs[Keys.PLAYTIME_SECONDS] ?: 0L
                prefs[Keys.PLAYTIME_SECONDS] = current + deltaSeconds
            }
        }
    }
}
