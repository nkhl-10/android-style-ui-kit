package com.styleuikit.skeuo

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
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

/**
 * A full-width strip of leather: texture, a light top edge, a dark bottom edge and a stitched seam
 * along the [seamTop] and/or [seamBottom]. Used behind the top bar and the bottom navigation.
 */
internal class LeatherBand(c: Context, private val seamTop: Boolean, private val seamBottom: Boolean) : Drawable() {
    private val dp = c.resources.displayMetrics.density
    private val face = Skeuo.surfaceOf(c, SkeuoMaterial.LEATHER, 0f, stitched = false).apply {
        rest = SoftSurfaceDrawable.Depth.FLAT
        setInsets(0f)
    }
    private val stitch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.3f * dp
        pathEffect = DashPathEffect(floatArrayOf(5f * dp, 3.5f * dp), 0f)
        color = Ink.withAlpha(c.getColor(R.color.skeuo_stitch), 0.85f)
    }
    private val stitchShadow = Paint(stitch).apply { color = Ink.withAlpha(Color.BLACK, 0.45f) }
    private val edge = Paint().apply { strokeWidth = 1f * dp }

    /** Space kept at the bottom (the gesture bar) that the band still covers. */
    var seamInset = 0f

    override fun onBoundsChange(bounds: Rect) {
        face.bounds = bounds
    }

    override fun draw(canvas: Canvas) {
        face.draw(canvas)
        val b = bounds
        val s = 5f * dp
        if (seamTop) seam(canvas, b.top + s)
        if (seamBottom) seam(canvas, b.bottom - s - seamInset)
        edge.color = Ink.withAlpha(Color.WHITE, 0.25f)
        canvas.drawLine(b.left.toFloat(), b.top + 0.5f * dp, b.right.toFloat(), b.top + 0.5f * dp, edge)
        edge.color = Ink.withAlpha(Color.BLACK, 0.5f)
        canvas.drawLine(b.left.toFloat(), b.bottom - 0.5f * dp, b.right.toFloat(), b.bottom - 0.5f * dp, edge)
    }

    private fun seam(canvas: Canvas, y: Float) {
        canvas.drawLine(bounds.left.toFloat(), y + 0.9f * dp, bounds.right.toFloat(), y + 0.9f * dp, stitchShadow)
        canvas.drawLine(bounds.left.toFloat(), y, bounds.right.toFloat(), y, stitch)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}

/** The skeuo top bar: a stitched leather strip with round leather buttons and an embossed title. */
class SkeuoToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToolbar(context, attrs, defStyleAttr) {

    init {
        if (background == null) background = LeatherBand(context, seamTop = false, seamBottom = true)
        val p = Ink.px(context, 4f)
        setPaddingRelative(p, paddingTop, p, paddingBottom + Ink.px(context, 6f))
        Skeuo.emboss(titleView, titleColor())
        build()
    }

    override fun titleColor() = Skeuo.inkOn(context, SkeuoMaterial.LEATHER)

    override fun createIconButton(icon: android.graphics.drawable.Drawable?, description: CharSequence): View =
        SkeuoIconButton(context, null, 0, SkeuoMaterial.LEATHER, defaultSizeDp = 40f, defaultRound = true).apply {
            setImageDrawable(icon)
            contentDescription = description
        }
}

/**
 * Skeuo bottom navigation: a stitched leather bar. The current item is pressed into the leather
 * (a recessed well), its icon and label turn gold and bold, and a small green lamp lights above it.
 */
class SkeuoNavigationBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiNavBar(context, attrs, defStyleAttr) {

    private val animators = mutableMapOf<Int, ValueAnimator>()
    // Null while the base constructor runs (it may set padding before this class is ready).
    private var band: LeatherBand? = null
    private var basePaddingBottom = 0

    init {
        val b = LeatherBand(context, seamTop = true, seamBottom = false)
        background = b
        val p = Ink.px(context, 6f)
        setPadding(p, Ink.px(context, 12f), p, p)
        basePaddingBottom = paddingBottom
        band = b
        minimumHeight = Ink.px(context, 76f)
        build()
    }

    override fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        super.setPadding(left, top, right, bottom)
        band?.seamInset = (bottom - basePaddingBottom).coerceAtLeast(0).toFloat()
    }

    override fun createItemView(item: Item): View = SkeuoNavItem(context, item).apply {
        activeColor = context.getColor(R.color.skeuo_gold_ink)
        inactiveColor = context.getColor(R.color.skeuo_cream_muted)
    }

    override fun onSelectionChanged(from: Int, to: Int, animate: Boolean) {
        for (i in 0 until childCount) {
            val item = getChildAt(i) as? SkeuoNavItem ?: continue
            val target = if (i == to) 1f else 0f
            animators.remove(i)?.cancel()
            if (!animate || !Motion.enabled()) {
                item.on = target
                continue
            }
            animators[i] = ValueAnimator.ofFloat(item.on, target).apply {
                duration = Motion.SHORT + 60
                interpolator = Motion.STANDARD
                addUpdateListener { item.on = it.animatedValue as Float }
                start()
            }
        }
    }

    override fun onDetachedFromWindow() {
        animators.values.forEach { it.cancel() }
        animators.clear()
        super.onDetachedFromWindow()
    }
}

/** One destination: a well pressed into the leather under it while selected, and a lamp. */
@android.annotation.SuppressLint("ViewConstructor") // Built in code for one menu item.
internal class SkeuoNavItem(context: Context, item: UiNavBar.Item) : NavItemView(context, item) {

    private val well = SoftSurfaceDrawable().apply {
        rest = SoftSurfaceDrawable.Depth(
            outer = listOf(ShadowLayer(0f, Ink.dp(context, 1f), Ink.dp(context, 1f), Ink.withAlpha(Color.WHITE, 0.18f))),
            inner = listOf(ShadowLayer(0f, Ink.dp(context, 2.5f), Ink.dp(context, 4f), Ink.withAlpha(Color.BLACK, 0.65f))),
        )
        faceColor = Ink.shade(context.getColor(R.color.skeuo_leather), 0.25f)
        cornerRadius = Ink.dp(context, 14f)
        setInsets(Ink.dp(context, 4f), Ink.dp(context, 2f), Ink.dp(context, 4f), Ink.dp(context, 2f))
    }
    private val led = Skeuo.led(context)
    private val lamp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lampOff = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2A1A10.toInt() }
    private var glowX = -1f

    var on = 0f
        set(value) {
            field = value
            well.alpha = (value * 255).toInt()
            invalidate()
        }

    init {
        background = well
        well.alpha = 0
        setWillNotDraw(false)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = Ink.dp(context, 1f)
        val r = Ink.dp(context, 2.5f)
        canvas.drawCircle(cx, cy, r, lampOff)
        if (on > 0f) {
            if (glowX != cx) {
                glowX = cx
                glow.shader = RadialGradient(cx, cy, r * 3.5f, Ink.withAlpha(led, 0.6f), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            glow.alpha = (on * 255).toInt()
            canvas.drawCircle(cx, cy, r * 3.5f, glow)
            lamp.color = ColorUtils.blendARGB(0xFF2A1A10.toInt(), led, on)
            canvas.drawCircle(cx, cy, r, lamp)
        }
    }

    override fun refresh() {
        super.refresh()
        // The current item reads by more than colour: well, lamp and bold label.
        label.setShadowLayer(Ink.dp(context, 1f), 0f, Ink.dp(context, -0.8f), Ink.withAlpha(Color.BLACK, 0.55f))
    }
}

/**
 * Skeuo progress. Bar: a glass tube set in a dark slot, filling with glowing green liquid that has
 * a meniscus and a gloss over it. Ring: a gauge, an amber arc in a dark channel.
 */
class SkeuoProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiProgress(context, attrs, defStyleAttr) {

    private val slot = SoftSurfaceDrawable().apply {
        rest = SoftSurfaceDrawable.Depth(
            outer = listOf(ShadowLayer(0f, Ink.dp(context, 1f), Ink.dp(context, 1f), Ink.withAlpha(Color.WHITE, 0.22f))),
            inner = listOf(ShadowLayer(0f, Ink.dp(context, 2f), Ink.dp(context, 3f), Ink.withAlpha(Color.BLACK, 0.75f))),
        )
        faceColor = context.getColor(R.color.skeuo_slot)
    }
    private val liquid = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gloss = Paint(Paint.ANTI_ALIAS_FLAG)
    private val meniscus = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ink.withAlpha(Color.WHITE, 0.55f) }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val r = RectF()
    private var lastH = -1f

    /** The liquid colour (green by default). */
    var color: Int = Skeuo.led(context)
        set(value) { field = value; lastH = -1f; invalidate() }

    override fun thickness() = Ink.dp(context, if (shape == Shape.RING) 12f else 18f)
    override fun ringSize() = Ink.dp(context, 88f)
    override fun labelColor() = Skeuo.pageInk(context)

    override fun drawBar(canvas: Canvas, track: RectF, fraction: Float) {
        val h = track.height()
        slot.cornerRadius = h
        slot.setBounds(track.left.toInt(), track.top.toInt(), track.right.toInt(), track.bottom.toInt())
        slot.draw(canvas)
        val pad = Ink.dp(context, 3f)
        r.set(track.left + pad, track.top + pad, track.right - pad, track.bottom - pad)
        val ih = r.height()
        if (ih != lastH) {
            lastH = ih
            liquid.shader = LinearGradient(0f, r.top, 0f, r.bottom,
                intArrayOf(ColorUtils.blendARGB(color, Color.WHITE, 0.35f), color, Ink.shade(color, 0.35f)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
            gloss.shader = LinearGradient(0f, r.top, 0f, r.centerY(), Ink.withAlpha(Color.WHITE, 0.55f), Ink.withAlpha(Color.WHITE, 0.05f), Shader.TileMode.CLAMP)
        }
        if (fraction > 0f) {
            val w = (r.width() * fraction).coerceAtLeast(ih)
            canvas.drawRoundRect(r.left, r.top, r.left + w, r.bottom, ih, ih, liquid)
            canvas.drawRoundRect(r.left + w - ih * 0.45f, r.top + ih * 0.2f, r.left + w - ih * 0.25f, r.bottom - ih * 0.2f, ih, ih, meniscus)
        }
        // The glass over all of it.
        canvas.drawRoundRect(r.left + ih * 0.3f, r.top + ih * 0.08f, r.right - ih * 0.3f, r.top + ih * 0.42f, ih, ih, gloss)
    }

    override fun drawRing(canvas: Canvas, bounds: RectF, stroke: Float, fraction: Float) {
        bounds.inset(stroke / 2, stroke / 2)
        ring.strokeWidth = stroke
        ring.color = context.getColor(R.color.skeuo_slot)
        canvas.drawOval(bounds, ring)
        if (fraction > 0f) {
            ring.color = 0xFFFFB300.toInt()
            canvas.drawArc(bounds, -90f, 360f * fraction, false, ring)
        }
    }
}
