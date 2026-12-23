package com.styleuikit.flat

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.drawable.InsetDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Checkable
import androidx.annotation.ColorInt
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.graphics.ColorUtils
import com.styleuikit.core.Ink
import com.styleuikit.core.UiField
import com.styleuikit.core.UiSearchBar
import com.styleuikit.core.UiSlider
import com.styleuikit.core.UiToggle
import com.styleuikit.core.R as CoreR

/** A flat switch: a pill track that fills with the primary, and a white thumb that slides across. */
class FlatSwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.SWITCH
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val on = Flat.primary(context)
    private val off = Flat.switchOff(context)

    override fun controlWidth() = Ink.dp(context, 52f)
    override fun controlHeight() = Ink.dp(context, 32f)
    override fun labelColor() = Flat.ink(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        val w = controlWidth()
        val h = controlHeight()
        paint.color = ColorUtils.blendARGB(off, on, fraction)
        canvas.drawRoundRect(left, top, left + w, top + h, h / 2, h / 2, paint)
        // The thumb grows a little while held, so the finger sees it has hold of it.
        val r = Ink.dp(context, 12f) + Ink.dp(context, 2f) * press
        val inset = h / 2
        val cx = left + inset + (w - 2 * inset) * fraction
        paint.color = Color.WHITE
        canvas.drawCircle(cx, top + h / 2, r, paint)
    }
}

/** A flat checkbox: a 2dp outlined square that fills with the primary; the tick draws itself in. */
class FlatCheckbox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.CHECKBOX
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val tick = Path()
    private val part = Path()
    private val measure = PathMeasure()

    override fun controlWidth() = Ink.dp(context, 24f)
    override fun controlHeight() = Ink.dp(context, 24f)
    override fun labelColor() = Flat.ink(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        val s = controlWidth()
        val r = Ink.dp(context, 6f)
        val primary = Flat.primary(context)
        val bw = Ink.dp(context, 2f)
        if (fraction < 1f) {
            stroke.strokeWidth = bw
            stroke.color = Flat.muted(context)
            canvas.drawRoundRect(left + bw / 2, top + bw / 2, left + s - bw / 2, top + s - bw / 2, r, r, stroke)
        }
        if (fraction > 0f) {
            fill.color = Ink.withAlpha(primary, fraction.coerceIn(0f, 1f))
            canvas.drawRoundRect(left, top, left + s, top + s, r, r, fill)
            tick.reset()
            tick.moveTo(left + s * 0.27f, top + s * 0.52f)
            tick.lineTo(left + s * 0.43f, top + s * 0.68f)
            tick.lineTo(left + s * 0.74f, top + s * 0.35f)
            measure.setPath(tick, false)
            part.reset()
            measure.getSegment(0f, measure.length * fraction.coerceIn(0f, 1f), part, true)
            stroke.strokeWidth = Ink.dp(context, 2.5f)
            stroke.color = Ink.inkOn(primary)
            canvas.drawPath(part, stroke)
        }
    }
}

/** A flat radio button: a ring whose dot grows in when chosen. Group them with UiRadioGroup. */
class FlatRadio @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiToggle(context, attrs, defStyleAttr) {

    override val role = Role.RADIO
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun controlWidth() = Ink.dp(context, 24f)
    override fun controlHeight() = Ink.dp(context, 24f)
    override fun labelColor() = Flat.ink(context)

    override fun drawControl(canvas: Canvas, left: Float, top: Float, fraction: Float, press: Float) {
        val c = controlWidth() / 2
        val bw = Ink.dp(context, 2f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = bw
        paint.color = ColorUtils.blendARGB(Flat.muted(context), Flat.primary(context), fraction)
        canvas.drawCircle(left + c, top + c, c - bw / 2, paint)
        if (fraction > 0f) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(left + c, top + c, Ink.dp(context, 6f) * fraction, paint)
        }
    }
}

/** A flat slider: a 4dp track, filled in the primary up to a solid round thumb. */
class FlatSlider @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiSlider(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun thumbHalfWidth() = Ink.dp(context, 12f)
    override fun contentHeight() = Ink.dp(context, 24f)

    override fun drawSlider(canvas: Canvas, start: Float, end: Float, centerY: Float, fraction: Float, press: Float) {
        val t = Ink.dp(context, 4f)
        val x = start + (end - start) * fraction
        paint.color = Flat.surfaceVariant(context).let { if (Flat.isDark(context)) Ink.shade(it, -0.15f) else Ink.shade(it, 0.08f) }
        canvas.drawRoundRect(start, centerY - t / 2, end, centerY + t / 2, t, t, paint)
        paint.color = Flat.primary(context)
        canvas.drawRoundRect(start, centerY - t / 2, x, centerY + t / 2, t, t, paint)
        // A soft halo while held, then the thumb itself.
        if (press > 0f) {
            paint.color = Ink.withAlpha(Flat.primary(context), 0.2f * press)
            canvas.drawCircle(x, centerY, Ink.dp(context, 20f), paint)
        }
        paint.color = Flat.primary(context)
        canvas.drawCircle(x, centerY, Ink.dp(context, 10f), paint)
    }
}

/** A flat search field: a soft grey pill, outlined in the primary while typing. */
class FlatSearchBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiSearchBar(context, attrs, defStyleAttr) {

    init {
        build()
        restyle(false)
        input.setOnFocusChangeListener { _, focused -> restyle(focused) }
    }

    private fun restyle(focused: Boolean) {
        background = Flat.rounded(
            Flat.surfaceVariant(context), Ink.dp(context, 26f),
            Flat.primary(context), if (focused) Ink.px(context, 2f) else 0,
        )
    }

    override fun inkColor() = Flat.ink(context)
    override fun mutedColor() = Flat.muted(context)

    override fun createMicButton(): View = FlatIconButton(context).apply {
        setImageResource(CoreR.drawable.ui_ic_mic)
        plainInk = Flat.primaryInk(context)
        plain = true
    }
}

/** A flat text field: label above, a hairline box that thickens to the primary on focus, red on error. */
class FlatTextField @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : UiField(context, attrs, defStyleAttr) {

    init { build() }

    override fun onBoxState(box: View, focused: Boolean, error: Boolean) {
        val color = when {
            error -> Flat.danger(context)
            focused -> Flat.primary(context)
            else -> Flat.divider(context).let { if (Flat.isDark(context)) Ink.shade(it, -0.1f) else Ink.shade(it, 0.12f) }
        }
        val width = Ink.px(context, if (error || focused) 2f else 1f)
        box.background = Flat.rounded(Flat.surface(context), Ink.dp(context, Flat.RADIUS_DP), color, width)
    }

    override fun inkColor() = Flat.ink(context)
    override fun mutedColor() = Flat.muted(context)
    override fun errorColor() = Flat.danger(context)
}

/**
 * A flat chip: a pill that is soft grey when off and solid colour when on. Checkable: a row of
 * chips works as a filter.
 */
class FlatChip @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatTextView(context, attrs, defStyleAttr), Checkable {

    @ColorInt var color: Int
    private var checked = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.FlatChip, defStyleAttr, 0)
        color = a.getColor(R.styleable.FlatChip_flatColor, Flat.primary(context))
        checked = a.getBoolean(R.styleable.FlatChip_android_checked, false)
        a.recycle()
        gravity = Gravity.CENTER
        // A 40dp pill inside a 48dp touch target.
        minHeight = Ink.px(context, 48f)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        paint.isFakeBoldText = true
        isClickable = true
        isFocusable = true
        restyle()
    }

    private fun restyle() {
        val radius = Ink.dp(context, 20f)
        val fill = if (checked) color else Flat.surfaceVariant(context)
        val ink = if (checked) Ink.inkOn(color) else Flat.ink(context)
        val v = Ink.px(context, 4f)
        background = InsetDrawable(Flat.pressable(context, fill, ink, radius), 0, v, 0, v)
        // Setting a background replaces the padding with the drawable's own (the 4dp insets, no
        // sides), so the side padding goes back on after every restyle.
        val h = Ink.px(context, 16f)
        setPadding(h, 0, h, 0)
        setTextColor(ink)
    }

    override fun isChecked() = checked
    override fun setChecked(checked: Boolean) {
        if (checked == this.checked) return
        this.checked = checked
        restyle()
        refreshDrawableState()
    }
    override fun toggle() { isChecked = !checked }

    override fun performClick(): Boolean {
        toggle()
        return super.performClick()
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.CheckBox"

    override fun onInitializeAccessibilityNodeInfo(info: android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = checked
    }
}
