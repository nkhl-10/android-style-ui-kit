package com.styleuikit.liquidglass.kit

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/**
 * Even gaps between RecyclerView items, and [edge] before the first and after the last, for a
 * list of glass cards that should float apart rather than touch. Mirrors itself in RTL.
 */
class GlassSpacingDecoration @JvmOverloads constructor(
    private val gap: Int,
    private val horizontal: Boolean = false,
    private val edge: Int = 0,
) : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val first = position == 0
        val last = position == state.itemCount - 1
        val before = if (first) edge else gap
        val after = if (last) edge else 0
        if (horizontal) {
            val rtl = parent.layoutDirection == View.LAYOUT_DIRECTION_RTL
            outRect.left = if (rtl) after else before
            outRect.right = if (rtl) before else after
        } else {
            outRect.top = before
            outRect.bottom = after
        }
    }
}
