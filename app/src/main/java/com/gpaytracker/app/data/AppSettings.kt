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

    private val _highRefreshRateEnabled = MutableStateFlow(prefs.getBoolean(KEY_HIGH_REFRESH_RATE, true))
    val highRefreshRateEnabled: StateFlow<Boolean> = _highRefreshRateEnabled.asStateFlow()

    private val _listenAllApps = MutableStateFlow(prefs.getBoolean(KEY_LISTEN_ALL_APPS, true))
    val listenAllApps: StateFlow<Boolean> = _listenAllApps.asStateFlow()

    private val _captureAlertsEnabled = MutableStateFlow(prefs.getBoolean(KEY_CAPTURE_ALERTS, true))
    val captureAlertsEnabled: StateFlow<Boolean> = _captureAlertsEnabled.asStateFlow()

    private val _quickAddShortcutEnabled = MutableStateFlow(prefs.getBoolean(KEY_QUICK_ADD_SHORTCUT, true))
    val quickAddShortcutEnabled: StateFlow<Boolean> = _quickAddShortcutEnabled.asStateFlow()

    private val _defaultQuickAddCategory = MutableStateFlow(
        ExpenseCategory.fromName(
            prefs.getString(KEY_DEFAULT_QUICK_ADD_CATEGORY, ExpenseCategory.FOOD.name)
                ?: ExpenseCategory.FOOD.name
        ).let { if (it == ExpenseCategory.INCOME) ExpenseCategory.FOOD else it }
    )
    val defaultQuickAddCategory: StateFlow<ExpenseCategory> = _defaultQuickAddCategory.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(prefs.getBoolean(KEY_APP_LOCK, false))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _privacyModeEnabled = MutableStateFlow(prefs.getBoolean(KEY_PRIVACY_MODE, false))
    val privacyModeEnabled: StateFlow<Boolean> = _privacyModeEnabled.asStateFlow()

    private val _monthlyBudgetPaise = MutableStateFlow(prefs.getLong(KEY_MONTHLY_BUDGET_PAISE, 0L))
    val monthlyBudgetPaise: StateFlow<Long> = _monthlyBudgetPaise.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setHighRefreshRateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIGH_REFRESH_RATE, enabled).apply()
        _highRefreshRateEnabled.value = enabled
    }

    fun setListenAllApps(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LISTEN_ALL_APPS, enabled).apply()
        _listenAllApps.value = enabled
    }

    fun setCaptureAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CAPTURE_ALERTS, enabled).apply()
        _captureAlertsEnabled.value = enabled
    }

    fun setQuickAddShortcutEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_QUICK_ADD_SHORTCUT, enabled).apply()
        _quickAddShortcutEnabled.value = enabled
    }

    fun setDefaultQuickAddCategory(category: ExpenseCategory) {
        val safeCat = if (category == ExpenseCategory.INCOME) ExpenseCategory.FOOD else category
        prefs.edit().putString(KEY_DEFAULT_QUICK_ADD_CATEGORY, safeCat.name).apply()
        _defaultQuickAddCategory.value = safeCat
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply()
        _appLockEnabled.value = enabled
    }

    fun setPrivacyModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
        _privacyModeEnabled.value = enabled
    }

    fun setMonthlyBudgetPaise(paise: Long) {
        val safe = if (paise < 0L) 0L else paise
        prefs.edit().putLong(KEY_MONTHLY_BUDGET_PAISE, safe).apply()
        _monthlyBudgetPaise.value = safe
    }

    fun isHighRefreshRateEnabled(): Boolean = prefs.getBoolean(KEY_HIGH_REFRESH_RATE, true)
    fun isListenAllApps(): Boolean = prefs.getBoolean(KEY_LISTEN_ALL_APPS, true)
    fun isCaptureAlertsEnabled(): Boolean = prefs.getBoolean(KEY_CAPTURE_ALERTS, true)
    fun isQuickAddShortcutEnabled(): Boolean = prefs.getBoolean(KEY_QUICK_ADD_SHORTCUT, true)
    fun isPrivacyModeEnabled(): Boolean = prefs.getBoolean(KEY_PRIVACY_MODE, false)

    companion object {
        const val PREFS_NAME = "tracker_prefs"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_HIGH_REFRESH_RATE = "high_refresh_rate_enabled"
        const val KEY_LISTEN_ALL_APPS = "listen_all_apps"
        const val KEY_CAPTURE_ALERTS = "capture_alerts_enabled"
        const val KEY_QUICK_ADD_SHORTCUT = "quick_add_shortcut_enabled"
        const val KEY_DEFAULT_QUICK_ADD_CATEGORY = "default_quick_add_category"
        const val KEY_APP_LOCK = "app_lock_enabled"
        const val KEY_PRIVACY_MODE = "privacy_mode_enabled"
        const val KEY_MONTHLY_BUDGET_PAISE = "monthly_budget_paise"

        @Volatile
        private var INSTANCE: AppSettings? = null

        fun getInstance(context: Context): AppSettings =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppSettings(context.applicationContext).also { INSTANCE = it }
            }
    }
}
