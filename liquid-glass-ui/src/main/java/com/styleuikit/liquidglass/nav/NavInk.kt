package com.styleuikit.liquidglass.nav

import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.google.android.material.navigation.NavigationBarView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Where a navigation item's icon and label actually are.
 *
 * Material lays an item out from its paddings and from the label's baseline, and neither of
 * those is the box the icon and the word occupy on screen. The difference does not show
 * while the selected destination is marked by Material's own indicator, because that
 * indicator is drawn around the icon and inherits the same offset. It shows the moment
 * anything is drawn around the pair of them: measured on the bench, the two sat ten pixels
 * below the middle of their own item, which a capsule drawn around them turns into a wide
 * gap above and almost none below.
 *
 * So the ink is measured rather than computed, and the row is nudged to put it where it
 * belongs.
 */
internal object NavInk {

    /**
     * The row of items Material laid out, wherever in the view it put it.
     *
     * Searched for rather than taken as the first child, because the bar and the rail do not
     * agree on where it is: the bar holds its menu directly, and the rail wraps it in a
     * container that also carries the optional header. Looking only at direct children found
     * the bar's row and the rail's wrapper - and a wrapper is not a row, so the rail's lens
     * measured nothing and drew nothing at all.
     */
    fun menuView(view: NavigationBarView): ViewGroup? {
        val slots = view.menu.size()
        if (slots == 0) return null
        return rowIn(view, slots)
    }

    /** The shallowest group that holds exactly one child view per destination. */
    private fun rowIn(group: ViewGroup, slots: Int): ViewGroup? {
        if (group.childCount == slots &&
            (0 until slots).all { group.getChildAt(it) is ViewGroup }
        ) {
            return group
        }
        for (i in 0 until group.childCount) {
            (group.getChildAt(i) as? ViewGroup)?.let { child ->
                rowIn(child, slots)?.let { return it }
            }
        }
        return null
    }

    /**
     * How far the row sits inside the view, counted through whatever is between them.
     *
     * The bar holds its row directly, so the row's own left and top are already the view's
     * coordinates. The rail does not: its row is inside a container, and reading the row's
     * left and top as if they were the view's put every rail measurement out by the height
     * of that container - a lens drawn a good way above the destination it was lighting.
     */
    fun rowOffset(view: NavigationBarView, row: View): IntArray {
        var x = 0
        var y = 0
        var walker: View? = row
        while (walker != null && walker !== view) {
            x += walker.left
            y += walker.top
            walker = walker.parent as? View
        }
        return intArrayOf(x, y)
    }

    /**
     * How far [target] sits inside [root], counted through whatever is between them.
     *
     * The same walk [rowOffset] does, for a bar that is not a Material one.
     */
    fun offsetWithin(root: View, target: View): IntArray {
        var x = 0
        var y = 0
        var walker: View? = target
        while (walker != null && walker !== root) {
            x += walker.left
            y += walker.top
            walker = walker.parent as? View
        }
        return intArrayOf(x, y)
    }

    /** [band], for an item reached directly rather than through a Material menu. */
    fun bandOf(root: View, item: View, vertical: Boolean): FloatArray? {
        // walk() adds the item's own left/top as it descends, so it wants the PARENT's offset.
        val parent = item.parent as? View
        val offset =
            if (parent == null || parent === root) intArrayOf(0, 0) else offsetWithin(root, parent)
        val span = floatArrayOf(Float.MAX_VALUE, -Float.MAX_VALUE)
        walk(item, span, offset[0], offset[1], vertical)
        return if (span[1] > span[0]) span else null
    }

    /** The middle of a destination's box, along the axis a lens would travel. */
    fun itemCentre(view: NavigationBarView, index: Int, vertical: Boolean): Float? {
        val row = menuView(view) ?: return null
        if (index !in 0 until row.childCount) return null
        val item = row.getChildAt(index)
        val offset = rowOffset(view, row)
        return if (vertical) offset[1] + item.top + item.height / 2f
        else offset[0] + item.left + item.width / 2f
    }

    /** The item whose label is being drawn as the selected one. */
    fun checkedIndex(view: NavigationBarView): Int =
        (0 until view.menu.size()).firstOrNull { view.menu.getItem(it).isChecked } ?: 0

    /**
     * The span an item's visible icon and label cover, in the view's own coordinates.
     *
     * [vertical] picks the axis: the lens on the bar wants the top-to-bottom span of what it
     * sits behind, and the lens on the rail wants the left-to-right one.
     */
    fun band(view: NavigationBarView, index: Int, vertical: Boolean): FloatArray? {
        val menu = menuView(view) ?: return null
        if (index !in 0 until menu.childCount) return null
        val item = menu.getChildAt(index)
        val span = floatArrayOf(Float.MAX_VALUE, -Float.MAX_VALUE)
        val offset = rowOffset(view, menu)
        walk(item, span, offset[0], offset[1], vertical)
        return if (span[1] > span[0]) span else null
    }

    /**
     * Walks to the leaves and takes the bounds of the ones that put ink on the screen.
     *
     * Containers are descended into rather than measured: the labels live in a layout that
     * aligns them on a shared baseline and is as tall as the taller of the two, so its box
     * is half again the height of whichever label is actually visible. A plain [View] leaf
     * is skipped as well - Material's own active indicator is one, it is the size of the
     * highlight the lens replaces, and measuring against it would be measuring the lens
     * against itself.
     */
    private fun walk(target: View, span: FloatArray, dx: Int, dy: Int, vertical: Boolean) {
        if (target.visibility != View.VISIBLE || target.width == 0 || target.height == 0) return
        if (target is ViewGroup) {
            for (i in 0 until target.childCount) {
                walk(target.getChildAt(i), span, dx + target.left, dy + target.top, vertical)
            }
            return
        }
        when (target) {
            is TextView -> if (target.text.isNullOrEmpty()) return
            is ImageView -> if (target.drawable == null) return
            else -> return
        }
        if (vertical) {
            span[0] = min(span[0], (dx + target.left).toFloat())
            span[1] = max(span[1], (dx + target.right).toFloat())
        } else {
            span[0] = min(span[0], (dy + target.top).toFloat())
            span[1] = max(span[1], (dy + target.bottom).toFloat())
        }
    }

    /**
     * Puts the icon and label in the middle of their own item, by moving the row.
     *
     * A translation rather than a padding: changing the item's padding changes what the item
     * measures to, which changes the bar's height, which moves the very thing being measured
     * - a correction that chases itself. Translating the laid-out row moves what is drawn and
     * nothing else, and because the measurement is taken from the children's untranslated
     * positions, running it again on the next layout computes the same answer rather than
     * drifting by it.
     *
     * Hit testing follows the translation, so the destinations are still where they look.
     */
    fun centre(view: com.google.android.material.bottomnavigation.BottomNavigationView) {
        val menu = menuView(view) ?: return
        val index = checkedIndex(view)
        if (index !in 0 until menu.childCount) return
        val item = menu.getChildAt(index)
        if (item.height == 0) return
        val band = band(view, index, vertical = false) ?: return
        /*
         * Centred on the capsule, not on the item box.
         *
         * They are not the same box. Material lays the item row against the bottom of the
         * bar and puts its own padding on top, so the item's middle sits about 15px below
         * the capsule's - and centring the ink on the item centred it on the wrong thing.
         * Measured on a 1080x2400 panel the lens had 30px of capsule above it and 17 below,
         * which is what reads as a row of destinations sitting low in its own pill.
         *
         * The capsule is inset by NAV_PLATE_DP on every side (see Lens.draw), so its middle
         * is the view's middle, whatever padding Material decided on.
         */
        val middle = view.height / 2f
        val wanted = middle - (band[0] + band[1]) / 2f
        if (abs(menu.translationY - wanted) > 0.5f) menu.translationY = wanted
    }

    /**
     * Keeps [view]'s items centred, now and after every layout it has.
     *
     * The bar only, and the type says so rather than a comment. [centre] measures the item's
     * band across the bar - a Y band, because the bar travels in X - and nudges the row in
     * Y to put it in the middle of the capsule. On a rail both of those are the wrong axis:
     * the band it would measure is still Y, the middle it compares against is half the rail
     * rather than half a bar, and the difference between the two is a few hundred pixels
     * rather than fifteen. Asked to centre a rail it translated the whole column down by
     * that much, which on a phone held sideways put the lens on empty capsule at the top,
     * clipped the fourth destination at the bottom edge and left the fifth off the screen.
     * The rail does not need it: menuGravity centres its column already.
     */
    fun keepCentred(view: com.google.android.material.bottomnavigation.BottomNavigationView) {
        view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> centre(view) }
        view.viewTreeObserver.addOnPreDrawListener {
            centre(view)
            true
        }
    }
}
