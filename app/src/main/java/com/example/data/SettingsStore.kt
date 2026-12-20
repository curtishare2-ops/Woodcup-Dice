package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.timberDataStore: DataStore<Preferences> by preferencesDataStore(name = "timber_five_prefs")

class SettingsStore(private val context: Context) {

    private val mutedKey = booleanPreferencesKey("audio_muted")
    private val guestNameKey = stringPreferencesKey("guest_display_name")

    val isMutedFlow: Flow<Boolean> = context.timberDataStore.data.map { prefs ->
        prefs[mutedKey] ?: false
    }

    val guestNameFlow: Flow<String> = context.timberDataStore.data.map { prefs ->
        prefs[guestNameKey]?.takeIf { it.isNotBlank() } ?: "Player"
    }

    suspend fun setMuted(muted: Boolean) {
        context.timberDataStore.edit { prefs ->
            prefs[mutedKey] = muted
        }
    }

    suspend fun setGuestName(name: String) {
        val clean = name.trim().take(24).ifBlank { "Player" }
        context.timberDataStore.edit { prefs ->
            prefs[guestNameKey] = clean
        }
    }
}
