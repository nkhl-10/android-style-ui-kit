package com.styleuikit.core

import android.animation.ValueAnimator
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import android.os.Build
import kotlin.math.cos
import kotlin.math.exp

/**
 * Motion tokens. Every style animates with these, so a flat switch and a clay switch keep the same
 * rhythm even when their curves differ.
 *
 * [enabled] is false when the user turned animations off (Remove animations, or an animator scale
 * of 0): controls then jump straight to their end state, and nothing floats or bounces.
 */
object Motion {

    const val SHORT = 120L
    const val MEDIUM = 220L
    const val LONG = 360L

    /** Material's standard decelerate: things arriving. */
    val ENTER: Interpolator = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)

    /** Things leaving, or a press going down. */
    val EXIT: Interpolator = PathInterpolator(0.3f, 0f, 0.8f, 0.15f)

    /** Smooth both ways, for state changes in place. */
    val STANDARD: Interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)

    fun enabled(): Boolean = ValueAnimator.areAnimatorsEnabled()

    /**
     * A damped spring as an interpolator: overshoots its end a little and settles. [bounce] is how
     * far the first overshoot goes (0.1 = 10 %).
     */
    class Spring(private val bounce: Float = 0.12f, private val wobbles: Float = 1.5f) : Interpolator {
        // Pick the damping so the first peak (at half a period) reaches `bounce`.
        private val omega = (Math.PI * 2 * wobbles).toFloat()
        private val damping = (-kotlin.math.ln(bounce.coerceIn(0.001f, 0.9f)) / (Math.PI / omega)).toFloat()

        override fun getInterpolation(t: Float): Float {
            if (t >= 1f) return 1f
            return 1f - exp(-damping * t) * cos(omega * t)
        }
    }
}

/**
 * Haptic and sound feedback. Both follow the user's system settings: with touch vibration or touch
 * sounds off, nothing happens.
 */
object Feedback {

    /** A key or button was pressed. */
    fun tap(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /** A detent: a knob or slider passed one step. */
    fun tick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** A switch or checkbox changed. */
    fun toggle(view: View, on: Boolean) {
        val constant = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /** The system click, for gestures that are not a plain tap (a knob turned one detent). */
    fun click(view: View) {
        view.playSoundEffect(SoundEffectConstants.CLICK)
    }
}
