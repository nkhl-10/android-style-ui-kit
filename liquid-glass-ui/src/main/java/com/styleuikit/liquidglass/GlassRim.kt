package com.styleuikit.liquidglass

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt
import kotlin.math.atan2

/**
 * The rim of a piece of glass, lit from the top left. Its colours and thickness live in
 * [GlassBorder]: change them there.
 *
 * A single-colour outline reads as a drawn border. An edge with thickness catches the light on
 * the sides that face it and falls into shade on the sides that face away, so the rim changes
 * colour as it goes round: [light] at the top-left and bottom-right corners, [shade] at the
 * top-right and bottom-left corners, [mid] along the sides between them.
 *
 * The colours are laid out by angle around the centre (a sweep), with the stops at the true
 * corner angles of this shape, so a wide bar and a square tile both have the light and the
 * shade on their corners rather than somewhere along a side.
 *
 * The stroke lies just inside the outline, so none of it is cut off by the view's bounds.
 */
class GlassRim(
    @ColorInt private val light: Int,
    @ColorInt private val mid: Int,
    @ColorInt private val shade: Int,
    /** Stroke width in pixels. */
    val width: Float,
) {
    /** The rim with the colours and thickness set in [GlassBorder], for [context]'s theme. */
    constructor(context: Context) : this(GlassBorder.colors(context), GlassBorder.widthPx(context))

    private constructor(colors: GlassBorder.Colors, width: Float) :
        this(colors.lit, colors.side, colors.shade, width)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
    }
    private val path = Path()
    private val inset = RectF()
    private val insetRadii = FloatArray(8)
    private val shaderKey = RectF()
    private val radii = FloatArray(8)

    /**
     * Stroke the rim of the rounded rectangle [bounds] with corner [radii] (8 values, as Path
     * takes them). [alpha] fades the whole rim, for a disabled control.
     */
    fun draw(canvas: Canvas, bounds: RectF, radii: FloatArray, alpha: Int = 255) {
        if (bounds.width() <= width || bounds.height() <= width) return
        paint.alpha = alpha
        if (bounds != shaderKey) {
            shaderKey.set(bounds)
            paint.shader = sweep(bounds)
        }
        val half = width / 2f
        inset.set(bounds)
        inset.inset(half, half)
        for (i in insetRadii.indices) insetRadii[i] = (radii[i] - half).coerceAtLeast(0f)
        path.reset()
        path.addRoundRect(inset, insetRadii, Path.Direction.CW)
        canvas.drawPath(path, paint)
    }

    /** Same, with one radius for every corner. */
    fun draw(canvas: Canvas, bounds: RectF, radius: Float, alpha: Int = 255) {
        radii.fill(radius)
        draw(canvas, bounds, radii, alpha)
    }

    /**
     * Angles run clockwise from the right-hand side (screen y points down), so the corners sit at
     * a, 180-a, 180+a and 360-a, where a is the angle of the bottom-right corner.
     */
    private fun sweep(b: RectF): SweepGradient {
        val a = Math.toDegrees(atan2(b.height().toDouble(), b.width().toDouble())).toFloat() / 360f
        return SweepGradient(
            b.centerX(), b.centerY(),
            intArrayOf(mid, light, mid, shade, mid, light, mid, shade, mid),
            floatArrayOf(0f, a, 0.25f, 0.5f - a, 0.5f, 0.5f + a, 0.75f, 1f - a, 1f),
        )
    }

}

/**
 * [GlassRim] as a drawable, for surfaces that are drawn by a drawable rather than by a glass
 * pane: a dialog's window background, a sheet. [radii] are the corner radii in pixels (8 values,
 * as Path takes them); [stadium] rounds every corner to half the short side instead.
 */
class GlassRimDrawable(
    context: Context,
    private val radii: FloatArray = FloatArray(8),
    private val stadium: Boolean = false,
) : Drawable() {

    private val rim = GlassRim(context)
    private val box = RectF()
    private val round = FloatArray(8)

    override fun draw(canvas: Canvas) {
        box.set(bounds)
        if (stadium) round.fill(minOf(box.width(), box.height()) / 2f) else radii.copyInto(round)
        rim.draw(canvas, box, round)
    }

    override fun onBoundsChange(bounds: Rect) = invalidateSelf()

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Drawable", ReplaceWith("PixelFormat.TRANSLUCENT"))
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
