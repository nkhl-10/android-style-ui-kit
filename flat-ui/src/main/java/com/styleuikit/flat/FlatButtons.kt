package com.styleuikit.flat

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import androidx.annotation.ColorInt
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.widget.TextViewCompat
import com.styleuikit.core.Ink
import com.styleuikit.core.R as CoreR

/**
 * A flat button, 48dp tall, in one of three weights:
 * - `filled`: the screen's main action, a solid block of colour;
 * - `outline`: a second action, a 1.5dp line in the colour;
 * - `text`: the lightest, colour on nothing (dialog actions, "See all").
 *
 * Held, the fill steps darker under a ripple. A compound icon (`android:drawableStart`) is tinted
 * with the text.
 */
open class FlatButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    enum class Variant { FILLED, OUTLINE, TEXT }

    var variant = Variant.FILLED
        set(value) { field = value; restyle() }

    /** The button's colour; the theme's primary unless set. */
    @ColorInt var color: Int = Flat.primary(context)
        set(value) { field = value; restyle() }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.FlatButton, defStyleAttr, 0)
        variant = Variant.entries[a.getInt(R.styleable.FlatButton_flatVariant, 0)]
        if (a.hasValue(R.styleable.FlatButton_flatColor)) color = a.getColor(R.styleable.FlatButton_flatColor, color)
        a.recycle()
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = true
        minHeight = Ink.px(context, 48f)
        minWidth = Ink.px(context, 64f)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        paint.isFakeBoldText = true
        compoundDrawablePadding = Ink.px(context, 8f)
        restyle()
    }

    private fun restyle() {
        val radius = Ink.dp(context, Flat.RADIUS_DP)
        val pad = Ink.px(context, if (variant == Variant.TEXT) 12f else 24f)
        setPadding(pad, 0, pad, 0)
        val surface = Flat.surface(context)
        val ink: Int
        background = when (variant) {
            Variant.FILLED -> {
                ink = Ink.inkOn(color)
                Flat.pressable(context, color, ink, radius)
            }
            Variant.OUTLINE -> {
                ink = Ink.readableOn(color, surface)
                Flat.pressable(context, Color.TRANSPARENT, ink, radius, ink, Ink.px(context, 1.5f))
            }
            Variant.TEXT -> {
                ink = Ink.readableOn(color, surface)
                Flat.pressable(context, Color.TRANSPARENT, ink, radius)
            }
        }
        setTextColor(ink)
        TextViewCompat.setCompoundDrawableTintList(this, ColorStateList.valueOf(ink))
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        alpha = if (enabled) 1f else Ink.DISABLED
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Button"
}

/**
 * A round icon button: a solid circle of colour with a white icon (an app's quick actions), or
 * `app:flatPlain` for a bare icon in ink (bars). 48dp, so it is always a full touch target.
 * Set `android:contentDescription`: the icon has no words of its own.
 */
open class FlatIconButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatImageView(context, attrs, defStyleAttr) {

    @ColorInt var color: Int = Flat.primary(context)
        set(value) { field = value; restyle() }

    var plain = false
        set(value) { field = value; restyle() }

    /** Bare-icon ink, for a plain button on a coloured bar. */
    @ColorInt var plainInk: Int = Flat.ink(context)
        set(value) { field = value; restyle() }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.FlatIconButton, defStyleAttr, 0)
        a.getDrawable(R.styleable.FlatIconButton_flatIcon)?.let { setImageDrawable(it) }
        if (a.hasValue(R.styleable.FlatIconButton_flatColor)) color = a.getColor(R.styleable.FlatIconButton_flatColor, color)
        plain = a.getBoolean(R.styleable.FlatIconButton_flatPlain, false)
        val enabled = a.getBoolean(R.styleable.FlatIconButton_android_enabled, true)
        a.recycle()
        isClickable = true
        isFocusable = true
        scaleType = ScaleType.CENTER
        restyle()
        isEnabled = enabled
    }

    private fun restyle() {
        if (plain) {
            background = Flat.pressable(context, Color.TRANSPARENT, plainInk, 0f, oval = true)
            setColorFilter(plainInk)
        } else {
            background = Flat.pressable(context, color, Ink.inkOn(color), 0f, oval = true)
            setColorFilter(Ink.inkOn(color))
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = Ink.px(context, 48f)
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec))
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        alpha = if (enabled) 1f else Ink.DISABLED
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.ImageButton"
}

/**
 * The flat floating action button: a 56dp circle in the primary with a plus (or `app:flatIcon`).
 * Flat means no shadow; it stands out by colour alone, so keep one per screen.
 */
class FlatFab @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatImageView(context, attrs, defStyleAttr) {

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.FlatFab, defStyleAttr, 0)
        val color = a.getColor(R.styleable.FlatFab_flatColor, Flat.primary(context))
        setImageDrawable(a.getDrawable(R.styleable.FlatFab_flatIcon) ?: context.getDrawable(CoreR.drawable.ui_ic_plus))
        a.recycle()
        isClickable = true
        isFocusable = true
        scaleType = ScaleType.CENTER
        background = Flat.pressable(context, color, Ink.inkOn(color), 0f, oval = true)
        setColorFilter(Ink.inkOn(color))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = Ink.px(context, 56f)
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec))
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.ImageButton"
}
