package com.dalean.everthing.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

object Haptics {

    /** Crisp single click for Dock "+" and quick "+1" actions. */
    fun click(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        view.performHapticFeedback(constant)
    }

    /** Distinct confirmation haptic when saving an asset or wishlist item succeeds. */
    fun success(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    /** Crisp mechanical tick for wheel pickers (Android 14+ SEGMENT_FREQUENT_TICK, fallback CLOCK_TICK). */
    fun wheelTick(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }
}
