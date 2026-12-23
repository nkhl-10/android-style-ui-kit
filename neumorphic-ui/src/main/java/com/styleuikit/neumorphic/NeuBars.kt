package com.styleuikit.neumorphic

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion
import com.styleuikit.core.NavItemView
import com.styleuikit.core.SoftSurfaceDrawable
import com.styleuikit.core.UiNavBar
import com.styleuikit.core.UiProgress
import com.styleuikit.core.UiToolbar

/**
 * The neumorphic top bar: level with the page (no bar shape at all), with raised round icon
 * buttons. The title carries the hierarchy.
 */
class NeumorphicToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToolbar(context, attrs, defStyleAttr) {

    init {
        if (background == null) setBackgroundColor(Neu.surface(context))
        val p = Ink.px(context, 8f)
        setPaddingRelative(p, 0, p, 0)
        build()
    }

    override fun titleColor() = Neu.ink(context)

    override fun createIconButton(icon: Drawable?, description: CharSequence): View =
        NeumorphicIconButton(context, null, 0, defaultSizeDp = 44f).apply {
            setImageDrawable(icon)
            contentDescription = description
        }
}

/**
 * Neumorphic bottom navigation: a raised floating bar. The current item is pressed into it, icon
 * and label in the accent; moving the selection lifts the old item and presses in the new one.
 */
class NeumorphicBottomNavigation @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiNavBar(context, attrs, defStyleAttr) {

    private val depth = Neu.Depth.MEDIUM
    private val animators = mutableMapOf<Int, ValueAnimator>()
    // Null while the base constructor runs (it may set padding before this class is ready).
    private var surface: SoftSurfaceDrawable? = null
    private var basePaddingBottom = 0

    init {
        val m = Ink.dp(context, depth.margin)
        val bar = Neu.surfaceOf(context, Neu.Shape.RAISED, depth, Ink.dp(context, 28f), pressable = false)
        background = bar
        Neu.padInside(this, m, intArrayOf(Ink.px(context, 6f), Ink.px(context, 6f), Ink.px(context, 6f), Ink.px(context, 6f)))
        basePaddingBottom = paddingBottom
        surface = bar
        minimumHeight = (m * 2 + Ink.dp(context, 68f)).toInt()
        build()
    }

    /** Padding added below (the gesture bar, edge to edge) keeps the bar's face above it. */
    override fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        super.setPadding(left, top, right, bottom)
        val bar = surface ?: return
        val m = Ink.dp(context, depth.margin)
        bar.setInsets(m, m, m, m + (bottom - basePaddingBottom).coerceAtLeast(0))
    }

    override fun createItemView(item: Item): View {
        val well = SoftSurfaceDrawable().apply {
            rest = SoftSurfaceDrawable.Depth.FLAT
            pressed = Neu.inset(context, Neu.Depth.SMALL)
            faceColor = Neu.surface(context)
            cornerRadius = Ink.dp(context, 20f)
            setInsets(Ink.dp(context, 4f))
        }
        return NavItemView(context, item).apply {
            activeColor = Neu.accentInk(context)
            inactiveColor = Neu.muted(context)
            background = well
        }
    }

    override fun onDetachedFromWindow() {
        animators.values.forEach { it.cancel() }
        animators.clear()
        super.onDetachedFromWindow()
    }

    override fun onSelectionChanged(from: Int, to: Int, animate: Boolean) {
        for (i in 0 until childCount) {
            val well = getChildAt(i).background as? SoftSurfaceDrawable ?: continue
            val target = if (i == to) 1f else 0f
            animators.remove(i)?.cancel()
            if (!animate || !Motion.enabled()) {
                well.fraction = target
            } else if (well.fraction != target) {
                animators[i] = ValueAnimator.ofFloat(well.fraction, target).apply {
                    duration = Motion.MEDIUM
                    interpolator = Motion.STANDARD
                    addUpdateListener { well.fraction = it.animatedValue as Float }
                    start()
                }
            }
        }
    }
}

/** Neumorphic progress: an inset groove (bar) or inset ring, filled with an accent that stands up a little. */
class NeumorphicProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiProgress(context, attrs, defStyleAttr) {

    private val groove = SoftSurfaceDrawable().apply {
        rest = Neu.inset(context, Neu.Depth.SMALL)
        faceColor = Neu.surface(context)
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val ringWell = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    override fun thickness() = Ink.dp(context, if (shape == Shape.RING) 12f else 14f)
    override fun ringSize() = Ink.dp(context, 88f)
    override fun labelColor() = Neu.ink(context)

    override fun drawBar(canvas: Canvas, track: RectF, fraction: Float) {
        groove.cornerRadius = track.height()
        groove.setBounds(track.left.toInt(), track.top.toInt(), track.right.toInt(), track.bottom.toInt())
        groove.draw(canvas)
        if (fraction > 0f) {
            val inset = Ink.dp(context, 3f)
            val h = track.height() - inset * 2
            val w = ((track.width() - inset * 2) * fraction).coerceAtLeast(h)
            paint.style = Paint.Style.FILL
            paint.color = Neu.accent(context)
            canvas.drawRoundRect(track.left + inset, track.top + inset, track.left + inset + w, track.bottom - inset, h, h, paint)
        }
    }

    override fun drawRing(canvas: Canvas, bounds: RectF, stroke: Float, fraction: Float) {
        // The well: the surface with a soft dark rim inside and a light one outside, as a ring.
        bounds.inset(stroke / 2 + Ink.dp(context, 2f), stroke / 2 + Ink.dp(context, 2f))
        ringWell.strokeWidth = stroke + Ink.dp(context, 4f)
        ringWell.color = Ink.shade(Neu.surface(context), if (Neu.isDark(context)) 0.18f else 0.07f)
        canvas.drawOval(bounds, ringWell)
        if (fraction > 0f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = Neu.accent(context)
            canvas.drawArc(bounds, -90f, 360f * fraction, false, paint)
        }
    }
}
