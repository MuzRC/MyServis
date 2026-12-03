package com.muzrc.myservis.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class PrefsManager(context: Context) {
    private val appContext = context.applicationContext

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            "myservis_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        appContext.getSharedPreferences("myservis_fallback_prefs", Context.MODE_PRIVATE)
    }

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    var geminiApiKey: String
        get() = prefs.getString(KEY_GEMINI_API, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GEMINI_API, value.trim()).apply()

    var selectedGeminiModel: String
        get() = prefs.getString(KEY_GEMINI_MODEL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GEMINI_MODEL, value.trim()).apply()

    var cachedModelsCsv: String
        get() = prefs.getString(KEY_GEMINI_MODELS_CACHE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GEMINI_MODELS_CACHE, value).apply()

    var driveAutoSync: Boolean
        get() = prefs.getBoolean(KEY_DRIVE_AUTO_SYNC, false)
        set(value) = prefs.edit().putBoolean(KEY_DRIVE_AUTO_SYNC, value).apply()

    var lastDriveSyncMillis: Long
        get() = prefs.getLong(KEY_LAST_SYNC, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SYNC, value).apply()

    var selectedVehicleId: Long
        get() = prefs.getLong(KEY_SELECTED_VEHICLE, -1L)
        set(value) = prefs.edit().putLong(KEY_SELECTED_VEHICLE, value).apply()

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_GEMINI_API = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_selected_model"
        private const val KEY_GEMINI_MODELS_CACHE = "gemini_models_cache"
        private const val KEY_DRIVE_AUTO_SYNC = "drive_auto_sync"
        private const val KEY_LAST_SYNC = "last_drive_sync"
        private const val KEY_SELECTED_VEHICLE = "selected_vehicle_id"
    }
}
