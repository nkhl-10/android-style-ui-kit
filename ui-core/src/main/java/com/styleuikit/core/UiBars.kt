package com.styleuikit.core

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.annotation.ColorInt
import androidx.annotation.MenuRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.DrawableCompat

/** The activity behind [context], through any theme wrappers. */
fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** [drawable] as a tinted copy, so one icon resource can be inked differently in each place. */
fun tinted(drawable: Drawable?, @ColorInt color: Int): Drawable? = drawable?.let {
    DrawableCompat.wrap(it.mutate()).also { d -> DrawableCompat.setTint(d, color) }
}

/**
 * A top bar: an optional navigation button, a title, then actions. Each style supplies its icon
 * buttons and background; the layout and behaviour are the same everywhere.
 *
 * With `app:uiNavIcon` set and no listener of its own, the navigation button goes back.
 */
abstract class UiToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    protected abstract fun createIconButton(icon: Drawable?, description: CharSequence): View
    @ColorInt protected abstract fun titleColor(): Int

    val titleView = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        paint.isFakeBoldText = true
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        // A heading for TalkBack, so the screen's name is the first thing read on arrival.
        androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
    }

    var title: CharSequence?
        get() = titleView.text
        set(value) { titleView.text = value }

    private var navButton: View? = null
    private val navIconRes: Int
    private val navDescription: CharSequence?
    private var built = false

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = Ink.px(context, 64f)
        val a = context.obtainStyledAttributes(attrs, R.styleable.UiToolbar, defStyleAttr, 0)
        title = a.getText(R.styleable.UiToolbar_uiTitle)
        navIconRes = a.getResourceId(R.styleable.UiToolbar_uiNavIcon, 0)
        navDescription = a.getText(R.styleable.UiToolbar_uiNavContentDescription)
        a.recycle()
    }

    /** Builds the nav button and title once the subclass can draw them. Call at the end of init. */
    protected fun build() {
        if (built) return
        built = true
        if (navIconRes != 0) {
            setNavigation(AppCompatResources.getDrawable(context, navIconRes),
                navDescription ?: context.getString(R.string.ui_navigate_up)) {
                (context.findActivity() as? ComponentActivity)?.onBackPressedDispatcher?.onBackPressed()
            }
        }
        titleView.setTextColor(titleColor())
        val gap = Ink.px(context, 12f)
        addView(titleView, indexOfTitle(), LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = gap
            marginEnd = gap
        })
    }

    private fun indexOfTitle() = if (navButton != null) 1 else 0

    fun setNavigation(icon: Drawable?, description: CharSequence, onClick: () -> Unit) {
        navButton?.let { removeView(it) }
        val button = createIconButton(icon, description).apply { setOnClickListener { onClick() } }
        navButton = button
        addView(button, 0)
    }

    /** Adds an icon action at the end. */
    fun addAction(icon: Drawable?, description: CharSequence, onClick: () -> Unit): View {
        val button = createIconButton(icon, description).apply { setOnClickListener { onClick() } }
        addView(button)
        return button
    }

}

/**
 * A bottom navigation bar of 2 to 5 destinations, each an icon with a label. Fill it from a menu
 * resource (`app:uiMenu`) or [setItems]. Styles supply the item view and the bar's look.
 */
abstract class UiNavBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    class Item(val id: Int, val icon: Drawable?, val title: CharSequence)

    /** A view for one destination. Its `isSelected` is kept in step with the selection. */
    protected abstract fun createItemView(item: Item): View

    /** Called after the selection moves; styles animate their indicator here. */
    protected open fun onSelectionChanged(from: Int, to: Int, animate: Boolean) {}

    var onSelect: ((index: Int, id: Int) -> Unit)? = null

    private val items = mutableListOf<Item>()
    private val menuRes: Int
    private var pendingSelected: Int

    var selectedIndex = -1
        private set

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val a = context.obtainStyledAttributes(attrs, R.styleable.UiNavBar, defStyleAttr, 0)
        menuRes = a.getResourceId(R.styleable.UiNavBar_uiMenu, 0)
        pendingSelected = a.getInt(R.styleable.UiNavBar_uiSelected, 0)
        a.recycle()
    }

    /** Builds the items from `app:uiMenu`. Call at the end of the subclass's init. */
    protected fun build() {
        if (menuRes != 0 && items.isEmpty()) inflateMenu(menuRes)
    }

    fun inflateMenu(@MenuRes res: Int) {
        val menu = PopupMenu(context, this).menu
        android.view.MenuInflater(context).inflate(res, menu)
        setItems((0 until menu.size()).map { i ->
            val m = menu.getItem(i)
            Item(m.itemId, m.icon, m.title ?: "")
        })
    }

    fun setItems(list: List<Item>) {
        removeAllViews()
        items.clear()
        items.addAll(list)
        list.forEachIndexed { index, item ->
            val view = createItemView(item)
            view.setOnClickListener { select(index, fromUser = true) }
            addView(view, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
        selectedIndex = -1
        select(pendingSelected.coerceIn(0, (list.size - 1).coerceAtLeast(0)), fromUser = false)
    }

    fun select(index: Int, fromUser: Boolean = false) {
        if (index !in items.indices) return
        val from = selectedIndex
        if (from == index) return
        selectedIndex = index
        pendingSelected = index
        for (i in 0 until childCount) getChildAt(i).isSelected = i == index
        onSelectionChanged(from, index, animate = fromUser && isLaidOut)
        if (fromUser) {
            Feedback.tap(this)
            onSelect?.invoke(index, items[index].id)
        }
    }
}

/**
 * The usual destination view: icon over label, coloured by selection. Styles may use it as is and
 * give it a background, or draw their own.
 */
@SuppressLint("ViewConstructor") // Built in code for one menu item; never inflated from XML.
open class NavItemView(context: Context, item: UiNavBar.Item) : LinearLayout(context) {

    val icon = ImageView(context)
    val label = TextView(context)

    @ColorInt var activeColor = 0xFF2563EB.toInt()
        set(value) { field = value; refresh() }
    @ColorInt var inactiveColor = 0xFF5B6472.toInt()
        set(value) { field = value; refresh() }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = true
        minimumHeight = Ink.px(context, 56f)
        val size = Ink.px(context, 24f)
        icon.setImageDrawable(item.icon?.mutate())
        icon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(icon, LayoutParams(size, size))
        label.text = item.title
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        label.maxLines = 1
        label.ellipsize = TextUtils.TruncateAt.END
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = Ink.px(context, 4f)
        })
        refresh()
    }

    override fun setSelected(selected: Boolean) {
        super.setSelected(selected)
        refresh()
    }

    protected open fun refresh() {
        val c = if (isSelected) activeColor else inactiveColor
        icon.setColorFilter(c)
        label.setTextColor(c)
        label.paint.isFakeBoldText = isSelected
        label.invalidate()
    }
}
