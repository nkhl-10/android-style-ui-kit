package com.styleuikit.clay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.ColorUtils
import com.styleuikit.core.Ink
import com.styleuikit.core.Motion
import com.styleuikit.core.NavItemView
import com.styleuikit.core.ShadowLayer
import com.styleuikit.core.SoftSurfaceDrawable
import com.styleuikit.core.UiNavBar
import com.styleuikit.core.UiProgress
import com.styleuikit.core.UiToolbar

/** The clay top bar: on the page colour, with small clay tiles for its icon buttons. */
class ClayToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToolbar(context, attrs, defStyleAttr) {

    init {
        if (background == null) setBackgroundColor(Clay.background(context))
        val p = Ink.px(context, 6f)
        setPaddingRelative(p, 0, p, 0)
        build()
    }

    override fun titleColor() = Clay.ink(context)

    override fun createIconButton(icon: Drawable?, description: CharSequence): View =
        ClayIconButton(context, null, 0, defaultSizeDp = 44f).apply {
            setImageDrawable(icon)
            ink = Clay.ink(context)
            contentDescription = description
        }
}

/**
 * Clay bottom navigation: a floating puffy bar. The current item sits on a small raised clay pill
 * in a pale accent, icon and label in the accent, and its icon bounces when it is picked.
 */
class ClayBottomNavigation @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiNavBar(context, attrs, defStyleAttr) {

    private val depth = Clay.Depth.MEDIUM
    private val animators = mutableMapOf<Int, ValueAnimator>()
    // Null while the base constructor runs (it may set padding before this class is ready).
    private var surface: SoftSurfaceDrawable? = null
    private var basePaddingBottom = 0

    init {
        val bar = Clay.surfaceOf(context, Clay.surface(context), depth, Ink.dp(context, 30f))
        background = bar
        val p = Ink.px(context, 6f)
        Clay.padInside(this, depth, intArrayOf(p, p, p, p))
        basePaddingBottom = paddingBottom
        surface = bar
        minimumHeight = Ink.px(context, depth.top + depth.bottom + 72f)
        build()
    }

    /** Padding added below (the gesture bar, edge to edge) keeps the bar's face above it. */
    override fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        super.setPadding(left, top, right, bottom)
        val bar = surface ?: return
        bar.setInsets(Ink.dp(context, depth.side), Ink.dp(context, depth.top), Ink.dp(context, depth.side),
            Ink.dp(context, depth.bottom) + (bottom - basePaddingBottom).coerceAtLeast(0))
    }

    override fun createItemView(item: Item): View {
        val pale = ColorUtils.blendARGB(Clay.surface(context), Clay.accent(context), if (Clay.isDark(context)) 0.3f else 0.12f)
        val pill = Clay.mini(context, pale, Ink.dp(context, 20f)).apply { alpha = 0 }
        return NavItemView(context, item).apply {
            activeColor = Clay.accentInk(context)
            inactiveColor = Clay.muted(context)
            background = pill
        }
    }

    override fun onSelectionChanged(from: Int, to: Int, animate: Boolean) {
        for (i in 0 until childCount) {
            val item = getChildAt(i) as? NavItemView ?: continue
            val pill = item.background ?: continue
            val target = if (i == to) 255 else 0
            animators.remove(i)?.cancel()
            if (!animate || !Motion.enabled()) {
                pill.alpha = target
                continue
            }
            animators[i] = ValueAnimator.ofInt(pill.alpha, target).apply {
                duration = Motion.MEDIUM
                interpolator = Motion.STANDARD
                addUpdateListener { pill.alpha = it.animatedValue as Int }
                start()
            }
            if (i == to) {
                item.icon.scaleX = 0.7f
                item.icon.scaleY = 0.7f
                item.icon.animate().scaleX(1f).scaleY(1f).setDuration(Motion.LONG)
                    .setInterpolator(Motion.Spring(bounce = 0.3f, wobbles = 2f)).start()
            }
        }
    }

    override fun onDetachedFromWindow() {
        animators.values.forEach { it.cancel() }
        animators.clear()
        super.onDetachedFromWindow()
    }
}

/** Clay progress: a soft groove filled with inflated accent clay (bar), or a thick soft ring. */
class ClayProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiProgress(context, attrs, defStyleAttr) {

    private val groove = SoftSurfaceDrawable().apply {
        rest = SoftSurfaceDrawable.Depth(inner = listOf(
            ShadowLayer(Ink.dp(context, 1.5f), Ink.dp(context, 2f), Ink.dp(context, 3f), Clay.shade(context)),
        ))
        faceColor = Clay.track(context)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ink.withAlpha(0xFFFFFFFF.toInt(), 0.35f) }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    /** The fill colour (the accent by default). */
    var color: Int = Clay.accent(context)
        set(value) { field = value; invalidate() }

    override fun thickness() = Ink.dp(context, if (shape == Shape.RING) 12f else 14f)
    override fun ringSize() = Ink.dp(context, 88f)
    override fun labelColor() = Clay.ink(context)

    override fun drawBar(canvas: Canvas, track: RectF, fraction: Float) {
        groove.cornerRadius = track.height()
        groove.setBounds(track.left.toInt(), track.top.toInt(), track.right.toInt(), track.bottom.toInt())
        groove.draw(canvas)
        if (fraction <= 0f) return
        val h = track.height()
        val w = (track.width() * fraction).coerceAtLeast(h)
        fill.color = color
        canvas.drawRoundRect(track.left, track.top, track.left + w, track.bottom, h, h, fill)
        canvas.drawRoundRect(track.left + h / 3, track.top + h * 0.18f, track.left + w - h / 3, track.top + h * 0.42f, h, h, shine)
    }

    override fun drawRing(canvas: Canvas, bounds: RectF, stroke: Float, fraction: Float) {
        bounds.inset(stroke / 2, stroke / 2)
        ring.strokeWidth = stroke
        ring.color = Clay.track(context)
        canvas.drawOval(bounds, ring)
        if (fraction > 0f) {
            ring.color = color
            canvas.drawArc(bounds, -90f, 360f * fraction, false, ring)
        }
    }
}
