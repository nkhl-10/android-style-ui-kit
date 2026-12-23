package com.styleuikit.liquidglass.kit

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.util.TypedValue
import androidx.core.content.res.use
import androidx.core.graphics.ColorUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec
import com.google.android.material.progressindicator.IndeterminateDrawable
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.ShapeAppearanceModel
import com.styleuikit.liquidglass.GlassPress
import com.styleuikit.liquidglass.GlassRim
import com.styleuikit.liquidglass.R

/**
 * The kit's button: a pill, 48dp tall, in one of five variants.
 *
 * - `primary`: the screen's one main action, filled with `lgColorAccent`.
 * - `glass`: a secondary action on frosted glass.
 * - `outline` and `text`: lower emphasis, inked in the accent.
 * - `danger`: a destructive action, filled with `lgColorError`.
 *
 * Text and icon colour on a filled button are chosen by contrast, so a light brand colour gets dark
 * ink rather than unreadable white. [isLoading] swaps the icon for a spinner and ignores taps until
 * cleared, which stops an async action being sent twice.
 */
open class GlassButton : MaterialButton {

    enum class Variant { PRIMARY, GLASS, OUTLINE, TEXT, DANGER }

    constructor(context: Context) : super(context) {
        setUp(null)
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        setUp(attrs)
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
        super(context, attrs, defStyleAttr) {
        setUp(attrs)
    }

    /** Sinks a little while held and springs back (see [GlassPress]). */
    private var press: GlassPress? = null

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        press?.setPressed(pressed)
    }

    override fun onDetachedFromWindow() {
        press?.reset()
        super.onDetachedFromWindow()
    }

    private var currentVariant = Variant.PRIMARY
    private var loading = false
    private var iconBeforeLoading: Drawable? = null

    var variant: Variant
        get() = currentVariant
        set(value) {
            currentVariant = value
            applyVariant()
        }

    /** Shows a spinner in place of the icon and swallows taps until set back to false. */
    var isLoading: Boolean
        get() = loading
        set(value) {
            if (value == loading) return
            loading = value
            if (value) {
                iconBeforeLoading = icon
                val spec = CircularProgressIndicatorSpec(
                    context, null, 0,
                    com.google.android.material.R.style.Widget_MaterialComponents_CircularProgressIndicator_ExtraSmall,
                )
                spec.indicatorColors = intArrayOf(currentTextColor)
                icon = IndeterminateDrawable.createCircularDrawable(context, spec)
            } else {
                icon = iconBeforeLoading
                iconBeforeLoading = null
            }
        }

    private fun setUp(attrs: AttributeSet?) {
        press = GlassPress(this)
        context.obtainStyledAttributes(attrs, R.styleable.GlassButton).use { a ->
            currentVariant = Variant.entries[a.getInt(R.styleable.GlassButton_lgVariant, 0)]
        }
        isAllCaps = false
        letterSpacing = 0f
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        insetTop = 0
        insetBottom = 0
        minHeight = Kit.px(context, 48f)
        minimumHeight = minHeight
        val side = Kit.px(context, 20f)
        setPaddingRelative(side, 0, side, 0)
        iconPadding = Kit.px(context, 8f)
        iconSize = Kit.px(context, 18f)
        iconGravity = ICON_GRAVITY_TEXT_START
        stateListAnimator = null
        elevation = 0f
        shapeAppearanceModel = ShapeAppearanceModel.builder()
            .setAllCornerSizes(RelativeCornerSize(0.5f))
            .build()
        applyVariant()
    }

    private fun applyVariant() {
        val c = context
        when (currentVariant) {
            Variant.PRIMARY -> filled(Kit.accent(c))
            Variant.DANGER -> filled(Kit.danger(c))
            Variant.GLASS -> {
                backgroundTintList = Kit.enabledStates(Kit.controlSurface(c))
                // The lit rim is drawn in draw(); Material's stroke would be a second outline.
                strokeWidth = 0
                ink(Kit.onGlass(c))
            }
            Variant.OUTLINE -> {
                val ink = Kit.accentInk(c)
                backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
                strokeColor = Kit.enabledStates(ink)
                strokeWidth = Kit.px(c, 1.5f)
                ink(ink)
            }
            Variant.TEXT -> {
                backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
                strokeWidth = 0
                ink(Kit.accentInk(c))
            }
        }
    }

    private fun filled(color: Int) {
        // Disabled, a filled button drops its colour and becomes plain glass with dimmed ink, as
        // Material's do. Fading the colour instead left a mid-tone fill over the photo that no
        // label colour could clear (1.3:1 in light, 2.6:1 in dark).
        backgroundTintList = ColorStateList(
            arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
            intArrayOf(Kit.controlSurface(context), color),
        )
        strokeWidth = 0
        ink(Kit.inkOn(color), disabled = ColorUtils.setAlphaComponent(Kit.onGlass(context), DISABLED_LABEL_ALPHA))
    }

    private fun ink(color: Int, disabled: Int? = null) {
        val states = if (disabled == null) {
            Kit.enabledStates(color)
        } else {
            ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()), intArrayOf(disabled, color))
        }
        setTextColor(states)
        iconTint = states
        rippleColor = ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 0x33))
    }

    private val rim by lazy { GlassRim(context) }
    private val rimBox = RectF()

    /**
     * The lit rim, over Material's background and on its capsule's edge: always on the glass
     * variant, and on a disabled filled button, which is glass while it is off.
     */
    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        val filled = currentVariant == Variant.PRIMARY || currentVariant == Variant.DANGER
        if (currentVariant != Variant.GLASS && !(filled && !isEnabled)) return
        rimBox.set(
            insetLeft.toFloat(), insetTop.toFloat(),
            (width - insetRight).toFloat(), (height - insetBottom).toFloat(),
        )
        val dimmed = currentVariant == Variant.GLASS && !isEnabled
        rim.draw(canvas, rimBox, rimBox.height() / 2f, if (dimmed) (255 * Kit.DISABLED).toInt() else 255)
    }

    override fun performClick(): Boolean {
        if (loading) return true
        return super.performClick()
    }

    private companion object {
        /** A disabled filled button's label: the page's ink at 60%, dim but readable on glass. */
        const val DISABLED_LABEL_ALPHA = 0x99
    }
}
