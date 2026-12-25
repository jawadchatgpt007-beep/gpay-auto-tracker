package com.gpaytracker.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gpaytracker.app.data.AppSettings
import com.gpaytracker.app.data.ExpenseDatabase
import com.gpaytracker.app.service.CaptureNotifier
import com.gpaytracker.app.service.QuickAddNotificationHelper
import com.gpaytracker.app.ui.BiometricHelper
import com.gpaytracker.app.ui.DisplayRefreshHelper
import com.gpaytracker.app.ui.LockScreen
import com.gpaytracker.app.ui.MainScreen
import com.gpaytracker.app.ui.TrackerTheme

class MainActivity : FragmentActivity() {

    private var pendingExpenseId by mutableStateOf<Long?>(null)
    private var isUnlocked by mutableStateOf(true)
    private var lockError by mutableStateOf<String?>(null)
    private var isAuthenticating = false
    private var skipNextLock = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = ExpenseDatabase.getInstance(applicationContext)
        val settings = AppSettings.getInstance(applicationContext)
        DisplayRefreshHelper.applyRefreshRate(this, settings.isHighRefreshRateEnabled())
        CaptureNotifier.ensureChannel(applicationContext)
        QuickAddNotificationHelper.sync(applicationContext, settings.isQuickAddShortcutEnabled())

        pendingExpenseId = extractExpenseId(intent)

        if (settings.appLockEnabled.value && BiometricHelper.canAuthenticate(this)) {
            isUnlocked = false
        }

        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !isAuthenticating && !skipNextLock) {
                if (settings.appLockEnabled.value && BiometricHelper.canAuthenticate(this)) {
                    isUnlocked = false
                    lockError = null
                }
            }
            if (event == Lifecycle.Event.ON_RESUME) {
                skipNextLock = false
                DisplayRefreshHelper.applyRefreshRate(this, settings.isHighRefreshRateEnabled())
            }
        })

        setContent {
            val themeMode by settings.themeMode.collectAsState()
            val appLockEnabled by settings.appLockEnabled.collectAsState()

            LaunchedEffect(isUnlocked, appLockEnabled) {
                if (appLockEnabled && !isUnlocked && !isAuthenticating) {
                    promptUnlock()
                }
            }

            TrackerTheme(themeMode = themeMode) {
                if (appLockEnabled && !isUnlocked) {
                    LockScreen(
                        errorMessage = lockError,
                        onUnlockClick = { promptUnlock() }
                    )
                } else {
                    MainScreen(
                        db = db,
                        settings = settings,
                        pendingExpenseId = pendingExpenseId,
                        onPendingExpenseHandled = { pendingExpenseId = null },
                        onLeavingForSystemUi = { skipNextLock = true }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractExpenseId(intent)?.let { id ->
            pendingExpenseId = id
        }
    }

    private fun extractExpenseId(intent: Intent?): Long? {
        val id = intent?.getLongExtra(CaptureNotifier.EXTRA_OPEN_EXPENSE_ID, -1L) ?: -1L
        return if (id > 0L) id else null
    }

    private fun promptUnlock() {
        if (isAuthenticating) return
        if (!BiometricHelper.canAuthenticate(this)) {
            isUnlocked = true
            return
        }
        BiometricHelper.authenticate(
            activity = this,
            onStart = {
                isAuthenticating = true
                lockError = null
            },
            onSuccess = {
                isAuthenticating = false
                isUnlocked = true
                lockError = null
            },
            onError = { err ->
                isAuthenticating = false
                lockError = err
            }
        )
    }
}
