package com.example.data.local

import android.content.Context
import com.example.ui.theme.ThemeMode

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val trueBlack: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val showAnswerImmediately: Boolean = true,
    val fontScale: Float = 1.0f,
    val languageCode: String = "system", // "system", "en", "ar"
    val onboardingSeen: Boolean = false,
)

class AppSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("recall_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val modeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val mode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
        return AppSettings(
            themeMode = mode,
            trueBlack = prefs.getBoolean(KEY_TRUE_BLACK, false),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            soundsEnabled = prefs.getBoolean(KEY_SOUNDS, false),
            showAnswerImmediately = prefs.getBoolean(KEY_SHOW_IMMEDIATELY, true),
            fontScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.25f),
            languageCode = prefs.getString(KEY_LANGUAGE, "system") ?: "system",
            onboardingSeen = prefs.getBoolean(KEY_ONBOARDING_SEEN, false),
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putBoolean(KEY_TRUE_BLACK, settings.trueBlack)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_SOUNDS, settings.soundsEnabled)
            .putBoolean(KEY_SHOW_IMMEDIATELY, settings.showAnswerImmediately)
            .putFloat(KEY_FONT_SCALE, settings.fontScale)
            .putString(KEY_LANGUAGE, settings.languageCode)
            .putBoolean(KEY_ONBOARDING_SEEN, settings.onboardingSeen)
            .apply()
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_TRUE_BLACK = "true_black"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_SOUNDS = "sounds"
        private const val KEY_SHOW_IMMEDIATELY = "show_immediately"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_LANGUAGE = "language_code"
        private const val KEY_ONBOARDING_SEEN = "onboarding_seen"
    }
}
