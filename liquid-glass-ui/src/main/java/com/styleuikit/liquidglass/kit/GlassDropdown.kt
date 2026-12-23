package com.styleuikit.liquidglass.kit

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.BaseAdapter
import android.widget.Spinner
import androidx.appcompat.widget.AppCompatTextView
import androidx.appcompat.widget.ListPopupWindow
import androidx.core.content.res.use
import com.styleuikit.liquidglass.R

/**
 * A single-choice dropdown: looks like a [GlassEditText] with a chevron, opens a rounded glass list
 * under itself, and marks the current choice with a check.
 *
 * Fill it with [setItems] or `android:entries`; `android:hint` shows until something is chosen.
 * The list window cannot be blurred by the in-app engine, so it uses the near-opaque
 * `lgColorScrimOpaque` surface to stay readable over anything.
 */
open class GlassDropdown @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var entries: List<CharSequence> = emptyList()
    private var popup: ListPopupWindow? = null

    /** Index of the chosen item, or -1. */
    var selectedIndex: Int = -1
        private set

    val selectedItem: CharSequence? get() = entries.getOrNull(selectedIndex)

    var onItemSelected: ((index: Int, item: CharSequence) -> Unit)? = null

    init {
        background = Kit.field(context, false)
        val side = Kit.px(context, 16f)
        setPaddingRelative(side, 0, Kit.px(context, 12f), 0)
        minHeight = Kit.px(context, 52f)
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        setTextColor(Kit.onGlass(context))
        setHintTextColor(Kit.muted(context))
        maxLines = 1
        setCompoundDrawablesRelativeWithIntrinsicBounds(
            null, null, Kit.icon(context, R.drawable.lg_ic_chevron_down, Kit.muted(context)), null,
        )
        compoundDrawablePadding = Kit.px(context, 8f)
        foreground = Kit.ripple(context, Kit.rounded(Color.WHITE, Kit.radiusSmall(context) + Kit.dp(context, 2f)))
        isClickable = true
        isFocusable = true
        context.obtainStyledAttributes(attrs, intArrayOf(android.R.attr.entries)).use { a ->
            a.getTextArray(0)?.let { entries = it.toList() }
        }
    }

    fun setItems(items: List<CharSequence>, selected: Int = -1) {
        entries = items
        select(selected, notify = false)
    }

    fun select(index: Int, notify: Boolean = true) {
        selectedIndex = if (index in entries.indices) index else -1
        text = selectedItem ?: ""
        if (notify) selectedItem?.let { onItemSelected?.invoke(selectedIndex, it) }
    }

    override fun performClick(): Boolean {
        val handled = super.performClick()
        open()
        return handled || entries.isNotEmpty()
    }

    override fun getAccessibilityClassName(): CharSequence = Spinner::class.java.name

    override fun onDetachedFromWindow() {
        popup?.dismiss()
        super.onDetachedFromWindow()
    }

    private fun open() {
        if (entries.isEmpty() || popup != null) return
        val c = context
        val radius = Kit.radiusSmall(c) + Kit.dp(c, 2f)
        val list = ListPopupWindow(c)
        list.anchorView = this
        list.width = width
        list.isModal = true
        list.verticalOffset = Kit.px(c, 6f)
        list.setBackgroundDrawable(Kit.rounded(Kit.solid(c), radius, Kit.stroke(c), Kit.strokeWidth(c)))
        list.setAdapter(Rows())
        list.setOnItemClickListener { _, _, position, _ ->
            select(position)
            list.dismiss()
        }
        list.setOnDismissListener {
            isActivated = false
            popup = null
        }
        isActivated = true
        popup = list
        list.show()
        list.listView?.apply {
            selector = ColorDrawable(Color.TRANSPARENT)
            divider = null
            val pad = Kit.px(c, 6f)
            setPadding(0, pad, 0, pad)
            clipToPadding = false
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radius)
                }
            }
            clipToOutline = true
            if (selectedIndex >= 0) setSelection(selectedIndex)
        }
    }

    private inner class Rows : BaseAdapter() {
        override fun getCount() = entries.size
        override fun getItem(position: Int) = entries[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val c = parent.context
            val row = (convertView as? AppCompatTextView) ?: AppCompatTextView(c).apply {
                minHeight = Kit.px(c, 48f)
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                val side = Kit.px(c, 16f)
                setPaddingRelative(side, 0, side, 0)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                compoundDrawablePadding = Kit.px(c, 8f)
                background = Kit.ripple(c, ColorDrawable(Color.WHITE))
            }
            val chosen = position == selectedIndex
            val ink = if (chosen) Kit.accentInk(c) else Kit.onGlass(c)
            row.text = entries[position]
            row.setTextColor(ink)
            row.typeface = Typeface.create(if (chosen) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
            row.setCompoundDrawablesRelativeWithIntrinsicBounds(
                null, null, if (chosen) Kit.icon(c, R.drawable.lg_ic_check, ink) else null, null,
            )
            row.isSelected = chosen
            return row
        }
    }
}
