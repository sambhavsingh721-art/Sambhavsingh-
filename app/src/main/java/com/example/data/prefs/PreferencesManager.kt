package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "edulift_prefs")

class PreferencesManager(private val context: Context) {
    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val AI_LANGUAGE_KEY = stringPreferencesKey("ai_language")
        private val CLAIMED_WEEKLY_KEY = booleanPreferencesKey("weekly_reward_claimed")
    }

    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DARK_MODE_KEY] ?: true
    }

    val aiLanguage: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[AI_LANGUAGE_KEY] ?: "English"
    }

    val weeklyRewardClaimed: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[CLAIMED_WEEKLY_KEY] ?: false
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[DARK_MODE_KEY] = enabled }
    }

    suspend fun setAiLanguage(language: String) {
        context.dataStore.edit { it[AI_LANGUAGE_KEY] = language }
    }

    suspend fun setWeeklyRewardClaimed(claimed: Boolean) {
        context.dataStore.edit { it[CLAIMED_WEEKLY_KEY] = claimed }
    }
}
