package com.styleuikit.liquidglass

import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt

/**
 * Reads this library's theme attributes.
 *
 * Components resolve every colour through here rather than holding a value of their own, which is
 * what lets a host app rebrand the whole set from one theme. It also means a component works
 * unchanged in light and dark, because the attribute resolves per configuration.
 */
object GlassTokens {

    /** The themed colour for [attr], or [fallback] if the host theme never defined it. */
    @ColorInt
    fun color(context: Context, @AttrRes attr: Int, @ColorInt fallback: Int = Color.TRANSPARENT): Int {
        val tv = TypedValue()
        val found = context.theme.resolveAttribute(attr, tv, true)
        if (!found) return fallback
        return if (tv.resourceId != 0) {
            androidx.core.content.ContextCompat.getColor(context, tv.resourceId)
        } else {
            tv.data
        }
    }

    /** The themed dimension for [attr] in pixels, or [fallbackPx]. */
    fun dimen(context: Context, @AttrRes attr: Int, fallbackPx: Float = 0f): Float {
        val tv = TypedValue()
        if (!context.theme.resolveAttribute(attr, tv, true)) return fallbackPx
        return TypedValue.complexToDimension(tv.data, context.resources.displayMetrics)
    }

    /**
     * Darkens a tint until it is legible on a light surface.
     *
     * A brand colour chosen for a dark UI often has a value near 1.0, which disappears against
     * white. Clamping the HSV value keeps the hue the brand asked for while restoring contrast,
     * rather than silently substituting a different colour.
     */
    @ColorInt
    fun onLight(@ColorInt tint: Int?, @ColorInt fallback: Int): Int {
        if (tint == null) return fallback
        val hsv = FloatArray(3)
        Color.colorToHSV(tint, hsv)
        if (hsv[2] <= MAX_VALUE_ON_LIGHT) return tint
        hsv[2] = MAX_VALUE_ON_LIGHT
        return Color.HSVToColor(hsv)
    }

    private const val MAX_VALUE_ON_LIGHT = 0.72f
}
