package com.styleuikit.liquidglass.kit

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.util.AttributeSet
import androidx.core.graphics.ColorUtils
import com.google.android.material.chip.Chip
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.ShapeAppearanceModel
import com.styleuikit.liquidglass.GlassPress
import com.styleuikit.liquidglass.GlassRim
import com.styleuikit.liquidglass.R

/**
 * A chip on glass: frosted and rimmed at rest, filled with the accent when checked.
 * Everything else is Material's Chip: `android:checkable`, `app:chipIcon`, `app:closeIconVisible`,
 * and ChipGroup for single or multiple choice. The touch target is kept at 48dp.
 */
open class GlassChip : Chip {
    constructor(context: Context) : super(context, null, R.attr.lgChipStyle) { setUp() }
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs, R.attr.lgChipStyle) { setUp() }
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
        super(context, attrs, defStyleAttr) { setUp() }

    private fun setUp() {
        press = GlassPress(this)
        val c = context
        val accent = Kit.accent(c)
        chipBackgroundColor = Kit.checkedStates(accent, Kit.controlSurface(c))
        // At rest the lit rim is drawn in draw(); checked, the accent fill keeps its own edge.
        chipStrokeColor = Kit.checkedStates(accent, Color.TRANSPARENT)
        chipStrokeWidth = Kit.strokeWidth(c).toFloat()
        val ink = Kit.checkedStates(Kit.inkOn(accent), Kit.onGlass(c))
        setTextColor(ink)
        chipIconTint = ink
        checkedIconTint = ink
        closeIconTint = ink
        rippleColor = ColorStateList.valueOf(ColorUtils.setAlphaComponent(Kit.onGlass(c), 0x29))
        shapeAppearanceModel = ShapeAppearanceModel.builder()
            .setAllCornerSizes(RelativeCornerSize(0.5f))
            .build()
        setEnsureMinTouchTargetSize(true)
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

    private val rim by lazy { GlassRim(context) }
    private val rimBox = RectF()

    /**
     * The lit rim on the chip's own capsule. The view is taller than the capsule (it keeps a
     * 48dp touch target), so the rim follows the chip drawable's bounds, not the view's.
     */
    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        if (isChecked) return
        rimBox.set(chipDrawable.bounds)
        if (rimBox.isEmpty) return
        rim.draw(canvas, rimBox, rimBox.height() / 2f, if (isEnabled) 255 else (255 * Kit.DISABLED).toInt())
    }
}
