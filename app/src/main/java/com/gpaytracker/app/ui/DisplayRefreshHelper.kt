package com.gpaytracker.app.ui

import android.app.Activity
import android.os.Build
import android.view.Display

/**
 * Requests the highest available display refresh rate (e.g. 120Hz / 90Hz) at the
 * display's native resolution so scrolling and animations feel silky smooth.
 */
object DisplayRefreshHelper {

    fun enableMaxRefreshRate(activity: Activity) {
        val window = activity.window ?: return
        val decor = window.decorView

        fun applyMode() {
            try {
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

                val params = window.attributes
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
