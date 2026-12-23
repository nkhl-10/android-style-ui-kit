package com.styleuikit.liquidglass

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * A panel of frosted glass: it blurs whatever the app draws underneath it. [GlassSource] does the
 * work; this is the view that wears the result.
 *
 * It is a ConstraintLayout rather than a bare pane so a header can hold its own back button and
 * title *inside* the glass. That matters: anything drawn after the pane and over it lands in the
 * next capture and comes back as a blurred ghost of itself. A pane's children are left out of the
 * capture along with the pane, so they stay crisp.
 *
 * The edge and sheen go on `app:glassEdge`, not `android:background` — a background is drawn before
 * `dispatchDraw`, so the blur would paint straight over it.
 */
class GlassBlurView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ConstraintLayout(context, attrs, defStyleAttr), GlassPane {

    private val glass = GlassBlur(this)

    /** Sinks and glows while held (see [GlassPress]); only a clickable pane is ever pressed. */
    private var press: GlassPress? = null

    override val paneView: View get() = this

    // When a header opts in (android:fitsSystemWindows="true") it extends under the status bar and
    // adds the top system-bar inset to its own top padding, so its content clears the status icons
    // while the glass fills the strip behind them. Gated, so non-header panels are unaffected.
    private var baseTopInsetPadding = Int.MIN_VALUE
    override fun onApplyWindowInsets(insets: android.view.WindowInsets): android.view.WindowInsets {
        if (fitsSystemWindows) {
            if (baseTopInsetPadding == Int.MIN_VALUE) baseTopInsetPadding = paddingTop
            val top = androidx.core.view.WindowInsetsCompat.toWindowInsetsCompat(insets)
                .getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()).top
            setPadding(paddingLeft, baseTopInsetPadding + top, paddingRight, paddingBottom)
        }
        return insets
    }
    override var capturing: Boolean = false

    init {
        press = GlassPress(this, glass)
        setWillNotDraw(false)
        glass.cornerRadius = resources.getDimension(R.dimen.lg_bottom_nav_radius)
        glass.tintColor = GlassTokens.color(context, R.attr.lgColorGlassSurface)
        context.obtainStyledAttributes(attrs, R.styleable.GlassBlurView).use { a ->
            glass.cornerRadius = a.getDimension(R.styleable.GlassBlurView_glassCornerRadius, glass.cornerRadius)
            if (a.hasValue(R.styleable.GlassBlurView_glassCornerRadiusTop)) {
                glass.cornerRadiusTop =
                    a.getDimension(R.styleable.GlassBlurView_glassCornerRadiusTop, glass.cornerRadius)
            }
            glass.tintColor = a.getColor(R.styleable.GlassBlurView_glassTint, glass.tintColor)
            val edge = a.getResourceId(R.styleable.GlassBlurView_glassEdge, 0)
            if (edge != 0) glass.edge = ContextCompat.getDrawable(context, edge)
            glass.elevation = a.getDimension(R.styleable.GlassBlurView_glassElevation, 0f)
        }
    }


    /** Corner radius of the frost, so it takes the shape of the surface in front of it. */
    var glassCornerRadius: Float
        get() = glass.cornerRadius
        set(value) { glass.cornerRadius = value; invalidate() }

    /** Tint over the frost: without it a blur reads as a smear rather than a surface. */
    var glassTint: Int
        get() = glass.tintColor
        set(value) { glass.tintColor = value; invalidate() }

    /** Edge, stroke and sheen, drawn over the frost and under this view's own content. */
    var glassEdge: Drawable?
        get() = glass.edge
        set(value) { glass.edge = value; invalidate() }

    /** Switch the glass off entirely - the surface then draws as an ordinary view. */
    var glassEnabled: Boolean
        get() = glass.enabled
        set(value) { glass.enabled = value }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        glass.onAttachedToWindow()
    }

    override fun onDetachedFromWindow() {
        press?.reset()
        glass.onDetachedFromWindow()
        super.onDetachedFromWindow()
    }

    override fun onGlassReady() {
        invalidate()
        glass.refreshOutline()
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press?.setPressed(pressed)
    }

    /** Skip the panel and its children while the window is being captured. */
    override fun draw(canvas: Canvas) {
        if (capturing) return
        super.draw(canvas)
    }

    override fun dispatchDraw(canvas: Canvas) {
        glass.draw(canvas)
        super.dispatchDraw(canvas)
    }
}
