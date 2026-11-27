package com.terjaga.alarm.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.terjaga.alarm.data.model.AnalogDialStyle
import com.terjaga.alarm.data.model.AppThemeId
import com.terjaga.alarm.data.model.ClockDisplayMode
import com.terjaga.alarm.data.model.MissionType
import com.terjaga.alarm.data.model.ThemeBrightnessMode
import com.terjaga.alarm.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "terjaga_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val BRIGHTNESS_MODE = stringPreferencesKey("brightness_mode")
        val CLOCK_DISPLAY_MODE = stringPreferencesKey("clock_display_mode")
        val ANALOG_DIAL_STYLE = stringPreferencesKey("analog_dial_style")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val WORLD_CLOCK_MODE = stringPreferencesKey("world_clock_mode")
        val WORLD_CITIES = stringPreferencesKey("world_cities")
        val DEFAULT_MISSIONS = stringPreferencesKey("default_missions")
        val DEFAULT_RECHECK = booleanPreferencesKey("default_recheck")
        val REGISTERED_QR = stringPreferencesKey("registered_qr")
        val INTERNET_SYNC = booleanPreferencesKey("internet_sync")
        val DEFAULT_RINGTONE_URI = stringPreferencesKey("default_ringtone_uri")
        val DEFAULT_RINGTONE_TITLE = stringPreferencesKey("default_ringtone_title")
        val DEFAULT_VOLUME_PERCENT = intPreferencesKey("default_volume_percent")
        val HAS_SEEDED_GROUPS = booleanPreferencesKey("has_seeded_groups")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeId = prefs[Keys.THEME_ID]?.let {
            runCatching { AppThemeId.valueOf(it) }.getOrNull()
        } ?: AppThemeId.SLATE_ATELIER

        val brightness = prefs[Keys.BRIGHTNESS_MODE]?.let {
            runCatching { ThemeBrightnessMode.valueOf(it) }.getOrNull()
        } ?: ThemeBrightnessMode.DARK

        val clockMode = prefs[Keys.CLOCK_DISPLAY_MODE]?.let {
            runCatching { ClockDisplayMode.valueOf(it) }.getOrNull()
        } ?: ClockDisplayMode.DIGITAL

        val analogStyle = prefs[Keys.ANALOG_DIAL_STYLE]?.let {
            runCatching { AnalogDialStyle.valueOf(it) }.getOrNull()
        } ?: AnalogDialStyle.MINIMAL

        val worldMode = prefs[Keys.WORLD_CLOCK_MODE]?.let {
            runCatching { ClockDisplayMode.valueOf(it) }.getOrNull()
        } ?: ClockDisplayMode.DIGITAL

        val worldCities = prefs[Keys.WORLD_CITIES]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: listOf("tokyo", "makkah", "london", "newyork")

        val missions = prefs[Keys.DEFAULT_MISSIONS]
            ?.split(",")
            ?.mapNotNull { runCatching { MissionType.valueOf(it.trim()) }.getOrNull() }
            ?.ifEmpty { null }
            ?: listOf(MissionType.FACE_EYES, MissionType.BODY_MOTION, MissionType.MEMORY_GRID)

        UserPreferences(
            themeId = themeId,
            brightnessMode = brightness,
            clockDisplayMode = clockMode,
            analogDialStyle = analogStyle,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
            worldClockDisplayMode = worldMode,
            selectedWorldCityIds = worldCities,
            defaultMissions = missions,
            defaultRecheckEnabled = prefs[Keys.DEFAULT_RECHECK] ?: true,
            registeredQrValue = prefs[Keys.REGISTERED_QR] ?: "",
            internetSyncEnabled = prefs[Keys.INTERNET_SYNC] ?: true,
            defaultRingtoneUri = prefs[Keys.DEFAULT_RINGTONE_URI] ?: "",
            defaultRingtoneTitle = prefs[Keys.DEFAULT_RINGTONE_TITLE]?.ifBlank { "Default Sistem" } ?: "Default Sistem",
            defaultVolumePercent = (prefs[Keys.DEFAULT_VOLUME_PERCENT] ?: 85).coerceIn(10, 100)
        )
    }

    suspend fun setThemeId(themeId: AppThemeId) {
        context.dataStore.edit { it[Keys.THEME_ID] = themeId.name }
    }

    suspend fun setBrightnessMode(mode: ThemeBrightnessMode) {
        context.dataStore.edit { it[Keys.BRIGHTNESS_MODE] = mode.name }
    }

    suspend fun setClockDisplayMode(mode: ClockDisplayMode) {
        context.dataStore.edit { it[Keys.CLOCK_DISPLAY_MODE] = mode.name }
    }

    suspend fun setAnalogDialStyle(style: AnalogDialStyle) {
        context.dataStore.edit { it[Keys.ANALOG_DIAL_STYLE] = style.name }
    }

    suspend fun setShowSeconds(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SECONDS] = show }
    }

    suspend fun setWorldClockDisplayMode(mode: ClockDisplayMode) {
        context.dataStore.edit { it[Keys.WORLD_CLOCK_MODE] = mode.name }
    }

    suspend fun setSelectedWorldCityIds(ids: List<String>) {
        context.dataStore.edit { it[Keys.WORLD_CITIES] = ids.joinToString(",") }
    }

    suspend fun setDefaultMissions(missions: List<MissionType>, recheck: Boolean) {
        context.dataStore.edit {
            it[Keys.DEFAULT_MISSIONS] = missions.ifEmpty { listOf(MissionType.FACE_EYES) }.joinToString(",") { m -> m.name }
            it[Keys.DEFAULT_RECHECK] = recheck
        }
    }

    suspend fun setRegisteredQrValue(qr: String) {
        context.dataStore.edit { it[Keys.REGISTERED_QR] = qr }
    }

    suspend fun setInternetSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INTERNET_SYNC] = enabled }
    }

    suspend fun setDefaultRingtone(uri: String, title: String) {
        context.dataStore.edit {
            it[Keys.DEFAULT_RINGTONE_URI] = uri
            it[Keys.DEFAULT_RINGTONE_TITLE] = title.ifBlank { "Default Sistem" }
        }
    }

    suspend fun setDefaultVolumePercent(volumePercent: Int) {
        context.dataStore.edit {
            it[Keys.DEFAULT_VOLUME_PERCENT] = volumePercent.coerceIn(10, 100)
        }
    }

    suspend fun hasSeededDefaultGroups(): Boolean {
        return context.dataStore.data.map { it[Keys.HAS_SEEDED_GROUPS] ?: false }.first()
    }

    suspend fun markDefaultGroupsSeeded() {
        context.dataStore.edit { it[Keys.HAS_SEEDED_GROUPS] = true }
    }
}
