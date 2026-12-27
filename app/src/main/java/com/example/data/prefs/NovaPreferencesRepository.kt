package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_settings")

data class NovaPreferencesState(
    val activeSceneId: String = "supernova_burst",
    val autoCycleScenes: Boolean = false,
    val favoriteSceneIds: Set<String> = setOf("supernova_burst", "nebula_drift"),
    val eqEnabled: Boolean = true,
    val eqPresetName: String = "Cosmic Bass",
    val eqBandLevelsMb: List<Int> = listOf(450, 200, 0, 250, 400),
    val bassBoostStrength: Int = 350,
    val virtualizerStrength: Int = 250,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: String = "ALL",
    val lastShuffleStartTrackId: Long? = null
)

class NovaPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_SCENE = stringPreferencesKey("active_scene_id")
        val AUTO_CYCLE = booleanPreferencesKey("auto_cycle_scenes")
        val FAVORITE_SCENES = stringSetPreferencesKey("favorite_scene_ids")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset_name")
        val EQ_BANDS = stringPreferencesKey("eq_bands_mb")
        val BASS_BOOST = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER = intPreferencesKey("virtualizer_strength")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val PLAYBACK_PITCH = floatPreferencesKey("playback_pitch")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val LAST_SHUFFLE_START_TRACK_ID = longPreferencesKey("last_shuffle_start_track_id")
    }

    val preferencesFlow: Flow<NovaPreferencesState> = context.novaDataStore.data.map { prefs ->
        val bandsStr = prefs[Keys.EQ_BANDS]
        val parsedBands = bandsStr?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 5 }
            ?: listOf(450, 200, 0, 250, 400)

        NovaPreferencesState(
            activeSceneId = prefs[Keys.ACTIVE_SCENE] ?: "supernova_burst",
            autoCycleScenes = prefs[Keys.AUTO_CYCLE] ?: false,
            favoriteSceneIds = prefs[Keys.FAVORITE_SCENES] ?: setOf("supernova_burst", "nebula_drift"),
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqPresetName = prefs[Keys.EQ_PRESET] ?: "Cosmic Bass",
            eqBandLevelsMb = parsedBands,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 350,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 250,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            playbackPitch = prefs[Keys.PLAYBACK_PITCH] ?: 1.0f,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = prefs[Keys.REPEAT_MODE] ?: "ALL",
            lastShuffleStartTrackId = prefs[Keys.LAST_SHUFFLE_START_TRACK_ID]
        )
    }

    suspend fun setActiveScene(sceneId: String) {
        context.novaDataStore.edit { it[Keys.ACTIVE_SCENE] = sceneId }
    }

    suspend fun setAutoCycleScenes(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.AUTO_CYCLE] = enabled }
    }

    suspend fun toggleFavoriteScene(sceneId: String) {
        context.novaDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_SCENES] ?: setOf("supernova_burst", "nebula_drift")
            prefs[Keys.FAVORITE_SCENES] = if (sceneId in current) current - sceneId else current + sceneId
        }
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun setEqualizerPreset(presetName: String, bandLevelsMb: List<Int>) {
        context.novaDataStore.edit { prefs ->
            prefs[Keys.EQ_PRESET] = presetName
            prefs[Keys.EQ_BANDS] = bandLevelsMb.joinToString(",")
        }
    }

    suspend fun setBassBoost(strength: Int) {
        context.novaDataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    }

    suspend fun setVirtualizer(strength: Int) {
        context.novaDataStore.edit { it[Keys.VIRTUALIZER] = strength.coerceIn(0, 1000) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.novaDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setPlaybackSpeedAndPitch(speed: Float, pitch: Float) {
        context.novaDataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f)
            prefs[Keys.PLAYBACK_PITCH] = pitch.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: String) {
        context.novaDataStore.edit { it[Keys.REPEAT_MODE] = mode }
    }

    suspend fun setLastShuffleStartTrackId(trackId: Long) {
        context.novaDataStore.edit { it[Keys.LAST_SHUFFLE_START_TRACK_ID] = trackId }
    }
}
