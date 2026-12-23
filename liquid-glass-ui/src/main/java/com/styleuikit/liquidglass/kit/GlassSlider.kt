package com.styleuikit.liquidglass.kit

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.util.AttributeSet
import androidx.core.graphics.ColorUtils
import com.google.android.material.slider.Slider

/**
 * A slider with an accent fill over a frosted track and a white knob ringed in the accent.
 *
 * Built on Material's Slider but pinned to its classic style, whatever the host theme: the newer
 * Material 3 slider (tall track, bar handle) does not read as glass. Range, step and the value label
 * are Material's own `android:valueFrom` / `valueTo` / `stepSize` / `labelBehavior`.
 */
open class GlassSlider : Slider {
    constructor(context: Context) : super(context, null, 0) { setUp() }
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs, 0) { setUp() }
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
        super(context, attrs, defStyleAttr) { setUp() }

    private fun setUp() {
        val c = context
        val accent = Kit.accent(c)
        trackActiveTintList = Kit.enabledStates(accent)
        trackInactiveTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(Kit.onGlass(c), 0x29))
        thumbTintList = ColorStateList.valueOf(Color.WHITE)
        thumbStrokeColor = Kit.enabledStates(accent)
        thumbStrokeWidth = Kit.dp(c, 3f)
        thumbRadius = Kit.px(c, 11f)
        thumbElevation = Kit.dp(c, 2f)
        haloTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, 0x33))
        haloRadius = Kit.px(c, 22f)
        trackHeight = Kit.px(c, 6f)
        val none = ColorStateList.valueOf(Color.TRANSPARENT)
        tickActiveTintList = none
        tickInactiveTintList = none
    }
}
