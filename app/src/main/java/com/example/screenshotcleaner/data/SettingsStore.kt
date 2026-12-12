package com.example.screenshotcleaner.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class RetentionMode { DAYS, DATE }

enum class NotifyMode { NONE, BEFORE, AFTER, BOTH }

data class Settings(
    val mode: RetentionMode = RetentionMode.DAYS,
    val days: Int = 7,
    /** Local start-of-day; screenshots taken before it are deleted in DATE mode. */
    val cutoffDate: Long = 0L,
    val autoDelete: Boolean = false,
    val hour: Int = 21,
    val minute: Int = 0,
    val notifyMode: NotifyMode = NotifyMode.AFTER,
    val excluded: Set<Long> = emptySet(),
    /** Liquid Glass design; default off on first install. */
    val liquidGlass: Boolean = false,
    /** Specular / tilt animation for glass. */
    val glassAnim: Boolean = true,
    /** Launcher icon: "green" | "glass". */
    val appIcon: String = "green",
) {
    fun cutoffMillis(now: Long = System.currentTimeMillis()): Long = when (mode) {
        RetentionMode.DAYS -> now - days * DAY_MS
        RetentionMode.DATE -> cutoffDate
    }

    companion object {
        const val DAY_MS = 86_400_000L
        val PRESET_DAYS = listOf(1, 3, 7, 14, 30)
    }
}

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val MODE = stringPreferencesKey("mode")
        val DAYS = intPreferencesKey("days")
        val DATE = longPreferencesKey("cutoff_date")
        val AUTO = booleanPreferencesKey("auto_delete")
        val HOUR = intPreferencesKey("hour")
        val MINUTE = intPreferencesKey("minute")
        val NOTIFY = stringPreferencesKey("notify_mode")
        val EXCLUDED = stringSetPreferencesKey("excluded")
        val LIQUID_GLASS = booleanPreferencesKey("liquid_glass")
        val GLASS_ANIM = booleanPreferencesKey("glass_anim")
        val APP_ICON = stringPreferencesKey("app_icon")
    }

    val settings: Flow<Settings> = context.dataStore.data.map(::read)

    suspend fun update(transform: (Settings) -> Settings) {
        context.dataStore.edit { prefs -> write(prefs, transform(read(prefs))) }
    }

    private fun read(p: Preferences): Settings {
        val defaults = Settings()
        return Settings(
            mode = p[Keys.MODE]?.let { runCatching { RetentionMode.valueOf(it) }.getOrNull() } ?: defaults.mode,
            days = p[Keys.DAYS] ?: defaults.days,
            cutoffDate = p[Keys.DATE] ?: defaults.cutoffDate,
            autoDelete = p[Keys.AUTO] ?: defaults.autoDelete,
            hour = p[Keys.HOUR] ?: defaults.hour,
            minute = p[Keys.MINUTE] ?: defaults.minute,
            notifyMode = p[Keys.NOTIFY]?.let { runCatching { NotifyMode.valueOf(it) }.getOrNull() } ?: defaults.notifyMode,
            excluded = p[Keys.EXCLUDED]?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet(),
            liquidGlass = p[Keys.LIQUID_GLASS] ?: false,
            glassAnim = p[Keys.GLASS_ANIM] ?: true,
            appIcon = p[Keys.APP_ICON] ?: "green",
        )
    }

    private fun write(p: MutablePreferences, s: Settings) {
        p[Keys.MODE] = s.mode.name
        p[Keys.DAYS] = s.days
        p[Keys.DATE] = s.cutoffDate
        p[Keys.AUTO] = s.autoDelete
        p[Keys.HOUR] = s.hour
        p[Keys.MINUTE] = s.minute
        p[Keys.NOTIFY] = s.notifyMode.name
        p[Keys.EXCLUDED] = s.excluded.map { it.toString() }.toSet()
        p[Keys.LIQUID_GLASS] = s.liquidGlass
        p[Keys.GLASS_ANIM] = s.glassAnim
        p[Keys.APP_ICON] = s.appIcon
    }
}
