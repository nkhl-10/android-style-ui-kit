package com.styleuikit.liquidglass.nav

import android.view.View
import android.view.ViewGroup
import com.google.android.material.navigation.NavigationBarView

/**
 * The bar a [Lens] is travelling across, reduced to what the lens actually needs.
 *
 * The lens was written against [NavigationBarView], which is fine until an app wants the lens on
 * a bar it built itself - a row of icons and labels in its own layout, with its own avatar, its
 * own click wiring and ids the rest of the app already refers to. Rebuilding that as a Material
 * menu to get the lens costs more than the lens is worth, and loses anything a menu item cannot
 * draw. So the lens asks a host these few questions instead, and does not care who answers.
 */
internal interface LensHost {
    /** The view the lens is drawn into: its size, its invalidation, its haptics. */
    val view: View

    /** How many destinations the lens can sit on. */
    val slots: Int

    /** The row holding one child per destination, if there is one. */
    val row: ViewGroup?

    /** Which destination is currently shown as selected. */
    val checked: Int

    /** Middle of a destination along the axis the lens travels. */
    fun centre(index: Int, vertical: Boolean): Float?

    /** Span of a destination's visible ink, for sizing the lens to what it lights. */
    fun band(index: Int, vertical: Boolean): FloatArray?

    /** Light a destination for the length of a drag, without navigating anywhere. */
    fun light(index: Int)

    /** Commit a landing as a real selection, navigating as a tap would. */
    fun commit(index: Int)
}

/** A Material bar or rail: the original behaviour, unchanged. */
internal class MaterialLensHost(private val bar: NavigationBarView) : LensHost {
    override val view: View get() = bar
    override val slots: Int get() = bar.menu.size()
    override val row: ViewGroup? get() = NavInk.menuView(bar)
    override val checked: Int get() = NavInk.checkedIndex(bar)
    override fun centre(index: Int, vertical: Boolean) = NavInk.itemCentre(bar, index, vertical)
    override fun band(index: Int, vertical: Boolean) = NavInk.band(bar, index, vertical)

    override fun light(index: Int) {
        if (index >= slots) return
        val item = bar.menu.getItem(index)
        if (!item.isChecked) item.isChecked = true
    }

    override fun commit(index: Int) {
        if (index >= slots) return
        bar.selectedItemId = bar.menu.getItem(index).itemId
    }
}

/**
 * A bar whose destinations are its own child views.
 *
 * [commit] calls the child's own click listener rather than routing through a menu, so an app
 * keeps the navigation it already had - every id, every listener, and anything in the row a menu
 * item could not have drawn, such as an avatar.
 */
internal class ChildLensHost(
    private val bar: ViewGroup,
    /** Which children are destinations; by default every direct child is one. */
    private val items: () -> List<View> = {
        (0 until bar.childCount).map { bar.getChildAt(it) }.filter { it.visibility == View.VISIBLE }
    },
) : LensHost {
    override val view: View get() = bar
    override val slots: Int get() = items().size
    override val row: ViewGroup? get() = bar

    /** Set by the app when it changes screens; a custom bar has no menu to ask. */
    var selected: Int = 0

    override val checked: Int get() = selected.coerceIn(0, (slots - 1).coerceAtLeast(0))

    override fun centre(index: Int, vertical: Boolean): Float? {
        val list = items()
        val item = list.getOrNull(index) ?: return null
        val offset = NavInk.offsetWithin(bar, item)
        return if (vertical) offset[1] + item.height / 2f else offset[0] + item.width / 2f
    }

    override fun band(index: Int, vertical: Boolean): FloatArray? {
        val item = items().getOrNull(index) ?: return null
        return NavInk.bandOf(bar, item, vertical)
    }

    /** Deliberately nothing: the app owns its own selected-state styling, and a lens that moves
     *  under the finger is already the feedback a drag needs. */
    override fun light(index: Int) = Unit

    override fun commit(index: Int) {
        items().getOrNull(index)?.performClick()
    }
}
