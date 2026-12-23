package com.styleuikit.sample

import android.content.Context
import android.util.AttributeSet
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import kotlin.math.max

/**
 * A NestedScrollView whose fading edges sit at its own top and bottom, not inside its padding,
 * and are as long as the system bars plus a short ramp.
 *
 * The page scrolls under a floating header and bottom bar, so its padding is large and
 * clipToPadding is off. The framework places fading edges inside the padding, which faded the
 * content just under the header and just above the bar - the middle of the screen. Moved to the
 * view's edges, the content instead fades out under the status bar (no hard cut above the
 * header) and under the system navigation bar, where text would otherwise run behind the
 * back / home / recents buttons. The page turns the system's own navigation-bar scrim off, so
 * this fade is what keeps those buttons clear in both themes.
 */
class EdgeFadeScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : NestedScrollView(context, attrs, defStyleAttr) {

    private val ramp = RAMP_DP * resources.displayMetrics.density

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        // Read from the window, not this view's dispatched insets: a parent may already have
        // consumed them for its own padding.
        val bars = ViewCompat.getRootWindowInsets(this)?.getInsets(WindowInsetsCompat.Type.systemBars())
        val length = (max(bars?.top ?: 0, bars?.bottom ?: 0) + ramp).toInt()
        if (length != verticalFadingEdgeLength) setFadingEdgeLength(length)
    }

    override fun isPaddingOffsetRequired(): Boolean = true

    override fun getTopPaddingOffset(): Int = -paddingTop

    override fun getBottomPaddingOffset(): Int = paddingBottom

    private companion object {
        /** How far past the system bar the fade runs before the content is fully opaque. */
        const val RAMP_DP = 32f
    }
}
