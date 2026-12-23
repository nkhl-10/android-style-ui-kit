package com.styleuikit.liquidglass

import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.ScrollView
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Slides the bottom tab bar off the screen on a downward scroll and back on an upward one, on the
 * screens long enough to earn it. The bar is a plain view driven by [View.setTranslationY] - there
 * is no CoordinatorLayout here and the bar is not a Material BottomNavigationView, so Material's
 * HideViewOnScrollBehavior cannot do it.
 *
 * It finds the scroller rather than being handed it, and hides only when the content overflows its
 * window, so a short screen keeps its navigation.
 *
 * Three real-app wrinkles beyond that: a screen can hold more than one scroller (a horizontal
 * rail beside a vertical pane), Settings inflates its panes lazily, so the real scroller does not
 * exist at view-creation, and a pane can be swapped without any fragment being created. So every
 * scroller in the tree is wired - a horizontal one reports dy=0 and does nothing - the tree is
 * re-scanned on each layout to pick panes up as they inflate, and a change in which scrollers are
 * on screen is read as a new context and reveals the bar.
 * Visibility (GONE on sub-screens) is owned by MainActivity; this only touches translationY.
 */
class ScrollHideBottomNav(private val bar: View) {

    private val threshold = bar.resources.displayMetrics.density * 4f

    /** Identities of the scrollers on screen at the last scan; a change means the pane was swapped. */
    private var shownScrollers: Set<Int> = emptySet()

    fun install(navHost: Fragment) {
        navHost.childFragmentManager.registerFragmentLifecycleCallbacks(
            object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentViewCreated(
                    fm: FragmentManager, f: Fragment, v: View, savedInstanceState: android.os.Bundle?,
                ) {
                    reveal()
                    wireAll(v)
                    v.viewTreeObserver.addOnGlobalLayoutListener(
                        object : ViewTreeObserver.OnGlobalLayoutListener {
                            override fun onGlobalLayout() {
                                if (v.viewTreeObserver.isAlive) wireAll(v)
                                else v.viewTreeObserver.removeOnGlobalLayoutListener(this)
                            }
                        },
                    )
                }
            },
            false,
        )
    }

    /** Bring the bar back and cancel any run - called when a tab becomes current. */
    fun reveal() {
        bar.animate().cancel()
        bar.translationY = 0f
    }

    private fun wireAll(root: View) {
        val showing = HashSet<Int>()
        forEachScroller(root) { s ->
            if (s.isShown) showing.add(System.identityHashCode(s))
            if (s.getTag(TAG) == true) return@forEachScroller
            s.setTag(TAG, true)
            when (s) {
                is RecyclerView -> s.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                    override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) = react(s, dy)
                })
                else -> s.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                    react(s, scrollY - oldScrollY)
                }
            }
        }
        // Swapping a pane inside one fragment - the Settings category rail, the Camera sub-tabs -
        // replaces the content under the bar without creating a fragment view, so neither
        // install()'s callback nor MainActivity's destination listener fires. A bar hidden by the
        // previous pane's scroll would stay hidden over a pane that may not even scroll, leaving
        // no way to get it back. Which scrollers are on screen changes on exactly those swaps
        // (each Settings pane owns its NestedScrollView) and not while scrolling one of them, so
        // that set is the signal for "new content, show the bar".
        if (showing != shownScrollers) {
            shownScrollers = showing
            reveal()
        }
    }

    private fun react(scroller: View, dy: Int) {
        if (overflow(scroller) <= 0) { show(); return }
        when {
            dy > threshold -> hide()
            dy < -threshold -> show()
        }
    }

    private fun hide() {
        val off = bar.height.toFloat() + bottomMargin()
        if (off <= 0f || bar.translationY == off) return
        bar.animate().translationY(off).setDuration(SLIDE_MS).start()
    }

    private fun show() {
        if (bar.translationY == 0f) return
        bar.animate().translationY(0f).setDuration(SLIDE_MS).start()
    }

    private fun bottomMargin(): Int =
        (bar.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin ?: 0

    private fun forEachScroller(v: View, block: (View) -> Unit) {
        when (v) {
            is RecyclerView, is NestedScrollView, is ScrollView -> block(v)
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) forEachScroller(v.getChildAt(i), block)
    }

    private fun overflow(v: View): Int = when (v) {
        is RecyclerView -> v.computeVerticalScrollRange() - v.height
        is ViewGroup -> (v.getChildAt(0)?.height ?: 0) + v.paddingTop + v.paddingBottom - v.height
        else -> 0
    }

    private companion object {
        const val SLIDE_MS = 200L
        val TAG = R.id.lg_scroll_hide_tag
    }
}
