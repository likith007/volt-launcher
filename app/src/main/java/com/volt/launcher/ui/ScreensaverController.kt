package com.volt.launcher.ui

import android.os.Handler
import android.os.Looper
import android.view.View
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.DrivingMode
import com.volt.launcher.media.MediaUiState
import com.volt.launcher.widgets.ScreensaverView

/**
 * Owns the in-app screensaver timer and visibility. Extracted from MainActivity so
 * the lifecycle rules (no screensaver in Minimal mode, no double start, always
 * reset after interaction) live in one small, reviewable place.
 */
class ScreensaverController(
    private val view: ScreensaverView,
    private val clearFocus: () -> Unit,
    private val handler: Handler = Handler(Looper.getMainLooper())
) {
    var isVisible: Boolean = false
        private set

    private val startRunnable = Runnable { start() }

    private var pendingSettings: AppSettings = AppSettings()
    private var pendingMedia: MediaUiState = MediaUiState()

    fun bind(settings: AppSettings, media: MediaUiState) {
        pendingSettings = settings
        pendingMedia = media
    }

    fun start() {
        if (isVisible || pendingSettings.drivingMode == DrivingMode.MINIMAL) return
        clearFocus()
        isVisible = true
        view.bind(pendingMedia)
        view.setReduceMotion(pendingSettings.reduceMotion)
        view.visibility = View.VISIBLE
        view.bringToFront()
        view.start()
        handler.removeCallbacks(startRunnable)
    }

    fun stop() {
        isVisible = false
        view.stop()
        view.visibility = View.GONE
        resetTimer()
    }

    fun resetTimer() {
        handler.removeCallbacks(startRunnable)
        if (!pendingSettings.screensaverEnabled || isVisible) return
        if (pendingSettings.drivingMode == DrivingMode.MINIMAL) return
        handler.postDelayed(startRunnable, pendingSettings.screensaverTimeoutSec * 1000L)
    }

    fun onUserInteraction() {
        if (isVisible) stop() else resetTimer()
    }

    fun onStop() {
        handler.removeCallbacks(startRunnable)
        if (isVisible) {
            view.stop()
            view.visibility = View.GONE
            isVisible = false
        }
    }

    fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (isVisible) {
            view.stop()
            isVisible = false
        }
    }
}
