package com.styleuikit.liquidglass.kit

import android.content.Context
import android.util.AttributeSet
import androidx.core.graphics.ColorUtils
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.progressindicator.LinearProgressIndicator

/**
 * A progress bar: accent fill on a faint glass track, 6dp, rounded ends.
 * Determinate by default; `android:indeterminate="true"` for work of unknown length.
 * Use `setProgressCompat(value, true)` to animate a change.
 */
open class GlassLinearProgress : LinearProgressIndicator {
    constructor(context: Context) : super(context) { setUp() }
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) { setUp() }
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
        super(context, attrs, defStyleAttr) { setUp() }

    private fun setUp() {
        setIndicatorColor(Kit.accent(context))
        trackColor = ColorUtils.setAlphaComponent(Kit.onGlass(context), 0x24)
        trackThickness = Kit.px(context, 6f)
        trackCornerRadius = Kit.px(context, 3f)
    }
}

/** The circular form of [GlassLinearProgress]: a 40dp accent ring on a faint track. */
open class GlassCircularProgress : CircularProgressIndicator {
    constructor(context: Context) : super(context) { setUp() }
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) { setUp() }
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
        super(context, attrs, defStyleAttr) { setUp() }

    private fun setUp() {
        setIndicatorColor(Kit.accent(context))
        trackColor = ColorUtils.setAlphaComponent(Kit.onGlass(context), 0x1F)
        trackThickness = Kit.px(context, 4f)
        trackCornerRadius = Kit.px(context, 2f)
        indicatorSize = Kit.px(context, 40f)
    }
}
