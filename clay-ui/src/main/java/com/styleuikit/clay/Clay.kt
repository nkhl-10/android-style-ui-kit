package com.styleuikit.clay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.annotation.ColorInt
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion
import com.styleuikit.core.PressFeel
import com.styleuikit.core.ShadowLayer
import com.styleuikit.core.SoftSurfaceDrawable
import kotlin.math.PI
import kotlin.math.sin

/**
 * Clay tokens and surfaces.
 *
 * A clay part is a soft inflated shape: its face is a little lighter up-left than down-right, it
 * has a light inner highlight along the top-left edge and a soft inner shade along the bottom-right
 * one, and it throws one wide, soft drop shadow straight down (tinted by its own colour when it is
 * coloured). A press squashes it and lowers it (a shorter shadow); it bounces back on a spring.
 *
 * The drop shadow needs room, more below than above: every clay view keeps [Depth.side],
 * [Depth.top] and [Depth.bottom] inside its bounds. `@dimen/clay_bleed_*` is minus the side room,
 * to line a face up with the text around it.
 */
object Clay {

    /** The drop shadow (offset down and blur) and the room around the face, all in dp. */
    enum class Depth(val drop: Float, val blur: Float, val side: Float, val top: Float, val bottom: Float) {
        SMALL(4f, 10f, 8f, 5f, 12f),
        MEDIUM(8f, 18f, 14f, 8f, 22f),
        LARGE(12f, 26f, 21f, 12f, 33f),
    }

    @ColorInt fun background(c: Context) = Ink.color(c, R.attr.clayColorBackground, R.color.clay_background)
    @ColorInt fun surface(c: Context) = Ink.color(c, R.attr.clayColorSurface, R.color.clay_surface)
    @ColorInt fun highlight(c: Context) = Ink.color(c, R.attr.clayColorHighlight, R.color.clay_highlight)
    @ColorInt fun shade(c: Context) = Ink.color(c, R.attr.clayColorShade, R.color.clay_shade)
    @ColorInt fun drop(c: Context) = Ink.color(c, R.attr.clayColorDrop, R.color.clay_drop)
    @ColorInt fun ink(c: Context) = Ink.color(c, R.attr.clayColorInk, R.color.clay_ink)
    @ColorInt fun muted(c: Context) = Ink.color(c, R.attr.clayColorMuted, R.color.clay_muted)
    @ColorInt fun accent(c: Context) = Ink.color(c, R.attr.clayColorAccent, R.color.clay_accent)
    @ColorInt fun track(c: Context) = Ink.color(c, R.attr.clayColorTrack, R.color.clay_track)
    @ColorInt fun danger(c: Context) = Ink.color(c, R.attr.clayColorDanger, R.color.clay_danger)

    /** The accent as text or a thin line on the surface (4.5:1). */
    @ColorInt fun accentInk(c: Context) = Ink.readableOn(accent(c), surface(c))

    fun isDark(c: Context) = !Ink.isLight(background(c))

    /** Ink for text and icons on [fill]: the theme's ink on the surface, white or dark on colours. */
    @ColorInt fun inkOn(c: Context, @ColorInt fill: Int): Int =
        if (fill == surface(c)) ink(c) else Ink.inkOn(fill)

    /**
     * A clay surface of [fill] at [depth]. [pressable] adds the pressed look (a short shadow) that
     * the view cross-fades to with [SoftSurfaceDrawable.fraction].
     */
    fun surfaceOf(
        c: Context,
        @ColorInt fill: Int,
        depth: Depth,
        radius: Float,
        pressable: Boolean = false,
    ): SoftSurfaceDrawable = SoftSurfaceDrawable().apply {
        val dark = isDark(c)
        val coloured = fill != surface(c) && fill != background(c)
        faceColor = fill
        faceGradient = if (coloured) intArrayOf(Ink.shade(fill, -0.14f), Ink.shade(fill, 0.1f))
            else intArrayOf(Ink.shade(fill, if (dark) -0.08f else -0.6f), Ink.shade(fill, if (dark) 0.06f else 0.02f))
        // A coloured part throws a shadow of its own colour; a surface one the theme's soft drop.
        val dropColor = if (coloured && !dark) Ink.withAlpha(Ink.shade(fill, 0.25f), 0.42f) else drop(c)
        val inner = innerLayers(c, fill, coloured, depth)
        rest = SoftSurfaceDrawable.Depth(outer = dropLayers(c, depth, dropColor, 1f), inner = inner)
        if (pressable) pressed = SoftSurfaceDrawable.Depth(outer = dropLayers(c, depth, dropColor, 0.4f), inner = inner)
        cornerRadius = radius
        setInsets(Ink.dp(c, depth.side), Ink.dp(c, depth.top), Ink.dp(c, depth.side), Ink.dp(c, depth.bottom))
    }

    /** Room around a [mini] part's face, in dp: a short shadow needs little. */
    const val MINI_SIDE = 4f
    const val MINI_TOP = 2f
    const val MINI_BOTTOM = 6f

    /**
     * A small clay part (a knob, a thumb, a badge, a mic button): the same face and inner light,
     * with a short drop shadow so it fits in [MINI_SIDE] / [MINI_TOP] / [MINI_BOTTOM] of room.
     */
    fun mini(c: Context, @ColorInt fill: Int, radius: Float, pressable: Boolean = false): SoftSurfaceDrawable =
        surfaceOf(c, fill, Depth.SMALL, radius, pressable).apply {
            val coloured = fill != surface(c) && fill != background(c)
            val color = if (coloured && !isDark(c)) Ink.withAlpha(Ink.shade(fill, 0.3f), 0.5f) else drop(c)
            rest = SoftSurfaceDrawable.Depth(listOf(ShadowLayer(0f, Ink.dp(c, 2f), Ink.dp(c, 4f), color)), rest.inner)
            if (pressable) pressed = SoftSurfaceDrawable.Depth(listOf(ShadowLayer(0f, Ink.dp(c, 0.8f), Ink.dp(c, 2.5f), color)), rest.inner)
            setInsets(Ink.dp(c, MINI_SIDE), Ink.dp(c, MINI_TOP), Ink.dp(c, MINI_SIDE), Ink.dp(c, MINI_BOTTOM))
        }

    private fun dropLayers(c: Context, depth: Depth, @ColorInt color: Int, lift: Float): List<ShadowLayer> =
        listOf(ShadowLayer(0f, Ink.dp(c, depth.drop * lift), Ink.dp(c, depth.blur * (0.6f + 0.4f * lift)), color))

    private fun innerLayers(c: Context, @ColorInt fill: Int, coloured: Boolean, depth: Depth): List<ShadowLayer> {
        val k = when (depth) { Depth.SMALL -> 0.7f; Depth.MEDIUM -> 1f; Depth.LARGE -> 1.3f }
        val o = Ink.dp(c, 3f * k)
        val b = Ink.dp(c, 6f * k)
        val light = if (coloured) Ink.withAlpha(0xFFFFFFFF.toInt(), 0.5f) else highlight(c)
        val dark = if (coloured) Ink.withAlpha(Ink.shade(fill, 0.4f), 0.55f) else shade(c)
        return listOf(ShadowLayer(o, o, b, light), ShadowLayer(-o, -o, b, dark))
    }

    /** Pads [view] so its content is centred on the face, on top of the padding the app gave it. */
    fun padInside(view: View, depth: Depth, content: IntArray) {
        val c = view.context
        view.setPaddingRelative(
            Ink.px(c, depth.side) + content[0], Ink.px(c, depth.top) + content[1],
            Ink.px(c, depth.side) + content[2], Ink.px(c, depth.bottom) + content[3],
        )
    }

    fun userPadding(view: View) = intArrayOf(view.paddingStart, view.paddingTop, view.paddingEnd, view.paddingBottom)

    /** The clay press: a short sink with a squash, and a springy bounce back. */
    fun press(view: View, onFraction: (Float) -> Unit) = PressFeel(view, onFraction).apply {
        sinkDp = 3f
        squash = 0.6f
        upMs = Motion.LONG + 120
        upInterpolator = Motion.Spring(bounce = 0.22f, wobbles = 2f)
    }
}

/**
 * A gentle bob up and down for a clay part, for the one or two things on a screen that should feel
 * alive. It bobs [cycles] times when the view comes on screen and again on [play] (a clay part
 * replays it when tapped), then rests: a float that never stops redraws the window every frame
 * and costs battery for nothing. It moves nothing while the view is off screen, and with system
 * animations off it never runs. It owns the view's translationY: do not use it on a view something
 * else moves (a FAB kept above a bar).
 */
class ClayFloat private constructor(
    private val view: View,
    amplitudeDp: Float,
    periodMs: Long,
    cycles: Int,
) : View.OnAttachStateChangeListener {

    private val amplitude = Ink.dp(view.context, amplitudeDp)
    private val seen = Rect()
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = periodMs
        repeatCount = (cycles - 1).coerceAtLeast(0)
        interpolator = LinearInterpolator()
        addUpdateListener {
            if (view.isShown && view.getGlobalVisibleRect(seen)) {
                view.translationY = -amplitude * sin(2.0 * PI * (it.animatedValue as Float)).toFloat()
            }
        }
    }

    /** Bobs again, from rest. */
    fun play() {
        if (!Motion.enabled() || !view.isAttachedToWindow) return
        animator.cancel()
        view.translationY = 0f
        animator.start()
    }

    override fun onViewAttachedToWindow(v: View) = play()

    override fun onViewDetachedFromWindow(v: View) {
        animator.cancel()
        view.translationY = 0f
    }

    fun detach() {
        view.removeOnAttachStateChangeListener(this)
        onViewDetachedFromWindow(view)
        view.setTag(R.id.clay_float, null)
    }

    companion object {
        fun attach(view: View, amplitudeDp: Float = 4f, periodMs: Long = 2400L, cycles: Int = 2): ClayFloat {
            (view.getTag(R.id.clay_float) as? ClayFloat)?.detach()
            val f = ClayFloat(view, amplitudeDp, periodMs, cycles)
            view.setTag(R.id.clay_float, f)
            view.addOnAttachStateChangeListener(f)
            if (view.isAttachedToWindow) f.play()
            return f
        }

        /** The float on [view], if it has one. */
        fun of(view: View): ClayFloat? = view.getTag(R.id.clay_float) as? ClayFloat
    }
}
