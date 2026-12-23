package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.widget.LinearLayout
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * A LinearLayout with one even gap between children (`app:lgGap`, 12dp by default) instead of a
 * margin on every child. Vertical unless the layout says `android:orientation="horizontal"`.
 * Gone children leave no gap behind.
 */
open class GlassStack @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    var gap: Int = 0
        set(value) {
            field = value
            dividerDrawable = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                setSize(value, value)
            }
            showDividers = SHOW_DIVIDER_MIDDLE
        }

    init {
        var orientationFromLayout = false
        context.obtainStyledAttributes(attrs, intArrayOf(android.R.attr.orientation)).use { a ->
            orientationFromLayout = a.hasValue(0)
        }
        if (!orientationFromLayout) orientation = VERTICAL
        context.obtainStyledAttributes(attrs, R.styleable.GlassStack).use { a ->
            gap = a.getDimensionPixelSize(R.styleable.GlassStack_lgGap, Kit.px(context, 12f))
        }
    }
}
