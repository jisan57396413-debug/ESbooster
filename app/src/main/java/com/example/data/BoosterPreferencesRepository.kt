package com.example.data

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
import com.example.model.AppLanguage
import com.example.model.BoosterPreferences
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle
import com.example.model.PerformanceMode
import com.example.model.VoicePreset
import com.example.model.VoiceSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.boosterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vortex_boost_prefs",
)

class BoosterPreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val PINNED_PACKAGES = stringSetPreferencesKey("pinned_packages")
        val DND_ON_BOOST = booleanPreferencesKey("dnd_on_boost")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_OPEN_SIDE = booleanPreferencesKey("auto_open_side")
        val HUD_PILL_ENABLED = booleanPreferencesKey("hud_pill_enabled")
        val SIDE_ON_RIGHT = booleanPreferencesKey("side_on_right")
        val BRIGHTNESS_OVERRIDE = floatPreferencesKey("brightness_override")
        val CROSSHAIR_ENABLED = booleanPreferencesKey("crosshair_enabled")
        val CROSSHAIR_STYLE = stringPreferencesKey("crosshair_style")
        val CROSSHAIR_SIZE = floatPreferencesKey("crosshair_size")
        val CROSSHAIR_COLOR = intPreferencesKey("crosshair_color")
        val CROSSHAIR_OPACITY = floatPreferencesKey("crosshair_opacity")
        val VOICE_PRESET = stringPreferencesKey("voice_preset")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_ECHO = floatPreferencesKey("voice_echo")
        val VOICE_MOD = floatPreferencesKey("voice_mod")
        val VOICE_GAIN = floatPreferencesKey("voice_gain")
        val VOICE_NOISE_GATE = booleanPreferencesKey("voice_noise_gate")
        val BEST_REACTION_MS = longPreferencesKey("best_reaction_ms")
    }

    val preferencesFlow: Flow<BoosterPreferences> = context.boosterDataStore.data.map { prefs ->
        val language = prefs[Keys.LANGUAGE]?.let { name ->
            AppLanguage.entries.firstOrNull { it.name == name }
        } ?: AppLanguage.BENGALI

        val mode = prefs[Keys.PERFORMANCE_MODE]?.let { id ->
            PerformanceMode.entries.firstOrNull { it.id == id }
        } ?: PerformanceMode.TURBO

        val crosshairStyle = prefs[Keys.CROSSHAIR_STYLE]?.let { id ->
            CrosshairStyle.entries.firstOrNull { it.id == id }
        } ?: CrosshairStyle.CIRCLE_DOT

        val voicePreset = prefs[Keys.VOICE_PRESET]?.let { id ->
            VoicePreset.entries.firstOrNull { it.id == id }
        } ?: VoicePreset.NORMAL

        BoosterPreferences(
            language = language,
            performanceMode = mode,
            pinnedPackages = prefs[Keys.PINNED_PACKAGES] ?: emptySet(),
            dndOnBoost = prefs[Keys.DND_ON_BOOST] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            autoOpenSideWindow = prefs[Keys.AUTO_OPEN_SIDE] ?: true,
            hudPillEnabled = prefs[Keys.HUD_PILL_ENABLED] ?: true,
            sideWindowOnRight = prefs[Keys.SIDE_ON_RIGHT] ?: true,
            screenBrightnessOverride = prefs[Keys.BRIGHTNESS_OVERRIDE] ?: -1f,
            crosshair = CrosshairConfig(
                enabled = prefs[Keys.CROSSHAIR_ENABLED] ?: false,
                style = crosshairStyle,
                sizeDp = prefs[Keys.CROSSHAIR_SIZE] ?: 26f,
                colorIndex = prefs[Keys.CROSSHAIR_COLOR] ?: 0,
                opacity = prefs[Keys.CROSSHAIR_OPACITY] ?: 0.92f,
            ),
            voice = VoiceSettings(
                preset = voicePreset,
                pitchShift = prefs[Keys.VOICE_PITCH] ?: voicePreset.defaultPitch,
                echoMix = prefs[Keys.VOICE_ECHO] ?: voicePreset.defaultEcho,
                modIntensity = prefs[Keys.VOICE_MOD] ?: voicePreset.defaultMod,
                micGain = prefs[Keys.VOICE_GAIN] ?: 1.25f,
                noiseGateEnabled = prefs[Keys.VOICE_NOISE_GATE] ?: true,
                liveMonitorActive = false,
            ),
            bestReactionMs = prefs[Keys.BEST_REACTION_MS],
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.boosterDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        context.boosterDataStore.edit { it[Keys.PERFORMANCE_MODE] = mode.id }
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.boosterDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.PINNED_PACKAGES] = current
        }
    }

    suspend fun setDndOnBoost(enabled: Boolean) {
        context.boosterDataStore.edit { it[Keys.DND_ON_BOOST] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.boosterDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setHudPillEnabled(enabled: Boolean) {
        context.boosterDataStore.edit { it[Keys.HUD_PILL_ENABLED] = enabled }
    }

    suspend fun setSideWindowOnRight(onRight: Boolean) {
        context.boosterDataStore.edit { it[Keys.SIDE_ON_RIGHT] = onRight }
    }

    suspend fun setBrightnessOverride(value: Float) {
        context.boosterDataStore.edit { it[Keys.BRIGHTNESS_OVERRIDE] = value }
    }

    suspend fun updateCrosshair(config: CrosshairConfig) {
        context.boosterDataStore.edit { prefs ->
            prefs[Keys.CROSSHAIR_ENABLED] = config.enabled
            prefs[Keys.CROSSHAIR_STYLE] = config.style.id
            prefs[Keys.CROSSHAIR_SIZE] = config.sizeDp
            prefs[Keys.CROSSHAIR_COLOR] = config.colorIndex
            prefs[Keys.CROSSHAIR_OPACITY] = config.opacity
        }
    }

    suspend fun updateVoiceSettings(settings: VoiceSettings) {
        context.boosterDataStore.edit { prefs ->
            prefs[Keys.VOICE_PRESET] = settings.preset.id
            prefs[Keys.VOICE_PITCH] = settings.pitchShift
            prefs[Keys.VOICE_ECHO] = settings.echoMix
            prefs[Keys.VOICE_MOD] = settings.modIntensity
            prefs[Keys.VOICE_GAIN] = settings.micGain
            prefs[Keys.VOICE_NOISE_GATE] = settings.noiseGateEnabled
        }
    }

    suspend fun recordBestReactionIfFaster(ms: Long) {
        context.boosterDataStore.edit { prefs ->
            val prev = prefs[Keys.BEST_REACTION_MS]
            if (prev == null || ms < prev) {
                prefs[Keys.BEST_REACTION_MS] = ms
            }
        }
    }
}
