package com.styleuikit.liquidglass

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.content.ContextCompat
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R
import kotlin.math.min

/**
 * An icon button standing on frosted glass - the camera screen's controls, which sit over live
 * video rather than over anything the app draws.
 *
 * It paints in `onDraw` rather than `dispatchDraw`: a button has content of its own, so onDraw runs,
 * and the glass has to land under the icon. Press feedback belongs on `android:foreground`, not the
 * background - a background is drawn before onDraw, so the glass would cover the ripple.
 *
 * With no `app:glassCornerRadius` the pane is a circle, which is what a round icon button wants.
 */
open class GlassIconButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatImageButton(context, attrs, defStyleAttr), GlassPane {

    protected val glass = GlassBlur(this)

    /** Sinks and glows while held (see [GlassPress]); only a clickable pane is ever pressed. */
    private var press: GlassPress? = null
    private var radiusFixed = false

    override val paneView: View get() = this
    override var capturing: Boolean = false

    var glassTint: Int
        get() = glass.tintColor
        set(value) { glass.tintColor = value; invalidate() }

    var glassEdge: Drawable?
        get() = glass.edge
        set(value) { glass.edge = value; invalidate() }

    var glassEnabled: Boolean
        get() = glass.enabled
        set(value) { glass.enabled = value }

    init {
        press = GlassPress(this, glass)
        // Heavier than the bars': these sit over video that can be any brightness, and a 20%
        // tint over a blown-out frame reads as a white disc rather than as glass.
        glass.tintColor = GlassTokens.color(context, R.attr.lgColorGlassSurface)
        // The liquid material draws the lit border (GlassBorder); the flat ring is only for a
        // button with the material switched off, where it would otherwise have no edge at all.
        if (!glass.liquid) glass.edge = ContextCompat.getDrawable(context, R.drawable.lg_bg_icon_glass)
        context.obtainStyledAttributes(attrs, R.styleable.GlassBlurView).use { a ->
            if (a.hasValue(R.styleable.GlassBlurView_glassCornerRadius)) {
                glass.cornerRadius = a.getDimension(R.styleable.GlassBlurView_glassCornerRadius, 0f)
                radiusFixed = true
            }
            glass.tintColor = a.getColor(R.styleable.GlassBlurView_glassTint, glass.tintColor)
            val edge = a.getResourceId(R.styleable.GlassBlurView_glassEdge, 0)
            if (edge != 0) glass.edge = ContextCompat.getDrawable(context, edge)
            glass.elevation = a.getDimension(R.styleable.GlassBlurView_glassElevation, 0f)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!radiusFixed) glass.cornerRadius = min(w, h) / 2f
    }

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

    /** Skip the button while the window is being captured, so it never blurs itself. */
    override fun draw(canvas: Canvas) {
        if (capturing) return
        super.draw(canvas)
    }

    override fun onDraw(canvas: Canvas) {
        glass.draw(canvas)
        super.onDraw(canvas)
    }
}
