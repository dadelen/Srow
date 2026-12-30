package com.dalean.everthing.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.ThemeMode
import com.dalean.everthing.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "everthing_settings")

@Immutable
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appSkin: AppSkin = AppSkin.DEFAULT,
    val defaultCooldownDays: Int = 7,
    val remindersEnabled: Boolean = true,
    val dailyCostTierFilterEnabled: Boolean = true,
    val dismissedLineageSuggestionKeys: Set<String> = emptySet(),
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_SKIN = stringPreferencesKey("app_skin")
        val DEFAULT_COOLDOWN_DAYS = intPreferencesKey("default_cooldown_days")
        val SEEDED_CATEGORY_VERSION = intPreferencesKey("seeded_category_version")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val DAILY_COST_TIER_FILTER_ENABLED = booleanPreferencesKey("daily_cost_tier_filter_enabled")
        val DISMISSED_LINEAGE_SUGGESTION_KEYS = stringSetPreferencesKey("dismissed_lineage_suggestion_keys")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        val skinName = prefs[Keys.APP_SKIN] ?: AppSkin.DEFAULT.name
        val appSkin = runCatching { AppSkin.valueOf(skinName) }.getOrDefault(AppSkin.DEFAULT)
        UserSettings(
            themeMode = themeMode,
            appSkin = appSkin,
            defaultCooldownDays = (prefs[Keys.DEFAULT_COOLDOWN_DAYS] ?: 7).coerceAtLeast(1),
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            dailyCostTierFilterEnabled = prefs[Keys.DAILY_COST_TIER_FILTER_ENABLED] ?: true,
            dismissedLineageSuggestionKeys = prefs[Keys.DISMISSED_LINEAGE_SUGGESTION_KEYS] ?: emptySet(),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun setAppSkin(skin: AppSkin) {
        context.dataStore.edit { it[Keys.APP_SKIN] = skin.name }
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun setDefaultCooldownDays(days: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_COOLDOWN_DAYS] = days.coerceIn(1, 365) }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setDailyCostTierFilterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_COST_TIER_FILTER_ENABLED] = enabled }
    }

    suspend fun dismissLineageSuggestionKey(key: String) {
        if (key.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DISMISSED_LINEAGE_SUGGESTION_KEYS] ?: emptySet()
            prefs[Keys.DISMISSED_LINEAGE_SUGGESTION_KEYS] = current + key
        }
    }

    suspend fun restoreSettings(
        themeMode: ThemeMode,
        defaultCooldownDays: Int,
        remindersEnabled: Boolean,
        appSkin: AppSkin? = null,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
            if (appSkin != null) {
                prefs[Keys.APP_SKIN] = appSkin.name
            }
            prefs[Keys.DEFAULT_COOLDOWN_DAYS] = defaultCooldownDays.coerceIn(1, 365)
            prefs[Keys.REMINDERS_ENABLED] = remindersEnabled
        }
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun getSeededCategoryVersion(): Int {
        return context.dataStore.data.first()[Keys.SEEDED_CATEGORY_VERSION] ?: 0
    }

    suspend fun setSeededCategoryVersion(version: Int) {
        context.dataStore.edit { it[Keys.SEEDED_CATEGORY_VERSION] = version }
    }
}
