package com.styleuikit.liquidglass.kit

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.widget.ImageView
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.DrawableCompat
import com.styleuikit.liquidglass.GlassRimDrawable
import com.styleuikit.liquidglass.GlassTokens
import com.styleuikit.liquidglass.R
import com.styleuikit.core.Ink

/**
 * What every kit component shares: token colours, the field and surface shapes, state lists and
 * contrast rules.
 *
 * Kept in one place so that a checkbox, a chip and a button agree on what "accent", "disabled" and
 * "pressed" look like. Every colour is read from the host theme per call, so the same component is
 * correct in light and dark without holding a value of its own.
 */
internal object Kit {

    private const val CONTROL_MIN_ALPHA = 0x8C

    const val DISABLED = 0.38f
    const val INK_DARK = 0xFF0B0B0C.toInt()

    /** A dark glass panel over a dark backdrop, as composited: what text on dark glass must beat. */
    private const val DARK_GLASS = 0xFF1A2232.toInt()

    // Units and contrast rules are shared with every other style SDK in this repo (ui-core).
    fun dp(context: Context, value: Float): Float = Ink.dp(context, value)

    fun px(context: Context, value: Float): Int = Ink.px(context, value)

    @ColorInt
    private fun token(context: Context, @AttrRes attr: Int, @ColorRes fallback: Int): Int =
        GlassTokens.color(context, attr, ContextCompat.getColor(context, fallback))

    @ColorInt fun onGlass(c: Context) = token(c, R.attr.lgColorOnGlass, R.color.lg_on_glass)
    @ColorInt fun muted(c: Context) = token(c, R.attr.lgColorOnGlassMuted, R.color.lg_on_glass_muted)
    @ColorInt fun stroke(c: Context) = token(c, R.attr.lgColorGlassStroke, R.color.lg_glass_stroke)
    @ColorInt fun surface(c: Context) = token(c, R.attr.lgColorGlassSurface, R.color.lg_glass_surface)

    /**
     * The fill of a control drawn without a blur behind it (chip, glass button, field). A blurred
     * pane can be very clear because the blur has already smoothed what is behind it; a control
     * over the raw page cannot, so it keeps at least 65 % of the surface colour.
     */
    @ColorInt fun controlSurface(c: Context): Int {
        val s = surface(c)
        return ColorUtils.setAlphaComponent(s, maxOf(android.graphics.Color.alpha(s), CONTROL_MIN_ALPHA))
    }
    @ColorInt fun accent(c: Context) = token(c, R.attr.lgColorAccent, R.color.lg_accent)
    @ColorInt fun danger(c: Context) = token(c, R.attr.lgColorError, R.color.lg_error)
    @ColorInt fun success(c: Context) = token(c, R.attr.lgColorSuccess, R.color.lg_success)
    @ColorInt fun warning(c: Context) = token(c, R.attr.lgColorWarning, R.color.lg_warning)

    /** Near-opaque surface for windows the blur engine cannot reach: dialogs, popups, sheets. */
    @ColorInt fun solid(c: Context) = token(c, R.attr.lgColorScrimOpaque, R.color.lg_scrim_opaque)

    /** True when the theme's ink is light, i.e. the glass is dark. */
    fun isDark(c: Context): Boolean = ColorUtils.calculateLuminance(onGlass(c)) > 0.5

    @ColorInt
    fun scaleAlpha(@ColorInt color: Int, fraction: Float): Int = Ink.scaleAlpha(color, fraction)

    /** Ink for text or icons laid on [background]: white, unless the colour is too light for it. */
    @ColorInt
    fun inkOn(@ColorInt background: Int): Int = Ink.inkOn(background)

    /**
     * [color] moved toward white (on a dark [background]) or black (on a light one) until it reaches
     * 4.5:1, so a brand colour stays recognisable but is never too faint to read as text.
     */
    @ColorInt
    fun readableOn(@ColorInt color: Int, @ColorInt background: Int): Int = Ink.readableOn(color, background)

    /** The accent as text or a line on glass. */
    @ColorInt
    fun accentInk(c: Context): Int = readableOn(accent(c), if (isDark(c)) DARK_GLASS else Color.WHITE)

    fun strokeWidth(c: Context): Int =
        GlassTokens.dimen(c, R.attr.lgGlassStrokeWidth, dp(c, 1f)).toInt().coerceAtLeast(1)

    fun radius(c: Context): Float =
        GlassTokens.dimen(c, R.attr.lgCornerRadius, c.resources.getDimension(R.dimen.lg_corner_radius))

    fun radiusSmall(c: Context): Float = c.resources.getDimension(R.dimen.lg_corner_radius_sm)

    fun rounded(
        @ColorInt fill: Int,
        radius: Float,
        @ColorInt strokeColor: Int = Color.TRANSPARENT,
        strokeWidth: Int = 0,
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(fill)
        if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
    }

    fun oval(@ColorInt fill: Int, @ColorInt strokeColor: Int = Color.TRANSPARENT, strokeWidth: Int = 0) =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fill)
            if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
        }

    /** Pressed-state ink in the glass's own text colour. A null [mask] makes it borderless. */
    fun ripple(c: Context, mask: Drawable? = null, content: Drawable? = null): RippleDrawable =
        RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(onGlass(c), 0x29)),
            content,
            mask,
        )

    /**
     * An input field: frosted fill and a hairline rim, the rim turning accent and thicker while the
     * field is focused (or, for a dropdown, open) and the error colour while it is flagged.
     */
    fun field(c: Context, flagged: Boolean): Drawable {
        val r = radiusSmall(c) + dp(c, 2f)
        val fill = controlSurface(c)
        // At rest the lit rim; flagged, the error colour; focused, the accent (below).
        val rest = if (flagged) {
            rounded(fill, r, danger(c), px(c, 2f))
        } else {
            LayerDrawable(arrayOf(rounded(fill, r), GlassRimDrawable(c, FloatArray(8) { r })))
        }
        val active = rounded(fill, r, if (flagged) danger(c) else accent(c), px(c, 2f))
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), active)
            addState(intArrayOf(android.R.attr.state_activated), active)
            addState(intArrayOf(), rest)
        }
    }

    /** Checked or selected shows [on], otherwise [off]; disabled fades either to 38 %. */
    fun checkedStates(@ColorInt on: Int, @ColorInt off: Int) = ColorStateList(
        arrayOf(
            intArrayOf(-android.R.attr.state_enabled),
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(),
        ),
        intArrayOf(scaleAlpha(off, DISABLED), on, off),
    )

    fun enabledStates(@ColorInt color: Int) = ColorStateList(
        arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
        intArrayOf(scaleAlpha(color, DISABLED), color),
    )

    fun icon(c: Context, @DrawableRes res: Int, @ColorInt tint: Int): Drawable? =
        AppCompatResources.getDrawable(c, res)?.mutate()?.also { DrawableCompat.setTint(it, tint) }

    /** A 48dp icon-only button with a borderless ripple. */
    fun iconButton(c: Context, @DrawableRes res: Int, description: CharSequence?, @ColorInt tint: Int) =
        AppCompatImageButton(c).apply {
            setImageDrawable(icon(c, res, tint))
            scaleType = ImageView.ScaleType.CENTER
            background = ripple(c)
            contentDescription = description
            minimumWidth = px(c, 48f)
            minimumHeight = px(c, 48f)
        }
}
