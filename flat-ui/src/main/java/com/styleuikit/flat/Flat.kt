package com.styleuikit.flat

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion

/**
 * Flat tokens and shapes. Every flat component reads its colours here, from the theme when the app
 * sets a flat* attribute, else from the flat_* defaults, so light and dark need no code.
 *
 * The flat press: no depth, only colour. The fill darkens (lightens in dark) and a ripple spreads
 * from the finger; the colour change fades in [Motion.SHORT] rather than snapping.
 */
object Flat {

    const val RADIUS_DP = 12f
    const val CARD_RADIUS_DP = 16f

    @ColorInt private fun token(c: Context, @AttrRes attr: Int, @ColorRes res: Int) = Ink.color(c, attr, res)

    @ColorInt fun primary(c: Context) = token(c, R.attr.flatColorPrimary, R.color.flat_primary)
    @ColorInt fun onPrimary(c: Context) = token(c, R.attr.flatColorOnPrimary, R.color.flat_on_primary)
    @ColorInt fun primaryInk(c: Context) = token(c, R.attr.flatColorPrimaryInk, R.color.flat_primary_ink)
    @ColorInt fun background(c: Context) = token(c, R.attr.flatColorBackground, R.color.flat_background)
    @ColorInt fun surface(c: Context) = token(c, R.attr.flatColorSurface, R.color.flat_surface)
    @ColorInt fun surfaceVariant(c: Context) = token(c, R.attr.flatColorSurfaceVariant, R.color.flat_surface_variant)
    @ColorInt fun ink(c: Context) = token(c, R.attr.flatColorInk, R.color.flat_ink)
    @ColorInt fun muted(c: Context) = token(c, R.attr.flatColorMuted, R.color.flat_muted)
    @ColorInt fun divider(c: Context) = token(c, R.attr.flatColorDivider, R.color.flat_divider)
    @ColorInt fun danger(c: Context) = token(c, R.attr.flatColorDanger, R.color.flat_danger)
    @ColorInt fun switchOff(c: Context) = c.getColor(R.color.flat_switch_off)

    fun isDark(c: Context) = !Ink.isLight(surface(c))

    /** The held colour of a fill: a step darker on a light page, a step lighter on a dark one. */
    @ColorInt fun pressedOf(c: Context, @ColorInt color: Int) = Ink.shade(color, if (isDark(c)) -0.14f else 0.14f)

    /** A [color] wash for ripples and pressed tints on surfaces. */
    @ColorInt fun ripple(@ColorInt color: Int) = Ink.withAlpha(color, 0.18f)

    fun rounded(@ColorInt fill: Int, radius: Float, @ColorInt stroke: Int = 0, strokeWidth: Int = 0) =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(fill)
            if (strokeWidth > 0) setStroke(strokeWidth, stroke)
        }

    fun oval(@ColorInt fill: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fill)
    }

    /**
     * A fill that fades to its pressed colour while held, under a ripple. [rest] may be
     * transparent (text and outline buttons): then the held state is a light wash of [ink].
     */
    fun pressable(
        c: Context,
        @ColorInt rest: Int,
        @ColorInt ink: Int,
        radius: Float,
        @ColorInt stroke: Int = 0,
        strokeWidth: Int = 0,
        oval: Boolean = false,
    ): Drawable {
        val transparent = android.graphics.Color.alpha(rest) == 0
        val held = if (transparent) Ink.withAlpha(ink, 0.10f) else pressedOf(c, rest)
        fun shape(fill: Int) = if (oval) oval(fill) else rounded(fill, radius, stroke, strokeWidth)
        val states = StateListDrawable().apply {
            setEnterFadeDuration(Motion.SHORT.toInt())
            setExitFadeDuration(Motion.MEDIUM.toInt())
            addState(intArrayOf(android.R.attr.state_pressed), shape(held))
            addState(intArrayOf(), shape(rest))
        }
        val mask = if (oval) oval(android.graphics.Color.WHITE) else rounded(android.graphics.Color.WHITE, radius)
        return RippleDrawable(ColorStateList.valueOf(ripple(if (transparent) ink else Ink.inkOn(rest))), states, mask)
    }
}
