package com.mochi.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mochi.app.settings.AppGlassSettings
import com.mochi.app.settings.MochiSettings
import com.mochi.app.settings.TargetApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.mochiPreferences by preferencesDataStore(
    name = "mochi_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

interface SettingsRepository {
    fun observeSettings(): Flow<MochiSettings>
    suspend fun saveAppSettings(app: TargetApp, settings: AppGlassSettings)
}

class DataStoreSettingsRepository(context: Context) : SettingsRepository {
    private val store: DataStore<Preferences> = context.applicationContext.mochiPreferences

    override fun observeSettings(): Flow<MochiSettings> =
        store.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .map { preferences ->
                MochiSettings(
                    apps = TargetApp.entries.associateWith { app ->
                        preferences.readAppSettings(app)
                    },
                )
            }

    override suspend fun saveAppSettings(app: TargetApp, settings: AppGlassSettings) {
        val safe = settings.toGlassConfig()
        store.edit { preferences ->
            preferences[booleanPreferencesKey(app.key("enabled"))] = settings.enabled && app.supportedInThisBuild
            preferences[floatPreferencesKey(app.key("transparency"))] = safe.transparency
            preferences[floatPreferencesKey(app.key("blur"))] = safe.blurDp
            preferences[floatPreferencesKey(app.key("saturation"))] = safe.saturation
            preferences[intPreferencesKey(app.key("color"))] = safe.glassColor
            preferences[floatPreferencesKey(app.key("highlight"))] = safe.highlightIntensity
            preferences[floatPreferencesKey(app.key("shadow"))] = safe.shadowIntensity
            preferences[floatPreferencesKey(app.key("reflection"))] = safe.reflectionIntensity
            preferences[floatPreferencesKey(app.key("corner"))] = safe.cornerRadiusDp
            preferences[floatPreferencesKey(app.key("refraction_height"))] = safe.refractionHeightDp
            preferences[floatPreferencesKey(app.key("refraction_amount"))] = safe.refractionAmountDp
            preferences[floatPreferencesKey(app.key("chromatic"))] = safe.chromaticAberration
            preferences[floatPreferencesKey(app.key("animation"))] = safe.animationIntensity
            preferences[floatPreferencesKey(app.key("resolution"))] = safe.backdropResolutionScale
        }
    }

    private fun Preferences.readAppSettings(app: TargetApp): AppGlassSettings {
        val defaults = AppGlassSettings.defaultsFor(app)
        return AppGlassSettings(
            enabled = app.supportedInThisBuild && (this[booleanPreferencesKey(app.key("enabled"))] ?: defaults.enabled),
            transparency = this[floatPreferencesKey(app.key("transparency"))] ?: defaults.transparency,
            blurDp = this[floatPreferencesKey(app.key("blur"))] ?: defaults.blurDp,
            saturation = this[floatPreferencesKey(app.key("saturation"))] ?: defaults.saturation,
            glassColor = this[intPreferencesKey(app.key("color"))] ?: defaults.glassColor,
            highlightIntensity = this[floatPreferencesKey(app.key("highlight"))] ?: defaults.highlightIntensity,
            shadowIntensity = this[floatPreferencesKey(app.key("shadow"))] ?: defaults.shadowIntensity,
            reflectionIntensity = this[floatPreferencesKey(app.key("reflection"))] ?: defaults.reflectionIntensity,
            cornerRadiusDp = this[floatPreferencesKey(app.key("corner"))] ?: defaults.cornerRadiusDp,
            refractionHeightDp = this[floatPreferencesKey(app.key("refraction_height"))] ?: defaults.refractionHeightDp,
            refractionAmountDp = this[floatPreferencesKey(app.key("refraction_amount"))] ?: defaults.refractionAmountDp,
            chromaticAberration = this[floatPreferencesKey(app.key("chromatic"))] ?: defaults.chromaticAberration,
            animationIntensity = this[floatPreferencesKey(app.key("animation"))] ?: defaults.animationIntensity,
            backdropResolutionScale = this[floatPreferencesKey(app.key("resolution"))] ?: defaults.backdropResolutionScale,
        ).let { settings ->
            // Reuse the engine's single source of truth for all numeric bounds.
            val safe = settings.toGlassConfig()
            settings.copy(
                transparency = safe.transparency,
                blurDp = safe.blurDp,
                saturation = safe.saturation,
                glassColor = safe.glassColor,
                highlightIntensity = safe.highlightIntensity,
                shadowIntensity = safe.shadowIntensity,
                reflectionIntensity = safe.reflectionIntensity,
                cornerRadiusDp = safe.cornerRadiusDp,
                refractionHeightDp = safe.refractionHeightDp,
                refractionAmountDp = safe.refractionAmountDp,
                chromaticAberration = safe.chromaticAberration,
                animationIntensity = safe.animationIntensity,
                backdropResolutionScale = safe.backdropResolutionScale,
            )
        }
    }

    private fun TargetApp.key(name: String): String = "${id}_${name}"
}
