package com.styleuikit.liquidglass.nav

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import com.google.android.material.bottomnavigation.BottomNavigationView

/**
 * The bar, with a drop of glass that slides to whatever is selected.
 *
 * All of the behaviour is in [Lens], which the rail shares; this is the bar's half of the
 * wiring - the events it hands over, and the one place in a view's drawing where a lens
 * belongs. onDraw runs after the background, which is the glass pane, and before the
 * children, which are the icons and the labels: over the pane and under them.
 */
class LensBottomNav @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : BottomNavigationView(context, attrs) {

    private val lens = Lens(MaterialLensHost(this), vertical = false)

    init {
        // Two highlights on one bar is one too many, and the lens is the one that moves.
        isItemActiveIndicatorEnabled = false
        // A ViewGroup with a background still has to be told it draws something of its own.
        setWillNotDraw(false)
    }

    /** Send the lens to [index], from wherever it is and at whatever speed it is going. */
    fun settleOn(index: Int) = lens.settleOn(index)

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean =
        lens.onIntercept(event) || super.onInterceptTouchEvent(event)

    override fun onTouchEvent(event: MotionEvent): Boolean =
        lens.onTouch(event) || super.onTouchEvent(event)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        lens.draw(canvas)
    }
}
