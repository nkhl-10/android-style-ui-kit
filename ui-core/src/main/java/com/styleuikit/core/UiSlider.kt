package com.styleuikit.core

import android.content.Context
import android.graphics.Canvas
import android.os.Bundle
import android.os.Parcelable
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A horizontal slider. The behaviour lives here once (drag, tap to jump, steps, keyboard, TalkBack);
 * each style only draws the track and the thumb.
 *
 * A drag starts only after the finger has moved sideways past the touch slop, so a vertical swipe
 * that starts on the slider still scrolls the page. A plain tap jumps the thumb to the tap.
 */
abstract class UiSlider @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    /** Half the thumb's width: the track starts and ends this far in, so the thumb never clips. */
    protected abstract fun thumbHalfWidth(): Float

    /** Height the style needs, in px (the view is never under 48dp). */
    protected abstract fun contentHeight(): Float

    /**
     * Draws the slider. [start]..[end] is the thumb centre's travel along [centerY]; [fraction] is
     * the value as 0..1; [press] is how held the thumb is (0..1).
     */
    protected abstract fun drawSlider(canvas: Canvas, start: Float, end: Float, centerY: Float, fraction: Float, press: Float)

    var valueFrom = 0f
        set(v) { field = v; value = value }
    var valueTo = 100f
        set(v) { field = v; value = value }
    var stepSize = 0f

    var value = 0f
        set(v) {
            val clamped = snap(v.coerceIn(minOf(valueFrom, valueTo), maxOf(valueFrom, valueTo)))
            if (clamped == field) return
            field = clamped
            invalidate()
        }

    var onValueChange: ((UiSlider, Float, Boolean) -> Unit)? = null

    protected val press = PressFeel(this).apply { sinkDp = 0f }
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private val minTouch = Ink.px(context, 48f)

    init {
        isFocusable = true
        isClickable = true
        val a = context.obtainStyledAttributes(attrs, R.styleable.UiSlider, defStyleAttr, 0)
        valueFrom = a.getFloat(R.styleable.UiSlider_uiValueFrom, 0f)
        valueTo = a.getFloat(R.styleable.UiSlider_uiValueTo, 100f)
        stepSize = a.getFloat(R.styleable.UiSlider_uiStepSize, 0f)
        value = a.getFloat(R.styleable.UiSlider_uiValue, valueFrom)
        isEnabled = a.getBoolean(R.styleable.UiSlider_android_enabled, true)
        a.recycle()
    }

    protected val fraction: Float
        get() = if (valueTo == valueFrom) 0f else (value - valueFrom) / (valueTo - valueFrom)

    private fun snap(v: Float): Float {
        if (stepSize <= 0f) return v
        val steps = ((v - valueFrom) / stepSize).roundToInt()
        return valueFrom + steps * stepSize
    }

    private fun setFromUser(v: Float) {
        val before = value
        value = v
        if (value != before) {
            if (stepSize > 0f) Feedback.tick(this)
            onValueChange?.invoke(this, value, true)
        }
    }

    private fun valueAt(x: Float): Float {
        val start = paddingLeft + thumbHalfWidth()
        val end = width - paddingRight - thumbHalfWidth()
        var f = ((x - start) / max(1f, end - start)).coerceIn(0f, 1f)
        if (layoutDirection == LAYOUT_DIRECTION_RTL) f = 1f - f
        return valueFrom + f * (valueTo - valueFrom)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                dragging = false
                isPressed = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && abs(event.x - downX) > touchSlop && abs(event.x - downX) > abs(event.y - downY)) {
                    dragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                if (dragging) setFromUser(valueAt(event.x))
            }
            MotionEvent.ACTION_UP -> {
                if (!dragging) {
                    setFromUser(valueAt(event.x))
                    performClick()
                }
                dragging = false
                isPressed = false
            }
            MotionEvent.ACTION_CANCEL -> {
                dragging = false
                isPressed = false
            }
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed)
    }

    private fun keyStep(): Float = if (stepSize > 0f) stepSize else (valueTo - valueFrom) / 20f

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (isEnabled) {
            val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> { setFromUser(value + if (rtl) keyStep() else -keyStep()); return true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { setFromUser(value + if (rtl) -keyStep() else keyStep()); return true }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val wantH = max(minTouch, ceil(paddingTop + contentHeight() + paddingBottom).toInt())
        val wantW = Ink.px(context, 200f)
        setMeasuredDimension(resolveSize(wantW, widthMeasureSpec), resolveSize(wantH, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val start = paddingLeft + thumbHalfWidth()
        val end = width - paddingRight - thumbHalfWidth()
        val cy = paddingTop + (height - paddingTop - paddingBottom) / 2f
        val f = if (layoutDirection == LAYOUT_DIRECTION_RTL) 1f - fraction else fraction
        val alpha = if (isEnabled) 1f else Ink.DISABLED
        val save = if (alpha < 1f) canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), (alpha * 255).toInt()) else -1
        drawSlider(canvas, start, end, cy, f, press.fraction)
        if (save >= 0) canvas.restoreToCount(save)
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.SeekBar"

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT, valueFrom, valueTo, value,
        )
        if (isEnabled) {
            if (value > valueFrom) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
            if (value < valueTo) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS)
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (isEnabled) when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> { setFromUser(value + keyStep()); return true }
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> { setFromUser(value - keyStep()); return true }
            android.R.id.accessibilityActionSetProgress -> {
                val v = arguments?.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE) ?: return false
                setFromUser(v)
                return true
            }
        }
        return super.performAccessibilityAction(action, arguments)
    }

    override fun onSaveInstanceState(): Parcelable = Bundle().apply {
        putParcelable("super", super.onSaveInstanceState())
        putFloat("value", value)
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is Bundle) return super.onRestoreInstanceState(state)
        @Suppress("DEPRECATION")
        super.onRestoreInstanceState(state.getParcelable("super"))
        value = state.getFloat("value", value)
    }
}
