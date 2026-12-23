package com.styleuikit.core

import android.animation.ValueAnimator
import android.view.View
import android.view.animation.Interpolator
import kotlin.math.max

/**
 * The press of a control, shared by every style: a 0..1 [fraction] the style draws from (raised to
 * inset, light to dark), plus an optional sink of the whole view.
 *
 * Driven by the view's pressed state (call [setPressed] from `setPressed`), never by a touch
 * listener, so it cannot fight the app's own listeners and a keyboard press gets it too. The sink
 * is a transform: nothing is laid out again.
 *
 * The sink is in dp, not a fixed scale, so a 48dp button and a full-width card move by the same
 * distance. [squash] widens the view while it sinks (clay): it reads as soft material, not as a
 * button getting smaller. With system animations off, the fraction jumps and nothing moves.
 */
class PressFeel(
    private val view: View,
    private val onFraction: (Float) -> Unit = { view.invalidate() },
) {
    /** How far the view sinks while held, in dp. 0 leaves its size alone. */
    var sinkDp = 2.5f

    /** Widen by this share of the sink while held: 0 for a hard button, about 0.6 for clay. */
    var squash = 0f

    var downMs = Motion.SHORT
    var upMs = Motion.LONG
    var upInterpolator: Interpolator = Motion.Spring(0.1f)

    var fraction = 0f
        private set

    private var pressed = false
    private var animator: ValueAnimator? = null

    fun setPressed(pressed: Boolean) {
        if (pressed == this.pressed) return
        this.pressed = pressed
        val target = if (pressed) 1f else 0f
        animator?.cancel()
        if (!Motion.enabled()) {
            fraction = target
            onFraction(target)
            return
        }
        animator = ValueAnimator.ofFloat(fraction, target).apply {
            duration = if (pressed) downMs else upMs
            interpolator = if (pressed) Motion.STANDARD else upInterpolator
            addUpdateListener {
                // The spring overshoots 1 on the way back; the fraction itself must stay in range.
                fraction = (it.animatedValue as Float).coerceIn(0f, 1f)
                onFraction(fraction)
            }
            start()
        }
        if (sinkDp > 0f) {
            val (sx, sy) = if (pressed) sunkScale() else 1f to 1f
            view.animate().scaleX(sx).scaleY(sy)
                .setStartDelay(0)
                .setDuration(if (pressed) downMs else upMs)
                .setInterpolator(if (pressed) Motion.STANDARD else upInterpolator)
                .start()
        }
    }

    /** Back to rest at once: the view is leaving the window, or was disabled mid-press. */
    fun reset() {
        pressed = false
        animator?.cancel()
        view.animate().cancel()
        view.scaleX = 1f
        view.scaleY = 1f
        fraction = 0f
        onFraction(0f)
    }

    private fun sunkScale(): Pair<Float, Float> {
        val sink = Ink.dp(view.context, sinkDp)
        val w = max(view.width, 1)
        val h = max(view.height, 1)
        val size = max(w, h).toFloat()
        val uniform = (1f - sink / size).coerceIn(0.9f, 0.995f)
        if (squash <= 0f) return uniform to uniform
        val sy = (1f - sink * 1.6f / h).coerceIn(0.88f, 0.99f)
        val sx = (1f + sink * squash / w).coerceIn(1f, 1.05f)
        return sx to sy
    }
}
