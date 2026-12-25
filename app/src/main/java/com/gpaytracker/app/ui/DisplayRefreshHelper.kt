package com.gpaytracker.app.ui

import android.app.Activity
import android.os.Build
import android.view.Display

/**
 * Controls the display refresh rate preference:
 * - enabled = true: requests highest available refresh rate (e.g. 120Hz / 90Hz) at native resolution.
 * - enabled = false: resets to system default / battery-saving mode.
 */
object DisplayRefreshHelper {

    fun enableMaxRefreshRate(activity: Activity) = applyRefreshRate(activity, enabled = true)

    fun applyRefreshRate(activity: Activity, enabled: Boolean) {
        val window = activity.window ?: return
        val decor = window.decorView

        fun applyMode() {
            try {
                val params = window.attributes
                if (!enabled) {
                    if (params.preferredDisplayModeId != 0 || params.preferredRefreshRate != 0f) {
                        params.preferredDisplayModeId = 0
                        params.preferredRefreshRate = 0f
                        window.attributes = params
                    }
                    return
                }

                val display: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    activity.display
                } else {
                    @Suppress("DEPRECATION")
                    activity.windowManager?.defaultDisplay
                } ?: return

                val currentMode = display.mode
                val bestMode = display.supportedModes
                    .filter {
                        it.physicalWidth == currentMode.physicalWidth &&
                            it.physicalHeight == currentMode.physicalHeight
                    }
                    .maxByOrNull { it.refreshRate }
                    ?: display.supportedModes.maxByOrNull { it.refreshRate }
                    ?: return

                var changed = false
                if (params.preferredDisplayModeId != bestMode.modeId) {
                    params.preferredDisplayModeId = bestMode.modeId
                    changed = true
                }
                if (params.preferredRefreshRate != bestMode.refreshRate) {
                    params.preferredRefreshRate = bestMode.refreshRate
                    changed = true
                }
                if (changed) {
                    window.attributes = params
                }
            } catch (_: Exception) {
                // Safe fallback on devices that restrict display mode overrides.
            }
        }

        applyMode()
        decor.post { applyMode() }
    }
}
