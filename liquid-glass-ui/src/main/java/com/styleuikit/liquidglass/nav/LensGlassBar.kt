package com.styleuikit.liquidglass.nav

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.styleuikit.liquidglass.GlassBar

/**
 * A bar an app laid out itself, wearing the travelling lens.
 *
 * [LensBottomNav] is the Material route: five menu items, and the lens on top. An app that built
 * its own row - its own ids, its own click listeners, an avatar where an icon would go - cannot
 * take that route without rebuilding navigation it already has and losing whatever a menu item
 * cannot draw. This is the same lens over that row: swap the bar's class, tell it which
 * destination is current, and nothing else about the app has to move.
 *
 * Each direct child is a destination. Selecting one calls that child's own click listener, so the
 * app's existing wiring is what navigates.
 */
class LensGlassBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : GlassBar(context, attrs, defStyleAttr) {

    private val host = ChildLensHost(this)
    private val lens = Lens(host, vertical = false)

    init {
        // A ViewGroup with a background still has to be told it draws something of its own.
        setWillNotDraw(false)
    }

    /**
     * Send the lens to [index] and remember it as current.
     *
     * The app calls this when its destination changes, because a hand-built bar has no menu for
     * the lens to ask.
     */
    fun settleOn(index: Int) {
        host.selected = index
        lens.settleOn(index)
    }

    /**
     * Brand colour for the lens glow. The lens face stays on Material's container pair, so
     * branding cannot cost the selected label its contrast.
     */
    var accentColor: Int
        get() = lens.accent
        set(value) { lens.accent = value }

    /** The destination the lens currently sits on. */
    val selectedIndex: Int get() = host.selected

    /** Index of [child] among the destinations, or -1. */
    fun indexOf(child: View): Int =
        (0 until childCount).map { getChildAt(it) }
            .filter { it.visibility == View.VISIBLE }
            .indexOf(child)

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean =
        lens.onIntercept(event) || super.onInterceptTouchEvent(event)

    override fun onTouchEvent(event: MotionEvent): Boolean =
        lens.onTouch(event) || super.onTouchEvent(event)

    override fun dispatchDraw(canvas: Canvas) {
        // Over the glass pane (the background) and under the icons and labels (the children),
        // which is where a lens belongs.
        lens.draw(canvas)
        super.dispatchDraw(canvas)
    }
}
