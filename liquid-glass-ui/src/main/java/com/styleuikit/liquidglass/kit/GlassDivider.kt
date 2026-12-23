package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * A hairline in the glass rim colour. Horizontal with `layout_width="match_parent"` (and its
 * height left to wrap), vertical when the layout makes it taller than wide.
 *
 * `app:lgDividerInset` leaves a gap at the start, so a divider in a list can line up with the
 * text rather than the icon.
 */
open class GlassDivider @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply { color = Kit.stroke(context) }
    private val thickness = Kit.strokeWidth(context)

    var inset: Int = 0
        set(value) {
            field = value
            invalidate()
        }

    init {
        context.obtainStyledAttributes(attrs, R.styleable.GlassDivider).use { a ->
            inset = a.getDimensionPixelSize(R.styleable.GlassDivider_lgDividerInset, 0)
        }
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            resolveSize(thickness, widthMeasureSpec),
            resolveSize(thickness, heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w >= h) {
            val y = (h - thickness) / 2f
            val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
            val start = if (rtl) 0f else inset.toFloat()
            val end = if (rtl) w - inset else w
            canvas.drawRect(start, y, end, y + thickness, paint)
        } else {
            val x = (w - thickness) / 2f
            canvas.drawRect(x, inset.toFloat(), x + thickness, h, paint)
        }
    }
}
