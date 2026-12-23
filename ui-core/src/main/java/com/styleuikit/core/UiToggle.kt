package com.styleuikit.core

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.os.Parcelable
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.Interpolator
import android.widget.Checkable
import androidx.annotation.ColorInt
import kotlin.math.ceil
import kotlin.math.max

/**
 * A two-state control: switch, checkbox or radio button. The behaviour lives here once; each style
 * only draws the control at a given [fraction] (0 off, 1 on) and a press amount.
 *
 * A label (`android:text`) is drawn to the right of the control and is part of the touch target,
 * the way a platform CheckBox works, so a row of options needs no extra TextView and TalkBack reads
 * the label with the state. The whole view is at least 48dp tall.
 */
abstract class UiToggle @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr), Checkable {

    enum class Role(val className: String) {
        SWITCH("android.widget.Switch"),
        CHECKBOX("android.widget.CheckBox"),
        RADIO("android.widget.RadioButton"),
    }

    protected abstract val role: Role

    /** Size of the drawn control (not the label), in px. */
    protected abstract fun controlWidth(): Float
    protected abstract fun controlHeight(): Float

    /** Draws the control inside [left], [top] .. +[controlWidth], +[controlHeight]. */
    protected abstract fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float)

    /** Label colour; styles read their own ink token. */
    @ColorInt protected abstract fun labelColor(): Int

    /** The curve the thumb or tick moves on; clay overrides it with a bounce. */
    protected open fun toggleInterpolator(): Interpolator = Motion.STANDARD
    protected open fun toggleDuration(): Long = Motion.MEDIUM

    private var checked = false
    var onCheckedChange: ((UiToggle, Boolean) -> Unit)? = null

    var text: CharSequence? = null
        set(value) { field = value; requestLayout(); invalidate() }

    /** 0 off .. 1 on, animated. */
    protected var fraction = 0f
        private set

    protected val press = PressFeel(this).apply { sinkDp = 0f }
    private var animator: ValueAnimator? = null

    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = Ink.sp(context, 16f) }
    private val gap = Ink.dp(context, 12f)
    private val minTouch = Ink.px(context, 48f)

    init {
        isClickable = true
        isFocusable = true
        val a = context.obtainStyledAttributes(attrs, R.styleable.UiToggle, defStyleAttr, 0)
        checked = a.getBoolean(R.styleable.UiToggle_android_checked, false)
        text = a.getText(R.styleable.UiToggle_android_text)
        isEnabled = a.getBoolean(R.styleable.UiToggle_android_enabled, true)
        a.recycle()
        fraction = if (checked) 1f else 0f
    }

    override fun isChecked() = checked

    override fun setChecked(checked: Boolean) = setChecked(checked, animate = isLaidOut)

    fun setChecked(checked: Boolean, animate: Boolean) {
        if (checked == this.checked) return
        this.checked = checked
        refreshDrawableState()
        animateTo(if (checked) 1f else 0f, animate)
        onCheckedChange?.invoke(this, checked)
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED)
    }

    override fun toggle() {
        // A radio button is only ever turned on by a tap; its group turns it off.
        if (role == Role.RADIO && checked) return
        isChecked = !checked
    }

    override fun performClick(): Boolean {
        val before = checked
        toggle()
        if (checked != before) Feedback.toggle(this, checked)
        return super.performClick()
    }

    private fun animateTo(target: Float, animate: Boolean) {
        animator?.cancel()
        if (!animate || !Motion.enabled()) {
            fraction = target
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(fraction, target).apply {
            duration = toggleDuration()
            interpolator = toggleInterpolator()
            addUpdateListener { fraction = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press.setPressed(pressed && isEnabled)
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        fraction = if (checked) 1f else 0f
        press.reset()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val label = text
        val labelWidth = if (label.isNullOrEmpty()) 0f else gap + labelPaint.measureText(label, 0, label.length)
        val wantW = ceil(paddingLeft + controlWidth() + labelWidth + paddingRight).toInt()
        val wantH = max(minTouch, ceil(paddingTop + controlHeight() + paddingBottom).toInt())
        setMeasuredDimension(
            resolveSize(max(wantW, if (label.isNullOrEmpty()) minTouch else 0), widthMeasureSpec),
            resolveSize(wantH, heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        val enabledAlpha = if (isEnabled) 1f else Ink.DISABLED
        val controlTop = (height - controlHeight()) / 2f
        val save = if (enabledAlpha < 1f) canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), (enabledAlpha * 255).toInt()) else -1
        val hasLabel = !text.isNullOrEmpty()
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val controlLeft = when {
            !hasLabel -> (width - controlWidth()) / 2f
            rtl -> width - paddingRight - controlWidth()
            else -> paddingLeft.toFloat()
        }
        drawControl(canvas, controlLeft, controlTop, fraction, press.fraction)
        text?.let { label ->
            labelPaint.color = labelColor()
            val avail = width - paddingLeft - paddingRight - controlWidth() - gap
            val shown = TextUtils.ellipsize(label, labelPaint, avail, TextUtils.TruncateAt.END)
            val textW = labelPaint.measureText(shown, 0, shown.length)
            val x = if (rtl) controlLeft - gap - textW else controlLeft + controlWidth() + gap
            val y = height / 2f - (labelPaint.descent() + labelPaint.ascent()) / 2f
            canvas.drawText(shown, 0, shown.length, x, y, labelPaint)
        }
        if (save >= 0) canvas.restoreToCount(save)
    }

    override fun onCreateDrawableState(extraSpace: Int): IntArray {
        val state = super.onCreateDrawableState(extraSpace + 1)
        if (checked) mergeDrawableStates(state, intArrayOf(android.R.attr.state_checked))
        return state
    }

    override fun getAccessibilityClassName(): CharSequence = role.className

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = checked
        text?.let { if (contentDescription == null) info.text = it }
    }

    override fun onInitializeAccessibilityEvent(event: AccessibilityEvent) {
        super.onInitializeAccessibilityEvent(event)
        event.isChecked = checked
    }

    override fun onSaveInstanceState(): Parcelable = Bundle().apply {
        putParcelable(KEY_SUPER, super.onSaveInstanceState())
        putBoolean(KEY_CHECKED, checked)
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is Bundle) return super.onRestoreInstanceState(state)
        @Suppress("DEPRECATION")
        super.onRestoreInstanceState(state.getParcelable(KEY_SUPER))
        setChecked(state.getBoolean(KEY_CHECKED), animate = false)
    }

    private companion object {
        const val KEY_SUPER = "super"
        const val KEY_CHECKED = "checked"
    }
}

/**
 * Makes [items] one choice: turning one on turns the others off. Takes over each item's
 * [UiToggle.onCheckedChange]; listen with [onSelect] instead.
 */
class UiRadioGroup(private val items: List<UiToggle>, private val onSelect: (Int) -> Unit = {}) {
    init {
        items.forEachIndexed { index, item ->
            item.onCheckedChange = { _, on -> if (on) select(index) }
        }
    }

    val selected: Int get() = items.indexOfFirst { it.isChecked }

    fun select(index: Int) {
        // Checking the item calls back here through its listener, which does the rest once.
        if (!items[index].isChecked) {
            items[index].isChecked = true
            return
        }
        items.forEachIndexed { i, item -> if (i != index && item.isChecked) item.isChecked = false }
        onSelect(index)
    }
}
