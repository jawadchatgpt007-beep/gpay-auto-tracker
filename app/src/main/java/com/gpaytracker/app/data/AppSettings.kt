package com.gpaytracker.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: LIGHT
    }
}

class AppSettings private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromName(prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _listenAllApps = MutableStateFlow(prefs.getBoolean(KEY_LISTEN_ALL_APPS, true))
    val listenAllApps: StateFlow<Boolean> = _listenAllApps.asStateFlow()

    private val _captureAlertsEnabled = MutableStateFlow(prefs.getBoolean(KEY_CAPTURE_ALERTS, true))
    val captureAlertsEnabled: StateFlow<Boolean> = _captureAlertsEnabled.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(prefs.getBoolean(KEY_APP_LOCK, false))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _quickAddShortcutEnabled = MutableStateFlow(prefs.getBoolean(KEY_QUICK_ADD_SHORTCUT, true))
    val quickAddShortcutEnabled: StateFlow<Boolean> = _quickAddShortcutEnabled.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setListenAllApps(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LISTEN_ALL_APPS, enabled).apply()
        _listenAllApps.value = enabled
    }

    fun setCaptureAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CAPTURE_ALERTS, enabled).apply()
        _captureAlertsEnabled.value = enabled
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply()
        _appLockEnabled.value = enabled
    }

    fun setQuickAddShortcutEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_QUICK_ADD_SHORTCUT, enabled).apply()
        _quickAddShortcutEnabled.value = enabled
    }

    fun isListenAllApps(): Boolean = prefs.getBoolean(KEY_LISTEN_ALL_APPS, true)
    fun isCaptureAlertsEnabled(): Boolean = prefs.getBoolean(KEY_CAPTURE_ALERTS, true)
    fun isQuickAddShortcutEnabled(): Boolean = prefs.getBoolean(KEY_QUICK_ADD_SHORTCUT, true)

    companion object {
        const val PREFS_NAME = "tracker_prefs"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_LISTEN_ALL_APPS = "listen_all_apps"
        const val KEY_CAPTURE_ALERTS = "capture_alerts_enabled"
        const val KEY_APP_LOCK = "app_lock_enabled"
        const val KEY_QUICK_ADD_SHORTCUT = "quick_add_shortcut_enabled"

        @Volatile
        private var INSTANCE: AppSettings? = null

        fun getInstance(context: Context): AppSettings =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppSettings(context.applicationContext).also { INSTANCE = it }
            }
    }
}
