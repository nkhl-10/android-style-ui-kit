package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.StateListDrawable
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.widget.SwitchCompat
import androidx.core.graphics.ColorUtils

/**
 * An on/off switch drawn as glass: a frosted, rimmed track that fills with the accent when on, and
 * a white knob. Its own text (android:text) sits at the start, the row is 48dp tall, and the whole
 * control fades when disabled so it never looks tappable while it is not.
 */
open class GlassSwitch : SwitchCompat {
    constructor(context: Context) : super(context) { setUp() }
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) { setUp() }
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
        super(context, attrs, defStyleAttr) { setUp() }

    private fun setUp() {
        val c = context
        val thumb = Kit.px(c, 28f)
        val inset = Kit.px(c, 3f)
        val knob = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.WHITE)
            setStroke(Kit.px(c, 0.5f).coerceAtLeast(1), ColorUtils.setAlphaComponent(Color.BLACK, 0x24))
            setSize(thumb - 2 * inset, thumb - 2 * inset)
        }
        thumbDrawable = InsetDrawable(knob, inset)
        fun track(fill: Int, stroke: Int, strokeWidth: Int) = GradientDrawable().apply {
            cornerRadius = thumb / 2f
            setColor(fill)
            if (strokeWidth > 0) setStroke(strokeWidth, stroke)
            setSize(thumb * 2, thumb)
        }
        trackDrawable = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_checked), track(Kit.accent(c), 0, 0))
            addState(
                intArrayOf(),
                track(ColorUtils.setAlphaComponent(Kit.onGlass(c), 0x24), Kit.stroke(c), Kit.strokeWidth(c)),
            )
        }
        thumbTintList = null
        trackTintList = null
        showText = false
        switchPadding = Kit.px(c, 12f)
        setTextColor(Kit.onGlass(c))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        minHeight = Kit.px(c, 48f)
        alpha = if (isEnabled) 1f else 0.5f
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        alpha = if (enabled) 1f else 0.5f
    }
}
