package com.styleuikit.liquidglass.kit

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R
import kotlin.math.max

/**
 * Equal-width columns (`app:lgColumns`, 2 by default) with one even gap (`app:lgGap`).
 *
 * Every cell in a row is stretched to the tallest one, so a grid of cards lines up without
 * fixed heights. Children wider than a column are not possible by design; use a [GlassStack] row
 * for a full-width item.
 */
open class GlassGrid @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ViewGroup(context, attrs, defStyleAttr) {

    var columns: Int = 2
        set(value) {
            field = value.coerceAtLeast(1)
            requestLayout()
        }

    var gap: Int = 0
        set(value) {
            field = value
            requestLayout()
        }

    init {
        context.obtainStyledAttributes(attrs, R.styleable.GlassGrid).use { a ->
            columns = a.getInt(R.styleable.GlassGrid_lgColumns, 2)
            gap = a.getDimensionPixelSize(R.styleable.GlassGrid_lgGap, Kit.px(context, 12f))
        }
    }

    private val visible: List<View> get() = (0 until childCount).map(::getChildAt).filter { it.visibility != GONE }

    private fun cellWidth(width: Int): Int =
        ((width - paddingLeft - paddingRight - gap * (columns - 1)) / columns).coerceAtLeast(0)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val cell = cellWidth(width)
        val cellSpec = MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY)
        val kids = visible
        var height = paddingTop + paddingBottom
        kids.chunked(columns).forEachIndexed { row, cells ->
            var rowHeight = 0
            cells.forEach { child ->
                child.measure(cellSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
                rowHeight = max(rowHeight, child.measuredHeight)
            }
            val rowSpec = MeasureSpec.makeMeasureSpec(rowHeight, MeasureSpec.EXACTLY)
            cells.forEach { it.measure(cellSpec, rowSpec) }
            height += rowHeight + if (row > 0) gap else 0
        }
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val cell = cellWidth(r - l)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        var top = paddingTop
        visible.chunked(columns).forEach { cells ->
            var rowHeight = 0
            cells.forEachIndexed { column, child ->
                val offset = column * (cell + gap)
                val left = if (rtl) (r - l) - paddingRight - offset - cell else paddingLeft + offset
                child.layout(left, top, left + cell, top + child.measuredHeight)
                rowHeight = max(rowHeight, child.measuredHeight)
            }
            top += rowHeight + gap
        }
    }

    override fun generateDefaultLayoutParams(): LayoutParams =
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)

    override fun generateLayoutParams(attrs: AttributeSet?): LayoutParams = LayoutParams(context, attrs)

    override fun generateLayoutParams(p: LayoutParams?): LayoutParams = LayoutParams(p)

    override fun checkLayoutParams(p: LayoutParams?): Boolean = p != null
}
