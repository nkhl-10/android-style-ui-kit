package com.styleuikit.neumorphic

import android.content.Context
import android.view.View
import androidx.annotation.ColorInt
import com.styleuikit.core.Ink
import com.styleuikit.core.ShadowLayer
import com.styleuikit.core.SoftSurfaceDrawable

/**
 * Neumorphic tokens and surfaces.
 *
 * The one rule: every part is the surface colour, lit from the top left. A raised part throws a
 * light shadow up-left and a dark one down-right ([raised]); an inset part has the same two inside
 * its edge, swapped ([inset]). Inner and outer are combined only where it means something (a raised
 * button that goes in when pressed, a raised panel holding inset controls), not everywhere.
 *
 * Shadows need room: every neumorphic view keeps a margin of [Depth.margin] inside its bounds, so
 * its shadow is drawn in its own space and no parent has to stop clipping. The margin is also the
 * gap between neighbours, so rows of raised parts need no extra spacing.
 */
object Neu {

    enum class Shape { RAISED, INSET, FLAT, CONVEX, COMBINED }

    /**
     * Shadow distance and blur, and [margin]: the room the shadows need around the face, in dp
     * (past it the blur is under about 6 %). The margins match the `neu_bleed_*` dimens, which line
     * a face up with the text around it: `android:layout_marginHorizontal="@dimen/neu_bleed_medium"`.
     */
    enum class Depth(val distance: Float, val blur: Float, val margin: Float) {
        SMALL(3f, 7f, 9f),
        MEDIUM(5f, 11f, 15f),
        LARGE(8f, 18f, 24f),
    }

    @ColorInt fun surface(c: Context) = Ink.color(c, R.attr.neuColorSurface, R.color.neu_surface)
    @ColorInt fun lightShadow(c: Context) = Ink.color(c, R.attr.neuColorLightShadow, R.color.neu_light_shadow)
    @ColorInt fun darkShadow(c: Context) = Ink.color(c, R.attr.neuColorDarkShadow, R.color.neu_dark_shadow)
    @ColorInt fun ink(c: Context) = Ink.color(c, R.attr.neuColorInk, R.color.neu_ink)
    @ColorInt fun muted(c: Context) = Ink.color(c, R.attr.neuColorMuted, R.color.neu_muted)
    @ColorInt fun accent(c: Context) = Ink.color(c, R.attr.neuColorAccent, R.color.neu_accent)
    @ColorInt fun danger(c: Context) = Ink.color(c, R.attr.neuColorDanger, R.color.neu_danger)

    /** The accent as text or a thin line on the surface (4.5:1). */
    @ColorInt fun accentInk(c: Context) = Ink.readableOn(accent(c), surface(c))

    fun isDark(c: Context) = !Ink.isLight(surface(c))

    fun raised(c: Context, depth: Depth, @ColorInt dark: Int = darkShadow(c)): SoftSurfaceDrawable.Depth {
        val d = Ink.dp(c, depth.distance)
        val b = Ink.dp(c, depth.blur)
        return SoftSurfaceDrawable.Depth(outer = listOf(
            ShadowLayer(-d, -d, b, lightShadow(c)),
            ShadowLayer(d, d, b, dark),
        ))
    }

    /** Inset shadows are tighter than outer ones: a well is shallower than a lift is high. */
    fun inset(c: Context, depth: Depth): SoftSurfaceDrawable.Depth {
        val d = Ink.dp(c, depth.distance * 0.85f)
        val b = Ink.dp(c, depth.blur * 0.7f)
        return SoftSurfaceDrawable.Depth(inner = listOf(
            ShadowLayer(d, d, b, darkShadow(c)),
            ShadowLayer(-d, -d, b, lightShadow(c)),
        ))
    }

    fun depthFor(c: Context, shape: Shape, depth: Depth): SoftSurfaceDrawable.Depth = when (shape) {
        Shape.RAISED, Shape.CONVEX -> raised(c, depth)
        Shape.INSET -> inset(c, depth)
        Shape.FLAT -> SoftSurfaceDrawable.Depth.FLAT
        Shape.COMBINED -> SoftSurfaceDrawable.Depth(raised(c, depth).outer, inset(c, Depth.SMALL).inner)
    }

    /** A convex face: lighter at the top left, a shade darker at the bottom right. */
    fun convex(@ColorInt base: Int, dark: Boolean): IntArray =
        intArrayOf(Ink.shade(base, if (dark) -0.06f else -0.35f), Ink.shade(base, if (dark) 0.12f else 0.05f))

    /** A raised accent face: the accent's own dark shade replaces the grey one, so it glows. */
    fun accentSurface(c: Context, depth: Depth, radius: Float): SoftSurfaceDrawable {
        val accent = accent(c)
        return SoftSurfaceDrawable().apply {
            faceColor = accent
            faceGradient = intArrayOf(Ink.shade(accent, -0.12f), Ink.shade(accent, 0.1f))
            rest = raised(c, depth, Ink.withAlpha(Ink.shade(accent, 0.3f), if (isDark(c)) 0.7f else 0.45f))
            pressed = inset(c, depth).let { d ->
                SoftSurfaceDrawable.Depth(inner = d.inner.mapIndexed { i, l ->
                    if (i == 0) l.copy(color = Ink.withAlpha(Ink.shade(accent, 0.45f), 0.8f)) else l.copy(color = Ink.withAlpha(Ink.shade(accent, -0.4f), 0.6f))
                })
            }
            cornerRadius = radius
            setInsets(Ink.dp(c, depth.margin))
        }
    }

    /** A surface-coloured part of [shape], with a pressed (inset) state when [pressable]. */
    fun surfaceOf(c: Context, shape: Shape, depth: Depth, radius: Float, pressable: Boolean): SoftSurfaceDrawable =
        SoftSurfaceDrawable().apply {
            val base = surface(c)
            faceColor = base
            if (shape == Shape.CONVEX) faceGradient = convex(base, isDark(c))
            rest = depthFor(c, shape, depth)
            if (pressable && shape != Shape.INSET) pressed = inset(c, depth)
            cornerRadius = radius
            setInsets(Ink.dp(c, depth.margin))
        }

    /** Pads [view] so its content sits inside the face, on top of the padding the app gave it. */
    fun padInside(view: View, margin: Float, content: IntArray) {
        val m = (margin + 0.5f).toInt()
        view.setPaddingRelative(m + content[0], m + content[1], m + content[2], m + content[3])
    }

    fun userPadding(view: View) = intArrayOf(view.paddingStart, view.paddingTop, view.paddingEnd, view.paddingBottom)
}
