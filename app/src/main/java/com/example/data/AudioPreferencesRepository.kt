package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.audioDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_audio_prefs")

data class AudioPreferences(
    val reciterId: Int = QuranReciterCatalog.defaultReciter.id,
    val playbackSpeed: Float = 1.0f,
    val autoAdvanceSurah: Boolean = true
)

class AudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val RECITER_ID = intPreferencesKey("selected_reciter_id")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val AUTO_ADVANCE_SURAH = booleanPreferencesKey("auto_advance_surah")
    }

    val preferences: Flow<AudioPreferences> = context.audioDataStore.data.map { prefs ->
        AudioPreferences(
            reciterId = prefs[Keys.RECITER_ID] ?: QuranReciterCatalog.defaultReciter.id,
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.5f),
            autoAdvanceSurah = prefs[Keys.AUTO_ADVANCE_SURAH] ?: true
        )
    }

    suspend fun setReciterId(reciterId: Int) {
        context.audioDataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.audioDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.5f) }
    }

    suspend fun setAutoAdvanceSurah(enabled: Boolean) {
        context.audioDataStore.edit { it[Keys.AUTO_ADVANCE_SURAH] = enabled }
    }
}
