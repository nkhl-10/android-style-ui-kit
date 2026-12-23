package com.styleuikit.core

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import android.util.AttributeSet
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.ColorInt
import androidx.core.view.ViewCompat
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * A determinate progress indicator, as a bar or a ring. The value animates when it changes (not
 * when it is first set), and TalkBack reads it as a percentage. Styles draw the track and fill.
 */
abstract class UiProgress @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    enum class Shape { LINEAR, RING }

    var shape = Shape.LINEAR
        set(value) { field = value; requestLayout(); invalidate() }

    var max = 100f
        set(value) { field = value.coerceAtLeast(0.0001f); invalidate() }

    /** Ring only: the percentage in the middle. */
    var showLabel = true
        set(value) { field = value; invalidate() }

    var progress = 0f
        private set

    /** The drawn fraction (0..1), trailing [progress] while it animates. */
    protected var shown = 0f
        private set

    private var animator: ValueAnimator? = null
    protected val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    /** Bar: the thickness of the track. Ring: the stroke. In px. */
    protected abstract fun thickness(): Float

    /** Ring size in px when the layout does not fix it. */
    protected open fun ringSize(): Float = Ink.dp(context, 72f)

    protected abstract fun drawBar(canvas: Canvas, track: RectF, fraction: Float)
    protected abstract fun drawRing(canvas: Canvas, bounds: RectF, stroke: Float, fraction: Float)
    @ColorInt protected abstract fun labelColor(): Int

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.UiProgress, defStyleAttr, 0)
        max = a.getFloat(R.styleable.UiProgress_uiProgressMax, 100f)
        shape = if (a.getInt(R.styleable.UiProgress_uiShape, 0) == 1) Shape.RING else Shape.LINEAR
        showLabel = a.getBoolean(R.styleable.UiProgress_uiShowLabel, true)
        setProgress(a.getFloat(R.styleable.UiProgress_uiProgress, 0f), animate = false)
        a.recycle()
    }

    fun setProgress(value: Float, animate: Boolean = isLaidOut) {
        progress = value.coerceIn(0f, max)
        val target = progress / max
        animator?.cancel()
        if (!animate || !Motion.enabled()) {
            shown = target
            invalidate()
        } else {
            animator = ValueAnimator.ofFloat(shown, target).apply {
                duration = Motion.LONG
                interpolator = Motion.STANDARD
                addUpdateListener { shown = it.animatedValue as Float; invalidate() }
                start()
            }
        }
        // Lets TalkBack announce the new value when it has focus on this view.
        ViewCompat.setStateDescription(this, "${(target * 100).roundToInt()}%")
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        shown = progress / max
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (shape == Shape.RING) {
            val s = ceil(ringSize()).toInt()
            setMeasuredDimension(resolveSize(s + paddingLeft + paddingRight, widthMeasureSpec),
                resolveSize(s + paddingTop + paddingBottom, heightMeasureSpec))
        } else {
            val h = ceil(thickness()).toInt() + paddingTop + paddingBottom
            setMeasuredDimension(resolveSize(Ink.px(context, 160f), widthMeasureSpec), resolveSize(h, heightMeasureSpec))
        }
    }

    private val area = RectF()

    override fun onDraw(canvas: Canvas) {
        area.set(paddingLeft.toFloat(), paddingTop.toFloat(), (width - paddingRight).toFloat(), (height - paddingBottom).toFloat())
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        if (shape == Shape.LINEAR) {
            val t = thickness()
            val cy = area.centerY()
            area.set(area.left, cy - t / 2f, area.right, cy + t / 2f)
            if (rtl) {
                canvas.save()
                canvas.scale(-1f, 1f, width / 2f, height / 2f)
            }
            drawBar(canvas, area, shown)
            if (rtl) canvas.restore()
        } else {
            val s = minOf(area.width(), area.height())
            val stroke = thickness()
            val cx = area.centerX()
            val cy = area.centerY()
            area.set(cx - s / 2f, cy - s / 2f, cx + s / 2f, cy + s / 2f)
            drawRing(canvas, area, stroke, shown)
            if (showLabel) {
                labelPaint.color = labelColor()
                labelPaint.textSize = s * 0.24f
                val y = cy - (labelPaint.descent() + labelPaint.ascent()) / 2f
                canvas.drawText("${(shown * 100).roundToInt()}%", cx, y, labelPaint)
            }
        }
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.ProgressBar"

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_PERCENT, 0f, 100f, progress / max * 100f,
        )
    }
}
