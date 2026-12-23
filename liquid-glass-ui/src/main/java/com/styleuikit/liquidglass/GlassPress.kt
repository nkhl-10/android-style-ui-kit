package com.styleuikit.liquidglass

import android.animation.ValueAnimator
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.max

/**
 * The press feel of a glass control: held, it sinks a little and its glass brightens; let go, it
 * springs back with one small overshoot.
 *
 * Driven by the view's pressed state, never by a touch listener, so it cannot compete with the
 * app's own listeners, and a keyboard or D-pad press gets it too. The sink is a transform: nothing
 * is laid out again, and the view's RenderNode scales on the render thread. The glow is the one
 * part that redraws the pane, and only for the length of its animation.
 *
 * The sink is a few dp whatever the size: a 48dp button goes to 94%, a full-width card to 98%. With
 * animations switched off in the system (Remove animations, or an animator scale of 0) the control
 * does not move at all; only the glow shows.
 */
class GlassPress(private val view: View, private val glass: GlassBlur? = null) {

    private var pressed = false
    private var glowAnimator: ValueAnimator? = null

    /** Call from the view's `setPressed`, after super. */
    fun setPressed(pressed: Boolean) {
        if (pressed == this.pressed) return
        this.pressed = pressed
        if (!enabled) return
        val moving = ValueAnimator.areAnimatorsEnabled()
        if (moving) {
            val target = if (pressed) sunkScale() else 1f
            // ViewPropertyAnimator keeps the last start delay it was given; a staggered entrance
            // (GlassFabMenu) would otherwise hold the press back by its own delay.
            view.animate().scaleX(target).scaleY(target)
                .setStartDelay(0)
                .setDuration(if (pressed) DOWN_MS else UP_MS)
                .setInterpolator(if (pressed) DOWN else UP)
                .start()
        }
        glass?.let { animateGlow(it, if (pressed) 1f else 0f, moving) }
    }

    /** Back to rest at once: the view is leaving the window, or the app took the press away. */
    fun reset() {
        pressed = false
        glowAnimator?.cancel()
        view.animate().cancel()
        view.scaleX = 1f
        view.scaleY = 1f
        glass?.glow = 0f
    }

    private fun sunkScale(): Float {
        val size = max(view.width, view.height)
        if (size <= 0) return MIN_SCALE
        val sink = SINK_DP * view.resources.displayMetrics.density
        return (1f - sink / size).coerceIn(MIN_SCALE, MAX_SCALE)
    }

    private fun animateGlow(glass: GlassBlur, target: Float, moving: Boolean) {
        glowAnimator?.cancel()
        if (!moving) {
            glass.glow = target
            return
        }
        glowAnimator = ValueAnimator.ofFloat(glass.glow, target).apply {
            duration = if (target > 0f) DOWN_MS else GLOW_UP_MS
            addUpdateListener { glass.glow = it.animatedValue as Float }
            start()
        }
    }

    companion object {
        /** Switch the press feel off for every glass control in the app. */
        @JvmStatic
        var enabled: Boolean = true

        /** How far the long side of a control sinks while held. */
        private const val SINK_DP = 6f
        private const val MIN_SCALE = 0.94f
        private const val MAX_SCALE = 0.985f

        private const val DOWN_MS = 100L
        private const val UP_MS = 320L
        private const val GLOW_UP_MS = 240L

        private val DOWN = DecelerateInterpolator()

        /** One small overshoot past rest, which is what reads as a spring rather than a stop. */
        private val UP = OvershootInterpolator(2.2f)
    }
}
