package com.styleuikit.core

import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils

/**
 * Units, theme tokens and contrast rules that every style shares.
 *
 * The contrast helpers are the ones the Liquid Glass kit always used, moved here so a flat chip, a
 * clay button and a leather label all pass the same 4.5:1 test.
 */
object Ink {

    /** The near-black every style uses for ink on a light surface. */
    const val DARK = 0xFF0B0B0C.toInt()

    /** Opacity of a disabled control (Material's 38 %). */
    const val DISABLED = 0.38f

    /** WCAG AA for body text. */
    const val TEXT_CONTRAST = 4.5

    fun dp(context: Context, value: Float): Float = value * context.resources.displayMetrics.density

    fun px(context: Context, value: Float): Int = (dp(context, value) + 0.5f).toInt()

    fun sp(context: Context, value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, context.resources.displayMetrics)

    /** A colour token from the theme, or [fallback] when the theme does not set it. */
    @ColorInt
    fun color(context: Context, @AttrRes attr: Int, @ColorRes fallback: Int): Int {
        val value = TypedValue()
        if (context.theme.resolveAttribute(attr, value, true)) {
            if (value.resourceId != 0) return ContextCompat.getColor(context, value.resourceId)
            if (value.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT) return value.data
        }
        return ContextCompat.getColor(context, fallback)
    }

    @ColorInt
    fun scaleAlpha(@ColorInt color: Int, fraction: Float): Int =
        ColorUtils.setAlphaComponent(color, (Color.alpha(color) * fraction).toInt().coerceIn(0, 255))

    @ColorInt
    fun withAlpha(@ColorInt color: Int, alpha: Float): Int =
        ColorUtils.setAlphaComponent(color, (alpha * 255).toInt().coerceIn(0, 255))

    /** [color] mixed toward black by [amount] (0..1), or toward white when [amount] is negative. */
    @ColorInt
    fun shade(@ColorInt color: Int, amount: Float): Int =
        if (amount >= 0f) ColorUtils.blendARGB(color, Color.BLACK, amount.coerceAtMost(1f))
        else ColorUtils.blendARGB(color, Color.WHITE, (-amount).coerceAtMost(1f))

    fun isLight(@ColorInt color: Int): Boolean =
        ColorUtils.calculateLuminance(ColorUtils.setAlphaComponent(color, 255)) > 0.5

    fun contrast(@ColorInt a: Int, @ColorInt b: Int): Double =
        ColorUtils.calculateContrast(ColorUtils.setAlphaComponent(a, 255), ColorUtils.setAlphaComponent(b, 255))

    /** Ink for text or icons laid on [background]: white, unless the colour is too light for it. */
    @ColorInt
    fun inkOn(@ColorInt background: Int): Int {
        val bg = ColorUtils.setAlphaComponent(background, 255)
        val white = ColorUtils.calculateContrast(Color.WHITE, bg)
        val dark = ColorUtils.calculateContrast(DARK, bg)
        return if (white >= TEXT_CONTRAST || white >= dark) Color.WHITE else DARK
    }

    /**
     * [color] moved toward white (on a dark [background]) or black (on a light one) until it reaches
     * [ratio], so a brand colour stays recognisable but is never too faint to read as text.
     */
    @ColorInt
    fun readableOn(@ColorInt color: Int, @ColorInt background: Int, ratio: Double = TEXT_CONTRAST): Int {
        val bg = ColorUtils.setAlphaComponent(background, 255)
        val toward = if (ColorUtils.calculateLuminance(bg) < 0.5) Color.WHITE else Color.BLACK
        val base = ColorUtils.setAlphaComponent(color, 255)
        var out = base
        var t = 0f
        while (ColorUtils.calculateContrast(out, bg) < ratio && t < 0.85f) {
            t += 0.05f
            out = ColorUtils.blendARGB(base, toward, t)
        }
        return out
    }
}
