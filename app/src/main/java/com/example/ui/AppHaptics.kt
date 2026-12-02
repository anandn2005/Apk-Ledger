package com.example.ui

import android.os.Build
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Single haptic entry point for LedgerMate.
 *
 * Uses [View.performHapticFeedback] exclusively (no Vibrator service, no custom patterns,
 * no extra permissions, and never overrides the system touch-feedback setting).
 * Picks the best [HapticFeedbackConstants] value per Android API level with safe API 24 fallbacks,
 * respects the in-app [isEnabled] preference, enforces a main-thread check, and throttles rapid
 * bursts with a minimum cooldown gap.
 */
object AppHaptics {

    private const val MIN_COOLDOWN_MS = 45L

    /** Controlled by the "Haptic feedback" switch in Settings (persisted via AppPreferencesManager). */
    @Volatile
    var isEnabled: Boolean = true

    private var lastTriggerTimeMs: Long = 0L

    private fun perform(view: View?, constant: Int) {
        if (!isEnabled || view == null) return
        val mainLooper = Looper.getMainLooper()
        if (mainLooper != null && Looper.myLooper() != mainLooper) return

        val now = SystemClock.elapsedRealtime()
        if (lastTriggerTimeMs != 0L && now >= lastTriggerTimeMs && (now - lastTriggerTimeMs) < MIN_COOLDOWN_MS) {
            return
        }
        lastTriggerTimeMs = now
        // Never pass FLAG_IGNORE_VIEW_SETTING or FLAG_IGNORE_GLOBAL_SETTING so system settings are respected.
        view.performHapticFeedback(constant)
    }

    /** Normal taps on buttons, chips, tabs, and sheet drag start. */
    fun light(view: View?) {
        perform(view, HapticFeedbackConstants.CONTEXT_CLICK)
    }

    /** Pickers, sort icon cycling, moving across reorder positions, and multi-select row toggles. */
    fun selection(view: View?) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(view, constant)
    }

    /** Drag start/drop, entering multi-select, crossing a swipe threshold, pull-to-refresh trigger, or delete completion. */
    fun medium(view: View?) {
        val constant = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.GESTURE_START
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }
        perform(view, constant)
    }

    /** Turning a switch or toggle ON. */
    fun toggleOn(view: View?) {
        val constant = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.TOGGLE_ON
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.GESTURE_END
            else -> HapticFeedbackConstants.CONTEXT_CLICK
        }
        perform(view, constant)
    }

    /** Turning a switch or toggle OFF. */
    fun toggleOff(view: View?) {
        val constant = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.TOGGLE_OFF
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        perform(view, constant)
    }

    /** Convenience helper for boolean switch callbacks. */
    fun toggle(view: View?, isOn: Boolean) {
        if (isOn) toggleOn(view) else toggleOff(view)
    }

    /** Action completed: save, new customer, sale, payment, or settlement. */
    fun success(view: View?) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        perform(view, constant)
    }

    /** Opening a destructive confirmation (slightly stronger than medium). */
    fun warning(view: View?) {
        perform(view, HapticFeedbackConstants.LONG_PRESS)
    }

    /** Validation failure or rejected action. */
    fun error(view: View?) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        perform(view, constant)
    }

    // -------------------------------------------------------------------------
    // Thin backward-compatible aliases
    // -------------------------------------------------------------------------

    fun performTap(view: View?) = light(view)

    fun performConfirm(view: View?) = success(view)

    fun performToggle(view: View?) = toggleOn(view)

    fun performTick(view: View?) = selection(view)

    fun performSwipeThreshold(view: View?) = medium(view)

    fun performError(view: View?) = error(view)
}
