package com.safarigroup.mtwara.data.repo

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class SettingsRepository(private val context: Context) {
    private val onboardingKey = booleanPreferencesKey("onboarding_done")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val shareLocationKey = booleanPreferencesKey("share_location")
    private val favoritePlacesKey = stringSetPreferencesKey("favorite_place_ids")

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[onboardingKey] ?: false }
    val themeMode: Flow<ThemeMode> = context.dataStore.data.map {
        runCatching { ThemeMode.valueOf(it[themeKey] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM)
    }
    val shareLocation: Flow<Boolean> = context.dataStore.data.map { it[shareLocationKey] ?: true }
    val favoritePlaceIds: Flow<Set<String>> = context.dataStore.data.map { it[favoritePlacesKey] ?: emptySet() }

    suspend fun setOnboardingDone() = context.dataStore.edit { it[onboardingKey] = true }
    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[themeKey] = mode.name }
    suspend fun setShareLocation(enabled: Boolean) = context.dataStore.edit { it[shareLocationKey] = enabled }
    suspend fun toggleFavoritePlace(id: String) = context.dataStore.edit { prefs ->
        val current = prefs[favoritePlacesKey]?.toMutableSet() ?: mutableSetOf()
        if (!current.add(id)) current.remove(id)
        prefs[favoritePlacesKey] = current
    }
}
