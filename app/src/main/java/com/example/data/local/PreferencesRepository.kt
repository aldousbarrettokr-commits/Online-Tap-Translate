package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BubbleSize
import com.example.data.model.BubbleTapAction
import com.example.data.model.SupportedLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tap_translate_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SOURCE_LANG = stringPreferencesKey("source_lang")
        val TARGET_LANG = stringPreferencesKey("target_lang")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BUBBLE_OPACITY = floatPreferencesKey("bubble_opacity")
        val BUBBLE_SIZE = stringPreferencesKey("bubble_size")
        val BUBBLE_SNAP_EDGE = booleanPreferencesKey("bubble_snap_edge")
        val BUBBLE_TAP_ACTION = stringPreferencesKey("bubble_tap_action")
        val BUBBLE_POS_X = intPreferencesKey("bubble_pos_x")
        val BUBBLE_POS_Y = intPreferencesKey("bubble_pos_y")
        val AUTO_SAVE_HISTORY = booleanPreferencesKey("auto_save_history")
        val WIFI_ONLY_DOWNLOAD = booleanPreferencesKey("wifi_only_download")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
    }

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            sourceLanguageCode = prefs[Keys.SOURCE_LANG] ?: SupportedLanguage.AUTO_CODE,
            targetLanguageCode = prefs[Keys.TARGET_LANG] ?: "en",
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            bubbleOpacity = (prefs[Keys.BUBBLE_OPACITY] ?: 0.92f).coerceIn(0.4f, 1.0f),
            bubbleSize = prefs[Keys.BUBBLE_SIZE]?.let { runCatching { BubbleSize.valueOf(it) }.getOrNull() }
                ?: BubbleSize.STANDARD,
            bubbleSnapToEdge = prefs[Keys.BUBBLE_SNAP_EDGE] ?: true,
            bubbleTapAction = prefs[Keys.BUBBLE_TAP_ACTION]?.let {
                runCatching { BubbleTapAction.valueOf(it) }.getOrNull()
            } ?: BubbleTapAction.QUICK_MENU,
            bubblePositionX = prefs[Keys.BUBBLE_POS_X] ?: 24,
            bubblePositionY = prefs[Keys.BUBBLE_POS_Y] ?: 340,
            autoSaveHistory = prefs[Keys.AUTO_SAVE_HISTORY] ?: true,
            wifiOnlyModelDownload = prefs[Keys.WIFI_ONLY_DOWNLOAD] ?: false,
            autoSpeakTranslation = prefs[Keys.AUTO_SPEAK] ?: false
        )
    }

    suspend fun setSourceLanguage(code: String) {
        context.dataStore.edit { it[Keys.SOURCE_LANG] = code }
    }

    suspend fun setTargetLanguage(code: String) {
        context.dataStore.edit { it[Keys.TARGET_LANG] = code }
    }

    suspend fun swapLanguages(currentSource: String, currentTarget: String) {
        if (currentSource == SupportedLanguage.AUTO_CODE) return
        context.dataStore.edit {
            it[Keys.SOURCE_LANG] = currentTarget
            it[Keys.TARGET_LANG] = currentSource
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBubbleOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.BUBBLE_OPACITY] = opacity.coerceIn(0.4f, 1.0f) }
    }

    suspend fun setBubbleSize(size: BubbleSize) {
        context.dataStore.edit { it[Keys.BUBBLE_SIZE] = size.name }
    }

    suspend fun setBubbleSnapToEdge(snap: Boolean) {
        context.dataStore.edit { it[Keys.BUBBLE_SNAP_EDGE] = snap }
    }

    suspend fun setBubbleTapAction(action: BubbleTapAction) {
        context.dataStore.edit { it[Keys.BUBBLE_TAP_ACTION] = action.name }
    }

    suspend fun setBubblePosition(x: Int, y: Int) {
        context.dataStore.edit {
            it[Keys.BUBBLE_POS_X] = x
            it[Keys.BUBBLE_POS_Y] = y
        }
    }

    suspend fun setAutoSaveHistory(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SAVE_HISTORY] = enabled }
    }

    suspend fun setWifiOnlyModelDownload(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOAD] = enabled }
    }

    suspend fun setAutoSpeakTranslation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }
}
