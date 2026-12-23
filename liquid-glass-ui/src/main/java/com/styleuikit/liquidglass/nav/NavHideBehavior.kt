package com.styleuikit.liquidglass.nav

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.behavior.HideViewOnScrollBehavior
import com.google.android.material.bottomnavigation.BottomNavigationView

/**
 * Material's hide-on-scroll, with a switch.
 *
 * The bar should slide away on a long screen and stay put on a short one, and the obvious
 * way to arrange that - attach the behaviour when the destination is long, set it to null
 * when it is not - does not work. CoordinatorLayout resolves a child's behaviour when it
 * inflates the child, and one installed afterwards never moves the bar: it is asked about
 * the scroll and answers, but the slide is laid out from a height the behaviour only reads
 * in onLayoutChild, which has already been and gone. The bar translated by zero, which
 * looks exactly like a behaviour that is not attached at all.
 *
 * So the behaviour is declared in the layout as every other one is, and is switched instead
 * of being installed. Refusing the scroll outright - rather than hiding and immediately
 * showing - means a short screen never starts the animation in the first place.
 */
class NavHideBehavior(context: Context, attrs: AttributeSet?) :
    HideViewOnScrollBehavior<BottomNavigationView>(context, attrs) {

    init {
        // Material 1.14 replaced HideBottomViewOnScrollBehavior with this, which can hide a
        // view off any edge and so has to be told which one.
        setViewEdge(EDGE_BOTTOM)
    }

    /** Set from [BottomNav.hideOnScroll] once the destination's content has been measured. */
    var hides: Boolean = true

    override fun onStartNestedScroll(
        coordinatorLayout: CoordinatorLayout,
        child: BottomNavigationView,
        directTargetChild: View,
        target: View,
        axes: Int,
        type: Int
    ): Boolean = hides && super.onStartNestedScroll(
        coordinatorLayout, child, directTargetChild, target, axes, type
    )
}
